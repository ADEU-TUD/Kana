package io.github.thepytales.llmhub.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CompareArrows
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Toc
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.collectAsState
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Hilfe zur aktuellen Ansicht (APD-19, Analyse Q-14): „?“ neben dem Titel jedes Bildschirms (und F1) öffnet eine kurze,
 * bebilderte Hilfe genau zu dieser Ansicht – offline, auch Englisch (die Texte gehen durch tr()). Je Ansicht drei bis
 * vier Handgriffe mit Bildzeichen, die wichtigsten Tasten (des offenen Werkzeugs, [ToolKeys]) und die passende Tour
 * (AP-41), falls es eine gibt. Kana verweist auf dieselbe Hilfe („Wie geht das hier?“).
 */
object ViewHelp {
    /** One Handgriff: a picture and one sentence. */
    data class Step(val icon: ImageVector, val text: String)

    /**
     * The help of one view: [routes] are the first parts of its routes („doc“ for „doc/<id>“). [tour] is the id of a
     * [LoraTours] tour; [keys] the keys if the view has no editor that brings its own ([EditorCommands]).
     */
    data class Page(
        val id: String,
        val routes: List<String>,
        val title: String,
        val intro: String,
        val steps: List<Step>,
        val keys: KeyGroups = emptyList(),
        val tour: String? = null,
        val android: Boolean = true,
    )

