package com.goreecloud.dispatch

import android.app.ActivityOptions
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PersistableBundle
import android.os.Process
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect

/** What came in from another app. */
sealed interface Arrival {
    data class Link(val link: WebLink) : Arrival
    data class File(val file: FileRoute) : Arrival
    data object Checking : Arrival
    data class Refused(val why: Why) : Arrival
    enum class Why { LINK, FILE, SEVERAL, NOT_COPIED }
}

/**
 * Slides over the app where a link was tapped or a file was shared. Nothing opens without a tap.
 * It never forwards the incoming intent: each hand-over is a new, explicit one.
 */
class OpenActivity : ComponentActivity() {
    companion object {
        private const val PASTED = "com.goreecloud.dispatch.PASTED"
        /** For Dispatch's own screens. Without a link the sheet says that none was copied. */
        fun show(context: Context, link: WebLink?): Intent = Intent(context, OpenActivity::class.java).setAction(Intent.ACTION_VIEW)
            .apply { if (link == null) putExtra(PASTED, true) else data = Uri.parse(link.original) }
    }

    private val finder by lazy { AppFinder(this) }
    private val checks = ProviderChecks { waiting = it }
    private var arrival by mutableStateOf<Arrival>(Arrival.Refused(Arrival.Why.LINK))
    private var waiting by mutableStateOf(false)
    private var notice by mutableStateOf("")
    private var revision by mutableIntStateOf(0)
    private var opening = false
    private val guide by lazy { Guide(this) }
    private var tipsDue by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT))
        // The sheet reaches under the navigation buttons in its own color.
        if (Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
        receive(intent)
        tipsDue = guide.tipsDue
        val profile = DispatchProfile.decode(getSharedPreferences("dispatch_profiles_v1", MODE_PRIVATE).getString("active", null))
        val links = PreferenceStore(this, profile)
        val rules = RuleStore(this, profile)
        val types = MimePreferenceStore(this, profile)
        setContent {
            DispatchTheme {
                key(revision) {
                    OpenSheet(arrival, waiting, notice, finder, links, rules, types,
                        openLink = ::openLink, openFile = ::openFile, copy = ::copy, share = ::share, close = ::finish,
                        tipsDue = tipsDue, tipsDone = { guide.finishTips(); tipsDue = false })
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        receive(intent)
    }

    override fun onStop() {
        if (opening) {
            opening = false
            checks.cancel()
            notice = "File opening cancelled. Confirm again when ready."
        }
        super.onStop()
    }

    override fun onDestroy() { checks.cancel(); super.onDestroy() }

    private fun receive(intent: Intent) {
        checks.cancel()
        opening = false
        notice = ""
        arrival = try {
            when {
                intent.action == Intent.ACTION_SEND_MULTIPLE -> Arrival.Refused(Arrival.Why.SEVERAL)
                intent.action == Intent.ACTION_VIEW && intent.data?.scheme == "content" ||
                    intent.action == Intent.ACTION_SEND && hasFile(intent) -> readFile(intent)
                intent.action == Intent.ACTION_VIEW && intent.data == null && intent.getBooleanExtra(PASTED, false) ->
                    Arrival.Refused(Arrival.Why.NOT_COPIED)
                intent.action == Intent.ACTION_VIEW -> asLink(intent.dataString)
                intent.action == Intent.ACTION_SEND && intent.type == "text/plain" ->
                    asLink(intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()?.trim())
                else -> Arrival.Refused(Arrival.Why.LINK)
            }
        } catch (_: RuntimeException) { Arrival.Refused(Arrival.Why.LINK) }
        revision++
    }

    private fun asLink(text: String?): Arrival =
        text?.let(WebLink::parse)?.let { Arrival.Link(it) } ?: Arrival.Refused(Arrival.Why.LINK)

    private fun readFile(intent: Intent): Arrival {
        val candidate = candidate(intent) ?: return Arrival.Refused(Arrival.Why.FILE)
        val app = applicationContext
        val uri = Uri.parse(candidate.uri)
        checks.ask({
            if (!readable(app, uri)) null else SharedFile.verified(candidate, app.contentResolver.getType(uri), readable(app, uri))
        }) { file -> arrival = if (file == null) Arrival.Refused(Arrival.Why.FILE) else Arrival.File(file) }
        // A full queue answers at once, so do not overwrite that answer.
        return if (waiting) Arrival.Checking else arrival
    }

    private fun hasFile(intent: Intent): Boolean {
        if (intent.hasExtra(Intent.EXTRA_STREAM) || intent.data != null) return true
        val clip = intent.clipData ?: return false
        return clip.itemCount != 1 || clip.getItemAt(0).uri != null || clip.getItemAt(0).intent != null
    }

    private fun candidate(intent: Intent): FileRoute? {
        val action = when (intent.action) {
            Intent.ACTION_SEND -> SharedFile.Action.SEND
            Intent.ACTION_VIEW -> SharedFile.Action.VIEW
            else -> return null
        }
        val clip = intent.clipData
        if (clip != null && clip.itemCount != 1) return null
        val item = clip?.getItemAt(0)
        val hasStream = intent.hasExtra(Intent.EXTRA_STREAM)
        @Suppress("DEPRECATION")
        val stream = if (hasStream) intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM) else null
        return SharedFile.candidate(action, intent.dataString, stream?.toString(), hasStream, clip != null, item?.uri?.toString(),
            clip?.itemCount ?: 0, item?.intent != null, intent.type, intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0,
            intent.flags and Intent.FLAG_GRANT_PREFIX_URI_PERMISSION != 0)
    }

    private fun readable(context: Context, uri: Uri): Boolean = uri.scheme == "content" &&
        context.checkUriPermission(uri, Process.myPid(), Process.myUid(), Intent.FLAG_GRANT_READ_URI_PERMISSION) == PackageManager.PERMISSION_GRANTED

    /** The picked card grows into the app. Android plays it, so nothing waits for it. */
    private fun growFrom(card: Rect): Bundle? {
        val view = window.decorView
        if (card.isEmpty || view.width == 0) return null
        return ActivityOptions.makeClipRevealAnimation(view, card.left.toInt(), card.top.toInt(), card.width.toInt(), card.height.toInt()).toBundle()
    }

    private fun openLink(link: WebLink, id: String, card: Rect): Boolean {
        val target = finder.target(id) ?: return false
        if (Routing.resolve(link, finder.find(finder.viewIntent(link)), emptySet(), explicit = id).targetId != id) return false
        return try {
            // In its own task. Inside this one, Android would bring that app back for the same link instead of asking again.
            startActivity(finder.viewIntent(link).setComponent(target).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), growFrom(card))
            finish()
            true
        } catch (_: ActivityNotFoundException) { false } catch (_: SecurityException) { false }
    }

    private fun openFile(file: FileRoute, id: String, card: Rect) {
        if (waiting || (arrival as? Arrival.File)?.file !== file) return
        val target = finder.target(id) ?: return
        val app = applicationContext
        val uri = Uri.parse(file.uri)
        notice = ""
        opening = true
        checks.ask({
            if (!readable(app, uri)) null else SharedFile.verified(file, app.contentResolver.getType(uri), readable(app, uri))
        }) { valid ->
            opening = false
            if ((arrival as? Arrival.File)?.file !== file) return@ask
            val opened = try {
                if (valid == null || !readable(app, uri) || finder.find(finder.viewIntent(file)).none { it.id == id }) false
                else {
                    val outgoing = finder.viewIntent(file).setComponent(target).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                    outgoing.clipData = ClipData.newRawUri("Selected file", uri)
                    startActivity(outgoing, growFrom(card))
                    finish()
                    true
                }
            } catch (_: RuntimeException) { false }
            if (!opened) notice = "The file or the app is no longer available."
        }
    }

    private fun copy(link: WebLink) {
        val clip = ClipData.newPlainText("Link", link.original)
        // Links can hold private parts, so the keyboard and the clipboard preview do not show them.
        clip.description.extras = PersistableBundle().apply {
            putBoolean(if (Build.VERSION.SDK_INT >= 33) ClipDescription.EXTRA_IS_SENSITIVE else "android.content.extra.IS_SENSITIVE", true)
        }
        getSystemService(ClipboardManager::class.java).setPrimaryClip(clip)
        notice = "Link copied"
    }

    private fun share(link: WebLink) {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, link.original)
        val chooser = Intent.createChooser(send, "Share link")
            .putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, arrayOf(componentName))
        try { startActivity(chooser); finish() } catch (_: ActivityNotFoundException) { notice = "No app can share this link." }
    }
}
