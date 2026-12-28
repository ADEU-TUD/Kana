package io.github.thepytales.llmhub.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.thepytales.llmhub.AppContainer
import io.github.thepytales.llmhub.net.OutageWatch
import io.github.thepytales.llmhub.net.OutageWatch.Kind
import io.github.thepytales.llmhub.net.OutageWatch.Outage
import io.github.thepytales.llmhub.update.UpdatePlatform
import io.github.thepytales.llmhub.update.Updates
import kotlinx.coroutines.launch

/**
 * Störungen des Uni-Servers (AP-158): starts watching with the window (only in the installed app, like the update check)
 * and shows each message once. An update question goes first – two dialogs on top of each other help nobody.
 */
@Composable
fun OutagePrompt(c: AppContainer) {
    LaunchedEffect(Unit) {
        if (!Updates.disabled && UpdatePlatform.supported) c.outages.start { Notices.info(tr("Der Uni-Server ist wieder erreichbar.")) }
    }
    val popup by c.outages.popup.collectAsState()
    val checking by c.outages.checking.collectAsState()
    val update by Updates.state.collectAsState()
    val postponed by Updates.postponed.collectAsState()
    val asking = when (val u = update) {
        is Updates.State.Available -> u.info.version != postponed
        is Updates.State.Ready -> u.info.version != postponed
        is Updates.State.Failed -> u.info != null && u.info.version != postponed
        else -> false
    }
    val scope = rememberCoroutineScope()
    popup?.takeUnless { asking }?.let { o ->
        OutageDialog(o, checking, onCheck = { scope.launch { c.outages.check() } }, onClose = c.outages::read)
    }
}

/** The sign of a disruption in the top bar of the chat: red while the server is gone or its models are, an „i“ for a mere notice. */
@Composable
internal fun OutageButton(o: Outage, onClick: () -> Unit) {
    val notice = o.kind == Kind.ANNOUNCED
    IconButton(onClick = onClick) {
        Icon(
            if (notice) Icons.Outlined.Info else Icons.Filled.Error,
            contentDescription = tr("{0} – Meldung ansehen", title(o)),
            tint = if (notice) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
        )
    }
}

private fun title(o: Outage): String = when (o.kind) {
    Kind.VPN_ONLY -> tr("Uni-Server nur mit VPN erreichbar")
    Kind.MAINTENANCE -> tr("Uni-Server vorübergehend nicht erreichbar")
    Kind.UNREACHABLE -> tr("Uni-Server antwortet nicht")
    Kind.MODELS_DOWN -> tr("Alle Modelle gestört")
    Kind.ANNOUNCED -> tr("Hinweis zum Uni-Server")
}