    val ALL: List<Page> = listOf(
        Page(
            "chat", listOf("chat"), trLater("Chat"), trLater("Hier fragst du ein Sprachmodell – mit Dateien, Quellen und Modi für besondere Aufgaben."),
            listOf(
                Step(Icons.Outlined.Edit, trLater("Frage unten eingeben, Enter schickt sie ab; Umschalt+Enter beginnt eine neue Zeile.")),
                Step(Icons.Outlined.AttachFile, trLater("Dateien mit der Büroklammer anhängen oder einfach in das Fenster ziehen.")),
                Step(Icons.Outlined.Extension, trLater("„/“ im Eingabefeld zeigt die Modi, z. B. Literatur, Gestalten oder Postfach.")),
                Step(Icons.Outlined.AutoAwesome, trLater("Kana (Strg+L) erledigt Schritte in der App für dich: „Öffne den Brief an …“.")),
            ),
        ),
        Page(
            "templates", listOf("templates", "creative"), trLater("Erstellen"), trLater("Neue Briefe, Protokolle, Folien und Designs – aus den TU Vorlagen oder frei mit Kana."),
            listOf(
                Step(Icons.Outlined.AutoAwesome, trLater("Oben sagst du Kana, was entstehen soll; sie sucht die passende Vorlage.")),
                Step(Icons.Outlined.Search, trLater("Die Suche darunter findet TU Vorlagen nach Namen – ein Klick öffnet die Vorlage.")),
                Step(Icons.AutoMirrored.Outlined.HelpOutline, trLater("ⓘ an einer Vorlage zeigt Vorschau und Details, bevor du sie verwendest.")),
                Step(Icons.Outlined.Brush, trLater("Unter „Gestalten“ entstehen Aushänge, Poster und Bilder für Folien.")),
            ),
            tour = "templates",
        ),
        Page(
            "files", listOf("files", "docs"), trLater("Dateien"), trLater("Alles, was du hochgeladen oder mit der App erstellt hast, an einem Ort."),
            listOf(
                Step(Icons.Outlined.Folder, trLater("Links die Orte: Kana-Ordner, Hochgeladen, Erstellt, Markiert und der Papierkorb.")),
                Step(Icons.Outlined.Search, trLater("Die Suche findet Dateien nach Namen, Schlagwörtern und Inhalt.")),
                Step(Icons.Outlined.UploadFile, trLater("Mit dem Plus legst du Ordner und Dokumente an oder lädst Dateien hoch.")),
                Step(Icons.Outlined.AutoAwesome, trLater("Kana räumt auf: „Finde Duplikate“ – immer mit Vorschau und Rückgängig.")),
            ),
            tour = "files",
        ),
        Page(
            "doc", listOf("doc"), trLater("Dokument"), trLater("Schreiben wie in Word und Google Docs; Tabellen und Folien öffnen hier genauso."),
            listOf(
                Step(Icons.Outlined.Menu, trLater("Unter dem Titel stehen die Menüs Datei, Bearbeiten, Ansicht, Einfügen, Format und Extras.")),
                Step(Icons.Outlined.Tune, trLater("Die Formatleiste zeigt, was ins Fenster passt; der Rest liegt unter „⋯“.")),
                Step(Icons.Outlined.Toc, trLater("Die Gliederung links springt zu Überschriften; das Symbol oben links öffnet sie wieder.")),
                Step(Icons.Outlined.AutoAwesome, trLater("Strg+J: Kana schreibt an der Cursorstelle. F6 springt aus dem Text in die Formatleiste.")),
            ),
            keys = ToolKeys.DOCUMENT,
        ),
        Page(
            "pdf", listOf("pdf"), trLater("PDF-Werkzeugkasten"), trLater("PDFs ansehen, ordnen, markieren, ausfüllen, unterschreiben, schwärzen und umwandeln."),
            listOf(
                Step(Icons.Outlined.PictureAsPdf, trLater("PDF öffnen – mehrere gleichzeitig, jedes in einem eigenen Tab.")),
                Step(Icons.Outlined.Tune, trLater("Oben wählst du, was du tun willst: ansehen, Seiten ordnen, markieren, unterschreiben oder umwandeln.")),
                Step(Icons.Outlined.Save, trLater("„Speichern unter“ legt eine Kopie ab – das Original bleibt, bis du es überschreibst.")),
            ),
            keys = ToolKeys.PDF, tour = "pdf",
        ),
        Page(
            "scan", listOf("scan"), trLater("Scannen"), trLater("Papier fotografieren oder einlesen und als durchsuchbares PDF ablegen."),
            listOf(
                Step(Icons.Outlined.Image, trLater("Seite von oben fotografieren oder am PC mit dem Scanner einlesen; die Kanten findet die App.")),
                Step(Icons.Outlined.Edit, trLater("Passen die Ecken nicht, legst du sie unter „Ecken anpassen“ zurecht.")),
                Step(Icons.Outlined.Save, trLater("„Als PDF speichern“ legt alle Seiten mit Texterkennung unter Dateien › Scans ab.")),
            ),
            tour = "scan",
        ),
        Page(
            "transcripts", listOf("transcripts"), trLater("Transkription"), trLater("Interviews, Vorlesungen und Sitzungen in Text verwandeln – auf diesem Gerät oder auf dem Uni-Server."),
            listOf(
                Step(Icons.Outlined.UploadFile, trLater("„Datei öffnen“ wählt eine Aufnahme; du kannst sie auch in das Fenster ziehen.")),
                Step(Icons.Outlined.Mic, trLater("„Aufnehmen“ nimmt direkt mit dem Mikrofon auf.")),
                Step(Icons.Outlined.Search, trLater("Die Suche findet Wörter in allen Transkripten.")),
            ),
        ),
        Page(
            "transcript", listOf("transcript"), trLater("Transkript"), trLater("Das fertige Transkript lesen, hören, berichtigen und weiterverwenden."),
            listOf(
                Step(Icons.Outlined.PlayArrow, trLater("Ein Klick auf einen Abschnitt spielt ihn ab; „Ab hier abspielen“ im Rechtsklick-Menü.")),
                Step(Icons.Outlined.Edit, trLater("Tippe auf einen Sprecher, um ihn zu benennen (z. B. „I“ und „B1“ für Interviews).")),
                Step(Icons.Outlined.Share, trLater("„Exportieren …“ gibt Word, Text oder Untertitel aus; „Im Chat verwenden“ fasst zusammen.")),
            ),
            keys = ToolKeys.TRANSCRIPT,
        ),
        Page(
            "literature", listOf("literature"), trLater("Literatur"), trLater("Fachliteratur zu einem Thema suchen, prüfen und als Verzeichnis ausgeben."),
            listOf(
                Step(Icons.Outlined.Search, trLater("Thema eingeben, Enter oder „Literatursuche starten“.")),
                Step(Icons.Outlined.FilterList, trLater("Unter „Eingrenzen“ wählst du Zeitraum, Sprachen, Datenbanken und Zitierstil.")),
                Step(Icons.Outlined.Toc, trLater("„Literaturverzeichnis erstellen“ setzt die gewählten Werke im Zitierstil.")),
            ),
        ),
        Page(
            "mail", listOf("mail"), trLater("Mail & Kalender"), trLater("Postfach und Kalender der Uni – lesen, sortieren und mit Kana beantworten."),
            listOf(
                Step(Icons.Outlined.Inbox, trLater("Links die Ordner, in der Mitte die Mails; ein Klick öffnet eine Mail.")),
                Step(Icons.Outlined.FilterList, trLater("„Sortierregeln“ verschieben Mails von selbst in Ordner.")),
                Step(Icons.Outlined.AutoAwesome, trLater("„Mit Kana“ entwirft eine Antwort; gesendet wird erst nach deinem Klick.")),
            ),
        ),
        Page(
            "batches", listOf("batches"), trLater("Stapel & Massenkontrolle"), trLater("Viele Dateien auf einmal prüfen oder auswerten, z. B. Abgaben aus OPAL."),
            listOf(
                Step(Icons.Outlined.Edit, trLater("„Neuer Stapel“ legt fest, was mit jeder Datei geschehen soll.")),
                Step(Icons.Outlined.UploadFile, trLater("„Dateien hinzufügen“ nimmt einzelne Dateien oder ein ZIP (z. B. OPAL-Abgaben).")),
                Step(Icons.Outlined.CompareArrows, trLater("Die Ergebnisse prüfst du Datei für Datei und übernimmst oder änderst sie.")),
            ),
        ),
        Page(
            "proposals", listOf("proposals"), trLater("Antrags-Werkstatt"), trLater("Förderanträge von der Ausschreibung bis zur Einreichung planen und schreiben."),
            listOf(
                Step(Icons.Outlined.Edit, trLater("„Neuer Antrag“ beginnt mit Titel und Ausschreibung.")),
                Step(Icons.Outlined.CalendarMonth, trLater("Fristen, Posten und Seitenzahlen behält die Werkstatt im Blick.")),
                Step(Icons.Outlined.AutoAwesome, trLater("Kana schreibt Abschnitte vor und prüft, was noch fehlt.")),
            ),
        ),
        Page(
            "vault", listOf("vault"), trLater("Tresor"), trLater("Chats mit vertraulichem Inhalt, verschlüsselt und mit PIN geschützt."),
            listOf(
                Step(Icons.Outlined.Lock, trLater("„Tresor einrichten“ setzt eine PIN; den Wiederherstellungsschlüssel gut aufheben.")),
                Step(Icons.Outlined.Edit, trLater("„Neuer Tresor-Chat“ beginnt einen geschützten Chat.")),
                Step(Icons.Outlined.Lock, trLater("„Sperren“ schließt den Tresor sofort; nach einer Weile ohne Eingabe sperrt er sich selbst.")),
            ),
        ),
        Page(
            "settings", listOf("settings"), trLater("Einstellungen"), trLater("Alles, was sich an der App einstellen lässt – nach Bereichen geordnet."),
            listOf(
                Step(Icons.Outlined.Search, trLater("Die Suche oben findet Seiten und einzelne Optionen; An/Aus schaltet gleich dort.")),
                Step(Icons.Outlined.Settings, trLater("Links die Bereiche: Kana, Modelle, Darstellung, Werkzeuge, Daten und mehr.")),
                Step(Icons.Outlined.AutoAwesome, trLater("Kana findet Optionen auch: „Schalte ruhigere Bewegungen ein“.")),
            ),
        ),
        Page(
            "tasks", listOf("tasks", "task"), trLater("Geplante Aufgaben"), trLater("Aufgaben, die Kana zu festen Zeiten von selbst erledigt."),
            listOf(
                Step(Icons.Outlined.Edit, trLater("„Neue Aufgabe“: was zu tun ist, in eigenen Worten.")),
                Step(Icons.Outlined.CalendarMonth, trLater("Unter „Zeitplan“ wählst du Tage und Uhrzeit.")),
                Step(Icons.Outlined.Inbox, trLater("Das Ergebnis erscheint als Chat; eine Benachrichtigung sagt Bescheid.")),
            ),
        ),
        Page(
            "images", listOf("images"), trLater("Bilder erzeugen"), trLater("Bilder aus einer Beschreibung erzeugen lassen."),
            listOf(
                Step(Icons.Outlined.Edit, trLater("Beschreibe das Bild in eigenen Worten.")),
                Step(Icons.Outlined.AutoAwesome, trLater("„Beschreibung verbessern“ ergänzt die Beschreibung für das Modell.")),
                Step(Icons.Outlined.Image, trLater("„Erzeugen“ – die Bilder landen auch in Dateien.")),
            ),
        ),
        Page(
            "compare", listOf("compare"), trLater("Modelle vergleichen"), trLater("Dieselbe Frage an zwei Modelle – die Antworten nebeneinander."),
            listOf(
                Step(Icons.Outlined.CompareArrows, trLater("Oben die beiden Modelle wählen.")),
                Step(Icons.Outlined.Edit, trLater("Unten die Frage an beide Modelle eingeben.")),
                Step(Icons.Outlined.AutoAwesome, trLater("Die bessere Antwort übernimmst du als Chat.")),
            ),
        ),
        Page(
            "models", listOf("models", "local-models", "local-setup", "usage", "environments", "environment"), trLater("Modelle und Daten"),
            trLater("Welche Sprachmodelle die App nutzt, was lokal liegt und wie viel verbraucht wurde."),
            listOf(
                Step(Icons.Outlined.Storage, trLater("Die Liste zeigt, welche Modelle erreichbar sind und wofür sie gut sind.")),
                Step(Icons.Outlined.Download, trLater("Lokale Modelle lädst du einmal herunter; danach arbeiten sie ohne Internet.")),
                Step(Icons.Outlined.Settings, trLater("Schlüssel und Anbieter richtest du unter Einstellungen › Modelle ein.")),
            ),
        ),
        Page(
            "games", listOf("games"), trLater("Lernspiele"), trLater("Kleine Spiele zum Üben – von Kana gebaut, für Lehre und Selbststudium."),
            listOf(
                Step(Icons.Outlined.AutoAwesome, trLater("„Lernspiel bauen lassen“: Thema und Art beschreiben, Kana baut das Spiel.")),
                Step(Icons.Outlined.PlayArrow, trLater("„Spielen“ startet es; in der Sammlung bleiben alle Spiele.")),
                Step(Icons.Outlined.Search, trLater("Die Suche findet Spiele nach Titel und Thema.")),
            ),
        ),
        Page(
            "setup", listOf("setup"), trLater("Kana einrichten"), trLater("Schritt für Schritt alles einrichten, was Kana zum Arbeiten braucht."),
            listOf(
                Step(Icons.Outlined.PlayArrow, trLater("Jeder Schritt sagt, wozu er da ist; „Weiter“ geht zum nächsten.")),
                Step(Icons.Outlined.Lock, trLater("Schlüssel und Passwörter bleiben auf diesem Gerät.")),
                Step(Icons.Outlined.Settings, trLater("Alles lässt sich später unter Einstellungen ändern.")),
            ),
        ),
        Page(
            "design", listOf("design"), trLater("Gestalten"), trLater("Aushänge, Poster und Bilder für Folien gestalten – auf einer Fläche wie in Canva."),
            listOf(
                Step(Icons.Outlined.Brush, trLater("Links Vorlagen, Text, Formen und Bilder; ein Klick oder Ziehen legt sie auf die Fläche.")),
                Step(Icons.Outlined.Tune, trLater("Rechts die Eigenschaften dessen, was gewählt ist.")),
                Step(Icons.Outlined.Share, trLater("„Exportieren“ gibt PNG, PDF oder SVG aus.")),
            ),
            keys = ToolKeys.DESIGN, android = false,
        ),
        Page(
            "whiteboard", listOf("whiteboard"), trLater("Whiteboard"), trLater("Ideen sammeln, Abläufe und Mindmaps zeichnen."),
            listOf(
                Step(Icons.Outlined.Edit, trLater("Die Leiste wählt das Werkzeug: Auswählen, Stift, Notiz, Form, Verbinden.")),
                Step(Icons.Outlined.Toc, trLater("Als Flussdiagramm oder Mindmap ordnet die App die Kästen selbst an.")),
                Step(Icons.Outlined.Keyboard, trLater("Als Mermaid-Text lässt sich das Diagramm auch tippen.")),
            ),
            android = false,
        ),
        Page(
            "video", listOf("video"), trLater("Videoeditor"), trLater("Vorlesungen und Interviews schneiden, betiteln, untertiteln und exportieren."),
            listOf(
                Step(Icons.Outlined.UploadFile, trLater("„Video schneiden“: Videos auswählen oder einfach hierher ziehen.")),
                Step(Icons.Outlined.ContentCut, trLater("„Teilen“ am Abspielkopf oder Anfang und Ende markieren und „Herausschneiden“.")),
                Step(Icons.Outlined.Share, trLater("Zum Schluss als MP4 für OPAL oder YouTube exportieren.")),
            ),
            tour = "video", android = false,
        ),
        Page(
            "server", listOf("server"), trLater("Server-Terminal"), trLater("Auf einem Server arbeiten – mit Dateien, Tabs und Kana im Terminal."),
            listOf(
                Step(Icons.Outlined.Terminal, trLater("Verbindung wählen; jede Sitzung bekommt einen eigenen Tab.")),
                Step(Icons.Outlined.Folder, trLater("Links die Dateien des Servers; Ziehen lädt hoch und herunter.")),
                Step(Icons.Outlined.AutoAwesome, trLater("Kana erklärt Befehle und schlägt sie vor; ausgeführt wird erst nach deinem Klick.")),
            ),
            android = false,
        ),
    )

