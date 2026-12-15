package com.goreecloud.dispatch

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun SettingsScreen(version: String, share: (String) -> Boolean, openHelp: (String) -> Boolean, reopenGuide: () -> Unit, close: () -> Unit) {
    var reporting by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf(BugDraft()) }
    var preview by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf("") }
    Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Settings", style = MaterialTheme.typography.headlineLarge)
            TextButton(onClick = close) { Text("Back to Dispatch") }
            TextButton(onClick = reopenGuide) { Text("View setup guide") }
            Text("Support", style = MaterialTheme.typography.titleLarge)
            Text("Dispatch $version")
            Text("Links and files stay local until you explicitly choose an application. Android controls visible handlers and temporary file permissions.")
            OutlinedButton(onClick = { if (!openHelp("https://github.com/GoreeCloud/dispatch")) notice = "No compatible browser found." }) { Text("Documentation and source") }
            OutlinedButton(onClick = { reporting = true; preview = false; notice = "" }) { Text("Report a bug") }
            Text("Public issue reports are visible to others. Never include passwords, private URLs, family information, or vulnerability details.")
            OutlinedButton(onClick = { if (!openHelp("https://github.com/GoreeCloud/dispatch/issues")) notice = "No compatible browser found." }) { Text("Open public issue tracker") }
            Text("Private vulnerability reporting: unavailable until an authorized private intake is verified. Do not disclose vulnerabilities in public issues.")
            if (reporting) {
                HorizontalDivider()
                Text("Bug report draft", style = MaterialTheme.typography.titleLarge)
                if (!preview) {
                    ReportField("Summary (required)", draft.summary, 120) { draft = draft.copy(summary = it) }
                    ReportField("Description (required)", draft.description, 2000) { draft = draft.copy(description = it) }
                    ReportField("Reproduction steps", draft.steps, 2000) { draft = draft.copy(steps = it) }
                    ReportField("Expected behavior", draft.expected, 2000) { draft = draft.copy(expected = it) }
                    ReportField("Actual behavior", draft.actual, 2000) { draft = draft.copy(actual = it) }
                    Row { Checkbox(checked = draft.includeVersion, onCheckedChange = { draft = draft.copy(includeVersion = it) }); Text("Include app version (optional)", Modifier.padding(top = 12.dp)) }
                    Text("No logs, current link, file contents, device identifiers or account details are collected automatically.")
                    Button(enabled = draft.valid(), onClick = { preview = true; notice = "" }) { Text("Preview report") }
                } else {
                    Text("Review report before sharing", style = MaterialTheme.typography.titleMedium)
                    Text(draft.render(version).orEmpty())
                    Text("Sharing opens the Android share sheet. Dispatch does not submit or confirm delivery.")
                    OutlinedButton(onClick = { preview = false }) { Text("Edit report") }
                    Button(onClick = {
                        val body = draft.render(version)
                        notice = if (body != null && share(body)) "Share sheet opened. Delivery is not confirmed." else "Unable to open the share sheet."
                    }) { Text("Share reviewed report") }
                }
                TextButton(onClick = { draft = BugDraft(); reporting = false; preview = false; notice = "Draft discarded." }) { Text("Discard draft") }
            }
            if (notice.isNotEmpty()) Text(notice)
            Text("Attachments and direct private support submission are not available yet.")
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ReportField(label: String, value: String, limit: Int, change: (String) -> Unit) {
    OutlinedTextField(value = value, onValueChange = { if (it.length <= limit) change(it) },
        label = { Text(label) }, modifier = Modifier.fillMaxWidth(), maxLines = 5,
        supportingText = { Text("${value.length}/$limit") })
}
