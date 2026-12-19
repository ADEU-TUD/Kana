package io.github.thepytales.llmhub

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.thepytales.llmhub.ui.AppRoot
import io.github.thepytales.llmhub.ui.ChatHandoff
import io.github.thepytales.llmhub.ui.DesignHandoff
import io.github.thepytales.llmhub.ui.DocsHandoff
import io.github.thepytales.llmhub.ui.LlmHubTheme
import io.github.thepytales.llmhub.ui.LoraHelper
import io.github.thepytales.llmhub.ui.Navigation
import io.github.thepytales.llmhub.ui.PdfHandoff
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * APD-22 Kernaufgaben messen: typische Aufgaben in der ganzen App im Fenster der Hauptplattform (1366 × 768 bei 150 %),
 * eingerichtet wie nach der Installation – je Aufgabe über das Menü, über Strg+K und über Kana (Strg+L). Gezählt werden
 * Klicks, Tasten für die Bedienung (Kürzel, Enter; der Inhalt, den man ohnehin tippt, extra), Scrollen, Ansichten auf
 * dem Weg und der Mausweg; dazu Schritte ohne Wirkung und Dialoge, die sich dazwischenschieben. Jede Aufgabe hat ein
 * Ziel (höchstens so viele Schritte); ein Weg darüber steht als Befund in `build/apd22/kernaufgaben.md` (und `.json`).
 * Der Test fällt durch, wenn ein Weg ohne bekannten Befund ([Way.finding]) nicht ans Ziel kommt – oder einer mit Befund
 * plötzlich doch (dann ist er behoben: Befund streichen, Messung in `docs/KERNAUFGABEN-MESSUNG.md` fortschreiben).
 * Bilder je Schritt mit `KANA_TRACE=1` unter `build/apd22/<aufgabe>-<weg>/`.
 */
@OptIn(ExperimentalTestApi::class)
class KernaufgabenTest {
    /**
     * One measured way: [steps] in order, [done] says the task is reached. [finding]: known, the way does not reach the
     * goal; [note]: seen on the way, it still gets there.
     */
    class Way(val name: String, val steps: List<Step>, val done: Step, val finding: String? = null, val note: String? = null) {
        val id get() = when { name.startsWith("Men") -> "menue"; name.startsWith("Strg") -> "strgk"; else -> "kana" }
    }

    /** A task: what people want, the goal (most steps = clicks + keys + scrolling), its ways. */
    class Task(
        val id: String, val title: String, val goal: Int, val note: String, val ways: List<Way>, val tools: Set<String> = emptySet(),
        /** What is already there, e.g. the file to find again. */
        val setup: (AppContainer) -> Unit = {},
    )

    sealed class Step {
        /** Click the visible element with this text or description (first match, exact unless [part]). */
        class Click(val label: String, val part: Boolean = false, val nth: Int = 0, val unless: String? = null) : Step()
        /** Type [text] into the field labelled [field] (click into it first unless it has the focus). */
        class Type(val field: String, val text: String, val focused: Boolean = false) : Step()
        /** One key on the focused field (Enter, Esc …). */
        class Press(val key: Key, val name: String) : Step()
        /** A window shortcut such as Strg+K (the window turns it into a route, see AppShortcuts). */
        class Shortcut(val name: String, val route: String) : Step()
        /** The last click that opens a window outside the app (Dateiauswahl): counted, not performed. */
        class Aim(val label: String, val part: Boolean = false) : Step()
        /** Scroll (mouse wheel) until [label] is on screen: counts as one step. */
        class Scroll(val label: String) : Step()
        /** Wait until [label] is visible (no cost); [exact] for a whole label. */
        class See(val label: String, val part: Boolean = true, val or: List<String> = emptyList()) : Step()
        /** The task is done when [ok] holds (no cost), e.g. a setting is on. */
        class Check(val what: String, val ok: (AppContainer) -> Boolean) : Step()
    }

