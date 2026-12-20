package io.github.thepytales.llmhub.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.thepytales.llmhub.AppContainer
import io.github.thepytales.llmhub.agent.FlowStep
import io.github.thepytales.llmhub.agent.LoraFlow
import io.github.thepytales.llmhub.agent.LoraFlows
import io.github.thepytales.llmhub.data.BatchItem
import io.github.thepytales.llmhub.data.BatchJob
import io.github.thepytales.llmhub.transcribe.SpeechState
import io.github.thepytales.llmhub.update.Updates

/**
 * Eine Stelle für laufende Arbeiten (APD-23, Vorschlag A7): Transkriptionen, Stapel, Downloads (Modelle, Updates) und
 * Kanas Abläufe an einem Ort – mit Fortschritt, Abbrechen und einem Hinweis, wenn etwas fertig ist. Vorher zeigte jedes
 * Werkzeug seinen Fortschritt nur auf der eigenen Seite; wer weiterarbeitete, sah nicht mehr, was noch lief.
 *
 * Am PC steht der Knopf unten in der Seitenleiste neben den Einstellungen, ohne Seitenleiste (schmales Fenster,
 * Android) schwebt er unten links. Er erscheint nur, solange etwas läuft oder gerade fertig wurde.
 */
object RunningWork {
    enum class Kind(val label: String, val icon: ImageVector) {
        TRANSCRIPTION(trLater("Transkription"), Icons.Outlined.GraphicEq),
        BATCH(trLater("Stapel"), Icons.Outlined.Checklist),
        DOWNLOAD(trLater("Download"), Icons.Outlined.Download),
        KANA(trLater("Kana"), Icons.Outlined.AutoAwesome),
        UPDATE(trLater("Update"), Icons.Outlined.SystemUpdate),
    }

    /**
     * One piece of work. [progress] 0..1, null when unknown (a spinning ring). [route] opens the place where it runs or
     * its result; [cancel] stops it (null: it cannot be stopped from here). [doneRoute] opens the result once it is done.
     */
    data class Work(
        val id: String,
        val kind: Kind,
        val title: String,
        val detail: String,
        val progress: Float?,
        val route: String? = null,
        val cancel: (() -> Unit)? = null,
        val cancelLabel: String = trLater("Abbrechen"),
    )

    /** What finished: shown as a hint with „Öffnen“ ([route]) or as an error. */
    data class Finished(val title: String, val route: String?, val failed: Boolean)

    /**
     * Everything that runs now, from the states of the tools. Pure (no Compose, no I/O), so the tests can feed it.
     * [actions] carries out Abbrechen; null leaves the buttons out (tests).
     */
    fun collect(
        speech: SpeechState,
        batches: List<BatchJob>,
        update: Updates.State,
        commandModel: Double?,
        piiModel: Double?,
        flows: List<LoraFlow>,
        actions: Actions? = null,
    ): List<Work> = buildList {
        speech.jobs.filter { it.active }.forEach { j ->
            add(
                Work(
                    "speech:${j.id}", Kind.TRANSCRIPTION, j.name,
                    if (j.status == "queued") tr("Wartet auf den Start") else j.stage.ifBlank { tr("Läuft") } + (j.eta?.let { " · " + tr("noch {0}", etaLabel(it)) } ?: ""),
                    if (j.status == "queued") null else j.progress.toFloat().coerceIn(0f, 1f),
                    route = "transcripts", cancel = actions?.let { a -> { a.cancelTranscription(j.id) } },
                ),
            )
        }
        speech.models.filter { it.downloading != null }.forEach { m ->
            add(Work("speechmodel:${m.id}", Kind.DOWNLOAD, tr("Sprachmodell {0}", m.name), tr("Wird geladen"), m.downloading!!.toFloat(), route = "transcripts", cancel = actions?.let { a -> { a.cancelSpeechModel(m.id) } }))
        }
        batches.filter { it.state == BatchJob.RUNNING }.forEach { b ->
            val total = b.items.size.coerceAtLeast(1)
            add(
                Work(
                    "batch:${b.id}", Kind.BATCH, b.title, tr("{0} von {1} Dateien", b.done, b.items.size) + if (b.failed > 0) " · " + tr("{0} mit Fehler", b.failed) else "",
                    b.done.toFloat() / total, route = "batches", cancel = actions?.let { a -> { a.pauseBatch(b.id) } }, cancelLabel = trLater("Anhalten"),
                ),
            )
        }
        if (update is Updates.State.Downloading) {
            add(Work("update", Kind.UPDATE, tr("Version {0}", update.info.version), update.step.ifBlank { tr("Wird geladen") }, update.progress.coerceIn(0f, 1f), route = "settings/updates", cancel = actions?.let { a -> { a.cancelUpdate() } }))
        }
        commandModel?.let { p -> add(Work("download:befehle", Kind.DOWNLOAD, tr("Kana Befehle"), tr("Wird geladen"), p.toFloat(), route = "settings/lora", cancel = actions?.let { a -> { a.cancelCommandModel() } })) }
        piiModel?.let { p -> add(Work("download:pii", Kind.DOWNLOAD, tr("Erkennungsmodell der Pseudonymisierung"), tr("Wird geladen"), p.toFloat(), route = "settings/privacy", cancel = actions?.let { a -> { a.cancelPiiModel() } })) }
        flows.filter { it.state == LoraFlow.RUNNING || it.state == LoraFlow.PAUSED }.forEach { f ->
            val steps = f.steps.filter { it.enabled }
            val done = steps.count { it.status == FlowStep.DONE || it.status == FlowStep.SKIPPED }
            val now = steps.firstOrNull { it.status == FlowStep.RUNNING || it.status == FlowStep.CONFIRM }
            val detail = when {
                f.state == LoraFlow.PAUSED -> tr("Angehalten")
                now?.status == FlowStep.CONFIRM -> tr("Wartet auf dich: {0}", now.title)
                now != null -> now.title
                else -> tr("{0} von {1} Schritten", done, steps.size)
            }
            add(Work("flow:${f.id}", Kind.KANA, f.wish, detail, done.toFloat() / steps.size.coerceAtLeast(1), route = null, cancel = actions?.let { a -> { a.cancelFlow(f.id) } }))
        }
    }

