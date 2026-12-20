package io.github.thepytales.llmhub.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import io.github.thepytales.llmhub.data.withTool
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.thepytales.llmhub.AppContainer

/** Route of a mode in the command palette: starts a new chat in it (AP-05). */
const val MODE_ROUTE = "mode:"

/** Something the command palette and the settings search can jump to. */
data class Command(val title: String, val route: String, val group: String, val keywords: String = "")

/** Areas of the app and settings pages with words people search for (Strg+K and the settings search). */
val APP_COMMANDS: List<Command> get() = listOf(
    Command(trLater("Neuer Chat"), "chat", trLater("Aktionen"), "neu chat gespräch"),
    Command(trLater("Literatur"), "literature", trLater("Bereiche"), "literatursuche quellen literaturverzeichnis zitieren bibtex ris zotero"),
    Command(trLater("Dateien"), "files", trLater("Bereiche"), "dokumente editor entwurf dokument bearbeiten kommentare versionen präsentation folien tabelle excel powerpoint word ordner hochgeladen erstellt papierkorb lora-ordner"),
    Command(trLater("Transkription"), "transcripts", trLater("Bereiche"), "audio interview aufnahme diktat codieren"),
    Command(trLater("Scannen"), "scan", trLater("Bereiche"), "scanner einscannen dokument scannen foto kamera pdf texterkennung ocr beleg"),
    Command(trLater("Erstellen"), "templates", trLater("Bereiche"), "tu vorlagen vorlagen prompt vorlage lehre forschung gestalten design poster flyer aushang social media kreativ"),
    Command(trLater("Bilder erzeugen"), "images", trLater("Bereiche"), "bild grafik galerie"),
    Command(trLater("Geplante Aufgaben"), "tasks", trLater("Bereiche"), "aufgabe zeitplan"),
    Command(trLater("Modelle vergleichen"), "compare", trLater("Bereiche"), "vergleich antwort"),
    Command(trLater("Modelle"), "models", trLater("Bereiche"), "modell liste"),
    Command(trLater("Verbrauch"), "usage", trLater("Bereiche"), "kosten token bewertungen statistik"),
    Command(trLater("Einstellungen"), "settings", trLater("Einstellungen"), "optionen"),
    // AP-120: the whole setup step by step (first start, again at any time).
    Command(trLater("Kana einrichten"), "setup", trLater("Einstellungen"), "einrichtung einrichten assistent erster start schritt für schritt neu einrichten schlüssel werkzeuge aussehen"),
    // AP-112: the setup step by step is its own screen, not a settings page.
    Command(trLater("Alles lokal einrichten"), "local-setup", trLater("Einstellungen"), "offline einrichten assistent modelle laden ohne schlüssel alles lokal"),
) + io.github.thepytales.llmhub.agent.ChatModes.visible().map { m ->
    // Modes (AP-05) start a new chat in that mode.
    Command(m.name, MODE_ROUTE + m.id, trLater("Modi"), m.keywords + " modus " + m.command.lowercase())
} + SETTINGS_INDEX

