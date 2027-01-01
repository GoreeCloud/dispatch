package com.goreecloud.dispatch

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/** The home of Dispatch: the setup, your choices, rules and settings. Links and files arrive in [OpenActivity]. */
class MainActivity : ComponentActivity() {
    private val finder by lazy { AppFinder(this) }
    private val guide by lazy { Guide(this) }
    private val checks = ProviderChecks { checkingFile = it }
    private val profiles by lazy { getSharedPreferences("dispatch_profiles_v1", MODE_PRIVATE) }
    private var profile by mutableStateOf(DispatchProfile.PERSONAL)
    private var guideOpen by mutableStateOf(false)
    private var linksComeHere by mutableStateOf(false)
    private var checkingFile by mutableStateOf(false)
    private var fileProblem by mutableStateOf("")
    private var seen by mutableIntStateOf(0)
    private val picker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) pass(uri) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Both are clear. Each screen says whether the clock and the buttons are light or dark.
        enableEdgeToEdge(SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT))
        if (Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
        profile = DispatchProfile.decode(profiles.all["active"] as? String)
        guideOpen = savedInstanceState?.getBoolean(GUIDE) ?: guide.setupDue
        val doors = HomeDoors({ startActivity(OpenActivity.show(this, it)) }, { PasteActivity.copiedLink(this) }, ::openFile, ::openDefaultApps, ::share,
            { guide.tipsAgain(); guideOpen = true }, version())
        val kept = DispatchProfile.entries.associateWith { Kept(PreferenceStore(this, it), MimePreferenceStore(this, it), RuleStore(this, it)) }
        setContent {
            DispatchTheme {
                if (guideOpen) Setup(remember { finder.forPractice() }, linksComeHere, ::openDefaultApps) { state ->
                    guide.finishSetup(state).also { if (it) guideOpen = false }
                }
                else Home(finder, kept::getValue, profile, ::switchProfile, linksComeHere, checkingFile, fileProblem, seen, doors)
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(GUIDE, guideOpen)
    }

    override fun onResume() {
        super.onResume()
        // The sheet or Android's settings may have changed something.
        linksComeHere = finder.linksComeHere()
        seen++
    }

    override fun onDestroy() { checks.cancel(); super.onDestroy() }

    private fun switchProfile(next: DispatchProfile): Boolean {
        if (next == profile) return true
        if (!profiles.edit().putString("active", next.key).commit()) return false
        profile = next
        return true
    }

    private fun openFile() {
        fileProblem = ""
        try { picker.launch(FileRoute.supportedTypes.toTypedArray()) }
        catch (_: ActivityNotFoundException) { fileProblem = "This phone has no file picker." }
    }

    /** The picked file goes to the sheet like any other. The sheet checks its type and the right to read it again. */
    private fun pass(uri: Uri) {
        val app = applicationContext
        checks.ask({ FileRoute.parse(uri.toString(), app.contentResolver.getType(uri)) }) { file ->
            fileProblem = if (file == null) "Dispatch cannot pass on this file." else try {
                startActivity(Intent(this, OpenActivity::class.java).setAction(Intent.ACTION_VIEW).setDataAndType(uri, file.mime)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION).apply { clipData = ClipData.newRawUri("Selected file", uri) })
                ""
            } catch (_: SecurityException) { "This file can no longer be read." }
        }
    }

    private fun openDefaultApps(): Boolean = try {
        startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
        true
    } catch (_: ActivityNotFoundException) { false } catch (_: SecurityException) { false }

    private fun share(text: String): Boolean = try {
        startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), "Share the report")
            .putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, arrayOf(android.content.ComponentName(this, OpenActivity::class.java))))
        true
    } catch (_: ActivityNotFoundException) { false } catch (_: SecurityException) { false }

    private fun version(): String = try {
        @Suppress("DEPRECATION")
        packageManager.getPackageInfo(packageName, 0).versionName ?: "Unknown"
    } catch (_: PackageManager.NameNotFoundException) { "Unknown" }

    private companion object { const val GUIDE = "guide" }
}
