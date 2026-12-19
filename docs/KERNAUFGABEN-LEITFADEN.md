# Kernaufgaben – Leitfaden für einen kleinen Test mit Kolleg:innen (APD-22)

Stand: 18.12.2026. Gehört zu **APD-22 Kernaufgaben messen** im `docs/DESIGN-ARBEITSPLAN.md`. Die gemessenen Wege
(Klicks, Tasten, Ansichten, Mausweg) kommen aus `KernaufgabenTest` (`desktop/build/apd22/kernaufgaben.md`); dieser Test
mit Menschen zeigt, **ob** sie die Wege finden und **wo** sie hängen bleiben. Beides zusammen steuert APD-23, APD-24 und
die Reihenfolge der offenen Pakete (A3).

Die Unterlagen bleiben privat (geplante Einreichung, doppelt blind): keine Namen, Rollen nur grob, Aufnahmen nur mit
Einwilligung und nur auf dem Dienstrechner.

## Rahmen

| | |
|---|---|
| Personen | 5 Kolleg:innen (nach Nielsen findet man damit die meisten großen Probleme): möglichst 1–2 aus der Lehre, 1 aus der Verwaltung/dem Sekretariat, 1 aus der Forschung, 1 Studentische Hilfskraft. Niemand, der an der App mitgebaut hat. |
| Dauer | 45 Minuten je Person: 5 Begrüßung, 5 Übung, 25 Aufgaben, 10 Fragebogen und Gespräch. |
| Gerät | Windows-PC mit 1366 × 768 bei 150 % (die Hauptplattform), Maus und Tastatur. Frisch eingerichtete App: Uni-Server-Schlüssel eingetragen, Einführung abgeschlossen, Werkzeuge *PDF-Werkzeugkasten* und *Mail & Kalender* eingeschaltet, Kana Befehle **nicht** geladen (wie nach der Installation). Im Ordner *Meine Dateien* liegt „Protokoll Institutsrat November“. |
| Rollen | Eine Person leitet (liest die Aufgaben vor, hilft nur nach Plan), eine protokolliert (Beobachtungsbogen). |
| Aufzeichnung | Bildschirm und Ton nur mit schriftlicher Einwilligung; sonst nur der Bogen. Kürzel P1 bis P5 statt Namen. |

## Ablauf

1. **Begrüßung** (vorlesen): „Wir testen die App, nicht Sie. Es gibt kein Falsch. Wenn etwas nicht klappt, liegt es an
   der App – genau das wollen wir finden. Bitte sagen Sie laut, was Sie denken: was Sie suchen, was Sie erwarten, was
   Sie überrascht. Ich darf während der Aufgaben wenig helfen; danach beantworte ich gern alles.“ Einwilligung
   unterschreiben lassen.
2. **Übung zum lauten Denken** (nicht gewertet): „Stellen Sie im Chat eine Frage zum Wetter morgen.“ Erinnern, wenn es
   still wird: „Was denken Sie gerade?“ – sonst nichts.
3. **Aufgaben** in der Reihenfolge unten, je auf einer Karte vorlesen und hinlegen. Startpunkt jeweils der Startbildschirm
   (Leitung stellt ihn zwischen den Aufgaben wieder her). Zeitgrenze 3 Minuten je Aufgabe.
4. Nach jeder Aufgabe die **Einzelfrage (SEQ)**: „Wie leicht oder schwer war diese Aufgabe?“ 1 = sehr schwer … 7 = sehr
   leicht.
5. Am Ende den **SUS-Fragebogen** (unten), dann das **Gespräch**.

### Hilfe nach Plan

Nur in dieser Reihenfolge und erst nach 60 Sekunden ohne Fortschritt: (1) „Was würden Sie als Nächstes versuchen?“
(2) „Gibt es eine andere Stelle, an der Sie suchen würden?“ (3) Hinweis auf den Bereich („Schauen Sie mal im Menü.“).
(4) Zeigen. Jede Hilfe auf dem Bogen notieren – die Aufgabe gilt dann als *mit Hilfe*.

## Aufgaben (Karten)

Die Karten nennen das **Ziel**, nie die Beschriftung in der App (nicht „Erstellen“, „TU Vorlagen“, „Strg+K“). Jede
Aufgabe hat ein Erfolgskriterium; die Zahl in Klammern ist das Ziel aus der Messung (Schritte = Klicks + Tasten + Scrollen).

