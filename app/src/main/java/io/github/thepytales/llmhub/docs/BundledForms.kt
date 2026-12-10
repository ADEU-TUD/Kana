package io.github.thepytales.llmhub.docs

import io.github.thepytales.llmhub.ui.trLater
import java.io.File

/**
 * Official forms that come with the app (resources/formulare), unchanged as published. The agent fills them with
 * read_pdf_form and fill_pdf like an attached PDF: file = the form's name (e.g. "Dienstreiseantrag", "Elternzeit").
 *
 * The forms are those of the TU Dresden's form page (https://tu-dresden.de/tu-dresden/kontakte-services/formulare, the
 * same list as https://www.verw.tu-dresden.de/VerwRicht/Formulare/), as of 10.12.2026 – including the forms of other
 * offices it links to (Landesamt für Steuern und Finanzen, Minijob-Zentrale). English versions of the TU Dresden are
 * reading versions without fields; the German form is the one that is filed. Every German form has a template in
 * Erstellen › TU Vorlagen › Formulare (data/FormTemplates.kt).
 */
object BundledForms {
    data class Form(
        /** Name the model uses in read_pdf_form/fill_pdf (file = …). */
        val name: String,
        /** Resource file under /formulare (the file name as published). */
        val resource: String,
        /** Official title and version of the form. */
        val title: String,
        /** Where the form is published. */
        val source: String,
        /** Other words that name the form. */
        val aliases: List<String> = emptyList(),
        /** Name of the template that fills it (null: none, or its own template such as the Dienstreiseantrag). */
        val label: String? = null,
        /** What the form is for, in a line (template description). */
        val about: String = "",
        /** Example of a wish, shown as hint in the field „Anliegen“. */
        val example: String = "",
        /** Who publishes it, when not the TU Dresden. */
        val issuer: String = "TU Dresden",
        /** English reading version of the German form with this name (no fields; for understanding, not for filing). */
        val englishOf: String? = null,
        /** The form has fields to fill (false: text is placed at positions, like the English reading versions). */
        val fillable: Boolean = true,
    ) {
        /** Id of the template that fills the form (from the file name, so it stays the same when the name changes). */
        val id: String get() = resource.substringBeforeLast('.').lowercase()
    }

    private const val VERW = "https://www.verw.tu-dresden.de/VerwRicht/Formulare/download.asp?file="

    /** The German form and, if there is one, its English reading version. */
    private fun tud(
        name: String, resource: String, title: String, label: String, about: String, example: String,
        aliases: List<String> = emptyList(), english: String? = null, englishAliases: List<String> = emptyList(),
    ): List<Form> = listOfNotNull(
        Form(name, resource, title, VERW + resource, aliases, label, about, example),
        english?.let {
            Form(
                "$name (englisch)", it, "$title – englische Fassung (zum Lesen, ohne Formularfelder)", VERW + it,
                englishAliases, englishOf = name, fillable = false,
            )
        },
    )

