package io.github.thepytales.llmhub

import android.content.Context
import io.github.thepytales.llmhub.data.AppMap
import io.github.thepytales.llmhub.data.FormTemplates
import io.github.thepytales.llmhub.data.TemplateCategory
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

/**
 * Official forms that come with the app: Dienstreiseantrag der TU Dresden (D2.3/32, AP-156) and all forms of the TU
 * Dresden's form page (AP-157).
 */
class BundledFormsTest {
    private val out = File("build/test-output/formulare").apply { mkdirs() }
    private val context = Context(out, out)
    private val travel = BundledForms.find("Dienstreiseantrag")!!

    /** SHA-256 of the forms as downloaded on 10.12.2026 – the app ships them unchanged. */
    private val checksums = mapOf(
        "dienstreiseantrag.pdf" to "8914a46592932248d8e7a1c4edfca80f6bf1515285deae4f336fbf1552f85014",
        "AntragRaumvermietungSG43.pdf" to "d65f7e313bcfe4da04ea205d1132d8003058ba4c3964fe71da98f85ebcee41c2",
        "AntragRaumvermietung_SG87.pdf" to "28e027590b3f58ce945b88ec0a014b79fbf3f8b764c7c0594a87f01325445246",
        "AntragRaumvermietung_SG87_US.pdf" to "cdc40b37dc1a3a5fbbf756c6576d7132f1f340e37afe8a7914bfa7a6f0353c11",
        "Antrag_Ausst_Praesent.pdf" to "2d7d7f0231dbfc2a9ddbfe5eba29756dd0549eb4f0a8c4ff8b47470ba38c6a91",
        "Antrag_Elternzeit.pdf" to "c4674759cba94f8747448adee71a38cce30a90198b38d69ef53884cd7aaa9e1a",
        "Antrag_Elternzeit_US.pdf" to "3908af88af06d0a641c5bd7f09d5e82a27ee5d91c71be0d83e21facaea46b0d1",
        "Antrag_Erdarbeiten.pdf" to "7880706e22808bc0110e25141c113d37b144592fd1bb4b2e10fe2b5c23c373bd",
        "Antrag_Plakatwerbung.pdf" to "f53fad258ef005f9bf1abb56495e6a3affa36b93c93a8594d0be707f4258c600",
        "Antrag_Raumnutzung_Rektorat.pdf" to "bf6f339ba10f0789288612347841e076b4cc0fd20e98dc818e2a520c3cf0574a",
        "Antrag_stud_Veranstalt.pdf" to "de45b48080494034e651d60a8f1bb0f6e7d5a710ba3af81f9008f5927bb03462",
        "Aufnahmevereinbarung_BAMF.pdf" to "c5f235edb7887bfd0210e5f716bdf4c9ba98b48c38be5fa3b447b1255d25110d",
        "Auslandsabschluss.pdf" to "d5a3593771901bdb64686fc9a3b3e0bda9cca76fe28240e0cd58cb75862e8348",
        "Auslandsabschluss_US.pdf" to "4fbab8a161b1ac78048dcad5b9f52f4dc8a5e770d0677701fb5056a5f48892b0",
        "Baubedarfsblatt.pdf" to "3c9287d0bc152fddb26ba5233c6ac565ed41b80596becbab74f58b2b8272d653",
        "Befreiungsantrag_RV_Pflicht.pdf" to "3c1e918f8f25767cc1fcdb6c70e3f76c512312ff2e9c9e79aeb71dd68879914b",
        "Beschaeftigung_werdendeMutter.pdf" to "bf2e7be29bff2097ea609a8e2d793aefac3ae2de855d3362dfeb0fe24a0089a7",
        "Beschaeftigungsverhaeltnisse.pdf" to "e003d422ab98dffb1301cc564914845f845ce99f20b97df0bbe7b0ff53b81247",
        "Beschaeftigungsverhaeltnisse_US.pdf" to "645fb752a7370a313d52fd9518d0790ace8cbc629660d942ddf7298db7175e7c",
        "Brandmeldeanlage.pdf" to "f5aaa94eb7deba49b88c17a90ddd9660ca49bbbfa0753b4c93b02609258bade0",
        "Brandmeldeanlage_US.pdf" to "c014baf7576618e2ea6a0b7f11af81009142c4a2f5631c47d6bd985a7e22fb7a",
        "Dienstunfalluntersuchung_gem_50_SaechsBeamtVG.pdf" to "d97fe144a4c1cd9fc9795c77b2684a8b16a3ca18638e3cd88a82a7ad9eef73f0",
        "Erklaerung_Exportkontrollbeschraenkung.pdf" to "18c418f349cb12ac3f90e83274e3858ab4b349ffcc4c0b925c9aa68ae7861cc9",
        "Feuerwehr.pdf" to "1feb5e9d951e6020f249ae573ac71ad80d6329b82b7aba32b66207f9b34c3021",
        "Feuerwehr_US.pdf" to "1998fda91af538b55d669d45ed9fee85f0433d9e6a38087bffd037ad747fc477",
        "Geldspende_Anzeige.pdf" to "f28b2477d95a67cffc84c0bc7a73570f0fe06687cf5ab58a11ba4397c238e60c",
        "Geldspende_Anzeige_ENG.pdf" to "90f939c554ed92021619bdf023d41c5f3f017c18651e6ea658b25206fa3cb94a",
        "Lehrauf3.pdf" to "8ef2fc8ace9de6ed2496179ffd57c432800ebcaa786831f6048211988ec285bc",
        "Lehrauf3_US.pdf" to "851da871d498c244f0490852b23b441caf7408832d45dfe70ecd2bef0e1d2d75",
        "Leihgabe_Meroform_extern_rech.pdf" to "ccbdd1ed11f13ced275cf246d1261f32a4ec53c7d7d1d74b161d794a60649909",
        "Leihschein_Medientechnik.pdf" to "f421f038caf6ea0d84bd92b25d23ffe8725218aadfb19f5ffe33208fe5119839",
        "Meldebogen_fuer_drittverschuldete_Ereignisse_ausfuellbarePDF.pdf" to "6694202e5e0cf53fdcfc02ae1f27b80a4f1351ce5dc00e0b1456d9a75f7cc434",
        "Rundmailfreigabe.pdf" to "133d21601fe5ceaceb8b99ac6093e95f32e75cadfa776e1fa79977e4e4857cef",
        "Sachspende_Erklaerung.pdf" to "ccbf7f5b32fdbb9872d7d4acc434e84daf2fdc876e23558ab4cabfba6be2521d",
        "Sachspende_Erklaerung_ENG.pdf" to "adc182f7f8a794c53094743c3f5b86b5a98ef15dcbaba7caa8123a28f43396f5",
        "Schweisserlaubnis.pdf" to "a53df454c3e3b171336beb87f7aebd998ae67718d25e76d0a6105fd07f7ad8e4",
        "Unfallanzeige.pdf" to "f8306d720cd45046a166b0308b4a2c3aa6cd11a7a63c9b5764b66ba9c55993e7",
        "Unfallanzeige_Studenten.pdf" to "38e94d26e8dba18020fa377cc9d50de505ed923bef9205df09c2fc5aee9d4d66",
        "Unfallanzeige_Studenten_US.pdf" to "2a850777c89cbf958ae7d9f782937883c9b8ed02f147af7b38ddda824c7fe2dd",
        "Unfallanzeige_US.pdf" to "2e0091e2c403f11f4db51e9f811c82a49eadcfb06856e0f35799a276748a2bd5",
        "Unfallanzeigebis3Tage.pdf" to "dcdccac91fbc0efbb94250070614bdd207f6633bb85a1145278e6e7a5edeb13f",
        "Unfallanzeigebis3Tage_US.pdf" to "1ea366f01117912fa93fea6d43f5591f1f2567b69fd1376d0a83ede277f1f119",
        "dienstunfall_beamte_US.pdf" to "7167ed7570b15507da9285bdf8434ab49039554f15f29a12054b0c23e6cd7985",
    )

