# Kernaufgaben – Messungen (APD-22)

Erzeugt von `KernaufgabenTest` (`./gradlew -p desktop test --tests '*KernaufgabenTest'`, Ergebnis in `desktop/build/apd22/`). Nach jedem Paket, das Wege ändert (APD-25, APD-26 …), eine neue Messung oben anfügen. Leitfaden für den Test mit Kolleg:innen: `docs/KERNAUFGABEN-LEITFADEN.md`.

## 19.12.2026 – nach APD-25 und APD-26 (1.0.85)

Gleiche Aufgaben, Wege und Ziele wie in der Ausgangslage; die Wege folgen der geänderten Bedienung (kein Scrollen mehr,
kein Vorschau-Dialog, Strg+K und Kana treffen direkt). **25 von 25 Wegen kommen an, alle 25 im Ziel** (vorher 22 und
12). Zusammen 71 statt 99 Schritte, 40 statt 56 Klicks, 0 statt 12 Scrollen, 0 statt 5 Schritte ohne Wirkung, 0 statt
13 Unterbrechungen, Mausweg 8 672 statt 12 690 px. Je Weg: Menü 32 statt 45 Schritte (10 statt 5 im Ziel), Strg+K 17 statt
25 (7 statt 1, vorher kamen 3 nicht an), Kana 22 statt 29 (8 statt 6). Die Befunde 1–4 der Ausgangslage sind behoben und
im Test gestrichen; Befund 5 (Fehlerkarte ohne Schlüssel) ist mit APD-24 behoben (20.12.2026: Hauptknopf *Schlüssel eintragen*, daneben *Modelle auf diesem Gerät*).

**Vorher/Nachher**

| Aufgabe | Weg | Ziel | Schritte vorher | Schritte nachher | Klicks vorher → nachher | Scrollen vorher → nachher |
|---|---|---:|---:|---:|---:|---:|
| Frage im Chat stellen | Menü | ≤ 2 | 2 | 2 | 1 → 1 | 0 → 0 |
| Brief in der TU-Vorlage | Menü | ≤ 4 | 7 | 4 | 5 → 4 | 2 → 0 |
| Brief in der TU-Vorlage | Strg+K | ≤ 4 | 2 ✗ | 2 | 0 → 0 | 0 → 0 |
| Brief in der TU-Vorlage | Kana | ≤ 4 | 3 | 3 | 1 → 1 | 0 → 0 |
| Dienstreiseantrag ausfüllen | Menü | ≤ 4 | 7 | 4 | 5 → 4 | 2 → 0 |
| Dienstreiseantrag ausfüllen | Strg+K | ≤ 4 | 4 | 2 | 2 → 0 | 0 → 0 |
| Dienstreiseantrag ausfüllen | Kana | ≤ 4 | 3 | 3 | 1 → 1 | 0 → 0 |
| Interview transkribieren | Menü | ≤ 3 | 3 | 3 | 3 → 3 | 0 → 0 |
| Interview transkribieren | Strg+K | ≤ 3 | 5 | 3 | 3 → 1 | 0 → 0 |
| Interview transkribieren | Kana | ≤ 3 | 3 | 3 | 1 → 1 | 0 → 0 |
| Literatur suchen | Menü | ≤ 4 | 5 | 4 | 4 → 4 | 1 → 0 |
| Literatur suchen | Kana | ≤ 4 | 6 | 3 | 3 → 1 | 1 → 0 |
| PDF schwärzen | Menü | ≤ 4 | 5 | 3 | 4 → 3 | 1 → 0 |
| PDF schwärzen | Strg+K | ≤ 4 | 5 | 3 | 3 → 1 | 0 → 0 |
| PDF schwärzen | Kana | ≤ 4 | 3 | 3 | 1 → 1 | 0 → 0 |
| Datei wiederfinden | Menü | ≤ 4 | 3 | 3 | 3 → 3 | 0 → 0 |
| Datei wiederfinden | Strg+K | ≤ 4 | 2 ✗ | 2 | 0 → 0 | 0 → 0 |
| Mail beantworten | Menü | ≤ 4 | 4 | 2 | 3 → 2 | 1 → 0 |
| Mail beantworten | Strg+K | ≤ 4 | 2 ✗ | 2 | 0 → 0 | 0 → 0 |
| Mail beantworten | Kana | ≤ 4 | 3 | 2 | 1 → 0 | 0 → 0 |
| Ruhigere Bewegungen einschalten | Menü | ≤ 4 | 6 | 4 | 4 → 4 | 2 → 0 |
| Ruhigere Bewegungen einschalten | Strg+K | ≤ 4 | 5 | 3 | 2 → 1 | 1 → 0 |
| Ruhigere Bewegungen einschalten | Kana | ≤ 4 | 4 | 3 | 1 → 1 | 1 → 0 |
| Aushang für die Sprechstunde gestalten | Menü | ≤ 3 | 3 | 3 | 3 → 3 | 0 → 0 |
| Aushang für die Sprechstunde gestalten | Kana | ≤ 3 | 4 | 2 | 2 → 0 | 0 → 0 |

