package io.github.thepytales.llmhub.data

import io.github.thepytales.llmhub.ui.trLater

/**
 * Templates that fill an official form of the TU Dresden that comes with the app (docs/BundledForms). Kept apart from
 * BuiltInTemplates.kt: the form itself stays exactly as published, Kana only fills its fields.
 */
internal object FormTemplates {
    private const val HONEST = "Erfinde keine Angaben – vor allem keine persönlichen Daten, Kostenstellen, Zeiten oder " +
        "Beträge. Fehlen Pflichtangaben, frage zuerst kurz und gezielt nach (höchstens drei Fragen) und fülle erst danach aus. "

    /** Fields of „Beantragung einer Dienstreise“ (D2.3/32) that the traveller fills in, by section of the form. */
    private const val TRAVEL_FIELDS = "Felder des Formulars (Namen exakt wie in read_pdf_form): Kopf: „Struktureinheit“, " +
        "Optionsfeld „Reiseart“ (Dienstreise, Reise im dienstlichen Interesse der TUD, Aus-/Fortbildungsreise). " +
        "1. Reisende:r: „Reisender Name Vorname“, „InstDez SGRow1“, „Telefon dienstlRow1“, „PersonalNr TUD“, " +
        "„Adresse der Wohnung“ (a), „Adresse weitere Wohnung“ (b), „Adresse vorübergehender Aufenthaltsort“ (c), " +
        "Optionsfeld „Tätigkeitsart“, „Weitere Teilnehmer“ (nein/ja). 2. „Reiseziele“. 3. „Reisezweck“. " +
        "4. Ankreuzfeld „verpflegung“ (nur wenn Verpflegung unentgeltlich gestellt wird) mit „unentgeltliche Verpflegung " +
        "Grund“. 5. „Übernachtung“ (nein/ja), „Kosten Übernachtung“, „unentgeltliche Übernachtung Grund“, „Kosten in " +
        "EUR/Nacht“, „Kosten Frühstück“. 6. Reiseverlauf: je Ort (Wohnung a, Wohnung b, Dienststelle, vorübergehender " +
        "Aufenthaltsort) Ankreuzfeld plus Datum und Uhr für Beginn der Reise, Beginn und Ende des Dienstgeschäfts und Ende " +
        "der Reise – nur die Zeile des Ortes füllen, an dem die Reise beginnt bzw. endet; Datum hier TT.MM.JJ (z.B. 10.03.27, das " +
        "Formular ist so eingestellt), Uhr HH:MM; alle übrigen Datumsfelder TT.MM.JJJJ. " +
        "7. Beförderungsmittel je „… Hinfahrt“ und „… Rückfahrt“ ankreuzen (Bahn, Bus / ÖPNV, privates KFZ, Mietwagen, " +
        "Mitfahrt, Dienst-KFZ, Flugzeug, Sonstiges); BahnCard: „BahnCard“, „BahnCard Klasse“, „BahnCard Art“, „BCNr“, " +
        "„BahnCard gültigkeit“; „Persönliche Zeitkarte“ mit „Strecke von“/„Strecke nach“; „Bonusprogramm“ mit " +
        "„Bezeichnung Bonusprogramm“. 8. Privates Kfz/Mietwagen: „Triftige Gründe privates KFZ“ und „Begründung privates " +
        "KFZ / Mietwagen“. 9. Flugzeug: „Erstattung Flugkosten“, „Begründung“, „Meilengutschriften“. 10. Privatreise: " +
        "„Datum privatreise_af_date“ (von), „Datum6_af_date“ (bis), „Nach“. 12. „Weitere Erläuterungen z B Angaben über " +
        "Kostenerstattung durch Dritte“. 13. „Datum Antrag_af_date“. 18. Abschlag nur auf ausdrücklichen Wunsch: " +
        "„Abschlagsbeantragung“, „IBAN“, „BIC“, „Geldinstitut“ und die Kalkulation. "

    val all: List<Template> = listOf(
        Template(
            id = TemplateLibrary.BUILT_IN + "tud_travel_form",
            name = trLater("Dienstreiseantrag (offizielles Formular)"),
            kind = TemplateKind.PROMPT,
            category = TemplateCategory.TUD.name,
            description = trLater("Offizielles TUD-Formular „Beantragung einer Dienstreise“ – Kana füllt es aus"),
            content = """
                Reiseart: {{Reiseart|Dienstreise, Reise im dienstlichen Interesse der TUD oder Aus-/Fortbildungsreise}}
                Reiseziel und Zweck: {{Reiseziel und Zweck|z.B. Halle (Saale), Vortrag auf der GEBF-Tagung}}
                Zeitraum: {{Zeitraum|Beginn und Ende der Reise und des Dienstgeschäfts mit Uhrzeit, ab/bis Wohnung oder Dienststelle}}
                Verkehrsmittel: {{Verkehrsmittel|z.B. Bahn hin und zurück, BahnCard 50 2. Klasse}}
                Übernachtung und Verpflegung: {{Übernachtung|optional, z.B. 2 Nächte, 95 EUR/Nacht inkl. Frühstück}}
                Meine Angaben: {{Meine Angaben|Name, Struktureinheit, Telefon, Personalnummer, Anschrift, Beschäftigungsart}}
                Weiteres: {{Weiteres|optional, z.B. Privataufenthalt danach, Kostenübernahme durch Dritte, Abschlag}}
            """.trimIndent(),
            instructions = "Fülle das mitgelieferte offizielle Formular der TU Dresden „Beantragung einer Dienstreise“ " +
                "(D2.3/32) aus: zuerst read_pdf_form mit file=\"Dienstreiseantrag\", dann fill_pdf mit " +
                "file=\"Dienstreiseantrag\" und file_name=\"Dienstreiseantrag <Reiseziel> <Datum>\". Werte von " +
                "Options- und Ankreuzfeldern genau so, wie read_pdf_form sie nennt. " + TRAVEL_FIELDS +
                "Nur der Teil für Antragstellende (Nr. 1–13, Nr. 18 nur auf Wunsch): Nr. 14–17 („Nicht vom Antragsteller " +
                "auszufüllen“: Sichtvermerk, Mittelfreigabe, Vorprüfung, Anordnung) und alle Unterschriftsfelder bleiben " +
                "leer, ebenso nicht zutreffende Felder. Das Formular wird nicht abgeflacht. Ist eine Übernachtung über 70 " +
                "EUR/Nacht im Inland geplant, weise auf den Zusatzvordruck zur Anerkennung von Übernachtungskosten hin; bei " +
                "privatem Kfz oder Flugzeug auf die nötige Begründung. Danach eine kurze Tabelle | Feld | eingetragen |, " +
                "die offenen Felder und den Hinweis, den Antrag zu prüfen, zu unterschreiben und mit Einladung/Programm " +
                "auf dem Dienstweg einzureichen. Rechtliche Bewertungen (Erstattungshöhe, Anerkennung) triffst du nicht. " + HONEST,
        ),
    )
}
