package io.github.thepytales.llmhub.net

import android.content.Context
import io.github.thepytales.llmhub.ErrorLog
import io.github.thepytales.llmhub.ui.I18n
import io.github.thepytales.llmhub.ui.tr
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.net.URI
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Störungen des Uni-Servers (AP-158): notices by itself when llm.scads.ai does not answer and finds out why, so the app
 * can say it in a popup instead of failing with „Connection reset“. Three public sources, no key and no contents sent:
 *
 * 1. the server itself (status/state.json and /v1/models – any answer but 5xx means it works, also through the VPN),
 * 2. the maintenance page the ZIH shows on port 80 while a service is closed to the Internet: reason, eduVPN, until when,
 * 3. the Betriebsstatus of the TU Dresden (betriebsstatus.tu-dresden.de, cState: index.json and index.xml) with
 *    announced and current disruptions; if it answers, the Internet works and the fault is not on this device.
 *
 * Without any answer the device is simply offline – that is no disruption and shows nothing.
 */
class OutageWatch(
    private val store: Store,
    private val baseUrl: () -> String,
    /** Whether the server is used at all (a key is there, not „Alles auf diesem Gerät“); otherwise nothing is asked. */
    private val active: () -> Boolean,
    private val pace: Pace = Pace(),
    private val now: () -> Long = System::currentTimeMillis,
    /** GET of a public page; null if nothing answered. */
    private val fetch: (String) -> Page?,
) {
    data class Page(val code: Int, val body: String)

    /** How often is asked (ms). [offline]: nothing answered – the Wi-Fi is often back in a moment. */
    data class Pace(
        val start: Long = 4_000L,
        val normal: Long = 30 * 60_000L,
        val outage: Long = 5 * 60_000L,
        val offline: Long = 2 * 60_000L,
        val confirm: Long = 5_000L,
    )

    enum class Result {
        /** The Uni-Server answered. */
        WORKS,
        /** It did not, but the Internet works. */
        GONE,
        /** Nothing answered at all: this device is offline. */
        OFFLINE,
        /** Not asked: no key, another provider or „Alles auf diesem Gerät“. */
        UNUSED,
    }

    data class Checked(val at: Long, val result: Result)

    /** What is remembered on this device: whether to watch and which messages were already read. */
    interface Store {
        var auto: Boolean
        var read: List<String>
    }

    enum class Kind {
        /** Only from the campus network or through eduVPN. */
        VPN_ONLY,
        /** The ZIH says the service is closed at the moment. */
        MAINTENANCE,
        /** No answer and no explanation, but the Internet works. */
        UNREACHABLE,
        /** The server answers, but its status page reports every model as down. */
        MODELS_DOWN,
        /** The server answers; the Betriebsstatus announces or reports something about it. */
        ANNOUNCED;

        val serverGone get() = this == VPN_ONLY || this == MAINTENANCE || this == UNREACHABLE
    }

    /** The words of the source in one language; [link] is always a https page of the TU Dresden. */
    data class Words(val text: String, val until: String?, val link: String?)

    /** A message of the Betriebsstatus. */
    data class Issue(val title: String, val url: String, val affected: Set<String>, val from: Long?, val to: Long?, val text: String = "")

    data class Outage(val kind: Kind, val de: Words? = null, val en: Words? = null, val issues: List<Issue> = emptyList()) {
        val words: Words? get() = if (I18n.language == "en") en ?: de else de ?: en

        /** Recognizes the same message again: „Verstanden“ holds until the source says something else. */
        val key: String get() = kind.name + ":" + (de?.let { it.text + it.until } ?: issues.joinToString { it.url + it.title + it.to }).hashCode()

        /** One or two sentences for an error in the chat. The first sentence is what [ErrorHelp] recognizes. */
        val sentence: String get() {
            val until = words?.until
            return when (kind) {
                Kind.VPN_ONLY -> tr(VPN_ONLY) + (until?.let { " " + tr("Voraussichtlich wieder ohne VPN ab {0}.", it) } ?: "")
                Kind.MAINTENANCE -> tr(MAINTENANCE) + (until?.let { " " + tr("Voraussichtlich wieder verfügbar ab {0}.", it) } ?: "")
                Kind.UNREACHABLE -> tr(UNREACHABLE)
                Kind.MODELS_DOWN -> tr("Laut Statusseite des Uni-Servers sind gerade alle Modelle gestört.")
                Kind.ANNOUNCED -> issues.joinToString(" · ") { it.title }
            }
        }
    }

    private val _outage = MutableStateFlow<Outage?>(null)
    /** The current disruption, also after its popup was closed (Modelle, Einstellungen › API-Zugang). */
    val outage: StateFlow<Outage?> = _outage.asStateFlow()

    private val _popup = MutableStateFlow<Outage?>(null)
    /** The disruption to show as a popup: not read yet, or opened again with the symbol in the chat. */
    val popup: StateFlow<Outage?> = _popup.asStateFlow()

    private val _checking = MutableStateFlow(false)
    val checking: StateFlow<Boolean> = _checking.asStateFlow()

    private val lock = Mutex()
    private var job: Job? = null
    private val wake = Channel<Unit>(Channel.CONFLATED)

    private val _checked = MutableStateFlow<Checked?>(null)
    /** When was asked last and what came out (Einstellungen › API-Zugang). */
    val checked: StateFlow<Checked?> = _checked.asStateFlow()

    var auto: Boolean
        get() = store.auto
        set(value) {
            store.auto = value
            if (!value) _popup.value = null
        }

    /** Watches while the app runs: shortly after the start, then every half hour, more often during a disruption or offline. */
    fun start(onBack: () -> Unit) {
        this.onBack = onBack
        if (job != null) return
        job = CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            delay(pace.start)
            while (true) {
                if (auto) {
                    try {
                        check()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        ErrorLog.record("Störungen prüfen", e)
                    }
                }
                val wait = when {
                    _outage.value?.kind?.serverGone == true -> pace.outage
                    _checked.value?.result == Result.WORKS || !auto -> pace.normal
                    else -> pace.offline // offline, or no key yet (then nothing is asked)
                }
                withTimeoutOrNull(wait) { wake.receive() }
            }
        }
    }

    /** Called when the server answers again after a disruption. */
    @Volatile private var onBack: (() -> Unit)? = null

    /** A request to the Uni-Server was answered: a disruption still shown is over (e.g. the VPN is on now) – look at once. */
    fun answered() {
        if (_outage.value?.kind?.serverGone == true) wake.trySend(Unit)
    }

    /** Tests: a disruption without asking anyone. */
    internal fun pretend(o: Outage?) {
        _outage.value = o
    }

    /** „Verstanden“: this message does not pop up again. */
    fun read() {
        val o = _popup.value ?: return
        store.read = (store.read - o.key + o.key).takeLast(20)
        _popup.value = null
    }

    /** Shows the popup of the current disruption again (symbol in the chat, Modelle › Details). */
    fun show() {
        _popup.value = _outage.value
    }

    /**
     * Looks now. [failed]: a request just failed, so the server need not be asked twice before the app calls it
     * unreachable. [popup] = false only updates [outage].
     */
    suspend fun check(failed: Boolean = false): Outage? = withContext(Dispatchers.IO) {
        lock.withLock {
            _checking.value = true
            try {
                val before = _outage.value
                val gone = before?.kind?.serverGone == true
                val (result, seen) = look(failed)
                val reached = result == Result.WORKS
                // Offline says nothing about the server: a known disruption stays.
                val found = if (result == Result.OFFLINE) before else seen
                _outage.value = found
                _checked.value = Checked(now(), result)
                // A disruption without a text of its own has no other mark: once it is over, the next one is new.
                if (reached && found?.kind?.serverGone != true) forget(Kind.UNREACHABLE)
                if (reached && found?.kind != Kind.MODELS_DOWN) forget(Kind.MODELS_DOWN)
                // An open window stays open (also one opened again), with what is known now.
                _popup.value = found?.takeIf { _popup.value != null || auto && it.key !in store.read }
                if (gone && reached && found?.kind?.serverGone != true) onBack?.invoke()
                found
            } finally {
                _checking.value = false
            }
        }
    }

    private fun forget(kind: Kind) {
        val kept = store.read.filterNot { it.startsWith(kind.name + ":") }
        if (kept.size != store.read.size) store.read = kept
    }

    /** Why a request to the Uni-Server failed, in plain words; null if the server works or this device is offline. */
    suspend fun explain(): String? {
        val last = _checked.value
        val fresh = last != null && last.result == Result.GONE && now() - last.at < FRESH_MS
        val o = if (fresh) _outage.value else check(failed = true)
        return o?.takeIf { it.kind.serverGone && _checked.value?.result == Result.GONE }?.sentence
    }

    private suspend fun look(failed: Boolean): Pair<Result, Outage?> {
        if (!active()) return Result.UNUSED to null
        val host = runCatching { URI(baseUrl()).host }.getOrNull()?.lowercase() ?: return Result.UNUSED to null
        if (host != "scads.ai" && !host.endsWith(".scads.ai")) return Result.UNUSED to null

        var answer = ask(host)
        if (!answer.works) {
            // Port 80, because the page is not reachable with HTTPS under the server's name. Only its text is used.
            val page = answer.maintenance ?: fetch("http://$host/status/")?.let(::maintenance)
            val board = board()
            when {
                page != null -> {
                    val vpn = listOfNotNull(page.first, page.second).any { it.text.contains("VPN", ignoreCase = true) }
                    val about = board?.let { current(it, if (vpn) setOf(LLM, VPN) else setOf(LLM)) }.orEmpty()
                    return Result.GONE to Outage(if (vpn) Kind.VPN_ONLY else Kind.MAINTENANCE, page.first, page.second, about)
                }
                board == null -> return Result.OFFLINE to null // nothing answers at all: this device is offline
                else -> {
                    if (!failed) {
                        // Once more before alarming anyone: a short gap (Wi-Fi just connected) is no disruption.
                        delay(pace.confirm)
                        answer = ask(host)
                    }
                    if (!answer.works) return Result.GONE to Outage(Kind.UNREACHABLE, issues = current(board, setOf(LLM, VPN, NETWORK)))
                }
            }
        }
        if (answer.allDown) return Result.WORKS to Outage(Kind.MODELS_DOWN)
        val issues = board()?.let { relevant(it, setOf(LLM)) }.orEmpty()
        return Result.WORKS to if (issues.isEmpty()) null else Outage(Kind.ANNOUNCED, issues = issues)
    }

    private class Answer(val works: Boolean, val allDown: Boolean, val maintenance: Pair<Words?, Words?>?)

    private suspend fun ask(host: String): Answer = coroutineScope {
        val api = async(Dispatchers.IO) { fetch("https://$host/v1/models") }
        val state = fetch("https://$host/status/state.json")
        val snapshot = state?.takeIf { it.code == 200 }?.let { p -> runCatching { ServerStatus.parse(p.body) }.getOrNull() }
        val models = api.await()
        Answer(
            // Without a key the API answers 401 – that is an answer. A missing status page alone is no disruption.
            works = snapshot != null || models != null && models.code < 500,
            allDown = snapshot != null && snapshot.models.isNotEmpty() && snapshot.models.values.none { it.up },
            maintenance = listOfNotNull(models, state).firstNotNullOfOrNull(::maintenance),
        )
    }

    // ── Betriebsstatus ──

    private fun board(): List<Issue>? = fetch("$BOARD/index.json")?.takeIf { it.code == 200 }?.let { p ->
        runCatching { issues(p.body) }.onFailure { ErrorLog.record("Betriebsstatus lesen", it) }.getOrNull()
    }

    private fun current(all: List<Issue>, services: Set<String>) = relevant(all, services).filter { it.from == null || it.from <= now() }

    /** Messages about [services] that are not over and start within the next two weeks, with their text. */
    private fun relevant(all: List<Issue>, services: Set<String>): List<Issue> {
        val hits = all.filter { i ->
            (i.affected.any { it in services } || LLM in services && ABOUT_LLM.containsMatchIn(i.title)) &&
                (i.to == null || i.to > now()) && (i.from == null || i.from < now() + AHEAD_MS)
        }.take(3)
        if (hits.isEmpty()) return hits
        val texts = fetch("$BOARD/index.xml")?.takeIf { it.code == 200 }?.let { texts(it.body) }.orEmpty()
        return hits.map { it.copy(text = texts[it.url].orEmpty()) }
    }

    companion object {
        const val BOARD = "https://betriebsstatus.tu-dresden.de"
        /** „TUD:AI LLM“, „VPN-Zugang“ and „Netzanbindung“ in the Betriebsstatus. */
        const val LLM = "3513207"
        const val VPN = "9802"
        const val NETWORK = "9723"
        private val ABOUT_LLM = Regex("""scads|TUD:AI|\bLLM\b""", RegexOption.IGNORE_CASE)

        const val VPN_ONLY = "Der Uni-Server ist gerade nur im Campusnetz der TU Dresden oder mit eduVPN erreichbar."
        const val MAINTENANCE = "Der Uni-Server ist gerade abgeschaltet oder in Wartung."
        const val UNREACHABLE = "Der Uni-Server antwortet gerade nicht. Das Internet funktioniert – es liegt also wahrscheinlich nicht an deinem Gerät."

        private const val FRESH_MS = 2 * 60_000L
        private const val AHEAD_MS = 14 * 24 * 3_600_000L
        private const val MAX_TEXT = 700
        private val json = Json { ignoreUnknownKeys = true }

        /** An error that may mean the server is gone: no connection, a broken one, or 5xx. */
        fun serverTrouble(e: Throwable): Boolean = if (e is ApiException) e.code >= 500 else generateSequence(e) { it.cause }.take(5).any { it is IOException }

        /** The pages are small and public; short timeouts, no cookies, no key. */
        fun fetcher(http: OkHttpClient): (String) -> Page? {
            val client = http.newBuilder().connectTimeout(6, TimeUnit.SECONDS).readTimeout(6, TimeUnit.SECONDS).callTimeout(10, TimeUnit.SECONDS).build()
            return { url ->
                try {
                    client.newCall(Request.Builder().url(url).build()).execute().use { r -> Page(r.code, r.body?.source()?.let { s -> s.request(MAX_BYTES); s.buffer.snapshot(minOf(s.buffer.size, MAX_BYTES).toInt()).utf8() }.orEmpty()) }
                } catch (_: IOException) {
                    null
                }
            }
        }

        private const val MAX_BYTES = 1_000_000L

        fun prefs(context: Context) = object : Store {
            private val p = context.getSharedPreferences("outages", 0)
            override var auto: Boolean
                get() = p.getBoolean("auto", true)
                set(v) { p.edit().putBoolean("auto", v).apply() }
            override var read: List<String>
                get() = p.getString("read", "").orEmpty().split('\n').filter { it.isNotBlank() }
                set(v) { p.edit().putString("read", v.joinToString("\n")).apply() }
        }

        /**
         * The maintenance page of the ZIH as German and English words; null for any other page. Only an answer 5xx with
         * a text counts – the sign-in page of a Wi-Fi answers 200, a plain gateway error has no text.
         */
        fun maintenance(page: Page): Pair<Words?, Words?>? {
            if (page.code !in 500..599) return null
            val sections = Regex("""(?is)<section[^>]*\blang="(de|en)"[^>]*>(.*?)</section>""").findAll(page.body)
                .associate { it.groupValues[1].lowercase() to it.groupValues[2] }
            val de = sections["de"]?.let(::words)
            val en = sections["en"]?.let(::words)
            return if (de == null && en == null) null else de to en
        }

        private fun words(section: String): Words? {
            // What follows a second heading concerns others (e.g. applicants), not the users of this service.
            val html = section.split(Regex("(?i)<h2")).first()
            val again = Regex("""(?i)wieder verfügbar ab|available again""")
            val paragraphs = Regex("""(?is)<p\b([^>]*)>(.*?)</p>""").findAll(html).filter { "class=\"host\"" !in it.groupValues[1] }.map { it.groupValues[2] }.toList()
            val until = paragraphs.firstOrNull { again.containsMatchIn(it) }
                ?.let { Regex("""(?is)<strong>(.*?)</strong>""").find(it)?.groupValues?.get(1) }?.let(::plain)?.take(60)?.ifBlank { null }
            val text = paragraphs.filterNot { again.containsMatchIn(it) }.map(::plain).filter { it.isNotBlank() }.joinToString("\n\n").shorten()
            if (text.isBlank()) return null
            val link = Regex("""(?i)href="([^"]+)"""").findAll(html).map { plain(it.groupValues[1]) }.firstOrNull(::tudPage)
            return Words(text, until, link)
        }

        /** Only https pages of the TU Dresden are offered as a link: the maintenance page itself comes unencrypted. */
        fun tudPage(url: String): Boolean = runCatching {
            val u = URI(url)
            u.scheme == "https" && u.userInfo == null && (u.host == "tu-dresden.de" || u.host.endsWith(".tu-dresden.de"))
        }.getOrDefault(false)

        /** Open messages of index.json (cState), each once. */
        fun issues(text: String): List<Issue> {
            val root = json.parseToJsonElement(text) as JsonObject
            fun JsonObject.str(key: String) = (this[key] as? JsonPrimitive)?.contentOrNull?.trim()?.ifEmpty { null }
            return (root["systems"] as? JsonArray).orEmpty().flatMap { s -> ((s as? JsonObject)?.get("unresolvedIssues") as? JsonArray).orEmpty() }
                .mapNotNull { el ->
                    val o = el as? JsonObject ?: return@mapNotNull null
                    val url = o.str("permalink")?.takeIf(::tudPage) ?: return@mapNotNull null
                    if (o.str("resolved") == "true") return@mapNotNull null
                    val affected = (o["affected"] as? JsonArray).orEmpty().mapNotNull { (it as? JsonPrimitive)?.contentOrNull }.toSet()
                    Issue(o.str("title") ?: return@mapNotNull null, url, affected, time(o.str("createdAt")), time(o.str("resolvedAt")))
                }.distinctBy { it.url }
        }

        /** Link → text of the messages in index.xml. */
        fun texts(rss: String): Map<String, String> = Regex("(?s)<item>(.*?)</item>").findAll(rss).mapNotNull { m ->
            fun tag(name: String) = Regex("(?s)<$name>(.*?)</$name>").find(m.groupValues[1])?.groupValues?.get(1)?.trim()
            val link = tag("link") ?: return@mapNotNull null
            link to plain(unescape(tag("description").orEmpty())).shorten()
        }.toMap()

        /** „2026-12-10 09:00:00 +0100 CET“ and „2027-03-31 23:59:00+02:00“. */
        fun time(text: String?): Long? {
            val m = Regex("""^(\d{4}-\d\d-\d\d) (\d\d:\d\d:\d\d)(?:\.\d+)? ?([+-]\d\d):?(\d\d)""").find(text ?: return null) ?: return null
            val (day, clock, h, min) = m.destructured
            return runCatching { SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.ROOT).parse("$day $clock $h$min")?.time }.getOrNull()
        }

        fun date(t: Long): String = SimpleDateFormat("dd.MM.yyyy, HH:mm", Locale.GERMANY).format(Date(t))

        private fun String.shorten() = if (length <= MAX_TEXT) this else take(MAX_TEXT).substringBeforeLast(' ') + " …"

        private fun plain(html: String): String = unescape(
            html.replace(Regex("(?i)<br\\s*/?>|</p>|</li>"), "\n").replace(Regex("(?i)<li[^>]*>"), "• ").replace(Regex("<[^>]+>"), ""),
        ).lines().joinToString("\n") { it.replace(Regex("""\s+"""), " ").trim() }.replace(Regex("\n{2,}"), "\n").trim()

        private fun unescape(s: String): String = Regex("&(#\\d+|#x[0-9a-fA-F]+|[a-z]+);").replace(s) { m ->
            val e = m.groupValues[1]
            when {
                e.startsWith("#x") -> e.drop(2).toIntOrNull(16)?.takeIf(Character::isValidCodePoint)?.let { String(Character.toChars(it)) }
                e.startsWith("#") -> e.drop(1).toIntOrNull()?.takeIf(Character::isValidCodePoint)?.let { String(Character.toChars(it)) }
                else -> mapOf("amp" to "&", "lt" to "<", "gt" to ">", "quot" to "\"", "apos" to "'", "nbsp" to " ", "ndash" to "–", "auml" to "ä", "ouml" to "ö", "uuml" to "ü", "Auml" to "Ä", "szlig" to "ß")[e]
            } ?: m.value
        }
    }
}