    /** The page shown now (null: none). */
    val open = MutableStateFlow<Page?>(null)

    /** The help of the view at [route] (null when it has none). */
    fun forRoute(route: String): Page? {
        val base = route.substringBefore('?').substringBefore('/')
        return ALL.firstOrNull { base in it.routes }
    }

    /** Opens the help of the view at [route] (F1, „?“, Kana); false when the view has none. */
    fun show(route: String = LoraHelper.route.value): Boolean {
        val page = forRoute(route) ?: return false
        open.value = page
        return true
    }
}

/**
 * „?“ beside the title of a screen (APD-19): opens the help of the open view. Shows nothing when the view has none.
 */
@Composable
fun ViewHelpButton(modifier: Modifier = Modifier, view: String? = null) {
    val current by LoraHelper.route.collectAsState()
    // An editor inside another screen (a document beside Dateien) names its own view.
    val route = view ?: current
    if (ViewHelp.forRoute(route) == null) return
    Tip(tr("Hilfe zu dieser Ansicht (F1)")) {
        IconButton(onClick = { ViewHelp.show(route) }, modifier = modifier.size(32.dp)) {
            Icon(Icons.AutoMirrored.Outlined.HelpOutline, contentDescription = tr("Hilfe zu dieser Ansicht (F1)"), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
        }
    }
}

/**
 * Shows the help of [ViewHelp.open] while it is set: put once into the app's root. [onTour] starts the tour of the
 * view, [onAskKana] opens Kana's area.
 */
@Composable
fun ViewHelpHost(android: Boolean, onTour: (LoraTour) -> Unit, onAskKana: () -> Unit) {
    val page by ViewHelp.open.collectAsState()
    val p = page ?: return
    val tour = LoraTours.byId(p.tour)?.takeIf { !android || it.android }
    val keys = EditorCommands.current?.keys?.takeIf { it.isNotEmpty() } ?: p.keys
    ViewHelpDialog(
        p, keys, tour,
        onDismiss = { ViewHelp.open.value = null },
        onTour = { t -> ViewHelp.open.value = null; onTour(t) },
        onAskKana = { ViewHelp.open.value = null; onAskKana() },
    )
}

/** The help as a dialog: what this view is for, the Handgriffe with pictures, the keys, the tour, Kana. */
@Composable
internal fun ViewHelpDialog(page: ViewHelp.Page, keys: KeyGroups, tour: LoraTour?, onDismiss: () -> Unit, onTour: (LoraTour) -> Unit, onAskKana: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Hilfe: {0}", tr(page.title)), modifier = Modifier.semantics { heading() }) },
        text = {
            Column(Modifier.widthIn(max = 520.dp).heightIn(max = 520.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(tr(page.intro), style = MaterialTheme.typography.bodyMedium)
                page.steps.forEachIndexed { i, s -> HelpStepRow(i + 1, s) }
                val shown = keys.flatMap { it.second }.take(6)
                if (shown.isNotEmpty()) {
                    HorizontalDivider(Modifier.padding(vertical = 2.dp))
                    Text(tr("Wichtige Tasten"), style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
                    shown.forEach { (key, what) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(tr(key), style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(170.dp))
                            Text(tr(what), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    HintText(tr("Alle Tasten: Strg+/"))
                }
            }
        },
        confirmButton = { if (tour != null) Button(onClick = { onTour(tour) }) { Text(tr("Tour starten")) } else TextButton(onClick = onDismiss) { Text(tr("Schließen")) } },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onAskKana) { Text(tr("Kana fragen")) }
                if (tour != null) TextButton(onClick = onDismiss) { Text(tr("Schließen")) }
            }
        },
    )
}

/** One Handgriff: its number in a tinted circle with the picture, and the sentence. */
@Composable
private fun HelpStepRow(n: Int, s: ViewHelp.Step) {
    val brand = LocalChatLook.current.brand
    Row(verticalAlignment = Alignment.Top) {
        Surface(shape = RoundedCornerShape(12.dp), color = brand.copy(alpha = 0.10f), modifier = Modifier.size(40.dp)) {
            Box(contentAlignment = Alignment.Center) { Icon(s.icon, contentDescription = null, tint = brand, modifier = Modifier.size(22.dp)) }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f).padding(top = 2.dp)) {
            Text(tr("Schritt {0}", n), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(1.dp))
            Text(tr(s.text), style = MaterialTheme.typography.bodyMedium)
        }
    }
}