    data class Result(
        val task: String, val way: String, val clicks: Int, val keys: Int, val scrolls: Int, val typed: Int, val views: Int, val mouse: Int,
        val reached: Boolean, val problem: String?, val idle: List<String>, val interruptions: List<String>,
    ) {
        val steps get() = clicks + keys + scrolls
    }

    private val base = java.nio.file.Files.createTempDirectory("adeu-apd22").toFile().also {
        if (System.getProperty("adeu.data").isNullOrBlank()) System.setProperty("adeu.data", File(it, "daten").absolutePath)
    }
    private var ways = 0

    /** A fresh app for every way, so nothing of the last way (open panels, chats, settings) helps or hinders. */
    /**
     * Kana and the requests other tests may have left for the app (open a chat, a document, a PDF, a design): these live
     * in objects for the whole JVM and AppRoot would follow them on start (in the full suite: „Dokument nicht gefunden“).
     */
    private fun forget() {
        LoraHelper.close(); LoraHelper.reset()
        Navigation.openRoute.value = null; Navigation.openChat.value = null; Navigation.wide.value = false; Navigation.wideMenu.value = false
        ChatHandoff.open.value = null; DocsHandoff.request.value = null; PdfHandoff.request.value = null; DesignHandoff.request.value = null
    }

    private fun freshApp(): AppContainer {
        val home = File(base, "app${ways++}")
        return AppContainer(android.content.Context(File(home, "files").apply { mkdirs() }, File(home, "cache").apply { mkdirs() }))
    }
    private val owner = object : LifecycleOwner {
        val registry = LifecycleRegistry.createUnsafe(this).apply { currentState = Lifecycle.State.RESUMED }
        override val lifecycle: Lifecycle get() = registry
    }
    private val trace = System.getenv("KANA_TRACE") == "1"
    private val out = File("build/apd22").apply { mkdirs() }

    @Test
    fun kernaufgaben() {
        // The settings and Kana's folder are shared by every app in this JVM (Paths.data): leave them as found.
        val found = freshApp().settings.current
        val folder = freshApp().drive.root
        val files = folder.listFiles().orEmpty().toSet()
        val results = try {
            TASKS.flatMap { t -> t.ways.map { w -> measure(t, w) } }
        } finally {
            forget()
            freshApp().settings.update { found }
            folder.listFiles().orEmpty().filter { it !in files }.forEach { it.deleteRecursively() }
        }
        File(out, "kernaufgaben.md").writeText(report(results))
        File(out, "kernaufgaben.json").writeText(json(results))
        // A way without a known finding must reach its goal; a way with one that suddenly does is fixed – then the
        // finding goes and the way is measured again (Design-Arbeitsplan APD-22).
        val wrong = results.filter { r -> r.reached == (way(r).finding != null) }
        assertTrue(wrong.isEmpty(), wrong.joinToString("\n") { r ->
            if (r.reached) "${r.task}/${r.way}: Befund behoben – „${way(r).finding}“ im Test streichen" else "${r.task}/${r.way}: nicht ans Ziel – ${r.problem}"
        })
    }

    private fun way(r: Result) = TASKS.first { it.title == r.task }.ways.first { it.name == r.way }

    private fun measure(task: Task, way: Way): Result = run {
        var r: Result? = null
        runSkikoComposeUiTest(Size(1366f, 768f), Density(1.5f)) { r = Run(this, task, way).go() }
        r!!
    }

