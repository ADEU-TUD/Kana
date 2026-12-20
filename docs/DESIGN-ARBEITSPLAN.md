# Design-Arbeitsplan Kana (bis 1.0.77 „Lora“, APD)

Stand: 20.12.2026 (**APD-17b** erledigt: Videoeditor übersichtlich – Leiste links, leeres Projekt, Zeitleiste, Mehrkamera; damit sind alle Pakete unter *Jetzt* fertig) · 20.12.2026 (**APD-16** erledigt: Folien, Gestalten, Whiteboard im selben Rahmen) · 20.12.2026 (**APD-15**, **APD-18**, **APD-19**, **APD-20**, **APD-23** und **APD-24** erledigt, 1.0.86) · 19.12.2026 (**APD-25** und **APD-26** erledigt, Kernaufgaben neu gemessen: 25 von 25 Wegen am Ziel und im Ziel) · 18.12.2026 (APD-22 gemessen, neu: **APD-25 Strg+K und Kana finden alles**, **APD-26 Platz bei 1366 × 768**) · 17.12.2026 (neu: **Bedienbarkeit, Barrierefreiheit und Bewegung**, APD-20 bis APD-24, APD-18 und APD-19 nach *Jetzt*; Wunsch des Hauptnutzers: Vorschläge A1 bis A8 und B1 bis B4 vollständig, in dieser Reihenfolge) · 14.11.2026 (neu aus der Werkzeug-Analyse: **APD-18 Barrierefreiheit der App**, **APD-19 Hilfe zur aktuellen Ansicht** unter *Später*) · 14.11.2026 (neu: **Editoren wie Google Docs und Word** – APD-15 Dokument-Editor, APD-16 Folien/Gestalten/Whiteboard,
APD-17 Videoeditor; Wunsch des Hauptnutzers, nur die Editoren; die Funktionen dazu stehen im allgemeinen Arbeitsplan als
AP-125 bis AP-130) · 13.11.2026 (APD-01 Review durchgeführt; die Pakete APD-02 bis APD-14 daraus wurden verworfen, ihre
Nummern bleiben unbenutzt) · Lebendes Dokument: Status hier pflegen,
erledigte Pakete abhaken und in der README beschreiben.

**Was hier steht**: alle Arbeitspakete zu **Aussehen, Bedienbarkeit und Nutzerfreundlichkeit** der App – Oberfläche,
Interaktion, Texte auf dem Bildschirm, Barrierefreiheit. Sie heißen **APD-xx** (*Arbeitspaket Design*). Neue Funktionen
bleiben im allgemeinen Arbeitsplan [`ARBEITSPLAN.md`](ARBEITSPLAN.md) (AP-xx).

**Wenn der Hauptnutzer vom „Design-Arbeitsplan“ spricht** („arbeite Pakete aus dem Design-Arbeitsplan ab“, „APD-…“),
ist **diese Datei** gemeint. Als Nächstes kommt das erste offene Paket unter *Jetzt*. Neue Design-Pakete bekommen die
nächste freie APD-Nummer und werden nur hier eingetragen.

**So ist der Plan aufgebaut** (wie der allgemeine Arbeitsplan)

- **Jetzt** – in fester Reihenfolge; ist ein Paket fertig, rückt das nächste nach.
- **Danach** – rückt nach „Jetzt“ auf, sobald dort Platz ist.
- **Später** – gewollt, aber erst nach „Jetzt“ und „Danach“.
- **Ideen** – ohne Auftrag, je eine Zeile.
- **Erledigt** – Kurzfassung mit Datum und Version.

**Legende**: Größe S (bis 1 Tag) · M (einige Tage) · L (1–2 Wochen) · XL (mehrere Wochen, in Stufen teilen) ·
Status ☐ offen · ◐ in Arbeit · ☑ erledigt · Plattform A = Android, W = Windows, D = nur Desktop, beide wenn nicht
angegeben · Schweregrad eines Befunds: **hoch** (stört oder verwirrt im Alltag, Fehler, unlesbar), **mittel** (umständlich,
uneinheitlich, wirkt unfertig), **gering** (Feinschliff).

---

## Grundsätze (Design)

| Thema | Entscheidung |
| --- | --- |
| Anspruch | **Es muss super aussehen und gut bedienbar sein** (Hauptnutzer, 13.11.2026). Die App sieht **seriös und modern** aus – klar, aufgeräumt, hochwertig, passend für Forschung, Lehre und Verwaltung an der TU Dresden. „Geht so“ reicht nicht: Viele Bereiche wirken noch **unübersichtlich oder langweilig** – genau das wird gesucht und behoben. Kein Effekt um seiner selbst willen. |
| Ein Gesamtprodukt | Ein **rundes Gesamtprodukt mit einheitlichem Stil**: dieselbe Formensprache (Ecken, Karten, Schatten, Abstände), dieselbe Bildsprache (Symbole, Illustrationen), dieselben Muster für Seitenköpfe, Listen, Karten, leere Zustände und Hinweise – in jedem Bereich, vom Chat bis zum Videoeditor. Wer einen Bereich kennt, kennt alle. |
| Kana als Maßstab | Kana wurde mit AP-122 neu gezeichnet (Volumen, weiches Licht, lebendige Bewegung). **Die Figur selbst ist bewusst poppig und soll es bleiben.** Die Oberfläche wird auf **dasselbe Qualitätsniveau** gehoben, soll aber **nicht so aussehen wie Kana**: kein Comic- oder Pop-Stil für die App, sondern eine ruhige, seriöse, moderne Oberfläche, vor der Kana als farbige Figur zur Geltung kommt. Kana erscheint dort, wo sie hilft (Einrichtung, leere Zustände, Erfolg, Hilfe), und nicht überall. |
| **TU Dresden: Corporate Design unveränderlich** | Die **Vorlagen im Corporate Design der TU Dresden sind zu jeder Zeit unveränderlich** und gehören nicht zum Design-Arbeitsplan: was die App im TUD-Stil **erzeugt** – TU Vorlagen, Briefe mit Anschriftfeld, Dokumente, Folien, Poster und Designs im Stil „TU Dresden“ –, mit Farben, Hausschrift Noto Sans, Logo, Satzspiegel und Aufbau aus dem offiziellen CD-Paket. Im Code: `docs/TudBrand.kt`, `DocStyle.TUD` in `docs/DocTheme.kt`, `creative/TudAssets.kt`, die eingebauten Vorlagen (`data/BuiltInTemplates.kt`), Logos und Schrift in `resources/tud/`. **Veränderbar** ist nur die App drumherum: die Oberfläche, mit der man Vorlagen auswählt, bearbeitet und erstellt (Listen, Editoren, Leisten, Dialoge, Vorschauen). Der App-Stil „TU Dresden“ (`AppStyle.TUD`) darf als Oberfläche verbessert werden, nimmt die CD-Farben aber unverändert. Ein Design-Paket, das eine dieser Vorlagen oder ihre Ausgabe ändern würde, ist falsch geschnitten. |
| Priorität | **Nutzerfreundlichkeit vor Schmuck.** Eine Änderung zählt, wenn etwas schneller gefunden, klarer verstanden oder mit weniger Schritten erledigt wird; Verschönerung folgt daraus. |
| Ein Baukasten | Bildschirme bauen aus gemeinsamen Bausteinen: `ui/Controls.kt` (Knöpfe, Symbol-Knöpfe mit Tooltip, Felder, Schalter, Menüs), `ui/Dialogs.kt` (Dialoge mit Hauptknopf, Enter/Esc), `ui/NoticeBar.kt` (Hinweise), `ui/Scrollbars.kt` (Bildlaufleisten), `ui/Design.kt` (Karten, Gruppenüberschriften, Marken, Segmente), `ui/Theme.kt` (`ChatLook` je Stil), `ui/Chips.kt`, `ui/TextI18n.kt`. Fehlt ein Baustein, kommt er dorthin – keine Einzellösung in einem Bildschirm. |
| Alle Stile | Jede Änderung gilt für alle 8 Stile (ADEU, TU Dresden, Office, Hoher Kontrast, Claude, Material You, ChatGPT, Gemini), hell und dunkel; Hoher Kontrast bleibt WCAG AAA, sonst mindestens AA (Text 4,5 : 1, Bedienelemente 3 : 1). |
| Plattformen | Windows-PC ist die Hauptplattform (1366 × 768 bei 150 % muss gehen); Android zieht mit (schmale Bildschirme, große Schrift, Touch). |
| Wege bleiben | Keine Einfach-/Expertenansicht (Grundsatz *Übersichtlichkeit* im allgemeinen Arbeitsplan). Strg+K, Kanas Orte (Spots) und Leuchtrahmen (AP-41) finden alles weiter; Tests dafür bleiben grün. |
| Kana | Animationen respektieren *Ruhigere Bewegungen*; Kana bleibt seriös (Grundsatz *Kana*). |
| Sprache | Klartext aus Sicht der Nutzer:innen, einheitliche Begriffe; jede neue Beschriftung auch in `i18n/en.tsv`. |
| Freigabe | Jede Stufe zeigt **Vorher/Nachher-Bilder** aus Tests (Muster: `ui/ControlsLookTest`, `ui/BedienungReviewTest`; „vorher“ auf dem Stand von `main` in einem eigenen Arbeitsverzeichnis rendern) auf einer Vergleichsseite (Artefakt). Erst nach der Freigabe des Hauptnutzers PR und Merge. |