    /** Where the buttons of the panel go (the app's container; a fake in tests). */
    interface Actions {
        fun cancelTranscription(id: String)
        fun cancelSpeechModel(id: String)
        fun pauseBatch(id: String)
        fun cancelUpdate()
        fun cancelCommandModel()
        fun cancelPiiModel()
        fun cancelFlow(id: String)
    }

    fun actions(c: AppContainer): Actions = object : Actions {
        override fun cancelTranscription(id: String) = c.transcription.cancel(id)
        override fun cancelSpeechModel(id: String) { c.transcription.cancelDownload(id) }
        override fun pauseBatch(id: String) = c.batchRunner.pause(id)
        override fun cancelUpdate() = Updates.cancelDownload()
        override fun cancelCommandModel() = c.commandModel.cancelInstall()
        override fun cancelPiiModel() = c.piiModel.cancelInstall()
        override fun cancelFlow(id: String) = LoraFlows.cancel(c, id)
    }

    /**
     * What finished between [before] and [now]: work that ran and is gone. A transcription names its transcript, a batch
     * its result page; failures come from the tools' own states ([speech], [batches]).
     */
    fun finished(before: List<Work>, now: List<Work>, speech: SpeechState, batches: List<BatchJob>): List<Finished> {
        val still = now.map { it.id }.toSet()
        return before.filter { it.id !in still }.mapNotNull { w ->
            when (w.kind) {
                Kind.TRANSCRIPTION -> {
                    val j = speech.jobs.firstOrNull { "speech:${it.id}" == w.id } ?: return@mapNotNull Finished(w.title, "transcripts", false)
                    if (j.status == "cancelled") null
                    else Finished(w.title, j.transcriptId?.let { "transcript/$it" } ?: "transcripts", failed = j.error != null || j.status == "error")
                }
                Kind.BATCH -> {
                    val b = batches.firstOrNull { "batch:${it.id}" == w.id }
                    if (b == null || b.state == BatchJob.PAUSED) null else Finished(w.title, "batches", failed = b.items.any { it.status == BatchItem.FAILED } && b.done == 0)
                }
                Kind.UPDATE -> null // the update asks itself before restarting (UpdatePrompt)
                else -> Finished(w.title, w.route, false)
            }
        }
    }

    private fun etaLabel(sec: Double): String = if (sec < 60) tr("unter einer Minute") else tr("ca. {0} Min.", ((sec + 59) / 60).toInt())
}