    @Test
    fun allFormsOfTheFormPageAreBundledUnchanged() {
        assertEquals(checksums.keys, BundledForms.all.map { it.resource }.toSet(), "Liste und Prüfsummen passen nicht zusammen")
        val folder = File("../app/src/main/resources/formulare").listFiles().orEmpty().map { it.name }.toSet()
        assertEquals(folder, checksums.keys, "jede Datei im Ordner steht in der Liste")
        BundledForms.all.forEach { f ->
            val sha = MessageDigest.getInstance("SHA-256").digest(BundledForms.bytes(f)).joinToString("") { "%02x".format(it) }
            assertEquals(checksums[f.resource], sha, f.resource)
        }
        assertEquals(30, BundledForms.all.count { it.englishOf == null }, "Dienstreiseantrag + 29 Formulare der Formularseite")
        assertTrue(BundledForms.all.filter { it.englishOf != null }.all { en -> BundledForms.all.any { it.name == en.englishOf } })
    }

    @Test
    fun everyNameAndAliasFindsItsOwnForm() {
        val keys = BundledForms.all.flatMap { f -> (listOf(f.name, f.resource) + f.aliases).map { BundledForms.key(it).removeSuffix("pdf") to f.name } }
        val clashes = keys.groupBy { it.first }.filter { (_, v) -> v.map { it.second }.toSet().size > 1 }
        assertTrue(clashes.isEmpty(), "mehrdeutig: ${clashes.keys}")
        BundledForms.all.forEach { f ->
            assertEquals(f, BundledForms.find(f.name))
            assertEquals(f, BundledForms.find(f.resource))
            f.aliases.forEach { assertEquals(f, BundledForms.find(it), it) }
        }
        assertEquals("Unfallanzeige bis 3 Tage", BundledForms.find("unfallanzeige bis 3 tage")?.name)
        assertEquals("Elternzeit (englisch)", BundledForms.find("Application for parental leave")?.name)
    }