/** Settings pages with what can be set there, for the search in the settings overview. */
val SETTINGS_INDEX = listOf(
    Command(trLater("API-Zugang"), "settings/api", trLater("Einstellungen"), "schlüssel api key server konto anmelden"),
    Command(trLater("GitHub"), "settings/github", trLater("Einstellungen"), "repository token code"),
    Command(trLater("Chat & Werkzeuge"), "settings/chat", trLater("Einstellungen"), "standardmodell werkzeuge freigaben websuche denken"),
    Command(trLater("Werkzeuge"), "settings/tools", trLater("Einstellungen"), "werkzeuge einschalten ausschalten pdf tresor seitenleiste mehr reihenfolge"),
    Command(trLater("Wo Kana arbeitet"), "settings/places", trLater("Einstellungen"), "lokal offline ohne internet ohne server ohne api schlüssel gerät alles lokal gemischt profil einrichtung"),
    Command(trLater("Kana"), "settings/lora", trLater("Einstellungen"), "lora maskottchen ausblenden navigator helfer animation hinweise kana"),
    Command(trLater("Datenschutz"), "settings/privacy", trLater("Einstellungen"), "pseudonymisierung namen eigene begriffe"),
    Command(trLater("Gedächtnis"), "settings/memory", trLater("Einstellungen"), "erinnerungen merken"),
    Command(trLater("Wissenssammlung"), "settings/knowledge", trLater("Einstellungen"), "pdf wissen dokumente durchsuchen"),
    Command(trLater("Literatur & Zotero"), "settings/literature", trLater("Einstellungen"), "zitierstil apa din harvard openalex zotero quellen"),
    Command(trLater("Transkription"), "settings/transcription", trLater("Einstellungen"), "whisper modell sprecher diarisierung"),
    Command(trLater("Dokumente & Logos"), "settings/documents", trLater("Einstellungen"), "logo briefkopf stil schrift corporate design"),
    Command(trLater("Vorlesen & Spracheingabe"), "settings/voice", trLater("Einstellungen"), "stimme tts sprechen diktieren"),
    Command(trLater("Darstellung"), "settings/appearance", trLater("Einstellungen"), "dunkel hell farbe theme schriftgröße kontrast"),
    Command(trLater("Sicherung & Umzug"), "settings/backup", trLater("Einstellungen"), "backup export import umzug"),
    Command(trLater("Papierkorb"), "settings/trash", trLater("Einstellungen"), "gelöscht wiederherstellen"),
    Command(trLater("Arbeitsspeicher"), "settings/ram", trLater("Einstellungen"), "speicher ram arbeitsspeicher langsam messen freigeben"),
    Command(trLater("Lokale Ordner"), "settings/folders", trLater("Einstellungen"), "ordner pc dateien agent explorer freigeben windows"),
    Command(trLater("Synchronisation"), "settings/sync", trLater("Einstellungen"), "sync cloud onedrive google drive nextcloud zweiter pc laptop mehrere rechner datenordner"),
    Command(trLater("Speicherorte"), "settings/storage", trLater("Einstellungen"), "ablageort vault obsidian google drive onedrive synchronisieren ordner"),
    Command(trLater("Inhalte zum Nachladen"), "settings/downloads", trLater("Einstellungen"), "nachladen herunterladen download modelle wissenspaket lehramt paket befehlsmodell erkennungsmodell löschen"),
    Command(trLater("Updates"), "settings/updates", trLater("Einstellungen"), "update aktualisieren neue version installieren netzlaufwerk"),
    Command(trLater("Verbindungen"), "settings/connections", trLater("Einstellungen"), "nextcloud cloudstore webdav mcp server werkzeuge anbinden integration token oauth"),
    Command(trLater("Prüfungen am Gerät"), "settings/checks", trLater("Einstellungen"), "prüfen prüfung prüfliste testen am gerät passt passt nicht bericht abnahme"),
)

/** All words of the query must occur in title, group or keywords; title matches come first. */
fun filterCommands(commands: List<Command>, query: String): List<Command> {
    val words = query.lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
    if (words.isEmpty()) return commands
    return commands
        .filter { cmd -> val hay = "${cmd.title} ${tr(cmd.title)} ${cmd.group} ${tr(cmd.group)} ${cmd.keywords}".lowercase(); words.all { it in hay } }
        .sortedBy { cmd -> val t = tr(cmd.title).lowercase(); if (t.startsWith(words.first()) || cmd.title.lowercase().startsWith(words.first())) 0 else if (words.first() in t || words.first() in cmd.title.lowercase()) 1 else 2 }
}

/**
 * A place Strg+K found (APD-25): a target of Kana's map ([target]) or an entry of [APP_COMMANDS] ([route] only).
 * [score] orders them; from [STRONG] on a hit comes before „Kana fragen“.
 */
