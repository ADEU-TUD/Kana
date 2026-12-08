package io.github.thepytales.llmhub

import android.content.Context
import io.github.thepytales.llmhub.data.FormTemplates
import io.github.thepytales.llmhub.data.TemplateFields
import io.github.thepytales.llmhub.data.TemplateLibrary
import io.github.thepytales.llmhub.docs.BundledForms
import io.github.thepytales.llmhub.docs.PdfForms
import org.apache.pdfbox.Loader
import org.apache.pdfbox.pdmodel.interactive.form.PDCheckBox
import java.io.File
import java.security.MessageDigest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Official forms that come with the app: Dienstreiseantrag der TU Dresden (D2.3/32). */
class BundledFormsTest {
    private val out = File("build/test-output/formulare").apply { mkdirs() }
    private val context = Context(out, out)

    @Test
    fun formIsFoundByNameAliasAndFileName() {
        val form = assertNotNull(BundledForms.find("Dienstreiseantrag"))
        assertEquals(form, BundledForms.find("dienstreise"))
        assertEquals(form, BundledForms.find("Dienstreiseantrag.pdf"))
        assertEquals(form, BundledForms.find("D2.3/32"))
        assertNull(BundledForms.find("Rechnung.pdf"))
        assertNull(BundledForms.find(""))
    }

    @Test
    fun bundledPdfIsTheUnchangedOfficialForm() {
        val bytes = BundledForms.bytes(BundledForms.all.single())
        val sha = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
        assertEquals("8914a46592932248d8e7a1c4edfca80f6bf1515285deae4f336fbf1552f85014", sha)
    }

    @Test
    fun templateNamesOnlyFieldsTheFormHas() {
        val template = assertNotNull(TemplateLibrary.builtIn.firstOrNull { it.id == FormTemplates.TRAVEL_ID })
        assertTrue(template.fields.any { it.isSender }, "Meine Angaben kommen aus den Einstellungen")
        assertFalse("{{" in TemplateFields.fill(template.content, template.fields.associate { it.label to "x" }))
        val info = PdfForms.inspect(context, BundledForms.copy(BundledForms.all.single(), out))
        val names = info.fields.map { it.name }.toSet()
        // Every quoted text in the instructions is a field of the PDF – or one of these button labels and hints.
        val quoted = Regex("„([^“]+)“").findAll(template.instructions).map { it.groupValues[1] }.filter { "…" !in it }.toSet()
        val notFields = quoted - names
        val allowed = setOf(
            "Beantragung einer Dienstreise", "Meine Angaben", "Dienstreise", "Fortbildung (teilweise dienstlich)",
            "Im Interesse der TUD (Dritte)", "Ab/bis Wohnung", "Ab/bis Dienststelle", "Ab Wohnung, zurück zur Dienststelle",
            "Bahn", "ÖPNV", "Privates Auto", "Flugzeug", "Mietwagen", "Dienstwagen", "Keine", "Hotel, selbst bezahlt",
            "Unentgeltlich (gestellt)", "BahnCard 25", "BahnCard 50", "BahnCard 100", "Business", "Arbeitnehmer/in",
            "Beamter/Beamtin", "SHK/WHK", "Student/in", "Sonst noch etwas?", "Nein", "Privataufenthalt verbunden",
            "Kosten zahlt ein Dritter", "Abschlag beantragen", "Nicht vom Antragsteller auszufüllen", "Wohnung B",
            "vorübergehender Aufenthaltsort", "Anerkennung/Erstattung von Übernachtungskosten",
        )
        assertTrue(notFields.all { it in allowed }, "weder Feld noch erlaubter Text: ${notFields - allowed}")
        assertTrue((quoted intersect names).size > 60, "zu wenige Feldnamen: ${(quoted intersect names).size}")
        // The fields Kana must not touch are not named.
        assertFalse(quoted.any { it.startsWith("Unterschrift") || it == "Mittelart" || it == "DRNr" })
    }