/** What is wrong, until when, what still works – with the way to the VPN or the Betriebsstatus. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OutageDialog(o: Outage, checking: Boolean, onCheck: () -> Unit, onClose: () -> Unit) {
    val uri = LocalUriHandler.current
    val vpnHelp = o.words?.link
    AlertDialog(
        onDismissRequest = onClose,
        icon = { Icon(if (o.kind == Kind.VPN_ONLY) Icons.Outlined.VpnKey else if (o.kind == Kind.ANNOUNCED) Icons.Outlined.Info else Icons.Outlined.CloudOff, contentDescription = null) },
        title = { Text(title(o)) },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val words = o.words
                if (words != null) {
                    words.until?.let {
                        Text(
                            if (o.kind == Kind.VPN_ONLY) tr("Voraussichtlich wieder ohne VPN ab {0}.", it) else tr("Voraussichtlich wieder verfügbar ab {0}.", it),
                            style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    words.text.split("\n\n").forEach { Text(it) }
                } else if (o.kind != Kind.ANNOUNCED) Text(o.sentence)
                o.issues.forEach { i ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(i.title, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                        period(i)?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                        if (i.text.isNotBlank()) Text(i.text, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                if (o.kind != Kind.ANNOUNCED) Text(tr("Modelle auf diesem Gerät funktionieren weiter. Kana meldet sich, sobald der Uni-Server wieder erreichbar ist."))
                Text(
                    if (words != null) tr("Quelle: Wartungsseite des Uni-Servers (automatisch abgerufen)")
                    else if (o.issues.isNotEmpty()) tr("Quelle: Betriebsstatus der TU Dresden (automatisch abgerufen)")
                    else tr("Automatisch geprüft – der Betriebsstatus der TU Dresden nennt dazu gerade nichts."),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        },
        confirmButton = { Button(onClick = onClose) { Text(tr("Verstanden")) } },
        dismissButton = {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)) {
                if (o.kind != Kind.ANNOUNCED) TextButton(enabled = !checking, onClick = onCheck) { Text(if (checking) tr("Wird geprüft …") else tr("Erneut prüfen")) }
                if (o.kind == Kind.VPN_ONLY && vpnHelp != null) TextButton(onClick = { runCatching { uri.openUri(vpnHelp) } }) { Text(tr("eduVPN einrichten")) }
                else TextButton(onClick = { runCatching { uri.openUri(o.issues.singleOrNull()?.url ?: OutageWatch.BOARD) } }) { Text(tr("Betriebsstatus öffnen")) }
            }
        },
    )
}

private fun period(i: OutageWatch.Issue): String? = when {
    i.from != null && i.to != null -> tr("{0} bis {1}", OutageWatch.date(i.from), OutageWatch.date(i.to))
    i.from != null -> tr("seit {0}", OutageWatch.date(i.from))
    else -> null
}

/** The current disruption above the models, also after its popup was closed; nothing without one. */
@Composable
internal fun OutageCard(c: AppContainer) {
    val o = c.outages.outage.collectAsState().value ?: return
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = LocalChatLook.current.card)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title(o), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = if (o.kind == Kind.ANNOUNCED) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error)
            Text(o.sentence, style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = c.outages::show) { Text(tr("Details")) }
        }
    }
}

/** Einstellungen › API-Zugang: the current state and the switch. */
@Composable
internal fun OutageSettings(c: AppContainer) {
    var auto by remember { mutableStateOf(c.outages.auto) }
    val scope = rememberCoroutineScope()
    val checked by c.outages.checked.collectAsState()
    val checking by c.outages.checking.collectAsState()
    val outage by c.outages.outage.collectAsState()
    OutageCard(c)
    checked?.let { s ->
        val time = java.text.SimpleDateFormat("HH:mm", java.util.Locale.GERMANY).format(java.util.Date(s.at))
        val works = s.result == OutageWatch.Result.WORKS && outage?.kind != Kind.MODELS_DOWN
        Text(
            when (s.result) {
                OutageWatch.Result.WORKS -> tr("Uni-Server antwortet (zuletzt geprüft um {0} Uhr).", time)
                OutageWatch.Result.GONE -> tr("Uni-Server nicht erreichbar (zuletzt geprüft um {0} Uhr).", time)
                OutageWatch.Result.OFFLINE -> tr("Keine Internetverbindung (zuletzt geprüft um {0} Uhr).", time)
                OutageWatch.Result.UNUSED -> tr("Wird nicht geprüft: Der Uni-Server ist gerade nicht in Benutzung.")
            },
            style = MaterialTheme.typography.bodySmall,
            color = if (works) LocalChatLook.current.success else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    TextButton(enabled = !checking, onClick = { scope.launch { c.outages.check() } }) { Text(if (checking) tr("Wird geprüft …") else tr("Jetzt auf Störungen prüfen")) }
    ToggleRow(
        tr("Bei Störungen Bescheid geben"),
        tr("Antwortet der Uni-Server nicht oder nur über VPN, zeigt Kana ein Fenster mit Grund und Dauer. Dafür liest die App öffentliche Statusseiten der TU Dresden – ohne API-Key und ohne Inhalte."),
        auto,
    ) {
        auto = it
        c.outages.auto = it
    }
}