    @Test
    fun everyFormOpensAndFillableOnesHaveFields() {
        BundledForms.all.forEach { f ->
            val info = PdfForms.inspect(context, BundledForms.copy(f, out))
            val fields = info.fields.filter { it.type != "Unterschrift" }
            assertTrue(info.pages > 0, f.name)
            if (f.fillable) assertTrue(fields.size >= 5, "${f.name}: nur ${fields.size} Felder")
            else assertTrue(fields.size <= 2 && info.lines.size > 10, "${f.name}: Lesefassung mit ${fields.size} Feldern")
        }
    }

    @Test
    fun everyFillableFormCanBeFilledAndReadBack() {
        BundledForms.all.filter { it.fillable }.forEach { f ->
            val src = BundledForms.copy(f, out)
            // Every text field, so that a field PDFBox cannot draw shows up (fonts missing in the form).
            val fields = PdfForms.inspect(context, src).fields.filter { it.type == "Text" && !it.readOnly }
            val target = File(out, "${f.id}-test.pdf")
            val report = PdfForms.fill(context, src, target, fields.associate { it.name to "M" }, emptyList(), flatten = false)
            assertTrue(report.problems.isEmpty(), "${f.name}: ${report.problems}")
            Loader.loadPDF(target).use { doc ->
                assertFalse(doc.isEncrypted, "${f.name}: ausgefüllte Kopie ohne Schutz")
                fields.forEach { assertEquals("M", doc.documentCatalog.acroForm.getField(it.name).valueAsString, "${f.name}: ${it.name}") }
            }
        }
    }

    @Test
    fun everyGermanFormHasATemplateThatStartsAsConversation() {
        val forms = BundledForms.all.filter { it.englishOf == null }
        forms.forEach { f ->
            val t = assertNotNull(TemplateLibrary.builtIn.firstOrNull { it.name == (f.label ?: "Dienstreiseantrag (offizielles Formular)") }, f.name)
            assertEquals(TemplateCategory.FORMS, t.section, f.name)
            assertTrue(FormTemplates.startsAsConversation(t), f.name)
            assertTrue("file=\"${f.name}\"" in t.instructions, f.name)
            assertTrue(t.fields.any { it.isSender }, f.name)
        }
        assertEquals(forms.size, TemplateLibrary.builtIn.count { it.section == TemplateCategory.FORMS })
        val elternzeit = TemplateLibrary.builtIn.first { it.id == FormTemplates.FORM_PREFIX + "antrag_elternzeit" }
        assertEquals("Ich möchte das Formular „Antrag auf Elternzeit“ ausfüllen.", FormTemplates.request(elternzeit, ""))
        assertTrue("„Elternzeit (englisch)“" in elternzeit.instructions, "englische Lesefassung genannt")
        assertTrue("read_pdf_form" in elternzeit.instructions && "ask_user" in elternzeit.instructions)
        assertTrue("template.${elternzeit.id}" in FormTemplates.overview())
        // Kana finds the template for a wish in her own words.
        val hits = AppMap.search("Elternzeit beantragen", AppMap.build(TemplateLibrary.builtIn), 3).map { it.target.id }
        assertTrue("template.${elternzeit.id}" in hits, hits.toString())
    }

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
        val bytes = BundledForms.bytes(travel)
        val sha = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
        assertEquals("8914a46592932248d8e7a1c4edfca80f6bf1515285deae4f336fbf1552f85014", sha)
    }

    @Test
    fun templateNamesOnlyFieldsTheFormHas() {
        val template = assertNotNull(TemplateLibrary.builtIn.firstOrNull { it.id == FormTemplates.TRAVEL_ID })
        assertTrue(template.fields.any { it.isSender }, "Meine Angaben kommen aus den Einstellungen")
        assertFalse("{{" in TemplateFields.fill(template.content, template.fields.associate { it.label to "x" }))
        val info = PdfForms.inspect(context, BundledForms.copy(travel, out))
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
        assertFalse(TemplateLibrary.builtIn.filter { it.section != TemplateCategory.FORMS }.any { FormTemplates.startsAsConversation(it) })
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
        val src = BundledForms.copy(travel, out)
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
