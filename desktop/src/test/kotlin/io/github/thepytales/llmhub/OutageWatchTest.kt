package io.github.thepytales.llmhub

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import io.github.thepytales.llmhub.data.AppSettings
import io.github.thepytales.llmhub.net.ApiException
import io.github.thepytales.llmhub.net.OutageWatch
import io.github.thepytales.llmhub.net.OutageWatch.Kind
import io.github.thepytales.llmhub.net.OutageWatch.Page
import io.github.thepytales.llmhub.ui.ErrorHelp
import io.github.thepytales.llmhub.ui.I18n
import io.github.thepytales.llmhub.ui.LlmHubTheme
import io.github.thepytales.llmhub.ui.OutageDialog
import kotlinx.coroutines.runBlocking
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Störungen des Uni-Servers (AP-158): the maintenance page is the real one of llm.scads.ai from 27.12.2026, the
 * Betriebsstatus has the format of that day. No network; `LIVE_WEB=1` reads the real pages.
 */
class OutageWatchTest {
    private val closed = Page(503, javaClass.getResource("/stoerung/wartungsseite.html")!!.readText())
    private val today = OutageWatch.time("2026-12-27 20:00:00 +0100")!!
    private val up = """{"timestamp":"x","all_up":true,"models":{"Chat":[{"name":"a","real_name":"a","state":"up","time_taken":0.5}]}}"""

    private fun issue(id: Int, service: String, title: String, from: String, to: String) =
        """{"name":"$service","status":"notice","unresolvedIssues":[{"affected":["$service"],"createdAt":"$from","permalink":"https://betriebsstatus.tu-dresden.de/issues/$id/","resolved":false,"resolvedAt":"$to","severity":"notice","title":"$title"}]}"""

    private fun board(vararg issues: String) = Page(200, """{"summaryStatus":"ok","systems":[{"name":"9693","status":"ok","unresolvedIssues":[]}${issues.joinToString("") { ",$it" }}]}""")

    private class Memory(override var auto: Boolean = true, override var read: List<String> = emptyList()) : OutageWatch.Store

    private val pages = mutableMapOf<String, Page>()
    private val asked = java.util.Collections.synchronizedList(mutableListOf<String>())
    private var active = true
    private var url = "https://llm.scads.ai/v1"
    private val store = Memory()
    private fun watch() = OutageWatch(store, { url }, { active }, confirmMs = 1, now = { today }) { u -> asked += u; pages[u] }

    private val state = "https://llm.scads.ai/status/state.json"
    private val models = "https://llm.scads.ai/v1/models"
    private val port80 = "http://llm.scads.ai/status/"
    private val index = "https://betriebsstatus.tu-dresden.de/index.json"
    private val rss = "https://betriebsstatus.tu-dresden.de/index.xml"

    @AfterTest
    fun german() {
        I18n.language = "de"
    }

    @Test
    fun theHolidayClosureSaysVpnAndUntilWhen() = runBlocking {
        pages[port80] = closed
        pages[index] = board()
        val w = watch()
        val o = assertNotNull(w.check())
        assertEquals(Kind.VPN_ONLY, o.kind)
        assertEquals("04. Januar 2027", o.de!!.until)
        assertEquals("January 4th, 2027", o.en!!.until)
        assertEquals("https://faq.tickets.tu-dresden.de/v/ItemID=1243", o.de!!.link)
        assertTrue(o.de!!.text.startsWith("Dieser Dienst ist über die Weihnachtsfeiertage nicht aus dem Internet erreichbar."), o.de!!.text)
        assertFalse("Bewerbung" in o.de!!.text || "llm.scads.ai" in o.de!!.text || "<" in o.de!!.text, o.de!!.text)
        assertEquals(o, w.popup.value)
        I18n.language = "en"
        assertTrue(o.words!!.text.startsWith("This service is not available"))
        assertTrue(o.sentence.endsWith("January 4th, 2027."), o.sentence)
    }