    @Test
    fun travelRequestStartsAsConversationWithWhatIsKnown() {
        val template = TemplateLibrary.builtIn.first { it.id == FormTemplates.TRAVEL_ID }
        assertTrue(FormTemplates.startsAsConversation(template))
        assertFalse(TemplateLibrary.builtIn.filter { it.id != FormTemplates.TRAVEL_ID }.any { FormTemplates.startsAsConversation(it) })
        assertEquals("Ich möchte einen Dienstreiseantrag stellen.", FormTemplates.request(template, " "))
        val wish = "Ich fahre zur GEBF nach Halle, 10.–12.03.2027, Vortrag."
        assertEquals(wish, FormTemplates.request(template, wish))
        val text = FormTemplates.instructions(template, "Dr. Erika Musterfrau\nProfessur für Allgemeine Didaktik", wish)
        assertTrue("- Anliegen: $wish" in text)
        assertTrue("- Meine Angaben: Dr. Erika Musterfrau" in text)
        assertTrue("ask_user" in text && "fill_pdf" in text && "file=\"Dienstreiseantrag\"" in text)
        assertFalse("Anliegen:" in FormTemplates.instructions(template, "", "").substringBefore("Sind alle nötigen"))
    }

    @Test
    fun travelRequestIsFilled() {
        val src = BundledForms.copy(BundledForms.all.single(), out)
        val target = File(out, "Dienstreiseantrag Halle.pdf")
        val info = PdfForms.inspect(context, src)
        fun option(field: String, start: String) = info.fields.first { it.name == field }.options.first { it.startsWith(start) }
        val report = PdfForms.fill(
            context, src, target,
            mapOf(
                "Struktureinheit" to "Professur für Allgemeine Didaktik",
                "Reiseart" to "Dienstreise",
                "Reisender Name Vorname" to "Musterfrau, Erika",
                "PersonalNr TUD" to "123456",
                "Tätigkeitsart" to "Arbeitnehmer/in",
                "Weitere Teilnehmer" to "nein",
                "Reiseziele" to "Halle (Saale)",
                "Reisezweck" to "Vortrag auf der Tagung der GEBF",
                "Übernachtung" to "ja",
                "Kosten Übernachtung" to "nicht unentgeltlich",
                "Kosten in EUR/Nacht" to "95",
                "Kosten Frühstück" to option("Kosten Frühstück", "inkl"),
                "Check Box Reiseverlauf3" to "ja",
                "Datum Beginn Reise Dienststelle_af_date" to "10.03.27",
                "Datum Ende Dienstgeschäft an Dienststelle" to "12.03.27",
                "Flugzeug → Nr. 9  Rückfahrt" to "nein",
                "Beginn der Reise Uhr Dienststelle" to "07:30",
                "Bahn Hinfahrt" to "ja",
                "Bahn Rückfahrt" to "ja",
                "Datum Antrag_af_date" to "08.12.2026",
                "Unterschrift Antragsteller:in" to "x",
            ),
            emptyList(), flatten = false,
        )
        assertEquals(listOf("„Unterschrift Antragsteller:in“: Unterschriftsfeld – bleibt leer"), report.problems)
        Loader.loadPDF(target).use { doc ->
            val form = doc.documentCatalog.acroForm
            assertEquals("Musterfrau, Erika", form.getField("Reisender Name Vorname").valueAsString)
            assertEquals("Dienstreise", form.getField("Reiseart").valueAsString)
            assertEquals("Arbeitnehmer/in", form.getField("Tätigkeitsart").valueAsString)
            assertEquals("10.03.27", form.getField("Datum Beginn Reise Dienststelle_af_date").valueAsString)
            assertTrue((form.getField("Bahn Hinfahrt") as PDCheckBox).isChecked)
            assertEquals(option("Kosten Frühstück", "inkl"), form.getField("Kosten Frühstück").valueAsString)
            assertEquals("", form.getField("IBAN").valueAsString)
            assertEquals(2, doc.numberOfPages)
        }
    }
}