## Prüfmaßstab

Gilt als Abnahme jedes Pakets. Je Bildschirm:

1. **Orientierung** – Wo bin ich, was ist das Wichtigste hier, wie komme ich zurück? Seitenkopf, Titel, Hauptaktion.
2. **Hierarchie** – Eine klare Hauptaktion; Nebenaktionen zurückhaltend; Wichtiges oben; nichts Gleichrangiges, was
   nicht gleich wichtig ist.
3. **Konsistenz** – Gleiche Dinge sehen gleich aus und heißen gleich (Karten, Listenzeilen, Kopfzeilen, Abstände,
   Symbole, Begriffe) – über alle Bereiche.
4. **Typografie und Raum** – Feste Schriftgrößen-Skala, lesbare Zeilenlänge, Abstände aus einer Skala, keine
   gequetschten oder verlorenen Bereiche.
5. **Farbe und Kontrast** – Akzent nur für Handlung und Auswahl, Zustandsfarben (Fehler, Warnung, Erfolg) einheitlich,
   Kontrast nach WCAG, dunkles Design gleichwertig.
6. **Zustände** – Leer, Laden, Fehler, Erfolg, nichts gefunden, offline: jeweils ein Satz, was los ist, und der nächste
   Schritt als Knopf.
7. **Rückmeldung und Interaktion** – Hover, Fokus, Drücken sichtbar; Tooltips; Rückgängig statt Nachfrage, wo möglich;
   Tastatur (Tab-Reihenfolge, Kürzel sichtbar, Enter/Esc); Rechtsklick; Ziehen und Ablegen.
8. **Formulare und Eingaben** – Beschriftung, Vorbelegung, Fehler direkt am Feld, Pflichtfelder erkennbar, Einheiten,
   Auswahl statt Freitext, wo sinnvoll.
9. **Texte** – Klartext statt Technik, kurz, aktiv, einheitliche Begriffe, keine doppelten oder mehrdeutigen
   Beschriftungen.
10. **Platz und Größen** – 1366 × 768 bei 150 %, breite Fenster (Lesebreite), Handy, große Schrift (bis 200 %): kein
    Abschneiden, kein ungewollter Umbruch, nichts außerhalb des Bildschirms.
11. **Barrierefreiheit** – Screenreader-Beschriftungen, Überschriften, Fokus sichtbar, nicht nur Farbe als Information,
    Touch-Ziele mindestens 48 dp (Android).
12. **Eindruck** – Wirkt der Bildschirm seriös, modern, hochwertig und fertig? Ist er **übersichtlich** (Gruppierung,
    wenig gleichzeitig, klarer Einstieg) oder überladen? Ist er **ansprechend** oder **langweilig** (graue Listen,
    Textwüsten, keine visuellen Anker, alles gleich laut)? Passt er zum Rest der App, und steht Kana davor gut da (ohne dass die App selbst poppig wird)? Was würde eine
    Designerin als Erstes ändern?

---


---

## Übersicht

| Abschnitt | Pakete |
| --- | --- |
| **Jetzt** (17.12.2026, Bedienbarkeit und Bewegung) | **APD-18 Barrierefreiheit (vorgezogen) ☑** · **APD-20 Bewegung aus einem Guss ☑** · **APD-21 Kanas Bewegungen aus dem Design-Prototyp ☑** · **APD-22 Kernaufgaben messen ☑** · **APD-25 Strg+K und Kana finden alles ☑** · **APD-26 Platz bei 1366 × 768 ☑** · **APD-19 Hilfe zur aktuellen Ansicht (vorgezogen) ☑** · **APD-23 Eine Stelle für laufende Arbeiten ☑** · **APD-24 Leere Zustände und Fehler einheitlich ☑** |
| **Jetzt** (14.11.2026, Editoren) | ~~APD-17a Videoeditor: Richtung wählen~~ ☑ („A mit B“) · **APD-15 Dokument-Editor aufgeräumt wie Google Docs ☑** · **APD-16 Folien, Gestalten, Whiteboard im selben Rahmen ☑** · **APD-17b Videoeditor übersichtlich ☑** |
| **Später** (14.11.2026, Werkzeug-Analyse) | APD-18 und APD-19 seit 17.12.2026 unter *Jetzt* |
| **Erledigt** | APD-01 Umfassendes UI-Review (13.11.2026; Pakete daraus verworfen) · Grundlage: AP-123 *Bedienelemente aus einem Guss* (allgemeiner Arbeitsplan, 1.0.71) |

---

## Jetzt

**Bedienbarkeit, Barrierefreiheit und Bewegung (Wunsch Hauptnutzer 17.12.2026)**: „Bedienbarkeit und Steigerung der
Effizienz, Verbesserung der Nutzbarkeit“ und „Animationen aus den anderen Design- und Animations-Repos, die sinnvoll
sind; die aus dem Unitool sind schon älter“. Grundlage ist die Vorschlagsliste vom 17.12.2026 (Claude Doc
„Kana-Uni-App: Vorschläge zu Bedienbarkeit und Animationen“); gewählt: **A1 bis A8 und B1 bis B4 vollständig**, in
dieser Reihenfolge, Bewegungen aber erst nach Freigabe anhand einer HTML-Vorschau (Hauptnutzer, 17.12.2026): APD-18 (A1, A2) → APD-20 (B1) und APD-21 (B2 bis B4) nach Freigabe → APD-22 (A4) → danach A3 (offene Pakete des
allgemeinen Arbeitsplans abschließen), APD-19 (A5), die Editor-Pakete unten (A6), APD-23 (A7), APD-24 (A8).
Aus `thepytales/Animationski` wird nichts übernommen (sächsischer Schulstoff für DokoWa), nur die Regeln für Kanas
Auftritt (Hinsehen, Handeln, Wirkung, Reaktion; nicht zittern; ernste Anlässe ruhig). Tanzen, Pirouette, Jubel mit
Funken und die Abschluss-Feier aus `ADEU-TUD/Design_Lehr_Lerntool` passen nicht zur Uni-App. Wegen der geplanten
Einreichung (doppelt blind) bleiben Vergleichsseiten und Unterlagen privat.

