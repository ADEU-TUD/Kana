package io.github.thepytales.llmhub

import io.github.thepytales.llmhub.agent.LoraAgent
import io.github.thepytales.llmhub.agent.LoraStep
import io.github.thepytales.llmhub.data.AppMap
import io.github.thepytales.llmhub.data.MapKind
import io.github.thepytales.llmhub.data.TemplateLibrary
import io.github.thepytales.llmhub.ui.PaletteHit
import io.github.thepytales.llmhub.ui.paletteFiles
import io.github.thepytales.llmhub.ui.paletteHits
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * APD-25 „Strg+K und Kana finden alles“: Strg+K finds Kana's places (TU Vorlagen, tools, single options, designs) and
 * files without Kana Befehle; Kana without a language model weighs nouns and tools before words of settings.
 */
class FindEverythingTest {
    private val targets = AppMap.build(TemplateLibrary.builtIn, android = false)

    private fun top(query: String, tools: Set<String> = emptySet()) = paletteHits(query, targets, tools, android = false).first()

    @Test
    fun strgKFindsTemplatesToolsOptionsAndDesigns() {
        // „Brief“ led to Einstellungen › Dokumente & Logos (Briefkopf).
        assertEquals(MapKind.TEMPLATE, top("Brief").target?.kind, "Brief")
        assertTrue(top("Dienstreise").title.contains("Dienstreise") && top("Dienstreise").target?.kind == MapKind.TEMPLATE, top("Dienstreise").title)
        assertEquals("area.transcripts", top("transkribieren").target?.id)
        assertEquals("place.pdf.redact", top("schwärzen").target?.id, "nicht Helligkeit")
        assertEquals("option.lora.calm", top("ruhigere Bewegungen").target?.id)
        assertEquals("design.aushang", top("Aushang").target?.id)
        // „Postfach“: Mail & Kalender, before the chat mode Postfach (which only exists while the tool is on).
        assertEquals("tool.mail", top("Postfach", setOf("mail")).target?.id)
        assertEquals("tool.mail", top("Postfach").target?.id)
        // Every one of them is strong enough to come before „Kana fragen“.
        listOf("Brief", "Dienstreise", "transkribieren", "schwärzen", "ruhigere Bewegungen").forEach { q ->
            assertTrue(top(q).strong, "$q: ${top(q).score}")
        }
        // A wish in own words is weak: Kana is asked first. So is a hit for only a part of the words (then a file can fit).
        assertTrue(paletteHits("Literatur zu Feedback in der Lehre suchen", targets, emptySet(), false).none { it.strong })
        assertTrue(paletteHits("Protokoll Institutsrat", targets, emptySet(), false).none { it.strong })
        // The short beginnings of the fixed entries still work.
        assertEquals("literature", top("Lit").route)
        assertTrue(paletteHits("", targets, emptySet(), false).isEmpty())
    }

    @Test
    fun strgKFindsFilesByName() {
        val dir = java.nio.file.Files.createTempDirectory("apd25").toFile()
        val a = File(dir, "Protokoll Institutsrat November.md").apply { writeText("x") }
        val b = File(dir, "Protokoll Fakultätsrat.md").apply { writeText("x") }
        assertEquals(listOf(a), paletteFiles("Protokoll Institutsrat", listOf(a, b)))
        assertEquals(listOf(a, b), paletteFiles("protokoll", listOf(a, b)))
        assertEquals(listOf(b), paletteFiles("fakultatsrat", listOf(a, b)), "ohne Umlaut")
        dir.deleteRecursively()
    }

    @Test
    fun kanaWeighsNounsAndToolsBeforeWordsOfSettings() {
        // „suchen“ is a verb: Literatur, not „Automatisch nach Updates suchen“.
        assertEquals("area.literature", AppMap.search("Literatur zu Feedback suchen", targets).first().target.id)
        assertEquals("Feedback", LoraAgent.literatureTopic("Literatur zu Feedback suchen"))
        assertEquals("Inklusion im Sachunterricht", LoraAgent.literatureTopic("Suche Literatur zum Thema Inklusion im Sachunterricht"))
        assertNull(LoraAgent.literatureTopic("Literatur"))
        val lit = LoraAgent.local("Literatur zu Feedback suchen", targets, emptySet(), android = false)?.steps?.singleOrNull() as? LoraStep.Navigate
        assertEquals("area.literature", lit?.target?.id)
        assertEquals("Feedback", lit?.text)
        // „Mail beantworten“: Mail & Kalender, not „Mailserver statt Outlook“.
        val mail = LoraAgent.local("Mail beantworten", targets, setOf("mail"), android = false)?.steps?.singleOrNull() as? LoraStep.Navigate
        assertEquals("tool.mail", mail?.target?.id)
        // „Aushang gestalten“: the design Aushang, not the chat mode Gestalten.
        val notice = LoraAgent.local("Aushang gestalten", targets, emptySet(), android = false)?.steps?.singleOrNull() as? LoraStep.OpenMode
        assertEquals("design.aushang", notice?.target?.id)
        // „schwärzen“: the PDF, not Helligkeit.
        assertEquals("place.pdf.redact", AppMap.search("schwärzen", targets).first().target.id)
        // Designs only on Windows.
        assertTrue(AppMap.build(TemplateLibrary.builtIn, android = true).none { it.kind == MapKind.DESIGN })
        assertNotNull(AppMap.byId("design.poster", targets))
    }
}
