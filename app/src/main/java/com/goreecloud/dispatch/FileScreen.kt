package com.goreecloud.dispatch

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun FileScreen(file: FileRoute, discover: (FileRoute) -> List<Handler>,
               open: (FileRoute, String) -> Unit, busy: Boolean, notice: String,
               profile: DispatchProfile, preferences: MimePreferenceStore, cancel: () -> Unit) {
    var handlers by remember(file) { mutableStateOf(discover(file)) }
    var selected by remember(file) { mutableStateOf<String?>(null) }
    var saved by remember(file, profile) { mutableStateOf(preferences.read(file.mime, System.currentTimeMillis())) }
    var duration by remember(file, profile) { mutableStateOf<Long?>(null) }
    var feedback by remember(file, profile) { mutableStateOf("") }
    val preferred = MimePreferences.preferred(file.mime, handlers, saved, System.currentTimeMillis())
    val ordered = handlers.sortedByDescending { it.id == preferred }
    BackHandler { cancel() }
    LaunchedEffect(notice) {
        if (notice.isNotEmpty()) { handlers = discover(file); selected = null }
    }
    Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Text("Open selected file", style = MaterialTheme.typography.headlineLarge)
                Text("Type: ${file.mime}")
                Text("Profile: ${profile.title}")
                if (saved != null) {
                    Text(if (preferred != null) "Preferred app for this file type. Choose to confirm."
                         else "Saved app unavailable or expired. Choose manually.")
                    TextButton(enabled = !busy, onClick = {
                        if (preferences.forget(file.mime)) { saved = null; feedback = "File-type preference removed." }
                        else feedback = "Could not remove file-type preference."
                    }) { Text("Forget file-type preference") }
                }
                Text("Dispatch passes temporary read access to this selected file only. The recipient may retain a copy or already have other access. No saved file history.")
                if (handlers.isEmpty()) Text("No compatible application found, or file access expired.")
            }
            items(ordered, key = { it.id }) { handler ->
                OutlinedButton(enabled = !busy, onClick = { selected = handler.id; feedback = "" }, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth()) {
                        Text(if (handler.id == selected) "Selected: ${handler.label}" else if (handler.id == preferred) "Preferred: ${handler.label}" else handler.label)
                        Text(handler.id.substringBefore('/'), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            item {
                if (notice.isNotEmpty()) Text(notice, color = MaterialTheme.colorScheme.error)
                if (busy) { CircularProgressIndicator(); Text("Checking file access") }
                Button(enabled = !busy && selected != null && handlers.any { it.id == selected }, onClick = {
                    val target = selected ?: return@Button
                    open(file, target)
                }, modifier = Modifier.fillMaxWidth()) { Text("Open file once") }
                if (selected != null && handlers.any { it.id == selected }) {
                    Text("Remember an app for this exact file type in ${profile.title}. Opening always requires confirmation.")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(enabled = !busy, selected = duration == null, onClick = { duration = null }, label = { Text("Until forgotten") })
                        FilterChip(enabled = !busy, selected = duration == 3600000L, onClick = { duration = 3600000L }, label = { Text("1 hour") })
                    }
                    FilterChip(enabled = !busy, selected = duration == 86400000L, onClick = { duration = 86400000L }, label = { Text("1 day") })
                    OutlinedButton(enabled = !busy, onClick = {
                        val target = selected ?: return@OutlinedButton
                        val now = System.currentTimeMillis()
                        val fresh = discover(file)
                        val value = MimePreferences.create(file.mime, target, PreferenceCodec.expiry(now, duration))
                        if (value != null && fresh.any { it.id == target } && preferences.save(value, now)) {
                            saved = value
                            feedback = "File-type preference saved in ${profile.title}."
                        } else {
                            handlers = fresh
                            feedback = "Could not save file-type preference."
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text("Remember app for this file type") }
                }
                if (feedback.isNotEmpty()) Text(feedback)
                TextButton(onClick = cancel) { Text("Cancel") }
            }
        }
    }
}