### APD-20 ☑ Bewegung aus einem Guss · S–M (Vorschläge A2, B1)
**Befund**: Die Oberfläche bewegt sich uneinheitlich (gut 50 einzelne `tween`/`spring` mit Dauern zwischen 120 und
950 ms, kein gemeinsamer Baustein); die Systemeinstellung „Animationen reduzieren“ (Windows, Android, macOS) beachtet
die App nicht, nur ihren eigenen Schalter *Ruhigere Bewegungen*.
**Ziel**: `ui/Motion.kt` mit festen Dauern (140, 220, 340, 420 ms) und einer Kurve aus dem Design-Prototyp
(`werkzeuge/runde11_bewegung.css`: `cubic-bezier(.2,.8,.2,1)`, ohne die federnden Kurven); Übergänge für Seite, Menü,
Karte, Liste (gestaffelt), Seitenleiste, Blatt, Schritt; ein kurzer Ring, wenn der Leuchtrahmen erscheint (dk11-puls).
`ui/MotionPlatform.kt` je Plattform liest die Systemeinstellung; ist sie oder *Ruhigere Bewegungen* an, gleitet und
wächst nichts mehr, Inhalte blenden nur kurz über, nichts pulsiert (WCAG 2.3.3).
**Fertig, wenn**: alle bisherigen Übergänge über `Motion` laufen, die Systemeinstellung wirkt ohne Neustart,
`MotionTest` grün, Filmstreifen vorher/nachher (`MotionLookTest`, `build/apd20/`) auf der Vergleichsseite.
◐ *17.12.2026, Stufe 1*: `ui/Motion.kt`, `ui/MotionPlatform.kt` (Android: `ANIMATOR_DURATION_SCALE`; Windows:
`SPI_GETCLIENTAREAANIMATION`; macOS: `reduceMotion`; GNOME: `enable-animations`); umgestellt: Seitenwechsel (Android
`NavHost`, PC `appearOn`), Kanas Bereich und Blatt, Touren, Hinweise beim Tippen, KI-Hinweis, Browser, Seitenleiste,
Einrichtung (vor und zurück), Kanas Arbeitskarte, Vorschläge „Das passt hier“ (gestaffelt), Leuchtrahmen (Ring,
Puls nur ohne reduzierte Bewegung). *Ruhigere Bewegungen* erklärt, dass sie sich mit dem System einschaltet.
**Freigegeben (18.12.2026)**: Der Hauptnutzer hat die Bewegungen anhand der HTML-Vorschau
(`kana-bewegungen-vorschau.html` in den Projektdateien) freigegeben („die neuen Bewegungen gehen klar“). Der Code von
Stufe 1 (Commit 1991669) kommt damit zurück; die Systemeinstellung kam schon mit APD-18 (#109). Getestet wird über den
PR-Check auf GitHub (in der Cloud ist Google Maven gesperrt).
☑ *20.12.2026 (1.0.86)*: Die übrigen Übergänge laufen über `Motion`: neue Bausteine `Motion.hover()`, `press()`,
`fade()`, `ring()` und `rememberPulse`/`rememberCycle` (stehen bei reduzierter Bewegung still); umgestellt: Kanas
Chat, Ziehleiste der Seitenleisten, Druckgefühl der Knöpfe, „Denkt nach“ im Chat, Schreibmarke im Dokument, Kanas
Tipp-Punkte, Leuchtrahmen, Startanimation des Logos (entfällt bei reduzierter Bewegung). `MotionTest` prüft im Quelltext,
dass außer den Figuren (Kana, Logo, Folien, Sprachmodus) kein `tween`/`infiniteRepeatable` mehr am Baustein vorbeigeht,
und dass Pulse bei reduzierter Bewegung stillstehen. Die Systemeinstellung wirkt ohne Neustart (PC fragt regelmäßig,
Android über einen `ContentObserver`).

### APD-21 ☑ Kanas Bewegungen aus dem Design-Prototyp · M–L (Vorschläge B2 bis B4)
Aus `ADEU-TUD/Design_Lehr_Lerntool` (`animationen/README.md`, Runde 11 bis 11d) in `ui/LoraFigure.kt` nachbauen, nicht
als Lottie (Kotlin 2.0.21 und JediTerm-Schalter, siehe `CLAUDE.md`; Kana in der App hat Gegenstände und Blick):
- **Ruhelagen und Anschlüsse** statt Überblenden: steht, schwebt, zeigt, trägt, döst; jede Bewegung beginnt und endet
  in einer Ruhelage, nie zwei halbe Figuren übereinander; Zwischenspiele im Stehen (Blinzeln, Umschauen, Gewicht,
  Wippen).
- **Gesten für Anlässe**: `lauschen` (Diktat, Sprachmodus), `ausschau` (Literatur- und Dateisuche), `schulterzucken`
  (nichts gefunden), `stutzen` (Fehler, Prüfung findet etwas), `idee` (Vorschlag), `nicken` (erledigt), `hinweisen`,
  `zeigen`/`tippen` (Touren, Leuchtrahmen), `sprechen-erklaeren` (Sprechblase); ersetzen NOD, SHRUG, SCRATCH, POINT.
- **Einnicken, Dösen, Aufwachen** mit den Regeln aus Runde 11d (nur am Platz, erste Eingabe weckt, vor jeder Arbeit
  wacht sie auf, Blick folgt der Maus nicht, kleine z zeichnet die App); ersetzt SLEEP.
**Fertig, wenn**: `LoraFigureTest` grün, Filmstreifen jeder neuen Bewegung vorher/nachher, *Ruhigere Bewegungen* lässt
nur ruhige Gesten zu.
◐ *18.12.2026, Stufe 1* (freigegeben anhand der HTML-Vorschau `kana-bewegungen-vorschau.html`, die zugleich der
Vorher/Nachher-Vergleich ist): `ui/LoraGestures.kt` mit Schlüsselbildern und Kurven wie in `bewegungen.js`
(`track`, `Steps`, `springs` für Sprünge). Neu gezeichnet: IDLE (Stehen mit Blinzeln, Umschauen, Gewicht, Wippen),
NOD (nicken), SHRUG (schulterzucken), SCRATCH (stutzen), POINT (hinweisen), EUREKA (idee, die Glühbirne geht mit dem
Stern an und aus), STRETCH (strecken), SLEEP (dösen); neue Aktionen LISTEN (lauschen, Sprachmodus), LOOKOUT
(ausschau, Literatur- und Dateisuche), EXPLAIN (sprechen-erklaeren und sprechen-ueberlegt, nach jeder Antwort im
Bereich von Kana), DOZE_OFF (einnicken) und WAKE (aufwachen). Die Gesten beginnen und enden im Stehen und dauern die
Geste plus ganze Atemzüge; läuft eine zu Ende, schließt die nächste ohne Überblenden an (`SEAMLESS_ACTIONS`,
`LoraFrame.joined`). `LoraDirector.play` nimmt Ketten (Antwort: Reaktion, dann Sprechen); vor dem Schlafen nickt sie
ein, vor allem anderen wacht sie auf, Aufwachen wird nie abgeschnitten; ein Tipp auf die schlafende Kana der
Startseite: aufwachen und strecken. Die Gesten springen kaum und sind alle „ruhig“ (*Ruhigere Bewegungen* lässt sie
zu). Offen für Stufe 2: Ruhelagen in der Luft (schwebt, zeigt, trägt) beim Flug zu einer Stelle, `zeigen`/`tippen`
für Touren und Leuchtrahmen.
☑ *18.12.2026, Stufe 2*: **Ruhelagen in der Luft** (`LoraRest`: steht, schwebt, zeigt, trägt, döst) mit den Bewegungen
aus Runde 11 des Design-Kits: HOVER (schweben), POINTING (zeigen, mit tippen und zeigen-blick als Zwischenspielen),
CARRY (tragen) und die Wege TAKE_OFF (losfliegen), FLIGHT (flug), FLY_HOME (heimfliegen), FLY_TO_POINT (hin-zeigen),
POINT_ON/POINT_OFF (zeigen-an/-ab), TAP (tippen), GRAB (greifen), BRING (bringen). Jede Bewegung beginnt in der
Ruhelage, in der die vorige endet: `LoraDirector` setzt fehlende Zwischenschritte selbst davor (`bridge`, damit auch
die Regeln zum Einnicken und Aufwachen); in der Luft nickt Kana nicht ein; die Wege werden nie abgeschnitten.
**Leuchtrahmen und Touren** (`ui/LoraFlight`): Kana fliegt in einem Zug neben die Stelle, die Hand am Rahmen (links
davon, am linken Rand von rechts), tippt zweimal darauf – der Rahmen antwortet jedes Mal mit einem kleinen Ring
(`Spotlight.tap`) –, zeigt, solange er leuchtet (mit Tippen und einem Blick zu dir), nimmt den Arm zurück und fliegt
heim in ihren Bereich; beim nächsten Tour-Schritt fliegt sie von dort weiter (zeigen-ab, flug, zeigen-an). Eine
**Frage an den Chat** nimmt sie mit beiden Händen und trägt sie als Kärtchen über dem Kopf zum Eingabefeld. Solange sie
unterwegs ist, bleibt ihr Platz im Bereich leer (eine Kana zur Zeit), in der Luft hat sie keinen Schatten.
*Ruhigere Bewegungen*/System: kein Flug, sie blendet neben der Stelle ein und aus. Tests: `LoraFigureTest` (Ruhelagen,
Brücken, Wege, Hand am Rahmen, jede Bewegung im Bild), `KanaFlightLookTest` (Szenen und Vorher-Vergleich unter
`build/apd21/`, mit `KANA_FILM=1` als Einzelbilder für Videos).

### APD-22 ☑ Kernaufgaben messen · M (Vorschlag A4)
8 bis 10 typische Aufgaben (Brief in TU-Vorlage, Formular ausfüllen, Interview transkribieren, Literatur suchen und
exzerpieren, Mail beantworten, PDF schwärzen …) als UI-Tests: Klicks, Tastendrücke und Wege messen, Ziel je Aufgabe;
dazu ein Leitfaden für einen kleinen Test mit Kolleg:innen (lautes Denken, SUS). Ergebnis steuert APD-23, APD-24 und
die Reihenfolge der offenen Pakete (A3).

☑ 18.12.2026: `KernaufgabenTest` startet die ganze App im Fenster der Hauptplattform (1366 × 768 bei 150 %), wie nach
der Installation (Einführung fertig, Kana Befehle nicht geladen, PDF und Mail eingeschaltet, wo die Aufgabe sie
braucht), und klickt **10 Aufgaben** auf bis zu drei Wegen durch: über das **Menü**, über **Strg+K** und über **Kana**
(Strg+L). Gezählt werden Klicks, Tasten (Kürzel, Enter), Scrollen, getippte Zeichen (getrennt), Ansichten und der
Mausweg; dazu automatisch Schritte **ohne Wirkung** und **Unterbrechungen** (Dialoge, die sich dazwischenschieben).
Jede Aufgabe hat ein Ziel (Schritte); Ergebnis in `build/apd22/kernaufgaben.md` und `.json`, mit `KANA_TRACE=1` ein
Bild je Schritt. Der Test fällt durch, wenn ein Weg ohne bekannten Befund nicht mehr ans Ziel kommt – oder wenn ein
bekannter Befund behoben ist (dann Befund streichen, Ziel neu messen). Erste Messung: `docs/KERNAUFGABEN-MESSUNG.md`;
Leitfaden für den Test mit Kolleg:innen (lautes Denken, Einzelfrage je Aufgabe, SUS, Auswertung):
`docs/KERNAUFGABEN-LEITFADEN.md`.

**Ergebnis (25 Wege):** 22 kommen an, 3 nicht (alle über Strg+K); 12 innerhalb des Ziels. Im Ziel: Frage stellen,
Transkription, Datei wiederfinden, Mail und Aushang über das Menü; Brief, Dienstreiseantrag, Transkription, PDF, Mail
und Ruhigere Bewegungen über Kana. **Über dem Ziel** (10) liegen vor allem die Wege durch *Erstellen › TU Vorlagen*
(7 statt 4 Schritte: Vorlagen erst unten auf der Seite, dann ein Vorschau-Dialog), an den Rand des Fensters
(Literatursuche, PDF unter „Mehr“, Ruhigere Bewegungen) und über Strg+K (Enter ohne Wirkung, dann Kana). Die Befunde:

1. **Strg+K findet fast nichts** (nur feste Bereiche): „Brief“ → Einstellungen › Dokumente & Logos; „Dienstreise“,
   „transkribieren“, „schwärzen“, „ruhigere Bewegungen“, Dateinamen → „Nichts gefunden“; „Postfach“ → Chat-Modus
   Postfach statt *Mail & Kalender*. **Enter tut dann nichts**,
   obwohl „Kana fragen: …“ oben steht. Ohne Kana Befehle (55 MB) sucht Strg+K nicht in Kanas Karte (`AppMap`). → APD-25.
2. **Kana ohne Sprachmodell schlägt zuerst das Falsche vor**, das Richtige steht darunter (halb verdeckt): „Literatur
   zu Feedback suchen“ → *Automatisch nach Updates suchen* (das Thema geht nicht mit), „Mail beantworten“ →
   *Mailserver statt Outlook*, „Aushang gestalten“ → Chat-Modus *Gestalten* (statt der Vorlage Aushang),
   „schwärzen“ → *Helligkeit*. → APD-25.
3. **„Kana versteht Befehle sofort“ unterbricht** bei jedem ersten Kana-Wunsch nach dem Start als Dialog (in 13 von
   25 Wegen). → APD-23 (als Angebot in der Stelle für laufende Arbeiten statt Dialog) oder APD-25.
4. **Platz bei 1366 × 768**: Werkzeuge unter „Mehr“ in der Seitenleiste, „Literatursuche starten“ und die TU Vorlagen
   auf *Erstellen* liegen unter dem Bildrand; in der Gestaltung steht „Exportieren“ senkrecht (ein Buchstabe je
   Zeile); Kana öffnet *Einstellungen › Kana* am Seitenende statt an der gesuchten Stelle. → APD-26.
5. Ohne Schlüssel/Modell endet die Chatfrage in einer Fehlerkarte (Einrichtung öffnen, Erneut versuchen) – passt zu
   APD-24.

**Folgen für die Reihenfolge (A3):** Vor den offenen Paketen des allgemeinen Arbeitsplans zuerst **APD-25** und
**APD-26** (kleine Eingriffe, große Wirkung auf alle Aufgaben), dann wie geplant A3, APD-19, Editoren, APD-23,
APD-24. Nach APD-25/26 den Test erneut laufen lassen und die Messung in `docs/KERNAUFGABEN-MESSUNG.md` fortschreiben;
den Test mit Kolleg:innen nach dem Leitfaden danach.

### APD-25 ☑ Strg+K und Kana finden alles · S–M (aus APD-22)
Strg+K sucht auch ohne Kana Befehle in Kanas Karte (`AppMap`: Einstellungen, TU Vorlagen, Werkzeuge, Modi) und in
Dateinamen; Enter nimmt immer den obersten sichtbaren Eintrag (auch „Kana fragen“). Kanas Suche ohne Sprachmodell
gewichtet Verben und Werkzeuge vor Wörtern aus Einstellungen („suchen“ ≠ Updates, „schwärzen“ ≠ Helligkeit, „Aushang“
→ Vorlage). Das Angebot „Kana Befehle laden“ nicht mehr als Dialog mitten im Wunsch. Prüfung: `KernaufgabenTest`
(Befunde 1–3 streichen, Strg+K-Wege ≤ Ziel), `CommandCorpus`-Tests bleiben grün.

☑ 19.12.2026 (1.0.85): **Strg+K** (`ui/CommandPalette.kt`) baut eine Liste in der Reihenfolge, in der sie zu sehen ist:
Befehle des offenen Werkzeugs, ⚡ Kana Befehle, eigene Befehle, dann `paletteHits` – Kanas Karte (Bereiche,
Einstellungsseiten, einzelne Optionen mit Leuchtrahmen, Werkzeuge, Modi, TU Vorlagen ohne Abzug, neu: **Designs** aus
*Gestalten* wie *Aushang*, `MapKind.DESIGN`) und die festen Einträge, bestes zuerst; ein eingeschaltetes Werkzeug,
dessen Wörter passen, steht vorn („Postfach“ → *Mail & Kalender*). Sicher ist ein Treffer nur, wenn **jedes** Wort passt
und er gut genug ist (`PaletteHit.strong`); dann folgen Dateien des Kana-Ordners, deren Name alle Wörter enthält
(`paletteFiles`, Enter öffnet die Datei wie ein Klick in *Dateien*), dann **Kana fragen**, dann die schwächeren Treffer,
Touren und Chats. Der oberste Eintrag ist markiert (Hintergrund, ↵), **Enter öffnet den markierten**, Pfeil hoch/runter
wählt (ohne Text weiter der Kana-Verlauf). Ein ausgeschaltetes Werkzeug schaltet Strg+K ein (Hinweis) und öffnet es.
**Kana ohne Sprachmodell** (`data/AppMap.kt`, `agent/LoraAgent.kt`): Verben zählen in der Suche halb („suchen“,
„gestalten“, „beantworten“ …), die Hauptwörter entscheiden; neu „PDF schwärzen“ (führt zu *PDF öffnen*), die Designs
und Wörter wie „Mail beantworten“ bei *Mail & Kalender*; „Literatur zu X suchen“ öffnet die Literatursuche mit dem Thema
(`LoraStep.Navigate.text`, `LiteratureHandoff.search`). **Kana Befehle laden** ist kein Dialog mehr, sondern eine Karte
in Kanas Bereich unter der Antwort (`CommandModelOffer`: Laden, Später, Nicht mehr fragen); *Einstellungen › Kana* bietet
nichts mehr an (der Download steht dort ohnehin). Tests: `FindEverythingTest`, `KernaufgabenTest` (Befunde 1–3
gestrichen), `CommandCorpusTest` grün.

### APD-26 ☑ Platz bei 1366 × 768 · S (aus APD-22, Prüfmaßstab 10)
Seitenleiste: eingeschaltete Werkzeuge ohne Scrollen erreichbar; Literatur: „Literatursuche starten“ im Bild (oder
oben neben dem Thema); Erstellen: TU Vorlagen ohne Scrollen auffindbar (Sprungmarke oder Suche oben); Gestalten:
Kopfzeile mit „Exportieren“ nicht gestaucht; Kana bringt die gesuchte Einstellung ins Bild. Prüfung:
`KernaufgabenTest` (Menü-Wege ≤ Ziel), Bilder vorher/nachher.

☑ 19.12.2026 (1.0.85): **Seitenleiste**: eingeschaltete Werkzeuge stehen direkt unter den Bereichen, „Mehr“ hat nur
noch *Bilder erzeugen* und *Geplante Aufgaben* (`drawerSections`, `ToolsAndDrawerTest`). **Erstellen**: die Suche nach
TU Vorlagen steht oben unter Kanas Feld; beim Suchen treten Kanas Feld, *Weiterarbeiten* und *Gestalten* zurück, die
Treffer stehen direkt unter der Suche; ein Klick öffnet die Vorlage, Vorschau und Details über ⓘ (vorher immer erst ein
Dialog mit *Verwenden*). **Literatur**: „Literatursuche starten“ direkt unter Thema und Kontext (Enter im Thema startet
auch); Zeitraum, Sprachen, Arten, Datenbanken, Umfang und Zitierstil klappen unter *Eingrenzen* auf (eine Zeile fasst
die Wahl zusammen; ohne Datenbank offen und rot). **Einstellungen**: die Suche findet auch einzelne Optionen aus Kanas
Karte; An/Aus schaltet die Zeile gleich dort, der Pfeil öffnet die Seite mit der Option im Bild. **Leuchtrahmen**
(`Spot`): holt die Option nach dem Aufbau der Seite ein zweites Mal ins Bild (vorher landete *Einstellungen › Kana* am
Seitenende). **Gestaltung**: der Titel gibt nach, Format und Zoom-Knöpfe treten im schmalen Fenster zurück, Knöpfe
brechen nie um – *Exportieren* bleibt einzeilig.

**Neue Messung** (`docs/KERNAUFGABEN-MESSUNG.md`, 19.12.2026): **25 von 25 Wegen am Ziel und im Ziel** (vorher 22 und
12), 71 statt 99 Schritte, 40 statt 56 Klicks, kein Scrollen (vorher 12), keine Schritte ohne Wirkung (vorher 5), keine
Unterbrechung (vorher 13). Befund 5 (Fehlerkarte ohne Schlüssel) ist seit APD-24 behoben. Vergleichsseite vorher/nachher:
privates Artefakt (nicht geteilt, doppelt blinde Einreichung).

### APD-23 ☑ Eine Stelle für laufende Arbeiten · S–M (Vorschlag A7)
Transkription, Stapel, Downloads, Kana/Agent und Updates mit Fortschritt, Abbrechen und Fertig-Hinweis an einem Ort.
☑ *20.12.2026 (1.0.86)*: `ui/RunningWork.kt`. Läuft etwas, steht unten in der Seitenleiste (ohne Seitenleiste und auf
Android unten links schwebend) ein runder Knopf mit Fortschrittsring und der Zahl der laufenden Arbeiten; ein Klick
öffnet *Laufende Arbeiten*: Transkriptionen (auch wartende), Download von Spracherkennung, Kana-Befehlen und
Schwärz-Modell, Stapel (*Anhalten*), Update-Download und Kanas Abläufe, je mit Fortschritt, *Öffnen* und *Abbrechen*.
Ist etwas fertig, kommt ein Hinweis „Fertig: …“ mit *Öffnen* (Transkript, Stapel …), bei Fehlern „Nicht fertig: …“ mit
*Ansehen*. Der Screenreader liest die Zahl vor. Test `ui/RunningWorkTest` (Bilder in `build/apd23`), Prüfschritte in
der Geräteprüfung.

### APD-24 ☑ Leere Zustände und Fehler einheitlich · S je Bereich (Vorschlag A8)
Prüfmaßstab 6 in jedem Bereich mit `ErrorHelp`/`Notices` (AP-74); Kana nur, wo sie hilft.
☑ *20.12.2026 (1.0.86)*: Ein Baustein `ui/States.kt`: `EmptyState` (Bildzeichen in der Akzentfarbe oder Kana, Titel als
Überschrift, ein Satz, der nächste Schritt als Knopf, ein zweiter zurückhaltend daneben), `NoResultsState` („Nichts
gefunden für „…““ mit *Suche zurücksetzen*) und `ErrorState` (Fehler in Klartext aus `ErrorHelp`, der passende Schritt als
Knopf, *Erneut versuchen*, Live-Region). Umgestellt: Transkripte (die Schritte sind die großen Knöpfe darunter, nicht doppelt), Dokumente (*Datei
öffnen*), Dateien (*Neues Dokument*), Dateiablage (*Datei hochladen* je Bereich), Literatur (*Importieren*), Stapel,
Lernspiele und Anträge (mit Kana, weil sie die Arbeit dort übernimmt), Umgebungen (*Neue Umgebung*); Suchen ohne
Treffer in Transkripten, Dokumenten, Dateien, Dateiablage, Lernspielen und Literatur. **Befund 5 der Kernaufgaben**
(Chat ohne Schlüssel): Die Fehlerkarte zeigt Symbol und Satz, der Hauptknopf heißt jetzt *Schlüssel eintragen* (vorher
*Schlüssel prüfen*, als Textknopf neben *Erneut versuchen*), daneben *Modelle auf diesem Gerät* als zweiter Weg
(`ErrorHelp.alternative`); der Screenreader liest die Karte vor. Test `ui/StatesTest` (Bilder in `build/apd24`).

**Editoren wie Google Docs und Word (Wunsch Hauptnutzer 14.11.2026)**: „Die Office-Funktionen müssen noch flüssiger und
intuitiver werden, wie in Google Docs und Word; die Oberfläche muss besser werden; dasselbe gilt für den Videoeditor.“
Antworten auf die Rückfragen:

- **Wichtigste Editoren**: Dokumente, dann Folien und Gestalten/Whiteboard (dort ohne eigene Erfahrung: „in Eigenregie
  optimieren“). Tabellen sind nicht im Fokus.
- **Was stört**: Der Dokument-Editor **verhält sich anders als Word** und hat **zu wenig Platz, wirkt unruhig**.
- **Vorbild der Leiste**: **Google Docs, aufgeräumt** (Menüs + schlanke Symbolleiste, kein Word-Menüband).
- **Umfang**: Nur die Oberfläche der **Editoren** (Dokument, Folien, Gestalten, Whiteboard, Video), nicht der Rest der App.
- **Bildschirme**: gemischt – vom kleinen Laptop (1366 × 768 bei 150 %) bis zum großen Monitor muss es gut gehen.
- **Umbau**: Ein **großer Umbau ist in Ordnung**, wenn es danach klar besser ist; Tastenkürzel bleiben.
- **Video**: Vorbild offen – **erst Entwürfe ansehen, dann entscheiden** (Clipchamp/CapCut-Richtung oder DaVinci, nur
  leichter). Die Seite wirkt unübersichtlich, die Zeitleiste umständlich, der Einstieg unklar, die Vorschau ruckelt.

Reihenfolge über beide Pläne: **APD-17a** (Entwürfe Video, damit die Entscheidung früh fällt) → **APD-15 + AP-125**
(Dokument: Rahmen und Word-Verhalten) → **AP-126** (Dokument: Funktionsumfang, in Stufen) → **APD-16 + AP-127** (Folien,
Gestalten, Whiteboard) → **APD-17b + AP-130** (Video: Oberfläche und flüssige Vorschau) → **AP-128** (Video: Datenschutz)
→ **AP-129** (Video: fehlende Funktionen).

### APD-17a ☑ Videoeditor: Richtung wählen · S (Wunsch Hauptnutzer 14.11.2026, D)
Zwei Entwürfe des ganzen Editors auf einer Vergleichsseite (Artefakt), gleiche Aufgabe (Vorlesung kürzen, Titel,
Export), damit der Hauptnutzer das Vorbild entscheidet:
- **A – Richtung Clipchamp/CapCut**: große Vorschau, links eine Leiste mit *Medien · Text · Übergänge · Ton · Untertitel ·
  Datenschutz* (Klick öffnet eine Galerie zum Hineinziehen), eine Zeitleiste ohne Spurnamen-Fachsprache („Video“,
  „Ton“, „Text“), Eigenschaften nur für das Gewählte, Export oben rechts.
- **B – DaVinci, nur leichter**: Aufbau wie heute (Medienpool, Vorschau, Eigenschaften, Zeitleiste mit V1/V2/A1), aber
  aufgeräumt: eine Leiste über der Zeitleiste, Werkzeuge mit Wort, Schrittkarte schmaler, klare Gruppen.
- Beide behalten alle Tasten und Kanas Aktionen; beide gehen bei 1366 × 768 und auf großen Monitoren.
**Fertig, wenn**: der Hauptnutzer eine Richtung (oder eine Mischung) gewählt hat; die Wahl steht hier und im
allgemeinen Arbeitsplan unter *Grundsätze › Umfang der Werkzeuge*.
☑ *14.11.2026*: Vergleichsseite als Artefakt („Videoeditor-Richtung wählen“). **Entscheidung des Hauptnutzers: „A mit B“**
– Aufbau wie A (Clipchamp/CapCut), dazu aus B: Spurnamen, Sperren und Stummschalten erscheinen beim Überfahren einer Reihe;
genaue Zahlen für Beginn und Dauer unter den Schiebereglern; eine Mehrkamera-Ansicht für Interviews; alle Tasten, Kanas
Aktionen und der Schnitt im Transkript bleiben. Grundlage für APD-17b.

### APD-15 ☑ Dokument-Editor aufgeräumt wie Google Docs · M (Wunsch Hauptnutzer 14.11.2026)
**Befund** (Bild aus APD-01 bei 1366 × 768 und 150 %): Titelzeile, Reiterzeile („Tab 1“ auch bei nur einem Tab), Menüzeile,
Formatleiste und Lineal nehmen rund 190 dp ein – über ein Drittel der Höhe; Rückgängig/Wiederholen stehen doppelt (Kopf und
Formatleiste); die Formatleiste wird rechts abgeschnitten (Listen, Einzug, Formatierung entfernen sind nur durch
Waagerecht-Scrollen erreichbar); „Mit KI schreiben“ schwebt über dem Text; die Gliederung nimmt mit Erklärtext ein
Viertel der Breite.
**Ziel**: Kopf wie Google Docs: kompakt, ruhig, alles erreichbar, möglichst viel Seite.
- **Kopf in zwei Zeilen**: oben Zurück, Titel (Klick = umbenennen), *Gespeichert*-Zustand, rechts Kommentare, Kana und
  *Teilen/Exportieren* als Hauptknopf; darunter direkt am Titel die Menüs *Datei · Bearbeiten · Ansicht · Einfügen ·
  Format · Extras* in kleiner Schrift (wie Docs). Kein Rückgängig im Kopf, nur in der Formatleiste.
- **Formatleiste in einer Zeile**, Gruppen in fester Reihenfolge wie Docs; was nicht passt, wandert in ein „⋯“-Menü
  (von rechts nach links), statt abgeschnitten zu werden. Leiste ausblendbar (Strg+Umschalt+F wie Docs: „Menüs
  ausblenden“).
- **Reiter (Tabs)** nur zeigen, wenn es mehr als einen gibt; sonst in der Gliederung „Tab hinzufügen“ (wie Docs).
- **Gliederung** schmal, ohne Erklärtext (Tooltip statt Satz), per Symbol links oben ein-/ausklappbar; Zustand bleibt.
- **Kana/KI**: kein schwebendes Feld über dem Text; Kana über das ✨ im Kopf, Strg+J und im leeren Absatz ein dezenter
  Hinweis „Strg+J: Kana schreiben lassen“ (wie Docs „Hilf mir schreiben“).
- **Statusleiste unten** (wie Word): Seite x von y, Wörter (Klick: Wortzahl-Dialog mit Zeichen), Sprache,
  Nachverfolgen an/aus, Zoom-Regler mit *Seitenbreite*.
- **Gemischte Bildschirme**: kleine Fenster – Leiste rückt in „⋯“, Lineal schmal; große – Seite mittig mit
  Lesebreite, Gliederung und Kommentare daneben ohne Überlappen.
- Die Bausteine dafür kommen nach `ui/EditorChrome.kt` (neu) und werden in APD-16 und APD-17b wiederverwendet.
**Fertig, wenn**: bei 1366 × 768 und 150 % mindestens 60 dp mehr Höhe für die Seite und nichts abgeschnitten ist;
Vorher/Nachher-Bilder (klein, Full HD, groß; hell, dunkel, Hoher Kontrast) auf der Vergleichsseite; `FlowEditorUiTest`
und die Tests von Strg+K/Spots grün.
◐ *Stand 14.11.2026 (Stufe 1, vom Hauptnutzer freigegeben: „Passt“)*: Kopf wie Docs (`FlowDocHeader` in `ui/DocsEditor.kt`: Zurück,
Dokument-Symbol, Titel zum Umbenennen mit Status, Menüs darunter, rechts Kommentare, Kana, *Exportieren*); *Datei* enthält
alles aus dem bisherigen „⋮“ (`FlowFileMenu`, `DocFileActions`); Reiterzeile erst ab zwei Tabs, *Einfügen › Tab*;
Formatleiste über die ganze Breite (`FlowHost.menus`/`toolbar`: der Editor gibt Menüs und Leiste an das Fenster), Gruppen
wie Docs mit „⋯“ statt Abschneiden (`OverflowBar`), Ausrichtung als ein Knopf, Symbole 34 dp (`LocalToolIconSize`);
Strg+Umschalt+F bzw. Pfeil am Ende der Leiste blendet Titel und Menüs aus; kein schwebendes „Mit KI schreiben“;
Statusleiste (`FlowStatusBar`: Seite x von y, Wörter auch der Markierung, Nachverfolgen, Zoom mit *Seitenbreite*);
Gliederung 208 dp ohne Erklärtext. **Gemessen**: Text der Seite beginnt bei 215 dp statt 320 dp (Laptop), 219 statt 321 dp
(Full HD). **Nebenbei behoben**: Strg+Z/Y/F im Fließtext erreichten zuerst das Fenster (Rückgängig ganzer gespeicherter
Stände, direkt nach dem Tippen wirkungslos) – jetzt das Rückgängig und die Suche des Editors; *Datei › Exportieren* nahm
den Stand beim Öffnen – jetzt den aktuellen. Tests `ui/DocEditorChromeTest` (scheitern auf dem alten Stand),
`ui/DocEditorLookTest` (Bilder in `build/apd15`, Messung in `messung.txt`). **Offen**: Bausteine nach `ui/EditorChrome.kt`
verschieben, wenn APD-16 sie braucht; Gliederung per Symbol wieder öffnen und Zustand merken.
☑ *20.12.2026 (1.0.86)*: Die Bausteine des Rahmens stehen in `ui/EditorChrome.kt` (`ToolIcon`, `ToolLabel`,
`OverflowBar`, Trenner) für APD-16 und APD-17b. Die Gliederung klappt über ihr Symbol zu und links oben über
*Gliederung anzeigen* wieder auf; der Zustand bleibt über Dokumente und Neustarts (`EditorPanels`). Test
`DocEditorChromeTest.outlineFoldsAndStaysAsLeft`.

### APD-16 ☑ Folien, Gestalten, Whiteboard im selben Rahmen · M (Wunsch Hauptnutzer 14.11.2026, Eigenregie)
Derselbe Kopf und dieselbe Leistenlogik wie APD-15 für Folien, Gestalten und Whiteboard.
- **Gestalten** bricht bei 1366 × 768 nicht mehr (Befund APD-01: „Exportieren“ senkrecht, Seite winzig, Titel als großes
  Feld).
- **Whiteboard**: Leiste geordnet nach *Werkzeug* (Auswählen, Stift, Notiz, Form, Verbinden) · *Art* (Flussdiagramm,
  Mindmap …) im Menü · *Aktion* (Anordnen, Mermaid-Text); Rückgängig als Knopf.
- **Eigenschaften nur für das Gewählte** (wie Canva/PowerPoint): ohne Auswahl Seite/Folie, mit Auswahl Text, Form oder
  Bild; Leiste über der Fläche statt zweiter Spalte, wo der Platz knapp ist.
- **Fläche zuerst**: Folien-/Seitenleiste schmal und einklappbar, Fläche füllt den Rest.
**Fertig, wenn**: alle drei Editoren bei 1366 × 768 und 150 % ohne Umbruch und Abschneiden; Vorher/Nachher-Bilder.
☑ *20.12.2026*: Ein Kopf für alle (`EditorHeader` in `ui/EditorChrome.kt`; das Dokument nutzt ihn auch): Zurück,
Symbol der Art, Titel mit Status in einer Zeile (Klick benennt um), „?“, eigene Knöpfe, *Exportieren* als Hauptknopf (im
Whiteboard und in Gestalten mit Menü der Formate). Rückgängig steht in der Leiste, nicht mehr im Kopf. Neu `ToolButton`
(Symbol mit kurzem Wort) für die Hauptwerkzeuge. **Gestalten**: Werkzeugspalte → eine `OverflowBar` über der Fläche,
Seitenleiste eine Zeile (76 dp) mit Symbolen, Eigenschaften 264 dp unter 1100 dp Breite (zeigten schon vorher ohne
Auswahl die Seite, sonst das Gewählte); Fläche bei 1366 × 768 rund 180 dp breiter. **Whiteboard**: drei Leistenzeilen →
eine (*Art ▾* · Werkzeuge · Rückgängig · *Anordnen ▾* · Zoom/Mermaid · beim Gewählten *Form ▾*, *Text ändern*,
*Löschen* · ✨), Kana-Feld nur über ✨ (leeres Diagramm: offen); Fläche fast die ganze Höhe statt etwa ein Drittel.
**Folien**: Kopf wie oben, Leiste als `OverflowBar`, Folienleiste 176 dp und ausblendbar, Zustand gemerkt
(`EditorPanels.slideStrip`). Tests `EditorFrameTest` (Kopf, eine Leiste, Exportieren einzeilig, Folienleiste gemerkt),
`FrameLookTest` (Bilder in `build/apd16`), Geräteprüfung *APD-16* in `pruefungen.txt`. **Nicht geändert**: die
TUD-Vorlagen selbst (die TUD-Form des Posters ragt wie vorher über den Seitenrand – Teil der Vorlage).

### APD-17b ☑ Videoeditor übersichtlich · L (Wunsch Hauptnutzer 14.11.2026, D, nach APD-17a)
Umbau nach der gewählten Richtung **„A mit B“** (siehe APD-17a): eine übersichtliche Seite (weniger gleichzeitig, klare Gruppen), klarer Einstieg (leeres
Projekt zeigt „Video hierher ziehen“ in der Zeitleiste), Zeitleiste wie selbstverständlich (siehe AP-130 für das Tempo):
Clips ziehen und kürzen mit Einrasten und sichtbarer Zeit, Strg+Mausrad zoomt um den Mauszeiger, Lücken schließen per
Rechtsklick, Spuren mit Klartext-Namen, gewählte Clips deutlich. Derselbe Kopf wie APD-15.
Dazu die **Mehrkamera-Ansicht** aus APD-17a (alle Kameras nebeneinander, beim Abspielen umschalten); den Schnitt nach
Sprecher dafür gibt es seit AP-129 (d) (`video/MultiCam.kt`, *Rohschnitt › Interview: nach Sprecher schneiden*). Die
Hervorhebungen aus AP-129 (e) sollen sich dann in der Vorschau ziehen lassen.
**Fertig, wenn**: jemand ohne Vorkenntnisse eine Vorlesung kürzt, einen Titel setzt und exportiert, ohne nach dem Weg zu
fragen (wie AP-121); Vorher/Nachher-Bilder; `VideoLayoutTest`, `VideoEaseTest`, `VideoReviewTest` grün.
☑ *20.12.2026*: **Kopf** wie im Dokument (`EditorHeader`: Zurück, Symbol, Titel mit Format und „Gespeichert“, „?“,
Verlauf, *Exportieren* rechts; ohne Clip ausgegraut). **Leiste links** (`ui/VideoRail.kt`, 80 dp, über die ganze Höhe
wie bei Clipchamp): *Medien*, *Transkript*, *Text*, *Ton*, *Untertitel*, *Datenschutz*; jeder Eintrag öffnet sein Feld
daneben, ein zweiter Klick klappt es ein. *Text* setzt Titel, Bauchbinde, Einblendung, Abspann und die Hervorhebungen;
*Ton* hat Musik, Rauschen mindern und gleichmäßige Lautstärke; *Untertitel* Transkription, Import, Stile; *Datenschutz*
die Prüfung. Die Menüs *Titel* und *Untertitel* über der Zeitleiste fallen weg, dort stehen jetzt vorn Rückgängig und
Wiederholen; Strg+K findet die Befehle der Leiste weiter (`RailCommands`). **Leeres Projekt**: auf der Spur *Video*
„Video hierher ziehen · oder klicken und auswählen“. **Zeitleiste**: Spuren heißen *Text*, *Video*, *Video 2*, *Ton*,
*Untertitel* statt T/V1/A1; Sperren, Stumm, Ausblenden erscheinen beim Überfahren oder mit der Tastatur (für die
Vorlesefunktion immer da); beim Ziehen zeigt eine orange Linie mit Zeit die Einraststelle; Strg+Mausrad zoomt um den
Mauszeiger; Rechtsklick in eine Lücke auf *Video 2*/Tonspuren bietet „Lücke schließen (…)“ (`VideoEdit.closeGap`);
gewählte Clips mit orangem Rahmen und Griffen an beiden Rändern. **Mehrkamera** (`ui/VideoCameras.kt`): ein mit
*Interview: nach Sprecher schneiden* angelegtes Projekt merkt sich seine Kameras (`VideoProject.cameras`); *Kameras*
über der Vorschau zeigt alle als kleine Bilder an derselben Stelle der Aufnahme, ein Klick oder 1 … 9 schaltet ab dem
Abspielkopf um (`MultiCam.switchAt`, Ton bleibt synchron). **Hervorhebungen** (AP-129 e) lassen sich in der Vorschau
greifen und ziehen, ein Zug ist ein Schritt für Strg+Z; im Stand ist eine neue Hervorhebung sofort zu sehen (vorher war
sie an ihrem ersten Bild noch ausgeblendet). Tests `VideoFrameTest` (Bilder in `build/apd17b`), dazu angepasst
`VideoLayoutTest`, `VideoCutTest`, `VideoEaseTest`, `VideoReviewTest`; Geräteprüfung *APD-17b* in `pruefungen.txt`.

---

## Später

Aus der Werkzeug-Analyse (14.11.2026, vom Hauptnutzer übernommen); Reihenfolge nach den Editor-Paketen unter *Jetzt*,
im allgemeinen Arbeitsplan nach AP-142.

### APD-18 ☑ Barrierefreiheit der App selbst (BITV) · M–L (Analyse Q-09)
**Ziel**: Jedes Werkzeug ist vollständig mit der Tastatur bedienbar (sinnvolle Fokusreihenfolge, sichtbarer Fokus,
Esc/Enter wie gewohnt) und mit dem Screenreader (NVDA unter Windows, TalkBack auf Android) verständlich – Beschriftungen,
Rollen, Zustände. Kontraste aller Stile nach WCAG 2.1 AA. Für Kolleg:innen mit Einschränkungen und die Pflichten der TU.
**Prüfmaßstab**: ein Durchgang je Werkzeug nur mit Tastatur und einer mit NVDA; automatischer Test für fehlende
Beschriftungen und Kontraste (erweitert `AccessibilityTest`); Vorher/Nachher-Bilder des Fokus.
◐ *17.12.2026, Stufe 1 (vorgezogen, Vorschläge A1 und A2)*: Bestand geprüft: Knöpfe nur mit Symbol sind beschriftet
(`AccessibilityTest.iconButtonsHaveLabels`), Abschnitte und Gruppen sind Überschriften, Hinweise sind Live-Regionen,
Tastatur und Fokus sind getestet. Behoben: **Titel jedes Bildschirms sind Überschriften** (`ScreenHeading` in
`ui/Design.kt`, 29 Kopfleisten, dazu der Chat-Titel; NVDA springt mit H dorthin; Test
`everyTopBarTitleIsAHeading`); **Nebentext mit 4,5 : 1 auf allen Flächen** (Claude hell 3,6 und dunkel 4,1 waren
zu blass) und **Rahmen von Feldern mit 3 : 1** (WCAG 1.4.11; TU Dresden hell, Office dunkel, Claude, ChatGPT hell
lagen bei 2,2 bis 2,9; nur neutrale Grautöne, keine CD-Farbe), geprüft in `UiChecksTest.textContrastInAllStyles`;
**Systemeinstellung „Animationen reduzieren“** (Windows, Android, macOS, GNOME; `ui/MotionPlatform.kt`) wirkt wie
*Ruhigere Bewegungen*, Leuchtrahmen pulsieren dann nicht; **Kanas Arbeitsschritt** wird angesagt (Live-Region).
**Offen**: Durchgang mit NVDA und TalkBack am Gerät (Prüfliste), Fokusreihenfolge in den Editoren.
☑ *20.12.2026 (1.0.86)*: **Fokusreihenfolge im Dokument**: Tab läuft Kopf → Formatleiste → Text in Lesereihenfolge;
im Text rückt Tab ein (wie Word), darum führen **F6** und **Alt+F10** in die Formatleiste und **Esc** zurück in den Text –
keine Tastenfalle mehr (WCAG 2.1.2; in *Tasten* unter Dokument). Test `ui/EditorFocusTest`. **Prüfliste für NVDA und
TalkBack** (`docs/BARRIEREFREIHEIT-PRUEFLISTE.md`), die Schritte stehen auch in der Geräteprüfung der App
(APD-18). Den Durchgang am Gerät macht der Hauptnutzer mit der Geräteprüfung; Befunde daraus werden neue Pakete.

### APD-19 ☑ Hilfe zur aktuellen Ansicht · S–M (Analyse Q-14)
**Ziel**: „?“ in jedem Werkzeug öffnet eine kurze, bebilderte Hilfe genau zu dieser Ansicht (offline, auch Englisch) mit
den wichtigsten Handgriffen und Tasten und bietet die passende Tour (AP-41) an; Kana kann auf die Hilfe verweisen.
**Prüfmaßstab**: jede Werkzeug-Ansicht hat eine Hilfe (Test), Bilder aus den Tests; Vorher/Nachher-Bilder.
☑ *20.12.2026 (1.0.86)*: `ui/ViewHelp.kt` mit 24 Hilfeseiten (Chat, Erstellen, Dateien, Dokument, PDF, Scannen,
Transkripte, Literatur, Mail, Stapel, Anträge, Tresor, Einstellungen, Aufgaben, Bilder, Vergleichen, Modelle,
Lernspiele, Einrichtung, Gestalten, Whiteboard, Video, Server). Das **„?“ neben jedem Bildschirmtitel** (`ScreenHeading`)
und im Dokumentkopf, **F1** (PC) und *Strg+K › Hilfe* öffnen eine kurze Hilfe: ein Satz, drei bis vier Handgriffe mit
Symbol, die wichtigsten Tasten der Ansicht, *Tour starten* (wenn es eine gibt) und *Kana fragen*; offline und auf
Englisch. **Kana** antwortet auf „Hilfe“, „Wie geht das hier?“ oder „Was kann ich hier tun?“ mit einer Karte *Hilfe
öffnen*; gibt es zu einem Wunsch keine Tour, verweist sie auf die Hilfe. Test `ui/ViewHelpTest` (jede Route hat eine
Hilfe; Bilder in hell, dunkel, Hoher Kontrast und TU Dresden in `build/apd19`).

## Ideen

–

## Erledigt

- **APD-01 Umfassendes UI-Review** (13.11.2026): Review mit Bildern und 89 Befunden; vom Hauptnutzer nicht umgesetzt,
  die Pakete APD-02 bis APD-14 verworfen. Befunde zu den Editoren (I-10 bis I-14, W-06) sind in APD-15 bis APD-17
  eingeflossen.
