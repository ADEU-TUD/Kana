package io.github.thepytales.llmhub.data

import io.github.thepytales.llmhub.agent.AskUserTool
import io.github.thepytales.llmhub.agent.TemplateInterview
import io.github.thepytales.llmhub.docs.BundledForms
import io.github.thepytales.llmhub.ui.trLater

/**
 * Templates that fill an official form of the TU Dresden that comes with the app (docs/BundledForms). Kept apart from
 * BuiltInTemplates.kt: the form itself stays exactly as published, Kana only fills its fields.
 *
 * They start as a conversation (AP-156): no form dialog – Kana takes what the user already said (e.g. „Dienstreise zur
 * GEBF nach Halle“), asks the rest in a few rounds with answer buttons and then fills the PDF completely. The
 * Dienstreiseantrag has its own field map; every other form of the TU Dresden's form page (AP-157) gets a template
 * from [BundledForms] that reads the fields first and then asks for them.
 */
internal object FormTemplates {
    const val TRAVEL_ID = TemplateLibrary.BUILT_IN + "tud_travel_form"

    /** Prefix of the templates of the other bundled forms (+ [BundledForms.Form.id]). */
    const val FORM_PREFIX = TemplateLibrary.BUILT_IN + "form_"

    private const val HONEST = "Erfinde keine Angaben – vor allem keine persönlichen Daten, Kostenstellen, Zeiten oder " +
        "Beträge; was der Nutzer nicht weiß, bleibt leer und steht in der Liste offener Felder. "

    /**
     * Where the answers go in „Beantragung einer Dienstreise“ (D2.3/32). Field names exactly as in the PDF – some are
     * named oddly (the date „Ende der Reise an Dienststelle“ is „Datum Ende Dienstgeschäft an Dienststelle“).
     */
    private const val TRAVEL_FIELDS = "ZUORDNUNG (Feldnamen exakt so): Kopf: „Struktureinheit“; Optionsfeld „Reiseart“. " +
        "1. Reisende:r: „Reisender Name Vorname“ (Nachname, Vorname), „InstDez SGRow1“, „Telefon dienstlRow1“, " +
        "„PersonalNr TUD“, „Adresse der Wohnung“, „Adresse weitere Wohnung“, „Adresse vorübergehender Aufenthaltsort“, " +
        "Optionsfeld „Tätigkeitsart“, „Weitere Teilnehmer“ (nein/ja). 2. „Reiseziele“ (Ort, ggf. Einrichtung). " +
        "3. „Reisezweck“ (Veranstaltung und eigene Rolle, z.B. Vortrag). 4. Verpflegung nur, wenn sie unentgeltlich " +
        "gestellt wird: „verpflegung“ und „unentgeltliche Verpflegung Grund“. 5. „Übernachtung“ (nein/ja); bei ja " +
        "„Kosten Übernachtung“ (unentgeltlich / nicht unentgeltlich), bei unentgeltlich „unentgeltliche Übernachtung " +
        "Grund“, sonst „Kosten in EUR/Nacht“ (nur die Zahl) und „Kosten Frühstück“ (inklusive/ohne). " +
        "6. Reiseverlauf – die Zeile ist der Ort, an dem die Reise beginnt; Beginn und Ende des Dienstgeschäfts stehen in " +
        "derselben Zeile: Wohnung a: „Check Box - Reiseverlauf“, „Datum Beginn Reise Wohnung A_af_date“, „Beginn der " +
        "Reise Uhr Wohnung A“, „Datum Beginn Dienstgeschäft Wohnung A“, „Beginn Dienstgeschäft Uhr Wohnung A“, „Datum " +
        "Ende Dienstgeschäft Wohnung A“, „Ende Dienstgeschäft Uhr Wohnung A“. Dienststelle: „Check Box Reiseverlauf3“, " +
        "„Datum Beginn Reise Dienststelle_af_date“, „Beginn der Reise Uhr Dienststelle“, „Datum Beginn Dienstgeschäft " +
        "Dienststelle“, „Beginn Dienstgeschäft Uhr Dienststelle“, „Datum Ende Dienstgeschäft Dienststelle“, „Ende " +
        "Dienstgeschäft Uhr Dienststelle“. Ende der Reise (rechte Spalte, Zeile = Ort, an dem sie endet): Wohnung a: " +
        "„Check Box - Reiseverlauf5“, „Datum Ende Reise Wohnung A“, „Ende der Reise Uhr Wohnung A“; Dienststelle: " +
        "„Check Box Reiseverlauf7“, „Datum Ende Dienstgeschäft an Dienststelle“, „Ende der Reise Uhr Dienststelle“. " +
        "(Wohnung b und vorübergehender Aufenthaltsort entsprechend mit „Wohnung B“ bzw. „vorübergehender " +
        "Aufenthaltsort“ im Namen.) Datum in Abschnitt 6 als TT.MM.JJ (z.B. 10.03.27 – so ist das Formular eingestellt), " +
        "Uhr als HH:MM; alle anderen Datumsfelder TT.MM.JJJJ. Ist das Dienstgeschäft mehrtägig, Beginn = erster, Ende = " +
        "letzter Tag. 7. Beförderungsmittel je Richtung ankreuzen: „Bahn Hinfahrt“/„Bahn Rückfahrt“, „Bus / ÖPNV " +
        "Hinfahrt“/„Bus / ÖPNV Rückfahrt“, „privates KFZ → ggf. Nr. 8 Hinfahrt“/„… Rückfahrt“, „Mietwagen → Nr. 8 " +
        "Hinfahrt“/„… Rückfahrt“, „Mitfahrt im privaten KFZ/ Mietwagen / Dienst-KFZ Hinfahrt“/„… Rückfahrt“, " +
        "„Dienst-KFZ Hinfahrt“/„Dienst-KFZ Rückfahrt“, „Flugzeug → Nr. 9 Hinfahrt“, „Flugzeug → Nr. 9  Rückfahrt“ (zwei " +
        "Leerzeichen), „Sonstiges (z.B. Taxi, Fahrrad) Hinfahrt“, „Sonstiges (z.B. Taxi, Fahrrad)  Rückfahrt“ (zwei " +
        "Leerzeichen). BahnCard: „BahnCard“ (BahnCard/BahnCard Business), „BahnCard Klasse“, „BahnCard Art“ (25/50/100), " +
        "„BCNr“, „BahnCard gültigkeit“; „Persönliche Zeitkarte“ mit „Strecke von“/„Strecke nach“; „Bonusprogramm“ mit " +
        "„Bezeichnung Bonusprogramm“. 8. Privates Kfz/Mietwagen: „Triftige Gründe privates KFZ“ und „Begründung privates " +
        "KFZ / Mietwagen“. 9. Flugzeug: „Erstattung Flugkosten“, „Begründung“, „Meilengutschriften“. 10. Privatreise: " +
        "„Datum privatreise_af_date“ (von), „Datum6_af_date“ (bis), „Nach“. 12. „Weitere Erläuterungen z B Angaben über " +
        "Kostenerstattung durch Dritte“. 13. „Datum Antrag_af_date“ = heute. 18. Abschlag nur auf ausdrücklichen " +
        "Wunsch: „Abschlagsbeantragung“, „IBAN“, „BIC“, „Geldinstitut“, Kalkulation. "

