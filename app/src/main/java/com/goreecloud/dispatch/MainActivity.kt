package com.goreecloud.dispatch

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    private var incoming by mutableStateOf("")
    private var revision by mutableIntStateOf(0)
    private val preferences by lazy { PreferenceStore(this) }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        receive(intent)
        setContent {
            MaterialTheme {
                key(revision) { DispatchScreen(incoming, ::discover, ::launch, preferences, ::finish) }
            }
        }
    }
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        receive(intent)
    }
    private fun receive(intent: Intent) {
        incoming = try {
            when (intent.action) {
                Intent.ACTION_VIEW -> intent.dataString.orEmpty()
                Intent.ACTION_SEND -> if (intent.type == "text/plain") intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString().orEmpty() else ""
                else -> ""
            }
        } catch (_: RuntimeException) { "" }
        if (incoming.length > 8192) incoming = ""
        revision++
    }
    private fun viewIntent(link: WebLink) =
        Intent(Intent.ACTION_VIEW, Uri.parse(link.original)).addCategory(Intent.CATEGORY_BROWSABLE)

    private fun discover(link: WebLink): List<Handler> {
        return try {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(viewIntent(link), PackageManager.MATCH_DEFAULT_ONLY)
                .mapNotNull { entry ->
                    val info = entry.activityInfo
                    if (info.packageName == packageName || !info.exported || !info.enabled || !info.applicationInfo.enabled) null
                    else Handler(ComponentName(info.packageName, info.name).flattenToString(), entry.loadLabel(packageManager).toString())
                }
        } catch (_: RuntimeException) { emptyList() }
    }
    private fun launch(link: WebLink, id: String): Boolean {
        if (Routing.resolve(link, discover(link), emptySet(), explicit = id).targetId != id) return false
        val component = ComponentName.unflattenFromString(id) ?: return false
        if (component.packageName == packageName) return false
        return try {
            startActivity(viewIntent(link).setComponent(component))
            finish()
            true
        } catch (_: ActivityNotFoundException) { false } catch (_: SecurityException) { false }
    }
}