/** The running work of the app, live. */
@Composable
fun rememberRunningWork(c: AppContainer): List<RunningWork.Work> {
    val speech by c.transcription.state.collectAsState()
    val batches by c.batches.jobs.collectAsState()
    val update by Updates.state.collectAsState()
    val command by c.commandModel.state.collectAsState()
    val pii by c.piiModel.state.collectAsState()
    val flows by LoraFlows.flows(c).collectAsState()
    val actions = remember(c) { RunningWork.actions(c) }
    val work = remember(speech, batches, update, command.progress, pii.progress, flows) {
        RunningWork.collect(speech, batches, update, command.progress, pii.progress, flows, actions)
    }
    // Fertig-Hinweis: what ran and is gone now gets a hint with „Öffnen“ (or an error).
    var before by remember { mutableStateOf(work) }
    LaunchedEffect(work) {
        RunningWork.finished(before, work, speech, batches).forEach { f ->
            if (f.failed) Notices.show(Notices.Notice(tr("Nicht fertig geworden: {0}", f.title), action = f.route?.let { tr("Ansehen") }, onAction = f.route?.let { r -> { LoraHost.go(r) } }, error = true))
            else Notices.show(Notices.Notice(tr("Fertig: {0}", f.title), action = f.route?.let { tr("Öffnen") }, onAction = f.route?.let { r -> { LoraHost.go(r) } }))
        }
        before = work
    }
    return work
}

/**
 * The button of the running work: a ring with the overall progress and the number of pieces; a click opens the panel
 * with each piece, its progress, Öffnen and Abbrechen. Nothing while nothing runs. [floating]: its own surface with a
 * shadow (no side menu around it).
 */
@Composable
fun RunningWorkButton(c: AppContainer, onNavigate: (String) -> Unit, modifier: Modifier = Modifier, floating: Boolean = false) {
    val work = rememberRunningWork(c)
    RunningWorkButton(work, onNavigate, modifier, floating)
}

@Composable
internal fun RunningWorkButton(work: List<RunningWork.Work>, onNavigate: (String) -> Unit, modifier: Modifier = Modifier, floating: Boolean = false, startOpen: Boolean = false) {
    if (work.isEmpty()) return
    var open by remember { mutableStateOf(startOpen) }
    val known = work.mapNotNull { it.progress }
    val overall = if (known.size == work.size) known.average().toFloat() else null
    val label = if (work.size == 1) tr("1 laufende Arbeit") else tr("{0} laufende Arbeiten", work.size)
    val brand = LocalChatLook.current.brand
    Box(modifier) {
        Surface(
            shape = CircleShape,
            color = if (floating) LocalChatLook.current.card else MaterialTheme.colorScheme.surface.copy(alpha = 0f),
            shadowElevation = if (floating) 6.dp else 0.dp,
            border = if (floating) appFloatingBorder() else null,
            modifier = Modifier.size(44.dp),
        ) {
            Box(
                Modifier
                    .clickable(onClickLabel = tr("Laufende Arbeiten zeigen")) { open = true }
                    .semantics { contentDescription = label; liveRegion = LiveRegionMode.Polite },
                contentAlignment = Alignment.Center,
            ) {
                if (overall != null) CircularProgressIndicator(progress = { overall }, color = brand, strokeWidth = 3.dp, modifier = Modifier.size(34.dp))
                else CircularProgressIndicator(color = brand, strokeWidth = 3.dp, modifier = Modifier.size(34.dp))
                Text("${work.size}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
            }
        }
        DropdownMenu(open, onDismissRequest = { open = false }) {
            Column(Modifier.width(340.dp).padding(horizontal = 14.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(tr("Laufende Arbeiten"), style = MaterialTheme.typography.titleSmall)
                work.forEach { w -> RunningWorkRow(w, onOpen = w.route?.let { r -> { open = false; onNavigate(r) } }) }
            }
        }
    }
}

/** One piece of work in the panel: picture, title, what happens now, progress; Öffnen and Abbrechen at the right. */
@Composable
private fun RunningWorkRow(w: RunningWork.Work, onOpen: (() -> Unit)?) {
    val brand = LocalChatLook.current.brand
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(34.dp).background(brand.copy(alpha = 0.10f), RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
            Icon(w.kind.icon, contentDescription = tr(w.kind.label), tint = brand, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(w.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(w.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(5.dp))
            if (w.progress != null) LinearProgressIndicator(progress = { w.progress }, color = brand, modifier = Modifier.fillMaxWidth())
            else LinearProgressIndicator(color = brand, modifier = Modifier.fillMaxWidth())
        }
        Spacer(Modifier.width(4.dp))
        if (onOpen != null) IconButton(onClick = onOpen, modifier = Modifier.size(34.dp)) {
            Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = tr("Öffnen") + ": " + w.title, modifier = Modifier.size(18.dp))
        }
        w.cancel?.let { stop ->
            IconButton(onClick = stop, modifier = Modifier.size(34.dp)) {
                Icon(if (w.cancelLabel == "Anhalten") Icons.Outlined.Pause else Icons.Outlined.Close, contentDescription = tr(w.cancelLabel) + ": " + w.title, modifier = Modifier.size(18.dp))
            }
        }
    }
}