    /** The conversation: what is asked in which round, so that a few questions are enough. */
    private const val TRAVEL_ROUNDS = "ABLAUF: Nimm zuerst alles, was der Nutzer schon gesagt hat, was unter „Meine Angaben“ " +
        "steht und was du aus dem Gedächtnis über ihn weißt – danach fragst du nicht noch einmal. Frage dann das Fehlende " +
        "mit ask_user, höchstens drei Runden mit je bis zu " + AskUserTool.MAX_QUESTIONS + " Fragen, mit Knöpfen wo möglich. " +
        "Runde 1 (Rahmen): Reiseart (Knöpfe „Dienstreise“, „Fortbildung (teilweise dienstlich)“, „Im Interesse der TUD " +
        "(Dritte)“); Beginn und Ende der Reise (Knöpfe „Ab/bis Wohnung“, „Ab/bis Dienststelle“, „Ab Wohnung, zurück zur " +
        "Dienststelle“); Verkehrsmittel (multi: „Bahn“, „ÖPNV“, „Privates Auto“, „Flugzeug“, „Mietwagen“, „Dienstwagen“); " +
        "Übernachtung (Knöpfe „Keine“, „Hotel, selbst bezahlt“, „Unentgeltlich (gestellt)“). " +
        "Runde 2 (Termine und Kosten, nur was fehlt): Abfahrt und Rückkehr mit Datum und Uhrzeit, Beginn und Ende des " +
        "Dienstgeschäfts (Programm); bei Hotel Preis pro Nacht und ob mit Frühstück; bei Bahn die BahnCard (Knöpfe " +
        "„Keine“, „BahnCard 25“, „BahnCard 50“, „BahnCard 100“, „Business“); bei Auto, Mietwagen oder Flugzeug kurz der " +
        "Grund (z.B. Gepäck, Zeitersparnis, Kosten). " +
        "Runde 3 (nur wenn Pflichtangaben fehlen): Name, Struktureinheit, dienstliche Telefonnummer, Personalnummer, " +
        "Wohnanschrift, Beschäftigung (Knöpfe „Arbeitnehmer/in“, „Beamter/Beamtin“, „SHK/WHK“, „Student/in“); dazu eine " +
        "Sammelfrage „Sonst noch etwas?“ (multi: „Nein“, „Privataufenthalt verbunden“, „Kosten zahlt ein Dritter“, " +
        "„Abschlag beantragen“). Nach Zusatzangaben, die nicht genannt wurden (Bonusprogramm, Zeitkarte), fragst du nicht. " +
        "Sind die Angaben da, fülle OHNE weitere Bestätigung aus: read_pdf_form mit file=\"Dienstreiseantrag\", dann " +
        "fill_pdf mit file=\"Dienstreiseantrag\", allen Feldern auf einmal und file_name=\"Dienstreiseantrag <Ort> " +
        "<TT.MM.JJJJ der Abreise>\". Werte von Options- und Ankreuzfeldern genau so, wie read_pdf_form sie nennt. " +
        "Wünscht der Nutzer danach eine Änderung, fülle das Formular mit fill_pdf neu aus (wieder file=\"Dienstreiseantrag\", " +
        "alle Angaben mit der Änderung). "

