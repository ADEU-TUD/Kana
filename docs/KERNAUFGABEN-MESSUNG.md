# Kernaufgaben – Messungen (APD-22)

Erzeugt von `KernaufgabenTest` (`./gradlew -p desktop test --tests '*KernaufgabenTest'`, Ergebnis in `desktop/build/apd22/`). Nach jedem Paket, das Wege ändert (APD-25, APD-26 …), eine neue Messung oben anfügen. Leitfaden für den Test mit Kolleg:innen: `docs/KERNAUFGABEN-LEITFADEN.md`.

## 18.12.2026 – Ausgangslage (vor APD-25/26)

Fenster 1366 × 768 bei 150 %. *Schritte* = Klicks + Tasten (Kürzel, Enter) + Scrollen; getippter Inhalt zählt extra. *Ansichten* = Bildschirme auf dem Weg, *Mausweg* = Pixel zwischen den Klickzielen.

| Aufgabe | Weg | Ziel | Schritte | Klicks | Tasten | Scrollen | Getippt | Ansichten | Mausweg | Befund |
|---|---|---:|---:|---:|---:|---:|---:|---:|---:|---|
| Frage im Chat stellen | Menü | ≤ 2 | 2 | 1 | 1 | 0 | 20 | 1 | 0 px | ✓ |
| Brief in der TU-Vorlage | Menü | ≤ 4 | 7 | 5 | 0 | 2 | 5 | 3 | 1065 px | über Ziel (+3) · TU Vorlagen erst unten auf „Erstellen“; vor dem Formular ein Vorschau-Dialog (Verwenden) |
| Brief in der TU-Vorlage | Strg+K | ≤ 4 | 2 | 0 | 2 | 0 | 5 | 2 | 0 px | ✗ Ziel „Empfänger“: nicht zu sehen · Strg+K kennt die TU Vorlagen nicht: „Brief“ führt zu Einstellungen › Dokumente & Logos |
| Brief in der TU-Vorlage | Kana | ≤ 4 | 3 | 1 | 2 | 0 | 15 | 1 | 73 px | ✓ · Unterbrechung: Kana versteht Befehle sofort |
| Dienstreiseantrag ausfüllen | Menü | ≤ 4 | 7 | 5 | 0 | 2 | 11 | 3 | 1102 px | über Ziel (+3) · wie beim Brief |
| Dienstreiseantrag ausfüllen | Strg+K | ≤ 4 | 4 | 2 | 2 | 0 | 11 | 1 | 252 px | ✓ · ohne Wirkung: Enter · Unterbrechung: Kana versteht Befehle sofort |
| Dienstreiseantrag ausfüllen | Kana | ≤ 4 | 3 | 1 | 2 | 0 | 17 | 1 | 67 px | ✓ · Unterbrechung: Kana versteht Befehle sofort |
| Interview transkribieren | Menü | ≤ 3 | 3 | 3 | 0 | 0 | 0 | 1 | 771 px | ✓ |
| Interview transkribieren | Strg+K | ≤ 3 | 5 | 3 | 2 | 0 | 14 | 1 | 559 px | über Ziel (+2) · ohne Wirkung: Enter · Unterbrechung: Kana versteht Befehle sofort |
| Interview transkribieren | Kana | ≤ 3 | 3 | 1 | 2 | 0 | 24 | 2 | 364 px | ✓ · Unterbrechung: Kana versteht Befehle sofort |
| Literatur suchen | Menü | ≤ 4 | 5 | 4 | 0 | 1 | 30 | 2 | 956 px | über Ziel (+1) · „Literatursuche starten“ liegt unter dem Bildrand |
| Literatur suchen | Kana | ≤ 4 | 6 | 3 | 2 | 1 | 58 | 2 | 442 px | über Ziel (+2) · Unterbrechung: Kana versteht Befehle sofort · Kana ohne Modell bietet zuerst „Automatisch nach Updates suchen“ an, Literatur erst darunter; das Thema geht nicht mit |
| PDF schwärzen | Menü | ≤ 4 | 5 | 4 | 0 | 1 | 0 | 1 | 1014 px | über Ziel (+1) · eingeschaltete Werkzeuge unter „Mehr“ liegen unter dem Rand der Seitenleiste |
| PDF schwärzen | Strg+K | ≤ 4 | 5 | 3 | 2 | 0 | 9 | 1 | 393 px | über Ziel (+1) · ohne Wirkung: Enter · Unterbrechung: Kana versteht Befehle sofort · Kana ohne Modell bietet zu „schwärzen“ zuerst „Helligkeit (hell oder dunkel)“ an; darunter „PDFs bearbeiten“ |
| PDF schwärzen | Kana | ≤ 4 | 3 | 1 | 2 | 0 | 13 | 1 | 128 px | ✓ · Unterbrechung: Kana versteht Befehle sofort |
| Datei wiederfinden | Menü | ≤ 4 | 3 | 3 | 0 | 0 | 9 | 2 | 1105 px | ✓ |
| Datei wiederfinden | Strg+K | ≤ 4 | 2 | 0 | 2 | 0 | 22 | 1 | 0 px | ✗ Ziel „Protokoll Institutsrat“: nicht zu sehen · ohne Wirkung: Enter · Strg+K sucht keine Dateien |
| Mail beantworten | Menü | ≤ 4 | 4 | 3 | 0 | 1 | 0 | 1 | 530 px | ✓ · wie beim PDF |
| Mail beantworten | Strg+K | ≤ 4 | 2 | 0 | 2 | 0 | 8 | 1 | 0 px | ✗ Ziel „Übersicht“: nicht zu sehen · Strg+K „Postfach“ öffnet den Chat-Modus Postfach (lokales Modell nötig), nicht Mail & Kalender |
| Mail beantworten | Kana | ≤ 4 | 3 | 1 | 2 | 0 | 16 | 1 | 67 px | ✓ · Unterbrechung: Kana versteht Befehle sofort · Kana ohne Modell bietet zuerst „Mailserver statt Outlook“ an, Mail & Kalender erst darunter |
| Ruhigere Bewegungen einschalten | Menü | ≤ 4 | 6 | 4 | 0 | 2 | 0 | 3 | 1435 px | über Ziel (+2) · Unterbrechung: Kana versteht Befehle sofort |
| Ruhigere Bewegungen einschalten | Strg+K | ≤ 4 | 5 | 2 | 2 | 1 | 19 | 2 | 562 px | über Ziel (+1) · ohne Wirkung: Enter · Unterbrechung: Kana versteht Befehle sofort · Kana öffnet Einstellungen › Kana am Seitenende, die Einstellung liegt außerhalb des Bildes |
| Ruhigere Bewegungen einschalten | Kana | ≤ 4 | 4 | 1 | 2 | 1 | 19 | 2 | 373 px | ✓ · Unterbrechung: Kana versteht Befehle sofort · Kana öffnet Einstellungen › Kana am Seitenende, die Einstellung liegt außerhalb des Bildes |
| Aushang für die Sprechstunde gestalten | Menü | ≤ 3 | 3 | 3 | 0 | 0 | 0 | 3 | 1101 px | ✓ · in der Gestaltung steht „Exportieren“ senkrecht, ein Buchstabe je Zeile |
| Aushang für die Sprechstunde gestalten | Kana | ≤ 3 | 4 | 2 | 2 | 0 | 17 | 3 | 331 px | über Ziel (+1) · Unterbrechung: Kana versteht Befehle sofort · Kana ohne Modell bietet zuerst den Chat-Modus Gestalten an, dann „Erstellen“ – nicht die Vorlage Aushang |

- **Frage im Chat stellen:** Start ist der Chat: ins Feld, tippen, Enter.
- **Brief in der TU-Vorlage:** Bis der Brief zum Ausfüllen offen ist (Absender, Empfänger …).
- **Dienstreiseantrag ausfüllen:** Bis Kana das offizielle Formular mit einem ausfüllt.
- **Interview transkribieren:** Bis zur Dateiauswahl für die Aufnahme.
- **Literatur suchen:** Thema eingeben und die Suche starten.
- **PDF schwärzen:** Bis zur Dateiauswahl im PDF-Werkzeugkasten (Werkzeug eingeschaltet).
- **Datei wiederfinden:** Ein Protokoll vom letzten Monat über die Suche in Dateien.
- **Mail beantworten:** Bis das Postfach offen ist (Werkzeug eingeschaltet).
- **Ruhigere Bewegungen einschalten:** Die Einstellung finden und einschalten.
- **Aushang für die Sprechstunde gestalten:** Bis die Gestaltung offen ist.
