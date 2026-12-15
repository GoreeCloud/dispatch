package com.goreecloud.dispatch

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.ClipData
import android.os.Process
import androidx.activity.result.contract.ActivityResultContracts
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
    private var picked by mutableStateOf<FileRoute?>(null)
    private var fileNotice by mutableStateOf("")
    private var settingsOpen by mutableStateOf(false)
    private var guideOpen by mutableStateOf(false)
    private val guidePrefs by lazy { getSharedPreferences("dispatch_guidance_v1", MODE_PRIVATE) }
    private var tipsVisible by mutableStateOf(true)
    private fun finishGuide(state: GuideState): Boolean {
        val saved = guidePrefs.edit().putString("state", state.name).commit()
        if (saved) guideOpen = false
        return saved
    }
    private fun dismissTips() {
        if (guidePrefs.edit().putBoolean("tips_visible", false).commit()) tipsVisible = false
    }
    private fun reopenGuide() { guideOpen = true }
    private val picker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        picked = null
        if (uri != null) {
            picked = try {
                if (readGranted(uri)) FileRoute.parse(uri.toString(), contentResolver.getType(uri)) else null
            } catch (_: RuntimeException) { null }
            fileNotice = if (picked == null) "Unsupported file type or read access unavailable." else ""
        }
    }
    private val profilePrefs by lazy { getSharedPreferences("dispatch_profiles_v1", MODE_PRIVATE) }
    private var profile by mutableStateOf(DispatchProfile.PERSONAL)
    private fun switchProfile(next: DispatchProfile): Boolean {
        if (next == profile) return true
        if (!profilePrefs.edit().putString("active", next.key).commit()) return false
        profile = next
        return true
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        receive(intent)
        profile = DispatchProfile.decode(profilePrefs.getString("active", null))
        guideOpen = GuideState.decode(guidePrefs.getString("state", null)).showAutomatically
        tipsVisible = guidePrefs.getBoolean("tips_visible", true)
        setContent {
            MaterialTheme {
                key(revision) {
                    val file = picked
                    if (guideOpen) OnboardingScreen(::finishGuide)
                    else if (settingsOpen) SettingsScreen(appVersion(), ::shareReport, ::openHelp, ::reopenGuide) { settingsOpen = false }
                    else if (file != null) FileScreen(file, ::discoverFile, ::openFile) { picked = null }
                    else key(profile) {
                        val preferences = remember(profile) { PreferenceStore(this@MainActivity, profile) }
                        val studio = remember(profile) { RuleStore(this@MainActivity, profile) }
                        DispatchScreen(incoming, ::discover, ::launch, preferences, studio, profile, ::switchProfile, ::chooseFile, fileNotice, { settingsOpen = true }, tipsVisible, ::dismissTips, ::finish)
                    }
                }
            }
        }
    }
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        receive(intent)
    }
    private fun receive(intent: Intent) {
        picked = null; fileNotice = ""; settingsOpen = false
        incoming = ""
        try {
            when {
                intent.action == Intent.ACTION_SEND_MULTIPLE ->
                    fileNotice = "Multiple shared files are not supported yet. Choose one document."
                intent.action == Intent.ACTION_VIEW && intent.data?.scheme == "content" ||
                    intent.action == Intent.ACTION_SEND && hasFilePayload(intent) -> {
                    picked = receiveFile(intent)
                    if (picked == null) fileNotice = "Shared file not accepted. Select one supported file with read access."
                }
                intent.action == Intent.ACTION_VIEW -> incoming = intent.dataString.orEmpty()
                intent.action == Intent.ACTION_SEND && intent.type == "text/plain" ->
                    incoming = intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString().orEmpty()
            }
        } catch (_: RuntimeException) {
            picked = null
            incoming = ""
            fileNotice = "Shared content could not be read. Choose a file or enter a web link."
        }
        if (incoming.length > 8192) incoming = ""
        revision++
    }
    private fun hasFilePayload(intent: Intent): Boolean {
        if (intent.hasExtra(Intent.EXTRA_STREAM) || intent.data != null) return true
        val clip = intent.clipData ?: return false
        return clip.itemCount != 1 || clip.getItemAt(0).uri != null || clip.getItemAt(0).intent != null
    }

    private fun receiveFile(intent: Intent): FileRoute? {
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
        val candidate = SharedFile.candidate(action, intent.dataString, stream?.toString(), hasStream,
            clip != null, item?.uri?.toString(), clip?.itemCount ?: 0, item?.intent != null,
            intent.type, intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0,
            intent.flags and Intent.FLAG_GRANT_PREFIX_URI_PERMISSION != 0) ?: return null
        val uri = Uri.parse(candidate.uri)
        if (!readGranted(uri)) return null
        return SharedFile.verified(candidate, contentResolver.getType(uri), readGranted(uri))
    }

    private fun appVersion(): String = try {
        @Suppress("DEPRECATION")
        packageManager.getPackageInfo(packageName, 0).versionName ?: "Unknown"
    } catch (_: PackageManager.NameNotFoundException) { "Unknown" }

    private fun shareReport(body: String): Boolean = try {
        startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, body), "Share reviewed report"))
        true
    } catch (_: ActivityNotFoundException) { false } catch (_: SecurityException) { false }

    private fun openHelp(url: String): Boolean = try {
        if (url !in setOf("https://github.com/GoreeCloud/dispatch", "https://github.com/GoreeCloud/dispatch/issues")) false
        else {
            val target = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE)
            val handler = discoverIntent(target).firstOrNull()
            if (handler == null) false else {
                val chooser = Intent.createChooser(target, "Open documentation")
                chooser.putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, arrayOf(ComponentName(this, MainActivity::class.java)))
                startActivity(chooser)
                true
            }
        }
    } catch (_: ActivityNotFoundException) { false } catch (_: SecurityException) { false }

    private fun chooseFile() {
        fileNotice = ""
        try { picker.launch(FileRoute.supportedTypes.toTypedArray()) }
        catch (_: ActivityNotFoundException) { fileNotice = "Android document picker unavailable." }
    }
    private fun readGranted(uri: Uri): Boolean = uri.scheme == "content" &&
        checkUriPermission(uri, Process.myPid(), Process.myUid(), Intent.FLAG_GRANT_READ_URI_PERMISSION) == PackageManager.PERMISSION_GRANTED
    private fun fileIntent(file: FileRoute) = Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(file.uri), file.mime)
    private fun discoverFile(file: FileRoute): List<Handler> {
        if (!readGranted(Uri.parse(file.uri))) return emptyList()
        return Routing.eligibleHandlers(discoverIntent(fileIntent(file)))
    }
    private fun openFile(file: FileRoute, id: String): Boolean {
        val uri = Uri.parse(file.uri)
        if (!readGranted(uri) || discoverFile(file).none { it.id == id }) return false
        val component = ComponentName.unflattenFromString(id) ?: return false
        if (component.packageName == packageName) return false
        return try {
            if (SharedFile.verified(file, contentResolver.getType(uri), readGranted(uri)) == null) return false
            val intent = fileIntent(file).setComponent(component)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            intent.clipData = ClipData.newRawUri("Selected file", uri)
            startActivity(intent)
            picked = null
            finish()
            true
        } catch (_: RuntimeException) { false }
    }
    private fun viewIntent(link: WebLink) =
        Intent(Intent.ACTION_VIEW, Uri.parse(link.original)).addCategory(Intent.CATEGORY_BROWSABLE)

    private fun discover(link: WebLink): List<Handler> = discoverIntent(viewIntent(link))
    private fun discoverIntent(intent: Intent): List<Handler> {
        return try {
            // The user is explicitly choosing an app, not resolving the OS default.
            // Keep package visibility, the DEFAULT category and exported/enabled checks.
            val web = intent.action == Intent.ACTION_VIEW &&
                intent.data?.scheme?.lowercase(java.util.Locale.ROOT) in setOf("http", "https")
            val flags = PackageManager.MATCH_DEFAULT_ONLY or (if (web) PackageManager.MATCH_ALL else 0)
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(intent, flags)
                .mapNotNull { entry ->
                    val info = entry.activityInfo
                    if (info.packageName == packageName || !info.exported || !info.enabled || !info.applicationInfo.enabled) null
                    else Handler(ComponentName(info.packageName, info.name).flattenToString(), info.loadLabel(packageManager).toString())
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
private fun DispatchScreen(initial: String, discover: (WebLink) -> List<Handler>, launch: (WebLink, String) -> Boolean, preferences: PreferenceStore, studio: RuleStore, profile: DispatchProfile, switchProfile: (DispatchProfile) -> Boolean, chooseFile: () -> Unit, fileNotice: String, openSettings: () -> Unit, tipsVisible: Boolean, dismissTips: () -> Unit, cancel: () -> Unit) {
    var profileMenu by remember { mutableStateOf(false) }
    var profileNotice by remember { mutableStateOf("") }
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
    var rules by remember { mutableStateOf(studio.read()) }
    var rulePath by remember { mutableStateOf("/") }
    var rulePriority by remember { mutableStateOf("10") }
    var editingId by remember { mutableStateOf<String?>(null) }
    var removeId by remember { mutableStateOf<String?>(null) }
    val conflicts = remember(rules) { Studio.conflictIds(rules) }
    val inspected = remember(link) { link?.let(Lens::inspect) }
    Scaffold(topBar = {}, contentWindowInsets = WindowInsets.safeDrawing) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { Spacer(Modifier.height(16.dp)); Text("Dispatch", style = MaterialTheme.typography.headlineLarge); Text("Your links. Your apps. Your choice.") }
            item {
                OutlinedTextField(value = input, onValueChange = { if (it.length <= 8192) { input = it; link = null; handlers = emptyList(); error = ""; selected = null; saved = null; notice = ""; useCleaned = false; editingId = null } },
                    label = { Text("Web link") }, modifier = Modifier.fillMaxWidth(), singleLine = true, isError = error.isNotEmpty())
                Button(onClick = {
                    val parsed = WebLink.parse(input)
                    link = parsed
                    handlers = parsed?.let(discover).orEmpty()
                    saved = parsed?.let { preferences.read(it.host, System.currentTimeMillis()) }; selected = null; notice = ""; useCleaned = false; editingId = null; rules = studio.read()
                    error = if (parsed == null) "Enter one supported HTTP or HTTPS link." else ""
                }, modifier = Modifier.fillMaxWidth()) { Text("Find compatible apps") }
            }
            item {
                OutlinedButton(onClick = chooseFile, modifier = Modifier.fillMaxWidth()) { Text("Choose a file") }
                if (fileNotice.isNotEmpty()) Text(fileNotice, color = MaterialTheme.colorScheme.error)
                Box {
                    OutlinedButton(onClick = { profileMenu = true }, modifier = Modifier.fillMaxWidth()) { Text("Profile: ${profile.title}") }
                    DropdownMenu(expanded = profileMenu, onDismissRequest = { profileMenu = false }) {
                        DispatchProfile.entries.forEach { choice ->
                            DropdownMenuItem(text = { Text(choice.title) }, onClick = {
                                profileMenu = false
                                if (choice != profile && !switchProfile(choice)) profileNotice = "Profile could not be switched."
                            })
                        }
                    }
                }
                Text("Profiles separate local routing preferences and rules, not user accounts.", style = MaterialTheme.typography.bodySmall)
                if (profileNotice.isNotEmpty()) Text(profileNotice, color = MaterialTheme.colorScheme.error)
                TextButton(onClick = openSettings) { Text("Settings") }
                if (tipsVisible) {
                    Text("Tip: choose a file to open a document, or find compatible apps for a web link.", style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = dismissTips) { Text("Dismiss tip") }
                }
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
                val decision = Studio.simulate(current, handlers, rules, active, System.currentTimeMillis())
                val choices = decision.candidates.sortedByDescending { it.id == decision.targetId }
                item {
                    Text("Open with", style = MaterialTheme.typography.titleLarge)
                    Text("Destination: ${current.host} · ${if (useCleaned) "Cleaned link" else "Original link"}", style = MaterialTheme.typography.bodyMedium)
                    if (choices.isEmpty()) Text("No compatible app found. Android may restrict visible handlers.")
                    else Text("Choose an application. Dispatch does not change system defaults.")
                    Text(when (decision.reason) {
                        Reason.RULE -> "Suggested app is listed first. Confirm to open."
                        Reason.AMBIGUOUS -> "Conflicting rules. Choose manually."
                        Reason.UNAVAILABLE -> "Suggested app unavailable. Choose manually."
                        else -> "No eligible rule suggestion."
                    })
                    if (active != null) {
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
                            saved = value; notice = "Preference saved in ${profile.title}."
                        } else notice = "Could not save preference. The app may be unavailable or the preference limit reached."
                    }, modifier = Modifier.fillMaxWidth()) { Text("Remember selected app") }
                    HorizontalDivider()
                    Text("Dispatch Studio", style = MaterialTheme.typography.titleLarge)
                    Text("Exact domain: ${current.host}. Path prefix matches whole segments. Use / for all paths.")
                    Text("Rule paths are stored on this device. Do not include secret or personal path segments.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(value = rulePath, onValueChange = { if (it.length <= 256) rulePath = it },
                        label = { Text("Path prefix") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = rulePriority, onValueChange = { if (it.length <= 3) rulePriority = it },
                        label = { Text("Priority (0–100)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    val target = selected
                    val editingRule = rules.firstOrNull { it.id == editingId }
                    val draft = target?.let { Studio.create(editingId ?: "00000000-0000-0000-0000-000000000001", current.host, rulePath, it, rulePriority.toIntOrNull() ?: -1, editingRule?.enabled ?: true) }
                    if (draft != null) {
                        val preview = Studio.simulate(current, handlers, rules.filterNot { it.id == editingId } + draft, active, System.currentTimeMillis())
                        Text("Dry run: ${preview.reason.name.lowercase()} · ${choices.firstOrNull { it.id == preview.targetId }?.label ?: "manual selection"}")
                    }
                    OutlinedButton(enabled = draft != null, onClick = {
                        val id = selected ?: return@OutlinedButton
                        val fresh = studio.read()
                        val edited = editingId?.let { edit -> fresh.firstOrNull { it.id == edit && it.host == current.host } }
                        val value = Studio.create(edited?.id ?: java.util.UUID.randomUUID().toString(), current.host, rulePath, id, rulePriority.toIntOrNull() ?: -1, edited?.enabled ?: true)
                        if ((editingId == null || edited != null) && value != null && discover(current).any { it.id == id } && studio.save(value)) {
                            rules = studio.read(); editingId = null; notice = "Rule saved in ${profile.title}. Opening still requires confirmation."
                        } else notice = "Rule not saved. Check fields, eligibility or storage limit."
                    }, modifier = Modifier.fillMaxWidth()) { Text(if (editingId == null) "Add rule" else "Save rule changes") }
                    if (editingId != null) TextButton(onClick = { editingId = null; rulePath = "/"; rulePriority = "10" }) { Text("Cancel edit") }
                }
            }
            item {
                Text("Saved routing rules", style = MaterialTheme.typography.titleLarge)
                Text("${rules.size} of ${Studio.LIMIT} · ${conflicts.size} conflicting rules")
            }
            items(rules, key = { "rule:" + it.id }) { rule ->
                Column(Modifier.fillMaxWidth()) {
                    Text("${rule.host}${rule.pathPrefix} · priority ${rule.priority}")
                    Text(rule.targetId, style = MaterialTheme.typography.bodySmall)
                    if (rule.id in conflicts) Text("Conflict: equal priority and path", color = MaterialTheme.colorScheme.error)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = {
                            val fresh = studio.read().firstOrNull { it.id == rule.id }
                            if (fresh != null && studio.save(fresh.copy(enabled = !fresh.enabled))) rules = studio.read()
                            else notice = "Could not update rule."
                        }) { Text(if (rule.enabled) "Disable" else "Enable") }
                        TextButton(enabled = link?.host == rule.host && handlers.any { it.id == rule.targetId }, onClick = {
                            editingId = rule.id; rulePath = rule.pathPrefix; rulePriority = rule.priority.toString(); selected = rule.targetId
                        }) { Text("Edit") }
                        TextButton(onClick = { removeId = rule.id }) { Text("Delete") }
                    }
                }
            }
            item {
                if (removeId != null) AlertDialog(onDismissRequest = { removeId = null }, title = { Text("Delete routing rule?") },
                    text = { Text("Only the selected local rule will be removed.") },
                    confirmButton = { TextButton(onClick = {
                        val id = removeId; removeId = null
                        if (id != null && studio.delete(id)) { rules = studio.read(); if (editingId == id) editingId = null; notice = "Rule deleted." }
                        else notice = "Could not delete rule."
                    }) { Text("Delete") } },
                    dismissButton = { TextButton(onClick = { removeId = null }) { Text("Cancel") } })
            }
            if (notice.isNotEmpty()) item { Text(notice) }
            item {
                TextButton(onClick = { confirmClear = true }) { Text("Clear all remembered apps") }
                if (confirmClear) AlertDialog(onDismissRequest = { confirmClear = false }, title = { Text("Clear remembered apps?") },
                    text = { Text("This removes remembered apps in ${profile.title} only. It does not change Android defaults or other profiles.") },
                    confirmButton = { TextButton(onClick = {
                        confirmClear = false
                        if (preferences.clear()) { saved = null; notice = "Preferences removed from ${profile.title}." } else notice = "Could not clear preferences."
                    }) { Text("Clear") } },
                    dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancel") } })
            }
            item { TextButton(onClick = cancel) { Text("Cancel") }; Text("Local link selection • No network permission", style = MaterialTheme.typography.labelMedium); Spacer(Modifier.height(12.dp)) }
        }
    }
}