    @Test
    fun eachMessagePopsUpOnce() = runBlocking {
        pages[port80] = closed
        pages[index] = board()
        val w = watch()
        w.check()
        w.read()
        assertNull(w.popup.value)
        w.check()
        assertNull(w.popup.value, "gelesen")
        assertNotNull(w.outage.value, "bleibt unter Modelle sichtbar")
        val next = watch().also { it.check() }
        assertNull(next.popup.value, "auch nach einem Neustart gelesen")
        w.show()
        assertNotNull(w.popup.value, "Details")
        // A new date is a new message.
        pages[port80] = closed.copy(body = closed.body.replace("04. Januar 2027", "11. Januar 2027"))
        w.check()
        assertEquals("11. Januar 2027", w.popup.value?.words?.until)
    }

    @Test
    fun aMissingStatusPageAloneOrBeingOfflineIsNoDisruption() = runBlocking {
        // The status page does not answer, the server does (401 without a key).
        pages[models] = Page(401, "{}")
        pages[index] = board()
        assertNull(watch().check())
        // Nothing answers: offline.
        pages.clear()
        assertNull(watch().check())
        assertNull(watch().explain())
        // The sign-in page of a Wi-Fi is no maintenance page.
        assertNull(OutageWatch.maintenance(closed.copy(code = 200)))
        assertNull(OutageWatch.maintenance(Page(503, "<html><body><h1>503 Service Temporarily Unavailable</h1></body></html>")))
    }

    @Test
    fun noAnswerWithWorkingInternetIsADisruption() = runBlocking {
        pages[index] = board(issue(1, OutageWatch.NETWORK, "Netzstörung", "2026-12-27 08:00:00 +0100 CET", ""))
        pages[rss] = Page(200, "<rss><item><title>x</title><link>https://betriebsstatus.tu-dresden.de/issues/1/</link><description>&lt;p&gt;Der Router &amp;amp; mehr f&amp;uuml;r alle&lt;/p&gt;</description></item></rss>")
        val w = watch()
        val o = assertNotNull(w.check())
        assertEquals(Kind.UNREACHABLE, o.kind)
        assertEquals("Netzstörung", o.issues.single().title)
        assertEquals("Der Router & mehr für alle", o.issues.single().text)
        assertEquals(2, asked.count { it == state }, "zweimal gefragt, bevor gewarnt wird")
        // Read, over, and again: the next one is a new disruption.
        w.read()
        pages[state] = Page(200, up)
        assertNull(w.check())
        pages.remove(state)
        w.check()
        assertNotNull(w.popup.value)
        Unit
    }

    @Test
    fun announcementsAboutTheServerOnly() = runBlocking {
        pages[state] = Page(200, up)
        pages[index] = board(
            issue(1, "9674", "Exchange", "2026-12-07 12:36:00 +0100 CET", "2027-01-04 19:00:00+01:00"),
            issue(2, OutageWatch.LLM, "Wartung TUD:AI LLM", "2027-01-05 07:00:00 +0100 CET", "2027-01-05 16:00:00+01:00"),
            issue(3, OutageWatch.LLM, "Vorbei", "2026-12-01 07:00:00 +0100 CET", "2026-12-02 16:00:00+01:00"),
            issue(4, OutageWatch.LLM, "Erst im März", "2027-03-05 07:00:00 +0100 CET", ""),
        )
        val o = assertNotNull(watch().check())
        assertEquals(Kind.ANNOUNCED, o.kind)
        assertEquals(listOf("Wartung TUD:AI LLM"), o.issues.map { it.title })
        pages[state] = Page(200, up.replace("\"up\"", "\"down\""))
        assertEquals(Kind.MODELS_DOWN, watch().check()?.kind)
    }

    @Test
    fun asksNothingWhereTheServerIsNotUsed() = runBlocking {
        active = false
        assertNull(watch().check())
        active = true
        url = "https://api.example.org/v1"
        assertNull(watch().check())
        url = "https://evilscads.ai/v1"
        assertNull(watch().check())
        assertTrue(asked.isEmpty(), "$asked")
        // Switched off: still known for errors in the chat, but no popup.
        url = "https://llm.scads.ai/v1"
        store.auto = false
        pages[port80] = closed
        val w = watch()
        assertNotNull(w.check())
        assertNull(w.popup.value)
    }

