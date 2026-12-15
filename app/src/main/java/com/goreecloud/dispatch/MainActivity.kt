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
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        receive(intent)
        setContent {
            MaterialTheme {
                key(revision) { DispatchScreen(incoming, ::discover, ::launch, ::finish) }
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
private fun DispatchScreen(initial: String, discover: (WebLink) -> List<Handler>, launch: (WebLink, String) -> Boolean, cancel: () -> Unit) {
    var input by remember { mutableStateOf(initial) }
    var link by remember { mutableStateOf<WebLink?>(WebLink.parse(initial)) }
    var handlers by remember { mutableStateOf(link?.let(discover).orEmpty()) }
    var error by remember { mutableStateOf(if (initial.isNotEmpty() && link == null) "Enter one supported HTTP or HTTPS link." else "") }
    Scaffold(topBar = {}, contentWindowInsets = WindowInsets.safeDrawing) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { Spacer(Modifier.height(16.dp)); Text("Dispatch", style = MaterialTheme.typography.headlineLarge); Text("Your links. Your apps. Your choice.") }
            item {
                OutlinedTextField(value = input, onValueChange = { if (it.length <= 8192) { input = it; link = null; handlers = emptyList(); error = "" } },
                    label = { Text("Web link") }, modifier = Modifier.fillMaxWidth(), singleLine = true, isError = error.isNotEmpty())
                Button(onClick = {
                    val parsed = WebLink.parse(input)
                    link = parsed
                    handlers = parsed?.let(discover).orEmpty()
                    error = if (parsed == null) "Enter one supported HTTP or HTTPS link." else ""
                }, modifier = Modifier.fillMaxWidth()) { Text("Find compatible apps") }
            }
            if (error.isNotEmpty()) item { Text(error, color = MaterialTheme.colorScheme.error) }
            link?.let { current ->
                val choices = Routing.resolve(current, handlers, emptySet()).candidates
                item {
                    Text("Open with", style = MaterialTheme.typography.titleLarge)
                    Text("Destination: ${current.host}", style = MaterialTheme.typography.bodyMedium)
                    if (choices.isEmpty()) Text("No compatible app found. Android may restrict visible handlers.")
                    else Text("Choose an application. Dispatch does not change system defaults.")
                }
                items(choices, key = { it.id }) { handler ->
                    OutlinedButton(onClick = {
                        if (!launch(current, handler.id)) {
                            handlers = discover(current)
                            error = "The application is no longer available. Choose another."
                        }
                    }, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.fillMaxWidth()) { Text(handler.label); Text(handler.id.substringBefore('/'), style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }
            item { TextButton(onClick = cancel) { Text("Cancel") }; Text("Local link selection • No network permission", style = MaterialTheme.typography.labelMedium); Spacer(Modifier.height(12.dp)) }
        }
    }
}
