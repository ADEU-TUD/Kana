# Prüfliste Barrierefreiheit am Gerät (APD-18)

Die automatischen Tests (`AccessibilityTest`, `UiChecksTest.textContrastInAllStyles`, `EditorFocusTest`) prüfen
Beschriftungen, Überschriften, Kontraste, Fokusreihenfolge und Tastenfallen. Was nur ein Mensch mit Screenreader
beurteilen kann, steht hier: einmal je Version mit größeren Änderungen an der Oberfläche durchgehen, Befunde als
APD-Paket in `docs/DESIGN-ARBEITSPLAN.md` eintragen.

## Vorbereitung

- **Windows**: NVDA (aktuelle Version), Sprachausgabe Deutsch, App im Fenster 1366 × 768 bei 150 %.
- **Android**: TalkBack an, Schriftgröße 200 %, *Animationen entfernen* einmal an und einmal aus.
- Einmal im Stil *Hoher Kontrast*, einmal im Stil *TU Dresden* (hell und dunkel).

## Durchgang je Bereich

Bereiche: Start, Chat, Kana, Erstellen (TU Vorlagen), Dokument, Folien, Gestalten, Whiteboard, Tabelle, Transkription,
Literatur, PDF, Mail & Kalender, Dateien, Einstellungen, Einrichtung.

| Prüfpunkt | NVDA (Windows) | TalkBack (Android) |
| --- | --- | --- |
| Titel des Bildschirms wird als Überschrift angesagt (NVDA: H springt dorthin) | ☐ | ☐ |
| Jeder Knopf sagt, was er tut (kein „Schaltfläche“ ohne Namen) | ☐ | ☐ |
| Schalter und Auswahl sagen ihren Zustand (an/aus, gewählt) | ☐ | ☐ |
| Hinweise, Fehler und Kanas Arbeitsschritte werden von selbst angesagt | ☐ | ☐ |
| Mit Tab (bzw. Wischen) in der Reihenfolge des Bildschirms durch alles, nichts doppelt | ☐ | ☐ |
| Fokus immer sichtbar (auch im dunklen Design und bei Hohem Kontrast) | ☐ | – |
| Dialoge: Fokus springt hinein, Esc schließt, danach steht der Fokus wieder am Auslöser | ☐ | ☐ |
| Editoren: aus dem Text mit F6 oder Alt+F10 in die Leiste, Esc zurück (keine Tastenfalle) | ☐ | – |
| „?“ öffnet die Hilfe zur Ansicht und wird vorgelesen (APD-19) | ☐ | ☐ |
| Laufende Arbeiten: Fortschritt und Fertig werden angesagt (APD-23) | ☐ | ☐ |
| Leere Zustände und Fehler: ein Satz und ein Knopf, beides erreichbar (APD-24) | ☐ | ☐ |
| Touch-Ziele mindestens 48 dp, nichts abgeschnitten bei 200 % Schrift | – | ☐ |

## Ergebnis festhalten

Datum, Version, Gerät, Screenreader-Version; je Befund Bereich, Schritt, was angesagt wurde und was erwartet war.