data class PaletteHit(
    val title: String, val route: String, val kind: String, val score: Int, val target: io.github.thepytales.llmhub.data.AppTarget? = null,
    /** Every typed word fits; a partial hit („Protokoll der Kana-Aktionen“ for „Protokoll Institutsrat“) is never strong. */
    val complete: Boolean = true,
) {
    val strong: Boolean get() = complete && score >= STRONG

    companion object {
        /** A hit this good is what was meant; weaker ones come after „Kana fragen“. */
        const val STRONG = 6
    }
}

/**
 * Places for the query in Strg+K (APD-25): Kana's map (areas, settings, single options, tools, modes, TU Vorlagen,
 * designs) and the fixed entries, best first. A switched-on tool whose words fit comes first (as with Kana: „Postfach“
 * is Mail & Kalender, not the chat mode); TU Vorlagen count fully here – one looks for them by name.
 */
fun paletteHits(query: String, targets: List<io.github.thepytales.llmhub.data.AppTarget>, enabledTools: Set<String>, android: Boolean, limit: Int = 8): List<PaletteHit> {
    val q = query.trim()
    if (q.isEmpty()) return emptyList()
    val n = io.github.thepytales.llmhub.data.AppMap.norm(q)
    val tools = io.github.thepytales.llmhub.data.AppTool.available(android)
        .filter { t -> t.id in enabledTools && t.keywords.any { k -> Regex("(^|[^a-z])" + Regex.escape(io.github.thepytales.llmhub.data.AppMap.norm(k))).containsMatchIn(n) } }
        .map { "tool.${it.id}" }.toSet()
    val map = io.github.thepytales.llmhub.data.AppMap.search(q, targets, limit = 12, templatePenalty = false).map { h ->
        PaletteHit(h.target.title, h.target.route, h.target.kind.label, h.score + if (h.target.id in tools) 30 else 0, h.target, h.complete)
    }
    val first = q.lowercase().split(Regex("\\s+")).first()
    val fixed = filterCommands(APP_COMMANDS, q).map { cmd ->
        val t = tr(cmd.title).lowercase()
        val score = when {
            t.startsWith(first) || cmd.title.lowercase().startsWith(first) -> 9
            first in t || first in cmd.title.lowercase() -> 7
            else -> 3
        }
        PaletteHit(cmd.title, cmd.route, cmd.group, score)
    }
    // One line per place: the better score wins, a target of the map (it can light up an option) over a fixed entry.
    return (map + fixed).sortedWith(compareByDescending<PaletteHit> { it.score }.thenBy { if (it.target != null) 0 else 1 })
        .distinctBy { h -> h.target?.takeIf { t -> t.spot != null || t.opens }?.id ?: h.route }
        .take(limit)
}

/** Files whose name holds every word of [query] (APD-25: „Protokoll Institutsrat“), newest first. */
fun paletteFiles(query: String, files: List<java.io.File>, limit: Int = 5): List<java.io.File> {
    val words = io.github.thepytales.llmhub.data.AppMap.norm(query).split(' ').filter { it.length >= 2 }
    if (words.isEmpty()) return emptyList()
    return files.filter { f -> val name = io.github.thepytales.llmhub.data.AppMap.norm(f.name); words.all { it in name } }.take(limit)
}

/** One line of Strg+K (APD-25): built in the order shown; Enter runs the marked one, at first the top one. */
private class PaletteLine(
    val key: String, val heading: String?, val title: String, val hint: String?, val sub: String? = null,
    val chat: Boolean = false, val enabled: Boolean = true, val run: () -> Unit,
)