| Nr. | Karte | Geschafft, wenn … |
|---|---|---|
| 1 | Sie möchten wissen, was ein Exzerpt ist. Fragen Sie die KI. | Die Frage ist abgeschickt (≤ 2). |
| 2 | Schreiben Sie einen Brief an das Prüfungsamt im Design der TU Dresden. Füllen Sie nur Absender und Empfänger aus. | Der Brief-Dialog mit Absender und Empfänger ist offen (≤ 4). |
| 3 | Sie fahren im März zu einer Tagung nach Halle. Beginnen Sie den Dienstreiseantrag. | Das offizielle Formular ist begonnen (≤ 4). |
| 4 | Sie haben ein Interview als Audiodatei aufgenommen. Lassen Sie es verschriftlichen. | Die Dateiauswahl der Transkription ist offen (≤ 3). |
| 5 | Suchen Sie Literatur zum Thema „Feedback in der Hochschullehre“. | Die Literatursuche läuft (≤ 4). |
| 6 | In einem PDF stehen Namen von Studierenden. Machen Sie die Namen unkenntlich, bevor Sie es weitergeben. | Die Dateiauswahl im PDF-Werkzeugkasten ist offen (≤ 4); Schwärzen gefunden, wenn ein PDF da ist. |
| 7 | Letzten Monat haben Sie das Protokoll des Institutsrats gespeichert. Finden Sie es wieder. | Die Datei ist in der Liste zu sehen (≤ 4). |
| 8 | Eine Kollegin hat Ihnen gemailt. Öffnen Sie Ihr Postfach in der App. | Mail & Kalender ist offen (≤ 4). |
| 9 | Kana, die Figur der App, bewegt sich Ihnen zu viel. Sorgen Sie dafür, dass sie ruhiger wird. | *Ruhigere Bewegungen* ist an (≤ 4). |
| 10 | Gestalten Sie einen Aushang für Ihre Sprechstunde. | Die Gestaltung „Aushang“ ist offen (≤ 3). |

## Beobachtungsbogen (je Person und Aufgabe)

| Feld | Eintrag |
|---|---|
| Erfolg | geschafft · mit Hilfe (Stufe 1–4) · nicht geschafft · abgebrochen |
| Zeit | Sekunden bis zum Erfolgskriterium |
| Weg | Menü · Strg+K · Kana · Suche · anderes (in Stichworten, z. B. „Mehr › Einstellungen › zurück › Erstellen“) |
| Umwege | Falsche Bereiche, die geöffnet wurden; Klicks ohne Wirkung |
| SEQ | 1–7 |
| Zitate | Wörtliche Sätze beim lauten Denken, v. a. Erwartungen („Ich dachte, das steht unter …“) |
| Problem | Kurz beschreiben, Schwere nach Nielsen: 0 kein Problem · 1 kosmetisch · 2 klein · 3 groß · 4 Katastrophe (verhindert die Aufgabe) |

## SUS-Fragebogen (System Usability Scale, deutsche Fassung)

Antworten von 1 = stimme überhaupt nicht zu bis 5 = stimme voll zu. Alle Fragen beantworten; bei Unsicherheit die
Mitte (3).

1. Ich denke, dass ich die App gerne häufig benutzen würde.
2. Ich fand die App unnötig komplex.
3. Ich fand die App einfach zu benutzen.
4. Ich glaube, ich würde die Hilfe einer technisch versierten Person benötigen, um die App benutzen zu können.
5. Ich fand, die verschiedenen Funktionen der App waren gut integriert.
6. Ich denke, die App enthielt zu viele Ungereimtheiten.
7. Ich kann mir vorstellen, dass die meisten Menschen den Umgang mit der App sehr schnell lernen.
8. Ich fand die App sehr umständlich zu nutzen.
9. Ich fühlte mich bei der Benutzung der App sehr sicher.
10. Ich musste eine Menge lernen, bevor ich mit der App arbeiten konnte.

**Auswertung:** Ungerade Fragen: Antwort − 1; gerade Fragen: 5 − Antwort; Summe × 2,5 = 0 bis 100. Orientierung:
um 68 durchschnittlich, ab 80 gut, unter 50 deutliche Probleme. Bei fünf Personen den Mittelwert und die Spanne
berichten, keine Prozentränge.

## Gespräch (5 Minuten)

- Was war am schwierigsten? Was hat Sie überrascht?
- Wo haben Sie zuerst gesucht, wenn Sie etwas nicht gefunden haben?
- Haben Sie Kana oder Strg+K bemerkt? Hätten Sie sie benutzt? Warum (nicht)?
- Was würden Sie als Erstes ändern?

## Auswertung und Folgen

1. **Je Aufgabe**: Erfolgsquote (ohne Hilfe), mittlere Zeit, SEQ-Mittelwert, häufigste Wege. Neben die gemessenen Wege
   aus `kernaufgaben.md` legen: Wo brauchen Menschen deutlich mehr Schritte als der kürzeste Weg, wo finden sie den
   kürzesten gar nicht?
2. **Probleme** sammeln, gleiche zusammenfassen, je Problem: Anzahl Personen × Schwere. Probleme ab Schwere 3 oder bei
   mindestens 2 Personen kommen in den Design-Arbeitsplan.
3. **SUS** als eine Zahl für den Stand; nach APD-23/24 mit denselben Aufgaben wiederholen (andere Personen).
4. **Zuordnung**: Hänger bei laufenden Arbeiten (Transkription, Downloads, Kana Befehle laden) → **APD-23**; leere
   Zustände, Fehlermeldungen ohne nächsten Schritt (z. B. ohne Schlüssel/Modell) → **APD-24**; Wege und Suche (Strg+K,
   Kana, Menü) → neues Paket im Design-Arbeitsplan; alles, was ein offenes Paket des allgemeinen Arbeitsplans betrifft,
   zieht dieses Paket nach vorn (**A3**).