    private const val TRAVEL_RULES = "Nur der Teil für Antragstellende: Nr. 14–17 („Nicht vom Antragsteller " +
        "auszufüllen“) und alle Unterschriftsfelder bleiben leer, ebenso nicht zutreffende Felder; nicht abflachen. " +
        "ZUM SCHLUSS: eine kurze Tabelle | Angabe | eingetragen |, die offenen Felder, und der Hinweis: Antrag prüfen, " +
        "unterschreiben und mit Einladung/Programm auf dem Dienstweg einreichen. Bei Übernachtung über 70 EUR/Nacht im " +
        "Inland: Zusatzvordruck „Anerkennung/Erstattung von Übernachtungskosten“ beifügen; bei privatem Kfz: Hinweis auf " +
        "Seite 2 des Formulars. Rechtliche Bewertungen (Erstattungshöhe, Anerkennung) triffst du nicht. Biete am Ende " +
        "einmal an, dir Struktureinheit, Telefon, Personalnummer, Anschrift, Beschäftigung und BahnCard für den nächsten " +
        "Antrag zu merken (remember, nur nach seinem Ja; nie IBAN). " + HONEST

    /** How every other bundled form is filled: fields from read_pdf_form, a few rounds of questions, then fill_pdf. */
    private fun formInstructions(f: BundledForms.Form): String = buildString {
        append("Fülle mit dem Nutzer das mitgelieferte offizielle Formular „${f.title}“")
        if (f.issuer != "TU Dresden") append(" (herausgegeben von: ${f.issuer})")
        append(" vollständig aus. ABLAUF: Rufe zuerst read_pdf_form mit file=\"${f.name}\" auf – so kennst du alle Felder mit ")
        append("Beschriftung, Typ und erlaubten Werten. Nimm dann alles, was der Nutzer schon gesagt hat, was unter „Meine Angaben“ ")
        append("steht und was du aus dem Gedächtnis über ihn weißt – danach fragst du nicht noch einmal. Frage das Fehlende mit ")
        append("ask_user, höchstens drei Runden mit je bis zu ${AskUserTool.MAX_QUESTIONS} Fragen, in der Reihenfolge des Formulars und ")
        append("mit Knöpfen, wo das Formular Auswahl- oder Ankreuzfelder hat. Frage nur, was für den Antrag nötig ist; Felder für ")
        append("Sonderfälle, die nicht zutreffen, bleiben leer. Sind die Angaben da, fülle OHNE weitere Bestätigung aus: fill_pdf mit ")
        append("file=\"${f.name}\", allen Feldern auf einmal (Feldnamen exakt wie in read_pdf_form, Werte von Options- und ")
        append("Ankreuzfeldern genau wie dort genannt) und file_name=\"${f.name} <Stichwort> <TT.MM.JJJJ>\". Datumsfelder TT.MM.JJJJ, ")
        append("wenn das Feld nichts anderes verlangt. Wünscht der Nutzer danach eine Änderung, fülle das Formular mit fill_pdf neu aus ")
        append("(wieder file=\"${f.name}\", alle Angaben mit der Änderung). ")
        BundledForms.englishOf(f)?.let { en ->
            append("Schreibt der Nutzer Englisch, frage auf Englisch; die englische Lesefassung „${en.name}“ hilft beim Erklären, ")
            append("ausgefüllt und eingereicht wird aber das deutsche Formular. ")
        }
        append("Nur der Teil für Antragstellende: Abschnitte für Vorgesetzte, Verwaltung, Prüfvermerke („Vom … auszufüllen“, ")
        append("„Nicht vom Antragsteller auszufüllen“) und alle Unterschriftsfelder bleiben leer; nicht abflachen. ")
        append("ZUM SCHLUSS: eine kurze Tabelle | Angabe | eingetragen |, die offenen Felder, der Stand des Formulars und der Hinweis: ")
        append("prüfen, unterschreiben und an die im Formular genannte Stelle senden (die aktuelle Fassung steht auf der ")
        append("Formularseite der TU Dresden). Rechtliche Bewertungen triffst du nicht. Biete am Ende einmal an, dir wiederkehrende ")
        append("Angaben (Struktureinheit, Telefon, Anschrift) für das nächste Formular zu merken (remember, nur nach seinem Ja; nie ")
        append("Bankdaten, Gesundheitsangaben oder Steuer-ID). ").append(HONEST)
    }