    val all: List<Form> = listOf(
        Form(
            name = "Dienstreiseantrag",
            resource = "dienstreiseantrag.pdf",
            title = "Beantragung einer Dienstreise (D2.3/32, Stand 02.03.2023)",
            source = "https://tu-dresden.de/ga/ressourcen/dateien/finanzierung/travel-award/Dienstreise_Formular_D2-3-32_Stand_Maerz-2023.pdf",
            aliases = listOf("Dienstreise", "Dienstreiseantrag TUD", "Beantragung einer Dienstreise", "D2.3/32", "D2-3-32"),
        ),
    ) + tud(
        "Elternzeit", "Antrag_Elternzeit.pdf", "Antrag auf Elternzeit (Stand 13.06.2025)",
        trLater("Antrag auf Elternzeit"),
        trLater("Elternzeit beantragen, auch in Abschnitten und mit Teilzeit in der Elternzeit"),
        "z.B. Elternzeit für meine Tochter vom 01.03. bis 31.08.2027, danach 20 Std./Woche",
        listOf("Antrag auf Elternzeit", "Elternzeitantrag", "Parental leave"),
        english = "Antrag_Elternzeit_US.pdf", englishAliases = listOf("Application for parental leave"),
    ) + tud(
        "Lehrauftrag", "Lehrauf3.pdf", "Lehrauftrag/Unterrichtsauftrag – Angaben der/des Lehrbeauftragten (Stand 22.04.2026)",
        trLater("Lehrauftrag / Unterrichtsauftrag"),
        trLater("Angaben der oder des Lehrbeauftragten für einen Lehr- oder Unterrichtsauftrag"),
        "z.B. Lehrauftrag Seminar Unterrichtsplanung im SoSe 2027 für Dr. Max Muster",
        listOf("Unterrichtsauftrag", "Lehrbeauftragte", "Lehrbeauftragter"),
        english = "Lehrauf3_US.pdf", englishAliases = listOf("Teaching assignment"),
    ) + tud(
        "Befristungsdauer", "Beschaeftigungsverhaeltnisse.pdf",
        "Erklärung über Promotionszeiten und Beschäftigungsverhältnisse – Befristungsdauer für wiss. Personal (Stand 15.10.2024)",
        trLater("Erklärung zu Promotionszeiten und Beschäftigungsverhältnissen"),
        trLater("Erklärungsbogen zur Befristungsdauer für wissenschaftliches Personal bei der Einstellung"),
        "z.B. Einstellung als wiss. Mitarbeiterin ab 01.04.2027, Promotion seit 2024",
        listOf("Beschäftigungsverhältnisse", "Promotionszeiten", "Erklärungsbogen Befristungsdauer", "WissZeitVG", "Einstellung"),
        english = "Beschaeftigungsverhaeltnisse_US.pdf", englishAliases = listOf("Declaration of doctoral studies and employment relationships"),
    ) + tud(
        "Auslandsabschluss", "Auslandsabschluss.pdf",
        "Bewertung einer im Ausland erworbenen Hochschulqualifikation für die Tätigkeit an der TUD (Stand 01.12.2026)",
        trLater("Bewertung eines ausländischen Hochschulabschlusses"),
        trLater("Im Ausland erworbenen Studienabschluss für eine Beschäftigung an der TUD bewerten lassen"),
        "z.B. Master aus Indien, Einstellung als wiss. Hilfskraft am Institut",
        listOf("Studienabschluss Ausland", "ausländischer Abschluss", "Hochschulqualifikation Ausland", "Anerkennung Abschluss"),
        english = "Auslandsabschluss_US.pdf", englishAliases = listOf("Assessment of academic qualifications acquired abroad"),
    ) + tud(
        "Aufnahmevereinbarung", "Aufnahmevereinbarung_BAMF.pdf",
        "Aufnahmevereinbarung – Vertrag zur Erteilung der Aufenthaltserlaubnis für Forschende (BAMF, deutsch/englisch)",
        trLater("Aufnahmevereinbarung für Forschende (Aufenthaltserlaubnis)"),
        trLater("Aufnahmevereinbarung mit Gastforschenden für die Aufenthaltserlaubnis, auch unbezahlt"),
        "z.B. Gastwissenschaftlerin aus Brasilien, 01.05.2027 bis 30.04.2028, unbezahlt",
        listOf("Aufenthaltserlaubnis", "Aufnahmevereinbarung BAMF", "Hosting agreement", "Gastwissenschaftler", "Gastforschende"),
    ) + tud(
        "Werdende Mutter", "Beschaeftigung_werdendeMutter.pdf",
        "Mitteilung über die Beschäftigung einer werdenden Mutter (Stand 13.02.2026)",
        trLater("Mitteilung: Beschäftigung einer werdenden Mutter"),
        trLater("Schwangerschaft einer Beschäftigten melden, mit Gefährdungsbeurteilung nach Mutterschutzgesetz"),
        "z.B. Mitarbeiterin im Labor, Entbindungstermin 15.07.2027",
        listOf("Mutterschutz", "Schwangerschaft", "werdende Mutter", "Beschäftigung einer werdenden Mutter"),
    ) + tud(
        "Unfallanzeige bis 3 Tage", "Unfallanzeigebis3Tage.pdf",
        "Unfallanzeige Beschäftigte – Unfall mit Arztbesuch und keiner oder bis zu 3 Tagen Arbeitsunfähigkeit (Stand 30.03.2026)",
        trLater("Unfallanzeige Beschäftigte (bis 3 Tage arbeitsunfähig)"),
        trLater("Arbeits- oder Wegeunfall mit Arztbesuch und höchstens drei Tagen Arbeitsunfähigkeit melden"),
        "z.B. am Montag auf der Treppe im Hörsaalzentrum umgeknickt, zwei Tage krankgeschrieben",
        listOf("Unfallanzeige kurz", "Arbeitsunfall bis 3 Tage", "Wegeunfall bis 3 Tage"),
        english = "Unfallanzeigebis3Tage_US.pdf", englishAliases = listOf("Accident report up to three days"),
    ) + tud(
        "Unfallanzeige", "Unfallanzeige.pdf",
        "Unfallanzeige Beschäftigte – Unfall mit mehr als 3 Tagen Arbeitsunfähigkeit (Stand 23.04.2026)",
        trLater("Unfallanzeige Beschäftigte (mehr als 3 Tage arbeitsunfähig)"),
        trLater("Arbeits- oder Wegeunfall mit mehr als drei Tagen Arbeitsunfähigkeit an die Unfallkasse melden"),
        "z.B. Fahrradunfall auf dem Weg zur Arbeit, eine Woche krankgeschrieben",
        listOf("Unfallanzeige Beschäftigte", "Arbeitsunfall", "Wegeunfall", "Unfall Beschäftigte"),
        english = "Unfallanzeige_US.pdf", englishAliases = listOf("Accident report employee"),
    ) + tud(
        "Unfallanzeige Studierende", "Unfallanzeige_Studenten.pdf",
        "Unfallanzeige für Kinder in Tageseinrichtungen, Schüler und Studierende",
        trLater("Unfallanzeige Studierende, Schüler und Kinder"),
        trLater("Unfall von Studierenden (auch in Lehrveranstaltung oder Exkursion), Schülern oder Kindern in der Kita melden"),
        "z.B. Studentin hat sich im Praktikum im Labor an der Hand verletzt",
        listOf("Unfall Studierende", "Unfall Student", "Unfall Studentin", "Unfall Schüler", "Unfall Kita"),
        english = "Unfallanzeige_Studenten_US.pdf", englishAliases = listOf("Accident report students"),
    ) + listOf(
        Form(
            "Dienstunfall Beamte", "Dienstunfalluntersuchung_gem_50_SaechsBeamtVG.pdf",
            "Dienstunfalluntersuchung gemäß § 50 SächsBeamtVG (Landesamt für Steuern und Finanzen)",
            "http://www.lsf.sachsen.de/download/Dienstunfall/Dienstunfalluntersuchung_gem_50_SaechsBeamtVG.pdf",
            listOf("Dienstunfall", "Dienstunfalluntersuchung", "Unfallanzeige Beamte", "SächsBeamtVG", "SaechsBeamtVG"),
            trLater("Dienstunfall von Beamtinnen und Beamten"),
            trLater("Dienstunfall von Beamtinnen und Beamten nach § 50 SächsBeamtVG melden (Formular des LSF)"),
            "z.B. auf dem Dienstweg zur Außenstelle mit dem Auto verunglückt",
            issuer = "Landesamt für Steuern und Finanzen Sachsen",
        ),
        Form(
            "Dienstunfall Beamte (englisch)", "dienstunfall_beamte_US.pdf",
            "Investigation of a work-related accident according to § 50 SächsBeamtVG – englische Fassung (zum Lesen, ohne Formularfelder)",
            VERW + "dienstunfall_beamte_US.pdf", listOf("Accident report civil servant"),
            englishOf = "Dienstunfall Beamte", fillable = false,
        ),
        Form(
            "Drittverschuldete Ereignisse", "Meldebogen_fuer_drittverschuldete_Ereignisse_ausfuellbarePDF.pdf",
            "Meldebogen für drittverschuldete Ereignisse (früher Unfälle), Landesamt für Steuern und Finanzen (Stand September 2021)",
            "http://www.lsf.sachsen.de/download/Rechtsabteilung/Meldebogen_fuer_drittverschuldete_Ereignisse_ausfuellbarePDF.pdf",
            listOf("Meldebogen drittverschuldet", "Unfallgegner", "Anzeige drittverschuldeter Ereignisse", "drittverschuldeter Unfall"),
            trLater("Meldebogen für drittverschuldete Ereignisse"),
            trLater("Unfall oder Schaden melden, den eine andere Person verursacht hat (Formular des LSF)"),
            "z.B. auf dem Dienstweg von einem Auto angefahren, Unfallgegner bekannt",
            issuer = "Landesamt für Steuern und Finanzen Sachsen",
        ),
        Form(
            "Befreiung RV-Pflicht", "Befreiungsantrag_RV_Pflicht.pdf",
            "Antrag auf Befreiung von der Rentenversicherungspflicht im Minijob (Minijob-Zentrale, Arbeitnehmer im Gewerbe)",
            "https://www.minijob-zentrale.de/SharedDocs/Downloads/DE/Formulare/gewerblich/Befreiungsantrag-fuer-Arbeitnehmer-im-Gewerbe.pdf?__blob=publicationFile",
            listOf("Rentenversicherungspflicht", "RV-Befreiung", "Minijob", "geringfügige Beschäftigung", "Befreiungsantrag"),
            trLater("Befreiung von der Rentenversicherungspflicht (Minijob)"),
            trLater("Im Minijob die Befreiung von der Rentenversicherungspflicht beantragen (Formular der Minijob-Zentrale)"),
            "z.B. studentische Hilfskraft im Minijob ab 01.04.2027",
            issuer = "Minijob-Zentrale",
        ),
    ) + tud(
        "Raumantrag Lehrräume", "AntragRaumvermietung_SG87.pdf",
        "Raumantrag zur stundenweisen Nutzung von zentral verwalteten Lehrräumen für Veranstaltungen, die keine Lehrveranstaltungen sind (Stand 01.04.2026)",
        trLater("Raumantrag: zentral verwaltete Lehrräume"),
        trLater("Hörsäle und Seminarräume für Tagungen und andere Veranstaltungen außerhalb der Lehre stundenweise beantragen"),
        "z.B. Tagung am 12.06.2027, 9–17 Uhr, HSZ 02, ca. 120 Personen",
        listOf("Raumantrag", "Raumvermietung Lehrräume", "Hörsaal mieten", "Hörsaal buchen", "Lehrraum", "Raumvergabe"),
        english = "AntragRaumvermietung_SG87_US.pdf", englishAliases = listOf("Application for the use of centrally managed teaching rooms"),
    ) + tud(
        "Raumnutzung Flächen", "AntragRaumvermietungSG43.pdf",
        "Antrag zur stundenweisen Nutzung von Räumen (außer Hörsäle und Seminarräume) sowie von Gebäudeinnen- und -außenflächen (Stand 28.04.2026)",
        trLater("Antrag: Räume und Flächen stundenweise nutzen"),
        trLater("Räume außer Hörsälen sowie Flächen in und an Gebäuden stundenweise beantragen (Gebäudemanagement)"),
        "z.B. Foyer des Hörsaalzentrums für einen Empfang am 05.05.2027, 18–22 Uhr",
        listOf("Raumvermietung", "Flächen nutzen", "Gebäudeflächen", "Außenfläche", "Foyer"),
    ) + tud(
        "Raumnutzung Rektorat", "Antrag_Raumnutzung_Rektorat.pdf",
        "Antrag zur Nutzung von Räumen des Rektorats für Veranstaltungen – Festsaal, Konventzimmer, Dülfersaal (Stand 05.03.2026)",
        trLater("Antrag: Festsaal, Konventzimmer oder Dülfersaal"),
        trLater("Räume des Rektorats (Festsaal, Konventzimmer, Dülfersaal) für eine Veranstaltung beantragen"),
        "z.B. Festsaal Dülferstraße für eine Preisverleihung am 20.11.2027 mit 80 Gästen",
        listOf("Festsaal", "Konventzimmer", "Dülfersaal", "Räume Rektorat"),
    ) + tud(
        "Ausstellung Präsentation", "Antrag_Ausst_Praesent.pdf",
        "Antrag für Ausstellungen, Präsentationen und Flyerverteilung auf Gebäudeinnen- und -außenflächen (Stand 28.04.2026)",
        trLater("Antrag: Ausstellung, Präsentation, Flyerverteilung"),
        trLater("Flächen für Ausstellungen, Infostände, Präsentationen oder das Verteilen von Flyern beantragen"),
        "z.B. Infostand zum Studientag im Foyer der Mensa am 14.04.2027",
        listOf("Ausstellung", "Präsentation", "Flyerverteilung", "Flyer verteilen", "Infostand"),
    ) + tud(
        "Plakatwerbung", "Antrag_Plakatwerbung.pdf",
        "Antrag für Plakatwerbung an Beleuchtungsmasten auf dem Gelände der TU Dresden (Stand 27.03.2026)",
        trLater("Antrag: Plakatwerbung an Beleuchtungsmasten"),
        trLater("Plakate an den Beleuchtungsmasten auf dem Campus aufhängen lassen"),
        "z.B. 20 Plakate A1 für das Sommerfest vom 01. bis 15.06.2027",
        listOf("Plakate", "Plakat aufhängen", "Werbung Campus", "Beleuchtungsmasten"),
    ) + tud(
        "Studentische Veranstaltung", "Antrag_stud_Veranstalt.pdf",
        "Antrag für studentische Veranstaltungen auf Räumen und Flächen, die nicht mit Lehre und Forschung zusammenhängen (Stand 28.04.2026)",
        trLater("Antrag: studentische Veranstaltung"),
        trLater("Räume oder Flächen für eine studentische Veranstaltung (z.B. Grillfest des Fachschaftsrats) beantragen"),
        "z.B. Grillabend des Fachschaftsrats am 18.06.2027 auf der Wiese am HSZ",
        listOf("Fachschaft Veranstaltung", "Grillen", "Grillfest", "Studentenparty", "Sommerfest"),
    ) + tud(
        "Meroform-Leihgabe", "Leihgabe_Meroform_extern_rech.pdf",
        "Antrag zur Leihgabe des Meroform-Ausstellungssystems für Veranstaltungen der TUD bei externer Veranstaltungsorganisation (Stand 29.04.2026)",
        trLater("Antrag: Ausstellungssystem Meroform ausleihen"),
        trLater("Das Messe- und Ausstellungssystem Meroform der TU Dresden für eine Veranstaltung ausleihen"),
        "z.B. Messestand auf der Bildungsmesse in Leipzig vom 10. bis 12.03.2027",
        listOf("Meroform", "Ausstellungssystem", "Messestand", "Messewand"),
    ) + tud(
        "Leihschein Medientechnik", "Leihschein_Medientechnik.pdf",
        "Leihschein Medientechnik / AV-Technik des SCD (Stand 08.10.2026)",
        trLater("Leihschein Medientechnik (AV-Technik)"),
        trLater("Beamer, Mikrofone, Kameras und andere AV-Technik beim SCD ausleihen"),
        "z.B. Beamer und zwei Funkmikrofone für den 22.05.2027",
        listOf("AV-Technik", "Medientechnik ausleihen", "Beamer ausleihen", "Leihschein", "SCD"),
    ) + tud(
        "Rundmail", "Rundmailfreigabe.pdf",
        "Freigabe eines Rundmail-Textes zum Versand an Beschäftigte (Stand 24.03.2026)",
        trLater("Freigabe einer Rundmail an Beschäftigte"),
        trLater("Rundmail an Beschäftigte der TU Dresden zur Freigabe einreichen, mit Text und Zielgruppe"),
        "z.B. Einladung zur Umfrage zur Lehre an alle wissenschaftlich Beschäftigten",
        listOf("Rundmail", "Rundmailfreigabe", "Rundschreiben", "Mail an alle Beschäftigten"),
    ) + tud(
        "Geldspende", "Geldspende_Anzeige.pdf", "Anzeige einer Geldspende (Stand 29.10.2025)",
        trLater("Anzeige einer Geldspende"),
        trLater("Eine Geldspende an die Struktureinheit anzeigen, auf Wunsch mit Spendenbescheinigung"),
        "z.B. 500 EUR von der Musterfirma GmbH für die Exkursion",
        listOf("Spende", "Geldspende anzeigen", "Spendenbescheinigung"),
        english = "Geldspende_Anzeige_ENG.pdf", englishAliases = listOf("Announcement of a monetary donation"),
    ) + tud(
        "Sachspende", "Sachspende_Erklaerung.pdf", "Erklärung zur Sachspende (Stand 29.10.2025)",
        trLater("Erklärung zur Sachspende"),
        trLater("Eine Sachspende (z.B. Gerät, Bücher) mit Wert und Zustand erklären, auf Wunsch mit Spendenbescheinigung"),
        "z.B. ein gebrauchtes Mikroskop, Baujahr 2019, von einer Firma",
        listOf("Sachzuwendung", "Sachspende erklären"),
        english = "Sachspende_Erklaerung_ENG.pdf", englishAliases = listOf("Declaration of donation in kind"),
    ) + tud(
        "Exportkontrolle", "Erklaerung_Exportkontrollbeschraenkung.pdf",
        "Erklärung zu Exportbeschränkungen (Lieferantenerklärung Exportkontrolle, Stand 24.09.2026)",
        trLater("Erklärung zu Exportbeschränkungen"),
        trLater("Lieferanten erklären lassen, ob gelieferte Waren Exportbeschränkungen unterliegen (Dual-Use, US-Anteil)"),
        "z.B. Bestellung 4711, Laser-Messgerät von der Firma Muster",
        listOf("Exportbeschränkung", "Exportkontrolle", "Dual-Use", "Lieferantenerklärung"),
    ) + tud(
        "Betriebliche Feuerwehr", "Feuerwehr.pdf", "Betriebliche Feuerwehr – Meldung von Angehörigen der Feuerwehr, des THW oder des Rettungsdienstes (Stand 07.10.2026)",
        trLater("Meldung: betriebliche Feuerwehr"),
        trLater("Als Mitglied einer Feuerwehr, des THW oder des Rettungsdienstes für die betriebliche Feuerwehr melden"),
        "z.B. ich bin in der freiwilligen Feuerwehr und Atemschutzgeräteträger",
        listOf("Feuerwehr", "THW", "Rettungsdienst"),
        english = "Feuerwehr_US.pdf", englishAliases = listOf("Fire brigade"),
    ) + tud(
        "Brandmeldeanlage", "Brandmeldeanlage.pdf", "Antrag zur Abschaltung von Meldern der Brandmeldeanlage (Stand 17.08.2026)",
        trLater("Antrag: Melder der Brandmeldeanlage abschalten"),
        trLater("Brandmelder für Arbeiten mit Staub, Rauch oder Hitze vorübergehend abschalten lassen"),
        "z.B. Bohrarbeiten in Raum 204, Melder vom 03.02. 7 Uhr bis 04.02. 16 Uhr abschalten",
        listOf("Brandmelder abschalten", "Melder abschalten", "Rauchmelder abschalten"),
        english = "Brandmeldeanlage_US.pdf", englishAliases = listOf("Request to deactivate fire detectors"),
    ) + tud(
        "Schweißerlaubnis", "Schweisserlaubnis.pdf",
        "Schweißerlaubnis für Schweiß-, Schneid- und verwandte Arbeiten in brandgefährdeten Bereichen (Brandschutzordnung, Stand 03.09.2026)",
        trLater("Schweißerlaubnis"),
        trLater("Erlaubnis für Schweiß-, Schneid-, Löt- und Trennschleifarbeiten mit den Brandschutzmaßnahmen"),
        "z.B. Schweißarbeiten am Geländer im Treppenhaus, Gebäude BAR, am 12.05.2027",
        listOf("Schweißen", "Schweisserlaubnis", "Heißarbeiten", "Brandschutzordnung"),
    ) + tud(
        "Erdarbeiten", "Antrag_Erdarbeiten.pdf",
        "Antrag für Erdarbeiten, Verlegen von Leitungen, Baustelleneinrichtungen und Aufstellen von Containern (Stand 27.07.2026)",
        trLater("Antrag für Erdarbeiten und Container"),
        trLater("Erdarbeiten, Leitungen im Boden, Baustelleneinrichtungen oder Container auf dem Gelände beantragen"),
        "z.B. Container für Messgeräte neben dem Gebäude, 01.06. bis 30.09.2027",
        listOf("Container aufstellen", "Leitungen verlegen", "Baustelleneinrichtung", "Erdarbeiten"),
    ) + tud(
        "Baubedarfsblatt", "Baubedarfsblatt.pdf", "Baubedarfsblatt – Nutzeranforderungen bei Umwidmungen",
        trLater("Baubedarfsblatt (Umwidmung von Räumen)"),
        trLater("Bauliche Anforderungen anmelden, wenn Räume anders genutzt werden sollen"),
        "z.B. Büro 3.14 soll zum Labor mit Abzug umgebaut werden",
        listOf("Umwidmung", "Umbau", "Nutzeranforderungen", "Baubedarf"),
    )