/** Strg+K: jump to any area, settings page or chat by typing. */
@Composable
fun CommandPalette(c: AppContainer, onNavigate: (String) -> Unit, onOpenChat: (String) -> Unit, onDismiss: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val conversations by c.chats.conversations.collectAsStateWithLifecycle()
    // Befehle des Werkzeugs (AP-135 a): while the palette is open, the menus of the open editor report their entries.
    DisposableEffect(Unit) {
        EditorCommands.recording = true
        onDispose { EditorCommands.recording = false }
    }
    val tool = EditorCommands.current
    val toolHits = if (tool == null || query.isBlank()) emptyList() else EditorCommands.search(tool, query)
    fun runTool(cmd: MenuCommand) {
        if (!cmd.enabled) { Notices.info(tr("„{0}“ geht gerade nicht – im Menü ist es ausgegraut.", cmd.title.removePrefix("✓ "))); return }
        onDismiss()
        cmd.run()
    }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    val q = query.trim()
    val chats = remember(query, conversations) {
        if (q.isEmpty()) conversations.filter { !it.archived }.sortedByDescending { it.updatedAt }.take(5)
        else conversations.filter { it.title.contains(q, ignoreCase = true) }.sortedByDescending { it.updatedAt }.take(8)
    }
    /** Areas and settings open as screens; a mode starts a new chat in it. */
    fun go(route: String) {
        if (route.startsWith(MODE_ROUTE)) {
            ChatHandoff.pending.value = ChatHandoff.Content("", emptyList(), mode = route.removePrefix(MODE_ROUTE))
            onNavigate("chat")
        } else onNavigate(route)
    }
    // Befehle auf dem Gerät (AP-71): what the command model makes of the typed words – shown as the first entry when it
    // is sure, carried out by Kana on the device (settings and risky actions still ask first).
    val targets = remember { io.github.thepytales.llmhub.data.AppMap.build(io.github.thepytales.llmhub.data.TemplateLibrary.all(c.templates.items.value), IS_ANDROID) }
    val command = remember(query) {
        if (q.length < 3) null else c.commandModel.recognize(q, io.github.thepytales.llmhub.agent.ActionArea.of(LoraHelper.route.value)?.key ?: "app")
            ?.takeIf { it.sure && !it.free }
            ?.let { io.github.thepytales.llmhub.agent.LoraCommands.describe(it.label, q, c.settings.current, targets) }
    }
    // APD-25: Kana's map (TU Vorlagen, tools, single options, designs …) and the files of the Kana-Ordner, without Kana Befehle.
    val hits = remember(query) { paletteHits(q, targets, c.settings.current.enabledToolIds, IS_ANDROID) }
    val allFiles by androidx.compose.runtime.produceState(emptyList<java.io.File>()) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { c.drive.allFiles(3000) }.getOrDefault(emptyList()) }
    }
    val files = remember(query, allFiles) { if (q.length < 3) emptyList() else paletteFiles(q, allFiles) }
    // Kana-Verlauf (AP-75): Pfeil hoch holt die letzten Wünsche, angeheftete Befehle stehen unter ihrem Namen.
    val historyVersion by io.github.thepytales.llmhub.data.LoraHistory.version.collectAsStateWithLifecycle()
    val history = remember(historyVersion) { if (c.settings.current.loraHistory) io.github.thepytales.llmhub.data.LoraHistory.recent(c) else emptyList() }
    val pinned = remember(query, historyVersion) { io.github.thepytales.llmhub.data.LoraHistory.search(c, query).take(8) }
    var historyAt by remember { mutableStateOf(-1) }

    // All lines in the order shown (APD-25): Enter runs the marked one – at first the top one, also „Kana fragen“.
    fun ask() { LoraHelper.open(q); onDismiss() }
    fun openHit(h: PaletteHit) {
        val t = h.target
        if (t == null) { go(h.route); onDismiss(); return }
        // A tool that is off is switched on first (Strg+K is an explicit wish), as with „Im PDF-Werkzeugkasten bearbeiten“.
        val tool = (t.tool ?: t.id.takeIf { t.kind == io.github.thepytales.llmhub.data.MapKind.TOOL }?.removePrefix("tool."))
            ?.let { io.github.thepytales.llmhub.data.AppTool.byId(it) }?.takeIf { !it.planned && !c.settings.current.toolOn(it.id) }
        if (tool != null) {
            c.settings.update { it.withTool(tool, true) }
            Notices.info(tr("{0} eingeschaltet", tr(tool.label)))
        }
        onDismiss()
        openTarget(t, ::go)
    }
    val exact = hits.any { tr(it.title).equals(q, true) || it.title.equals(q, true) }
    // A menu entry of the open editor comes first (the editor is what one works in) – unless a place has exactly the typed name.
    val toolLines = if (q.isEmpty()) emptyList() else toolHits.map { cmd ->
        PaletteLine("tool_" + cmd.path + "|" + cmd.title, tool!!.area, cmd.title, listOf(cmd.path, cmd.keys).filter { it.isNotBlank() }.joinToString(" · "), enabled = cmd.enabled) { runTool(cmd) }
    }
    val lines = buildList {
        if (!exact) addAll(toolLines)
        command?.let { line -> add(PaletteLine("command", null, "⚡ $line", tr("Befehl")) { ask() }) }
        val pins = pinned.map { e -> PaletteLine("pin_" + e.text, tr("Eigene Befehle"), e.name!!, tr("Kana")) { LoraHelper.open(e.text); onDismiss() } }
        if (!exact) addAll(pins)
        val kana = PaletteLine("lora", null, if (q.isEmpty()) tr("Kana fragen") else tr("Kana fragen") + ": „" + q + "“", "Kana") { ask() }
        if (q.isEmpty()) {
            // Nothing typed yet: Kana, then every area and settings page, then the last chats.
            add(kana)
            APP_COMMANDS.take(12).forEach { cmd ->
                add(PaletteLine("c_" + cmd.route, cmd.group, cmd.title, cmd.route.takeIf { it.startsWith("settings/") }?.let { tr("Einstellungen") }) { go(cmd.route); onDismiss() })
            }
        } else {
            val (strong, weak) = hits.partition { it.strong }
            fun hitLine(h: PaletteHit) = PaletteLine(
                "h_" + (h.target?.id ?: h.route), tr(if (h.strong) "Gefunden" else "Weitere Treffer"), h.title, tr(h.kind),
                sub = h.target?.path?.let { tr(it) }?.takeIf { it != tr(h.title) },
            ) { openHit(h) }
            strong.forEach { add(hitLine(it)) }
            if (exact) { addAll(toolLines); addAll(pins) }
            files.forEach { f ->
                add(PaletteLine("file_" + f.absolutePath, tr("Dateien"), f.name, tr("Datei"), sub = c.drive.rel(f.parentFile)?.ifBlank { null }?.let { tr("Dateien › {0}", it) } ?: tr("Dateien")) {
                    FilesHandoff.open.value = f.absolutePath
                    onNavigate("files")
                    onDismiss()
                })
            }
            // Kana fragen (AP-07): first when nothing fits well – a wish in own words goes to Kana.
            add(kana)
            weak.forEach { add(hitLine(it)) }
            // Touren (AP-41): „Tour …“, „Zeig mir, wie …“.
            val n = io.github.thepytales.llmhub.data.AppMap.norm(query)
            LoraTours.available(IS_ANDROID).filter { t ->
                "tour".startsWith(n.take(4)) || n.contains("zeig") || io.github.thepytales.llmhub.data.AppMap.norm(tr(t.title)).contains(n) && n.length >= 3
            }.forEach { t -> add(PaletteLine("tour_" + t.id, tr("Touren"), tr("Tour: {0}", tr(t.title)), tr("Kana zeigt es")) { onDismiss(); LoraTours.start(t, onNavigate) }) }
        }
        chats.forEach { conv -> add(PaletteLine("chat_" + conv.id, tr(if (q.isEmpty()) "Zuletzt" else "Chats"), conv.title, null, chat = true) { onOpenChat(conv.id); onDismiss() }) }
    }
    // The mark starts on the first line Enter can run (a greyed-out menu entry is skipped).
    var marked by remember(query) { mutableStateOf(lines.indexOfFirst { it.enabled }.coerceAtLeast(0)) }
    // The rows of the list: a heading before each new group, then the line (index into [lines]).
    val rows = buildList {
        var last: String? = null
        lines.forEachIndexed { i, line ->
            if (line.heading != null && line.heading != last) add(line.heading to -1)
            last = line.heading
            add(null to i)
        }
    }
    val list = androidx.compose.foundation.lazy.rememberLazyListState()
    // New text: back to the top (the list would otherwise keep the line that was on top before, e.g. „Kana fragen“).
    LaunchedEffect(query) { runCatching { list.scrollToItem(0) } }
    // The arrows keep the marked line in view.
    LaunchedEffect(marked) {
        val at = rows.indexOfFirst { it.second == marked }
        val shown = list.layoutInfo.visibleItemsInfo.map { it.index }
        if (at >= 0 && (shown.isEmpty() || at < shown.first() || at > shown.last() - 1)) runCatching { list.animateScrollToItem((at - 1).coerceAtLeast(0)) }
    }
    fun browse(up: Boolean): Boolean {
        // With text typed, the arrows move the mark through the lines; without, they fetch the last wishes (AP-75).
        if (historyAt < 0 && query.isNotEmpty()) {
            if (lines.isEmpty()) return false
            marked = (marked + if (up) -1 else 1).coerceIn(0, lines.lastIndex)
            return true
        }
        val next = io.github.thepytales.llmhub.data.LoraHistory.browse(history.size, historyAt, up) ?: return historyAt >= 0
        historyAt = next
        query = if (next < 0) "" else history[next].text
        return true
    }
    fun first() {
        // A wish fetched with Pfeil hoch goes to Kana again („Nochmal“).
        if (historyAt >= 0) { LoraHelper.open(query.trim()); onDismiss(); return }
        lines.getOrNull(marked)?.takeIf { it.enabled }?.run?.invoke()
    }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), tonalElevation = 6.dp, modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it; historyAt = -1 },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    placeholder = { Text(if (tool != null) tr("Befehl in {0}, Bereich, Einstellung – oder sag, was du tun willst …", tool.area) else tr("Bereich, Einstellung, Vorlage, Datei – oder sag, was du tun willst …")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { first() }),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus).testTag("palette.query").onPreviewKeyEvent { e ->
                        when {
                            e.type == KeyEventType.KeyDown && e.key == Key.DirectionUp -> browse(up = true)
                            e.type == KeyEventType.KeyDown && e.key == Key.DirectionDown -> browse(up = false)
                            else -> false
                        }
                    },
                )
                if (historyAt >= 0) {
                    Text(
                        tr("Zuletzt {0} von {1} · Enter: nochmal an Kana · Pfeil runter: weiter", historyAt + 1, history.size),
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 12.dp, top = 4.dp),
                    )
                }
                LazyColumn(Modifier.heightIn(max = 420.dp).padding(top = 6.dp), state = list) {
                    rows.forEachIndexed { r, (heading, i) ->
                        if (heading != null) item(key = "g_" + heading + "_" + r) { PaletteHeading(heading) }
                        else lines[i].let { line ->
                            item(key = line.key) {
                                PaletteRow(line.title, line.hint, chat = line.chat, enabled = line.enabled, sub = line.sub, marked = i == marked && q.isNotEmpty(), onClick = line.run)
                            }
                        }
                    }
                    if (q.isNotEmpty() && hits.isEmpty() && files.isEmpty() && chats.isEmpty() && toolHits.isEmpty()) item(key = "none") {
                        Text(tr("Kein Bereich und keine Datei gefunden – Enter fragt Kana."), Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (q.isNotEmpty()) Text(
                    tr("Enter öffnet den markierten Eintrag · Pfeiltasten wählen"),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 12.dp, top = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun PaletteHeading(text: String) {
    Text(tr(text), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 2.dp))
}

@Composable
private fun PaletteRow(title: String, hint: String?, chat: Boolean = false, enabled: Boolean = true, sub: String? = null, marked: Boolean = false, onClick: () -> Unit) {
    val alpha = if (enabled) 1f else 0.45f
    // The marked line (APD-25) is what Enter opens: tinted like a selected entry, with a bar on the left.
    val shape = RoundedCornerShape(10.dp)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 44.dp).clip(shape)
            .then(if (marked) Modifier.background(MaterialTheme.colorScheme.secondaryContainer, shape) else Modifier)
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (chat) {
            Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.size(10.dp))
        }
        val color = if (marked) MaterialTheme.colorScheme.onSecondaryContainer else androidx.compose.ui.graphics.Color.Unspecified
        Column(Modifier.weight(1f).alpha(alpha)) {
            Text(if (chat) title else tr(title), maxLines = 1, overflow = TextOverflow.Ellipsis, color = color)
            sub?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = if (marked) color else MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
        hint?.let { Text(tr(it), style = MaterialTheme.typography.labelSmall, color = if (marked) color else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.alpha(alpha).padding(start = 8.dp), maxLines = 1) }
        if (marked) Text("↵", style = MaterialTheme.typography.labelMedium, color = color, modifier = Modifier.padding(start = 8.dp))
    }
}

/**
 * Strg+/: the keyboard shortcuts of the Windows version – those of the open editor first (AP-135 c: im Video die
 * Video-Tasten, in Tabellen die Excel-Tasten …), the app's below.
 */
@Composable
fun ShortcutsDialog(onDismiss: () -> Unit, tool: ToolCommands? = EditorCommands.current) {
    val shortcuts = listOf(
        tr("Strg+K") to tr("Befehlspalette: Befehle des Werkzeugs, Bereiche, Einstellungen, Chats"),
        tr("Strg+P") to tr("Drucken mit Vorschau (Dokument, Tabelle, Folien, Gestalten, PDF, Transkript)"),
        tr("Strg+N") to tr("Neuer Chat"),
        tr("Strg+B") to tr("Seitenleiste ein/aus (im Text: fett)"),
        tr("Strg+L") to tr("Kana öffnen und schließen"),
        tr("Strg+Umschalt+L") to tr("Literatur"),
        tr("Strg+D") to tr("Dateien (in Folien und Gestalten: duplizieren)"),
        tr("Strg+T") to tr("Transkription"),
        tr("Strg+,") to tr("Einstellungen"),
        tr("Strg+/") to tr("Diese Übersicht"),
        "F1" to tr("Hilfe zur aktuellen Ansicht"),
        tr("Strg++ / Strg+−") to tr("Zoom (Strg+0: 100 %, auch Strg+Mausrad)"),
        tr("Enter") to tr("Senden (Umschalt+Enter: neue Zeile)"),
        "/" to tr("Befehle im Eingabefeld"),
        "@" to tr("Dateien, Literatur und Dokumente erwähnen"),
        tr("Esc") to tr("Menü schließen bzw. zurück"),
    )
    // Tasten des offenen Werkzeugs zuerst (AP-135 c).
    val toolKeys = tool?.keys.orEmpty()
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), tonalElevation = 6.dp, modifier = Modifier.widthIn(max = 620.dp)) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(if (toolKeys.isNotEmpty()) tr("Tastenkürzel: {0}", tool!!.area) else tr("Tastenkürzel"), style = MaterialTheme.typography.titleLarge)
                HorizontalDivider(Modifier.padding(vertical = 6.dp))
                @Composable
                fun row(key: String, what: String) = Row(verticalAlignment = Alignment.CenterVertically) {
                    // Keys in a column of their own (long ones wrap there), the meaning beside them.
                    Box(Modifier.width(230.dp)) {
                        Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                            Text(key, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                        }
                    }
                    Spacer(Modifier.size(12.dp))
                    Text(what, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                }
                toolKeys.forEachIndexed { i, (group, keys) ->
                    Text(tr(group), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = if (i == 0) 0.dp else 10.dp))
                    keys.forEach { (key, what) -> row(tr(key), tr(what)) }
                }
                if (toolKeys.isNotEmpty()) Text(tr("Überall in der App"), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 10.dp))
                shortcuts.forEach { (key, what) -> row(key, what) }
                if (toolKeys.isEmpty()) Text(
                    tr("In einem Werkzeug (Dokument, Tabelle, Folien, Gestalten, Video, PDF, Transkript) zeigt Strg+/ zuerst dessen Tasten."),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 10.dp),
                )
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) { Text(tr("Schließen")) }
            }
        }
    }
}