    private fun formTemplate(f: BundledForms.Form): Template = Template(
        id = FORM_PREFIX + f.id,
        name = f.label!!,
        kind = TemplateKind.PROMPT,
        category = TemplateCategory.FORMS.name,
        description = f.about,
        content = """
            Anliegen: {{Anliegen|${f.example}}}
            Meine Angaben: {{Meine Angaben|Name, Struktureinheit, Telefon, E-Mail, Anschrift}}
            Weiteres: {{Weiteres|optional}}
        """.trimIndent(),
        instructions = formInstructions(f),
    )

    val all: List<Template> = listOf(
        Template(
            id = TRAVEL_ID,
            name = trLater("Dienstreiseantrag (offizielles Formular)"),
            kind = TemplateKind.PROMPT,
            category = TemplateCategory.FORMS.name,
            description = trLater("Kana fragt kurz nach und füllt das offizielle TUD-Formular „Beantragung einer Dienstreise“ aus"),
            content = """
                Anliegen: {{Anliegen|z.B. Vortrag auf der GEBF-Tagung in Halle, 10.–12.03.}}
                Reiseart: {{Reiseart|Dienstreise, Fortbildung oder Reise im Interesse der TUD}}
                Zeitraum: {{Zeitraum|Abfahrt und Rückkehr, Beginn und Ende des Dienstgeschäfts, jeweils mit Uhrzeit}}
                Start und Ziel der Fahrt: {{Start und Ziel|ab/bis Wohnung oder Dienststelle}}
                Verkehrsmittel: {{Verkehrsmittel|z.B. Bahn hin und zurück, BahnCard 50}}
                Übernachtung: {{Übernachtung|z.B. 2 Nächte, 95 EUR/Nacht mit Frühstück}}
                Meine Angaben: {{Meine Angaben|Name, Struktureinheit, Telefon, Personalnummer, Anschrift, Beschäftigung}}
                Weiteres: {{Weiteres|optional, z.B. Privataufenthalt, Kostenübernahme durch Dritte, Abschlag}}
            """.trimIndent(),
            instructions = "Fülle mit dem Nutzer das mitgelieferte offizielle Formular der TU Dresden „Beantragung einer " +
                "Dienstreise“ (D2.3/32) vollständig aus. " + TRAVEL_ROUNDS + TRAVEL_FIELDS + TRAVEL_RULES,
        ),
    ) + BundledForms.all.filter { it.label != null }.map(::formTemplate)

    /** Templates that start as a conversation right away, without the form dialog. */
    fun startsAsConversation(t: Template): Boolean = t.id == TRAVEL_ID || t.id.startsWith(FORM_PREFIX)

    /** The visible first message: what the user wants, in their words if Kana passed them on. */
    fun request(t: Template, wish: String): String = wish.trim().ifEmpty {
        when {
            t.id == TRAVEL_ID -> "Ich möchte einen Dienstreiseantrag stellen."
            t.id.startsWith(FORM_PREFIX) -> "Ich möchte das Formular „${t.name}“ ausfüllen."
            else -> TemplateInterview.request(t)
        }
    }

    /** Short list for Kana: which template opens which form. */
    fun overview(): String = all.joinToString("; ") { "${it.name} = template.${it.id}" }

    /** Hidden instructions: the template as a round of questions, with the sender details and the user's wish. */
    fun instructions(t: Template, sender: String, wish: String): String {
        val known = buildMap {
            if (sender.isNotBlank()) put("Meine Angaben", sender.trim())
            if (wish.isNotBlank()) put("Anliegen", wish.trim())
        }
        return TemplateInterview.instructions(t, known)
    }
}