**Messung nachher** (`build/apd22/kernaufgaben.md`)

| Aufgabe | Weg | Ziel | Schritte | Klicks | Tasten | Scrollen | Getippt | Ansichten | Mausweg | Befund |
|---|---|---:|---:|---:|---:|---:|---:|---:|---:|---|
| Frage im Chat stellen | Menü | ≤ 2 | 2 | 1 | 1 | 0 | 20 | 1 | 0 px | ✓ |
| Brief in der TU-Vorlage | Menü | ≤ 4 | 4 | 4 | 0 | 0 | 5 | 4 | 845 px | ✓ |
| Brief in der TU-Vorlage | Strg+K | ≤ 4 | 2 | 0 | 2 | 0 | 5 | 1 | 0 px | ✓ |
| Brief in der TU-Vorlage | Kana | ≤ 4 | 3 | 1 | 2 | 0 | 15 | 1 | 0 px | ✓ |
| Dienstreiseantrag ausfüllen | Menü | ≤ 4 | 4 | 4 | 0 | 0 | 11 | 4 | 880 px | ✓ |
| Dienstreiseantrag ausfüllen | Strg+K | ≤ 4 | 2 | 0 | 2 | 0 | 11 | 1 | 0 px | ✓ |
| Dienstreiseantrag ausfüllen | Kana | ≤ 4 | 3 | 1 | 2 | 0 | 17 | 1 | 0 px | ✓ |
| Interview transkribieren | Menü | ≤ 3 | 3 | 3 | 0 | 0 | 0 | 1 | 771 px | ✓ |
| Interview transkribieren | Strg+K | ≤ 3 | 3 | 1 | 2 | 0 | 14 | 1 | 0 px | ✓ |
| Interview transkribieren | Kana | ≤ 3 | 3 | 1 | 2 | 0 | 24 | 1 | 0 px | ✓ |
| Literatur suchen | Menü | ≤ 4 | 4 | 4 | 0 | 0 | 30 | 2 | 1011 px | ✓ |
| Literatur suchen | Kana | ≤ 4 | 3 | 1 | 2 | 0 | 50 | 2 | 0 px | ✓ |
| PDF schwärzen | Menü | ≤ 4 | 3 | 3 | 0 | 0 | 0 | 1 | 961 px | ✓ |
| PDF schwärzen | Strg+K | ≤ 4 | 3 | 1 | 2 | 0 | 9 | 1 | 0 px | ✓ |
| PDF schwärzen | Kana | ≤ 4 | 3 | 1 | 2 | 0 | 13 | 1 | 0 px | ✓ |
| Datei wiederfinden | Menü | ≤ 4 | 3 | 3 | 0 | 0 | 9 | 2 | 1105 px | ✓ |
| Datei wiederfinden | Strg+K | ≤ 4 | 2 | 0 | 2 | 0 | 22 | 2 | 0 px | ✓ |
| Mail beantworten | Menü | ≤ 4 | 2 | 2 | 0 | 0 | 0 | 1 | 491 px | ✓ |
| Mail beantworten | Strg+K | ≤ 4 | 2 | 0 | 2 | 0 | 8 | 1 | 0 px | ✓ |
| Mail beantworten | Kana | ≤ 4 | 2 | 0 | 2 | 0 | 16 | 1 | 0 px | ✓ |
| Ruhigere Bewegungen einschalten | Menü | ≤ 4 | 4 | 4 | 0 | 0 | 5 | 2 | 1434 px | ✓ |
| Ruhigere Bewegungen einschalten | Strg+K | ≤ 4 | 3 | 1 | 2 | 0 | 19 | 2 | 0 px | ✓ |
| Ruhigere Bewegungen einschalten | Kana | ≤ 4 | 3 | 1 | 2 | 0 | 19 | 2 | 0 px | ✓ |
| Aushang für die Sprechstunde gestalten | Menü | ≤ 3 | 3 | 3 | 0 | 0 | 0 | 3 | 1174 px | ✓ |
| Aushang für die Sprechstunde gestalten | Kana | ≤ 3 | 2 | 0 | 2 | 0 | 17 | 2 | 0 px | ✓ |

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