    /** The bundled form [name] refers to (name, alias or file name, case and spaces ignored), or null. */
    fun find(name: String?): Form? {
        val n = key(name ?: return null).removeSuffix("pdf")
        if (n.isEmpty()) return null
        return all.firstOrNull { f -> (listOf(f.name, f.resource) + f.aliases).any { key(it).removeSuffix("pdf") == n } }
    }

    /** The English reading version of [form], if there is one. */
    fun englishOf(form: Form): Form? = all.firstOrNull { it.englishOf == form.name }

    /**
     * Copy of [form] in [dir] (kept if it is already there and complete), to be read or filled like an attachment. Named
     * like the resource (ASCII), so it works where file names cannot hold umlauts; the chat shows [Form.name].
     */
    fun copy(form: Form, dir: File): File {
        val bytes = bytes(form)
        dir.mkdirs()
        val out = File(dir, form.resource)
        if (!out.exists() || out.length() != bytes.size.toLong()) out.writeBytes(bytes)
        return out
    }

    fun bytes(form: Form): ByteArray =
        (BundledForms::class.java.getResourceAsStream("/formulare/${form.resource}") ?: error("Ressource formulare/${form.resource} fehlt"))
            .use { it.readBytes() }

    /** Lines for the agent's instructions: the names to use as file, German forms first. */
    fun help(): String =
        "Mitgelieferte offizielle Formulare (ohne Anhang mit read_pdf_form und fill_pdf nutzbar, file = Name in „…“; " +
            "Liste wie auf tu-dresden.de › Formulare): " +
            all.filter { it.englishOf == null }.joinToString("; ") { "„${it.name}“" } + ". Englische Lesefassungen ohne Felder " +
            "(nur zum Verstehen, eingereicht wird das deutsche Formular): " +
            all.filter { it.englishOf != null }.joinToString("; ") { "„${it.name}“" } + ". Ein Login im ZIH für eine " +
            "funktionsbezogene E-Mail-Adresse beantragt man online im Self-Service des ZIH (selfservice.zih.tu-dresden.de), " +
            "dafür gibt es kein PDF. Nenne beim Ausfüllen den Stand des Formulars und dass die aktuelle Fassung auf der " +
            "Formularseite der TU Dresden steht. "

    internal fun key(s: String) = s.lowercase().filter { it.isLetterOrDigit() }
}