    private inner class Run(val ui: ComposeUiTest, val task: Task, val way: Way) {
        var clicks = 0; var keys = 0; var scrolls = 0; var typed = 0; var views = 1; var mouse = 0.0
        val idle = mutableListOf<String>()
        /** What was typed on this way: a place does not count as reached because it repeats it. */
        val wishes = mutableListOf<String>()
        val interruptions = mutableListOf<String>()
        var at: Offset? = null
        var seen: Set<String> = emptySet()
        var shot = 0
        val dir = File(out, "${task.id}-${way.id}")
        val c = freshApp()

        fun go(): Result = with(ui) {
            // From the defaults: other tests in the same JVM may have left a key, a provider or a place behind.
            c.settings.update {
                io.github.thepytales.llmhub.data.AppSettings().copy(
                    loraIntroDone = true, modelsIntroDone = true, loraTours = false, loraHints = false, loraCalm = false, drawerMoreOpen = false,
                    enabledTools = task.tools.joinToString("\n"),
                )
            }
            mainClock.autoAdvance = false
            task.setup(c)
            forget()
            setContent {
                CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                    LlmHubTheme(c.settings.current) {
                        Box(Modifier.size(910.67.dp, 512.dp).testTag("app")) { AppRoot(c, Navigation.openChat, Navigation.openRoute) }
                    }
                }
            }
            settle(30)
            seen = labels()
            if (trace) { dir.deleteRecursively(); dir.mkdirs(); snap("start") }
            var problem: String? = null
            for (s in way.steps + way.done) {
                problem = runCatching { step(s) }.exceptionOrNull()?.let { "${describe(s)}: ${it.message?.lineSequence()?.first()}" }
                if (problem != null) break
            }
            // What was on the screen when a way got stuck without a known finding: in the test's output for the build machine.
            if (problem != null && way.finding == null) println("APD-22 ${task.title}/${way.name}: $problem\n${dump()}\n")
            val result = Result(task.title, way.name, clicks, keys, scrolls, typed, views, mouse.toInt(), problem == null, problem, idle.toList(), interruptions.toList())
            // Only for the pictures: what is behind a dialog that came last.
            if (trace) { interrupt(); snap("Ende"); File(dir, "labels.txt").writeText(dump()) }
            result
        }

        fun describe(s: Step) = when (s) {
            is Step.Click -> "Klick „${s.label}“"; is Step.Type -> "Tippen in „${s.field}“"; is Step.Press -> s.name
            is Step.Shortcut -> s.name; is Step.See -> "Ziel „${s.label}“"; is Step.Check -> "Ziel: ${s.what}"; is Step.Aim -> "Klick „${s.label}“ (Dialog)"
            is Step.Scroll -> "Scrollen zu „${s.label}“"
        }