    @Test
    fun theChatExplainsTheError() = runBlocking {
        pages[port80] = closed
        val w = watch()
        for (lang in listOf("de", "en")) {
            I18n.language = lang
            val text = assertNotNull(w.explain())
            val plain = ErrorHelp.explain(text)
            assertEquals("uni-server-stoerung", plain.id)
            assertEquals(ErrorHelp.Fix.LOCAL_MODELS, plain.fix)
            assertEquals(text, plain.text)
        }
        assertTrue(OutageWatch.serverTrouble(java.net.SocketException("Connection reset")))
        assertTrue(OutageWatch.serverTrouble(ApiException(503, "x")))
        assertFalse(OutageWatch.serverTrouble(ApiException(401, "x")))
        assertFalse(OutageWatch.serverTrouble(IllegalStateException("x")))
    }

    @Test
    fun onlyPagesOfTheTuDresdenBecomeLinks() {
        assertTrue(OutageWatch.tudPage("https://faq.tickets.tu-dresden.de/v/ItemID=1243"))
        for (bad in listOf("http://faq.tickets.tu-dresden.de/", "https://tu-dresden.de.example.org/", "https://eviltu-dresden.de/", "javascript:alert(1)", "https://tu-dresden.de@example.org/")) {
            assertFalse(OutageWatch.tudPage(bad), bad)
        }
        val swapped = closed.copy(body = closed.body.replace("https://faq.tickets.tu-dresden.de/v/ItemID=1243", "https://example.org/vpn"))
        assertNull(OutageWatch.maintenance(swapped)!!.first!!.link)
    }

    /** `LIVE_WEB=1 ./gradlew -p desktop test --tests '*OutageWatchTest*'`: what the real pages say right now. */
    @Test
    fun live() = runBlocking {
        if (System.getenv("LIVE_WEB") != "1") return@runBlocking
        val fetch = OutageWatch.fetcher(okhttp3.OkHttpClient())
        val board = assertNotNull(fetch(index), "Betriebsstatus nicht erreichbar")
        assertTrue(OutageWatch.issues(board.body).all { it.from != null }, "Zeitangaben")
        val o = OutageWatch(store, { url }, { true }, fetch = fetch).check()
        println("LIVE: ${o?.kind} ${o?.words} ${o?.issues}")
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun thePopupAsAPicture() {
        for ((name, mode, width) in listOf(Triple("stoerung-hell", "LIGHT", 1100f), Triple("stoerung-dunkel", "DARK", 1100f), Triple("stoerung-handy", "LIGHT", 400f))) {
            runSkikoComposeUiTest(Size(width * 2, 800f * 2), Density(2f)) {
                mainClock.autoAdvance = false
                pages[port80] = closed
                pages[index] = board()
                val o = runBlocking { watch().check() }!!
                var closedByUser = false
                setContent { LlmHubTheme(AppSettings(themeMode = mode)) { OutageDialog(o, checking = false, onCheck = {}, onClose = { closedByUser = true }) } }
                repeat(6) { Thread.sleep(50); mainClock.advanceTimeBy(300) }
                assertTrue(onAllNodesWithText("Uni-Server nur mit VPN erreichbar").fetchSemanticsNodes().isNotEmpty())
                val buttons = listOf("Verstanden", "Erneut prüfen", "eduVPN einrichten").map { onAllNodesWithText(it).fetchSemanticsNodes().first().boundsInRoot }
                for (a in buttons.indices) for (b in 0 until a) assertFalse(buttons[a].overlaps(buttons[b]), "$name: Knöpfe übereinander $buttons")
                File("build/screenshots").mkdirs()
                ImageIO.write(onAllNodes(isDialog()).onFirst().captureToImage().toAwtImage(), "png", File("build/screenshots/$name.png"))
                onAllNodesWithText("Verstanden").onFirst().performClick()
                mainClock.advanceTimeBy(300)
                assertTrue(closedByUser)
            }
        }
    }
}