@Composable
private fun DispatchScreen(initial: String, discover: (WebLink) -> List<Handler>, launch: (WebLink, String) -> Boolean, preferences: PreferenceStore, cancel: () -> Unit) {
    var input by remember { mutableStateOf(initial) }
    var link by remember { mutableStateOf<WebLink?>(WebLink.parse(initial)) }
    var handlers by remember { mutableStateOf(link?.let(discover).orEmpty()) }
    var error by remember { mutableStateOf(if (initial.isNotEmpty() && link == null) "Enter one supported HTTP or HTTPS link." else "") }
    var saved by remember { mutableStateOf(link?.let { preferences.read(it.host, System.currentTimeMillis()) }) }
    var selected by remember { mutableStateOf<String?>(null) }
    var duration by remember { mutableStateOf<Long?>(null) }
    var notice by remember { mutableStateOf("") }
    var confirmClear by remember { mutableStateOf(false) }
    var useCleaned by remember { mutableStateOf(false) }
    val inspected = remember(link) { link?.let(Lens::inspect) }
    Scaffold(topBar = {}, contentWindowInsets = WindowInsets.safeDrawing) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { Spacer(Modifier.height(16.dp)); Text("Dispatch", style = MaterialTheme.typography.headlineLarge); Text("Your links. Your apps. Your choice.") }
            item {
                OutlinedTextField(value = input, onValueChange = { if (it.length <= 8192) { input = it; link = null; handlers = emptyList(); error = ""; selected = null; saved = null; notice = ""; useCleaned = false } },
                    label = { Text("Web link") }, modifier = Modifier.fillMaxWidth(), singleLine = true, isError = error.isNotEmpty())
                Button(onClick = {
                    val parsed = WebLink.parse(input)
                    link = parsed
                    handlers = parsed?.let(discover).orEmpty()
                    saved = parsed?.let { preferences.read(it.host, System.currentTimeMillis()) }; selected = null; notice = ""; useCleaned = false
                    error = if (parsed == null) "Enter one supported HTTP or HTTPS link." else ""
                }, modifier = Modifier.fillMaxWidth()) { Text("Find compatible apps") }
            }
            if (error.isNotEmpty()) item { Text(error, color = MaterialTheme.colorScheme.error) }
            link?.let { original ->
                val lens = inspected ?: return@let
                val current = if (useCleaned) lens.candidate ?: original else original
                item {
                    Text("Dispatch Lens", style = MaterialTheme.typography.titleLarge)
                    Text("Local inspection • No network requests")
                    Text("Destination: ${original.host}")
                    when (lens.status) {
                        LensStatus.CLEANUP_AVAILABLE -> {
                            Text("Optional cleanup: ${lens.removedNames.joinToString(", ")}")
                            Text("Original: query contains ${lens.removedNames.size} recognized tracking fields. Cleaned: query removed, destination and path unchanged.")
                            Text("Some links depend on their exact URL. Keep the original if unsure.")
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(selected = !useCleaned, onClick = {
                                    useCleaned = false; selected = null; handlers = discover(original); notice = ""; error = ""
                                }, label = { Text("Original") })
                                FilterChip(selected = useCleaned, onClick = {
                                    val candidate = lens.candidate
                                    if (candidate != null) { useCleaned = true; selected = null; handlers = discover(candidate); notice = ""; error = "" }
                                }, label = { Text("Cleaned") })
                            }
                        }
                        LensStatus.PRESERVED -> Text("Query or fragment requires preservation. Original link retained.")
                        LensStatus.NO_QUERY -> Text("No query parameters.")
                        LensStatus.NO_TRACKERS -> Text("No recognized removable tracking fields. Original retained.")
                    }
                }
                val active = saved?.takeIf { it.active(System.currentTimeMillis()) }
                val decision = Routing.resolve(current, handlers, emptySet(), listOfNotNull(active?.asRule()), now = System.currentTimeMillis())
                val choices = decision.candidates.sortedByDescending { it.id == decision.targetId }
                item {
                    Text("Open with", style = MaterialTheme.typography.titleLarge)
                    Text("Destination: ${current.host} · ${if (useCleaned) "Cleaned link" else "Original link"}", style = MaterialTheme.typography.bodyMedium)
                    if (choices.isEmpty()) Text("No compatible app found. Android may restrict visible handlers.")
                    else Text("Choose an application. Dispatch does not change system defaults.")
                    if (active != null) {
                        Text(if (decision.targetId != null) "Remembered app is listed first. Confirm to open." else "Remembered app unavailable. Choose another.")
                        TextButton(onClick = {
                            if (preferences.forget(current.host)) { saved = null; notice = "Preference removed." } else notice = "Could not remove preference."
                        }) { Text("Forget this domain") }
                    }
                }
                items(choices, key = { it.id }) { handler ->
                    OutlinedButton(onClick = {
                        selected = handler.id
                        notice = ""
                        error = ""
                    }, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.fillMaxWidth()) { Text(if (handler.id == selected) "Selected: ${handler.label}" else if (handler.id == decision.targetId) "Preferred: ${handler.label}" else handler.label); Text(handler.id.substringBefore('/'), style = MaterialTheme.typography.bodySmall) }
                    }
                }
                if (selected != null && choices.any { it.id == selected }) item {
                    Button(onClick = {
                        val target = selected ?: return@Button
                        if (!launch(current, target)) {
                            handlers = discover(current); selected = null
                            error = "The application is no longer available. Choose another."
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text("Open once") }
                    Text("Remember a preferred app for this exact domain (all paths and ports). Opening always requires confirmation.")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = duration == null, onClick = { duration = null }, label = { Text("Until forgotten") })
                        FilterChip(selected = duration == 3600000L, onClick = { duration = 3600000L }, label = { Text("1 hour") })
                    }
                    FilterChip(selected = duration == 86400000L, onClick = { duration = 86400000L }, label = { Text("1 day") })
                    OutlinedButton(onClick = {
                        val target = selected ?: return@OutlinedButton
                        val now = System.currentTimeMillis()
                        val value = PreferenceCodec.create(current.host, target, PreferenceCodec.expiry(now, duration))
                        if (value != null && discover(current).any { it.id == target } && preferences.save(value, now)) {
                            saved = value; notice = "Preference saved on this device."
                        } else notice = "Could not save preference. The app may be unavailable or the preference limit reached."
                    }, modifier = Modifier.fillMaxWidth()) { Text("Remember selected app") }
                }
            }
            if (notice.isNotEmpty()) item { Text(notice) }
            item {
                TextButton(onClick = { confirmClear = true }) { Text("Clear all remembered apps") }
                if (confirmClear) AlertDialog(onDismissRequest = { confirmClear = false }, title = { Text("Clear remembered apps?") },
                    text = { Text("This removes all local domain preferences. It does not change Android defaults.") },
                    confirmButton = { TextButton(onClick = {
                        confirmClear = false
                        if (preferences.clear()) { saved = null; notice = "All preferences removed." } else notice = "Could not clear preferences."
                    }) { Text("Clear") } },
                    dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancel") } })
            }
            item { TextButton(onClick = cancel) { Text("Cancel") }; Text("Local link selection • No network permission", style = MaterialTheme.typography.labelMedium); Spacer(Modifier.height(12.dp)) }
        }
    }
}