        fun step(s: Step) = with(ui) {
            interrupt()
            val before0 = state()
            when (s) {
                // „Mehr“ in the side menu remembers whether it is open: only click it when the entry is not there yet.
                is Step.Click -> if (s.unless != null && nodes().any { n -> n.boundsInRoot.right > 0 && texts(n).any { it == s.unless } }) Unit else {
                    val n = wait { find(s.label, s.part, s.nth, click = true) }
                    moveTo(n); clicks++
                    onNode(SemanticsMatcher("id") { it.id == n.id }, useUnmergedTree = true).performClick()
                }
                is Step.Aim -> { moveTo(wait { find(s.label, s.part, 0, click = true) }); clicks++ }
                is Step.Type -> {
                    val n = wait { find(s.field, true, 0, edit = true) }
                    if (!s.focused) { moveTo(n); clicks++ }
                    val node = onNode(SemanticsMatcher("id") { it.id == n.id }, useUnmergedTree = true)
                    if (!s.focused) node.performClick()
                    node.performTextInput(s.text); typed += s.text.length; wishes += s.text
                }
                is Step.Press -> {
                    keys++
                    val f = onAllNodes(SemanticsMatcher("focused") { it.config.getOrElseNullable(SemanticsProperties.Focused) { null } == true }, useUnmergedTree = true)
                        .fetchSemanticsNodes().lastOrNull() ?: error("nichts hat den Fokus")
                    onNode(SemanticsMatcher("id") { it.id == f.id }, useUnmergedTree = true).performKeyInput { pressKey(s.key) }
                }
                is Step.Shortcut -> { keys++; Navigation.openRoute.value = s.route }
                is Step.Scroll -> {
                    scrolls++
                    // Like the mouse wheel: the biggest list on screen, a bit at a time, until the label is there.
                    fun at() = runCatching { find(s.label, true, 0) }.getOrNull()?.boundsInRoot
                    fun there() = at()?.let { it.top >= 60 && it.bottom < 760 } ?: false
                    // The list that holds the label (composed but outside the window) first, else the biggest on screen.
                    val holder = nodes().firstOrNull { n -> n.boundsInRoot.right > 0 && texts(n).any { it.contains(s.label, ignoreCase = true) } }
                        ?.let { generateSequence(it) { p -> p.parent }.firstOrNull { p -> SemanticsActions.ScrollBy in p.config } }
                    val lists = listOfNotNull(holder) + nodes().filter { visible(it) && SemanticsActions.ScrollBy in it.config && it.id != holder?.id }
                        .sortedByDescending { it.boundsInRoot.width * it.boundsInRoot.height }
                    for (l in lists) {
                        val node = onNode(SemanticsMatcher("id") { it.id == l.id }, useUnmergedTree = true)
                        // Down, unless it is above; at the end of the list back up.
                        var down = (at()?.top ?: 1000f) >= 60
                        var still = 0
                        var turns = 0
                        while (!there() && turns++ < 24) {
                            val was = state()
                            node.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, if (down) 240f else -240f) }; settle(2)
                            if (state() == was && ++still >= 2) { down = !down; still = 0 }
                        }
                        if (there()) break
                    }
                    if (!there()) error("nicht zu finden")
                }
                is Step.See -> wait("nicht zu sehen") { (listOf(s.label) + s.or).firstNotNullOf { l -> runCatching { find(l, s.part, 0, plain = true) }.getOrNull() } }
                is Step.Check -> { settle(5); if (!s.ok(c)) error("nicht erreicht") }
            }
            settle(if (s is Step.See || s is Step.Check) 2 else 12)
            val now = labels()
            if ((s is Step.Click || s is Step.Press || s is Step.Shortcut) && state() == before0) idle += describe(s)
            // A new view: more than half of what is on screen changed.
            if (s !is Step.See && (now - seen).size > maxOf(6, now.size / 2)) views++
            seen = now
            if (trace) snap(describe(s))
        }

        /**
         * Waits until [what] is there: Kana answers and lists load on other threads, so besides the test clock some real
         * time passes too (a full test run keeps the machine busy).
         */
        fun <T> wait(missing: String = "nicht gefunden", what: () -> T): T {
            repeat(120) { i ->
                runCatching(what).getOrNull()?.let { return it }
                // Real time grows after a while: the first screen of a JVM is slow on a busy build machine (~9 s in all).
                ui.mainClock.advanceTimeBy(100); Thread.sleep(if (i < 40) 25 else 100)
                if (i % 10 == 9) interrupt()
            }
            return runCatching(what).getOrElse { error(missing) }
        }

        /** Dialogs that come once per start and stand in the way: closed with their quiet button and noted. */
        fun interrupt() {
            for ((title, button) in INTERRUPTIONS) {
                if (runCatching { find(title, true, 0) }.isFailure) continue
                interruptions += title
                runCatching { find(button, false, 0, click = true).let { n -> moveTo(n); ui.onNode(SemanticsMatcher("id") { it.id == n.id }, useUnmergedTree = true).performClick() } }
                settle(8)
                seen = labels()
            }
        }

        fun moveTo(n: SemanticsNode) {
            val p = n.boundsInRoot.center
            at?.let { mouse += hypot((p.x - it.x).toDouble(), (p.y - it.y).toDouble()) }
            at = p
        }

        fun settle(n: Int) = repeat(n) { ui.mainClock.advanceTimeBy(100) }

        fun snap(name: String) {
            val f = File(dir, "%02d %s.png".format(shot++, name.replace(Regex("[^\\p{L}\\p{N} +-]"), "").take(40)))
            runCatching { ImageIO.write(ui.onNodeWithTag("app").captureToImage().toAwtImage(), "png", f) }
        }

        fun nodes(): List<SemanticsNode> {
            val all = mutableListOf<SemanticsNode>()
            fun walk(n: SemanticsNode) { all += n; n.children.forEach { walk(it) } }
            ui.onAllNodes(isRoot()).fetchSemanticsNodes().forEach { walk(it) }
            return all
        }

        fun texts(n: SemanticsNode): List<String> = listOfNotNull(
            n.config.getOrElseNullable(SemanticsProperties.Text) { null }?.map { it.text },
            n.config.getOrElseNullable(SemanticsProperties.ContentDescription) { null },
            n.config.getOrElseNullable(SemanticsProperties.EditableText) { null }?.let { listOf(it.text) },
        ).flatten()

        fun labels(): Set<String> = nodes().flatMap { texts(it) }.toSet()

        /** What one sees: the labels, switches and checkboxes, and where things are (a list that scrolled). */
        fun state(): String = nodes().filter { visible(it) }.joinToString("|") { n ->
            texts(n).joinToString(",") + (n.config.getOrElseNullable(SemanticsProperties.ToggleableState) { null }?.name ?: "") +
                (n.config.getOrElseNullable(SemanticsProperties.Selected) { null }?.toString() ?: "") + "@" + n.boundsInRoot.top.toInt()
        }

        fun visible(n: SemanticsNode) = n.boundsInRoot.let { b -> b.width > 0 && b.height > 0 && b.top < 768 && b.left < 1366 && b.right > 0 && b.bottom > 0 }

        /** [plain]: not text one is typing (a field, or Kana repeating the wish) – the place itself must show it. */
        fun find(label: String, part: Boolean, nth: Int, click: Boolean = false, edit: Boolean = false, plain: Boolean = false): SemanticsNode {
            fun fits(t: String) = if (part) t.contains(label, ignoreCase = true) else t == label
            fun shown(n: SemanticsNode) = (n.config.getOrElseNullable(SemanticsProperties.Text) { null }?.any { fits(it.text) } ?: false)
            fun labelsOf(n: SemanticsNode) = if (plain) texts(n) - (n.config.getOrElseNullable(SemanticsProperties.EditableText) { null }?.text ?: "\u0000") else texts(n)
            fun match(n: SemanticsNode) = labelsOf(n).any { fits(it) } ||
                (edit && n.children.any { ch -> texts(ch).any { it.contains(label, ignoreCase = true) } })
            fun clickable(n: SemanticsNode) = SemanticsActions.OnClick in n.config
            fun editable(n: SemanticsNode) = SemanticsActions.SetText in n.config
            val all = nodes().filter { visible(it) }.filter { n ->
                !plain || labelsOf(n).none { t -> wishes.any { t.equals(it, ignoreCase = true) || t.contains("„$it“") } }
            }
            // What is written on the screen before what only a screen reader hears (an icon's description).
            val hits = all.filter { match(it) }.sortedBy { if (shown(it)) 0 else 1 }.mapNotNull { n ->
                when {
                    edit -> generateSequence(n) { it.parent }.firstOrNull { editable(it) } ?: all.firstOrNull { editable(it) && it.boundsInRoot.contains(n.boundsInRoot.center) }
                    click -> generateSequence(n) { it.parent }.firstOrNull { clickable(it) }
                    else -> n
                }
            }.distinctBy { it.id }
            return hits.getOrNull(nth) ?: error("nicht gefunden")
        }

        fun dump(): String = nodes().filter { visible(it) && texts(it).isNotEmpty() }.joinToString("\n") { n ->
            val k = when { SemanticsActions.SetText in n.config -> "[E]"; SemanticsActions.OnClick in n.config -> "[K]"; else -> "   " }
            "$k ${texts(n).joinToString(" | ").take(140)}  @${n.boundsInRoot.left.toInt()},${n.boundsInRoot.top.toInt()}"
        }
    }

    private fun report(rs: List<Result>): String = buildString {
        append("# APD-22 Kernaufgaben – Messung\n\n")
        append("Fenster 1366 × 768 bei 150 %. *Schritte* = Klicks + Tasten (Kürzel, Enter) + Scrollen; getippter Inhalt zählt extra. ")
        append("*Ansichten* = Bildschirme auf dem Weg, *Mausweg* = Pixel zwischen den Klickzielen.\n\n")
        append("| Aufgabe | Weg | Ziel | Schritte | Klicks | Tasten | Scrollen | Getippt | Ansichten | Mausweg | Befund |\n")
        append("|---|---|---:|---:|---:|---:|---:|---:|---:|---:|---|\n")
        for (t in TASKS) for (r in rs.filter { it.task == t.title }) {
            val w = t.ways.first { it.name == r.way }
            val verdict = listOfNotNull(
                when { !r.reached -> "✗ ${r.problem}"; r.steps <= t.goal -> "✓"; else -> "über Ziel (+${r.steps - t.goal})" },
                r.idle.takeIf { it.isNotEmpty() }?.let { "ohne Wirkung: " + it.joinToString() },
                r.interruptions.takeIf { it.isNotEmpty() }?.let { "Unterbrechung: " + it.joinToString() },
                w.finding, w.note,
            ).joinToString(" · ")
            append("| ${t.title} | ${r.way} | ≤ ${t.goal} | ${r.steps} | ${r.clicks} | ${r.keys} | ${r.scrolls} | ${r.typed} | ${r.views} | ${r.mouse} px | $verdict |\n")
        }
        append("\n")
        for (t in TASKS) append("- **${t.title}:** ${t.note}\n")
    }

    private fun json(rs: List<Result>) = rs.joinToString(",\n", "[\n", "\n]\n") { r ->
        val goal = TASKS.first { it.title == r.task }.goal
        fun s(v: String?) = v?.let { "\"" + it.replace("\\", "\\\\").replace("\"", "\\\"") + "\"" } ?: "null"
        """  {"task": ${s(r.task)}, "way": ${s(r.way)}, "goal": $goal, "steps": ${r.steps}, "clicks": ${r.clicks}, "keys": ${r.keys}, "scrolls": ${r.scrolls}, "typed": ${r.typed}, "views": ${r.views}, "mouse": ${r.mouse}, "reached": ${r.reached}, "problem": ${s(r.problem)}, "idle": ${r.idle.size}, "interruptions": ${r.interruptions.size}}"""
    }

    companion object {
        private fun click(label: String, part: Boolean = false, nth: Int = 0) = Step.Click(label, part, nth)
        private fun more(entry: String) = Step.Click("Mehr", unless = entry)
        private fun type(field: String, text: String, focused: Boolean = false) = Step.Type(field, text, focused)
        private val enter = Step.Press(Key.Enter, "Enter")
        private fun aim(label: String, part: Boolean = false) = Step.Aim(label, part)
        private val esc = Step.Press(Key.Escape, "Esc")
        private fun see(label: String, part: Boolean = true, vararg or: String) = Step.See(label, part, or.toList())
        /** Once per start: „Kana versteht Befehle sofort“ (Kana Befehle laden?) – „Später“. */
        private val INTERRUPTIONS = listOf("Kana versteht Befehle sofort" to "Später")
        private fun scroll(label: String) = Step.Scroll(label)
        private val strgK = Step.Shortcut("Strg+K", "palette")
        private val strgL = Step.Shortcut("Strg+L", "lora")

        private val kanaAsk = click("Kana fragen:", part = true)
        private val calm = Step.Check("Ruhigere Bewegungen an") { it.settings.current.loraCalm }
        private fun templates(query: String, card: String) =
            listOf(click("Menü"), click("Erstellen"), scroll("TU Vorlagen durchsuchen"), type("TU Vorlagen durchsuchen", query), scroll(card), click(card, part = true))
        private const val KANA_CALM = "Kana öffnet Einstellungen › Kana am Seitenende, die Einstellung liegt außerhalb des Bildes"
        private const val TRAVEL = "Dienstreiseantrag (offizielles Formular)"
        /** The official form starts as a conversation with Kana; the TUD document opens its fields. */
        private val travelDone = see("Ich möchte einen Dienstreiseantrag stellen", true, "Ort und Zeitraum")

        val TASKS = listOf(
            Task(
                "frage", "Frage im Chat stellen", 2, "Start ist der Chat: ins Feld, tippen, Enter.",
                listOf(Way("Menü", listOf(type("Wie kann ich helfen", "Was ist ein Exzerpt?"), enter), see("Erneut versuchen"))),
            ),
            Task(
                "brief", "Brief in der TU-Vorlage", 4, "Bis der Brief zum Ausfüllen offen ist (Absender, Empfänger …).",
                listOf(
                    Way("Menü", templates("Brief", "DIN 5008") + click("Verwenden"), see("Empfänger"),
                        note = "TU Vorlagen erst unten auf „Erstellen“; vor dem Formular ein Vorschau-Dialog (Verwenden)"),
                    Way("Strg+K", listOf(strgK, type("Bereich, Einstellung", "Brief", focused = true), enter), see("Empfänger"),
                        finding = "Strg+K kennt die TU Vorlagen nicht: „Brief“ führt zu Einstellungen › Dokumente & Logos"),
                    Way("Kana", listOf(strgL, type("Frag", "Brief schreiben", focused = true), enter, click("TUD-Dokumente › Brief", part = true)), see("Empfänger")),
                ),
            ),
            Task(
                "formular", "Dienstreiseantrag ausfüllen", 4, "Bis Kana das offizielle Formular mit einem ausfüllt.",
                listOf(
                    Way("Menü", templates("Dienstreise", TRAVEL) + click("Verwenden"), travelDone, note = "wie beim Brief"),
                    Way("Strg+K", listOf(strgK, type("Bereich, Einstellung", "Dienstreise", focused = true), enter, kanaAsk, click("Antrag Dienstreise", part = true)), travelDone),
                    Way("Kana", listOf(strgL, type("Frag", "Dienstreiseantrag", focused = true), enter, click(TRAVEL)), travelDone),
                ),
            ),
            Task(
                "transkript", "Interview transkribieren", 3, "Bis zur Dateiauswahl für die Aufnahme.",
                listOf(
                    Way("Menü", listOf(click("Menü"), click("Transkription"), aim("Datei öffnen")), see("Aufnehmen", part = false)),
                    Way("Strg+K", listOf(strgK, type("Bereich, Einstellung", "transkribieren", focused = true), enter, kanaAsk, click("Seitenleiste › Transkription", part = true), aim("Datei öffnen")), see("Aufnehmen", part = false)),
                    Way("Kana", listOf(strgL, type("Frag", "Interview transkribieren", focused = true), enter, aim("Datei öffnen")), see("Aufnehmen", part = false)),
                ),
            ),
            Task(
                "literatur", "Literatur suchen", 4, "Thema eingeben und die Suche starten.",
                listOf(
                    Way("Menü", listOf(click("Menü"), click("Literatur"), type("Thema", "Feedback in der Hochschullehre"), scroll("Literatursuche starten"), aim("Literatursuche starten")), see("Verzeichnis", part = false),
                        note = "„Literatursuche starten“ liegt unter dem Bildrand"),
                    Way("Kana", listOf(strgL, type("Frag", "Literatur zu Feedback suchen", focused = true), enter, click("Seitenleiste › Literatur", part = true),
                        type("Thema", "Feedback in der Hochschullehre"), scroll("Literatursuche starten"), aim("Literatursuche starten")), see("Verzeichnis", part = false),
                        note = "Kana ohne Modell bietet zuerst „Automatisch nach Updates suchen“ an, Literatur erst darunter; das Thema geht nicht mit"),
                ),
            ),
            Task(
                "pdf", "PDF schwärzen", 4, "Bis zur Dateiauswahl im PDF-Werkzeugkasten (Werkzeug eingeschaltet).",
                listOf(
                    Way("Menü", listOf(click("Menü"), more("PDF-Werkzeugkasten"), scroll("PDF-Werkzeugkasten"), click("PDF-Werkzeugkasten"), aim("PDF öffnen")), see("PDF öffnen", part = false),
                        note = "eingeschaltete Werkzeuge unter „Mehr“ liegen unter dem Rand der Seitenleiste"),
                    Way("Strg+K", listOf(strgK, type("Bereich, Einstellung", "schwärzen", focused = true), enter, kanaAsk, click("PDFs bearbeiten"), aim("PDF öffnen")), see("PDF öffnen", part = false),
                        note = "Kana ohne Modell bietet zu „schwärzen“ zuerst „Helligkeit (hell oder dunkel)“ an; darunter „PDFs bearbeiten“"),
                    Way("Kana", listOf(strgL, type("Frag", "PDF schwärzen", focused = true), enter, aim("PDF öffnen")), see("PDF öffnen", part = false)),
                ),
                tools = setOf("pdf"),
            ),
            Task(
                "datei", "Datei wiederfinden", 4, "Ein Protokoll vom letzten Monat über die Suche in Dateien.",
                listOf(
                    Way("Menü", listOf(click("Menü"), click("Dateien"), type("In Dateien suchen", "Protokoll")), see("Protokoll Institutsrat")),
                    Way("Strg+K", listOf(strgK, type("Bereich, Einstellung", "Protokoll Institutsrat", focused = true), enter), see("Protokoll Institutsrat"),
                        finding = "Strg+K sucht keine Dateien"),
                ),
                setup = { c -> java.io.File(c.drive.root, "Protokoll Institutsrat November.md").writeText("# Protokoll Institutsrat\n\nTOP 1: Lehrangebot\n") },
            ),
            Task(
                "mail", "Mail beantworten", 4, "Bis das Postfach offen ist (Werkzeug eingeschaltet).",
                listOf(
                    Way("Menü", listOf(click("Menü"), more("Mail & Kalender"), scroll("Mail & Kalender"), click("Mail & Kalender")), see("Übersicht", part = false), note = "wie beim PDF"),
                    Way("Strg+K", listOf(strgK, type("Bereich, Einstellung", "Postfach", focused = true), enter), see("Übersicht", part = false),
                        finding = "Strg+K „Postfach“ öffnet den Chat-Modus Postfach (lokales Modell nötig), nicht Mail & Kalender"),
                    Way("Kana", listOf(strgL, type("Frag", "Mail beantworten", focused = true), enter, click("› Mail & Kalender", part = true)), see("Übersicht", part = false),
                        note = "Kana ohne Modell bietet zuerst „Mailserver statt Outlook“ an, Mail & Kalender erst darunter"),
                ),
                tools = setOf("mail"),
            ),
            Task(
                "ruhig", "Ruhigere Bewegungen einschalten", 4, "Die Einstellung finden und einschalten.",
                listOf(
                    Way("Menü", listOf(click("Menü"), click("Einstellungen"), scroll("Navigatorin"), click("Navigatorin", part = true), scroll("Ruhigere Bewegungen"), click("Ruhigere Bewegungen", part = true)), calm),
                    Way("Strg+K", listOf(strgK, type("Bereich, Einstellung", "ruhigere Bewegungen", focused = true), enter, kanaAsk, scroll("Ruhigere Bewegungen"), click("Ruhigere Bewegungen", part = true)), calm, note = KANA_CALM),
                    Way("Kana", listOf(strgL, type("Frag", "ruhigere Bewegungen", focused = true), enter, scroll("Ruhigere Bewegungen"), click("Ruhigere Bewegungen", part = true)), calm, note = KANA_CALM),
                ),
            ),
            Task(
                "aushang", "Aushang für die Sprechstunde gestalten", 3, "Bis die Gestaltung offen ist.",
                listOf(
                    Way("Menü", listOf(click("Menü"), click("Erstellen"), click("Aushang")), see("Mit Kana ändern"),
                        note = "in der Gestaltung steht „Exportieren“ senkrecht, ein Buchstabe je Zeile"),
                    Way("Kana", listOf(strgL, type("Frag", "Aushang gestalten", focused = true), enter, click("Seitenleiste › Erstellen", part = true), click("Aushang")), see("Mit Kana ändern"),
                        note = "Kana ohne Modell bietet zuerst den Chat-Modus Gestalten an, dann „Erstellen“ – nicht die Vorlage Aushang"),
                ),
            ),
        )
    }
}
