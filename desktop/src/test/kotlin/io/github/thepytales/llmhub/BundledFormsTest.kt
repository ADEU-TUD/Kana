package io.github.thepytales.llmhub

import android.content.Context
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
        val template = assertNotNull(TemplateLibrary.builtIn.firstOrNull { it.id == TemplateLibrary.BUILT_IN + "tud_travel_form" })
        assertTrue(template.fields.any { it.isSender }, "Meine Angaben kommen aus den Einstellungen")
        assertFalse("{{" in TemplateFields.fill(template.content, template.fields.associate { it.label to "x" }))
        val info = PdfForms.inspect(context, BundledForms.copy(BundledForms.all.single(), out))
        val names = info.fields.map { it.name }.toSet()
        // Every quoted name in the instructions that looks like a field name must exist in the PDF.
        val quoted = Regex("„([^“]+)“").findAll(template.instructions).map { it.groupValues[1] }
            .filter { "…" !in it && it.first().isLetter() && it.length < 70 }
            .filter { n -> info.fields.any { it.name.equals(n, true) } || n.any { it == '_' } || n.contains("Row1") || n.startsWith("Datum") }
            .toList()
        assertTrue(quoted.size > 30, "zu wenige Feldnamen gefunden: $quoted")
        assertTrue(quoted.all { it in names }, "unbekannt: ${quoted.filter { it !in names }}")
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
