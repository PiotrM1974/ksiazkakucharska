package pl.ksiazkakucharska.ui

import android.os.SystemClock
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.delay
import pl.ksiazkakucharska.domain.catalog.RecipeStep

@Composable
internal fun TimerBar(step: RecipeStep, timer: KitchenTimer?, set: (KitchenTimer?) -> Unit, nextInstruction: String? = null, compact: Boolean = false) {
    var stop by rememberSaveable { mutableStateOf(false) }
    if (timer == null) {
        var choose by rememberSaveable(step) { mutableStateOf(false) }
        val options = remember(step) { timerOptions(step.instruction, step.durationMinutes) }
        val main = options.firstOrNull()
        val reminder = remember(step, nextInstruction) {
            halfwayAction(step.instruction, nextInstruction.takeIf { main != null })
        }
        val preset = options.singleOrNull()?.takeIf { it.fixed && reminder == null }
        fun begin(seconds: Int, action: String?) {
            set(KitchenTimer.startSeconds(step.order, seconds, SystemClock.elapsedRealtime(), action))
            choose = false
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            FilledTonalButton({ if (!compact && preset != null) begin(preset.firstSeconds, null) else choose = true },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = .48f),
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer),
                contentPadding = PaddingValues(horizontal = 10.dp), modifier = Modifier.heightIn(min = 52.dp)) {
                Glyph(Mark.Clock, Modifier.size(21.dp))
                Spacer(Modifier.width(7.dp))
                Text(when {
                    compact -> "Minutnik"
                    main == null -> "Ustaw minutnik"
                    preset != null -> "Start · ${main.label}"
                    options.size > 1 && main.action.length <= 14 -> "${main.action} · ${main.label} ▾"
                    else -> "Wybierz · ${main.label}"
                }, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 19.sp)
            }
            if (!compact && preset != null) TextButton({ choose = true }, contentPadding = PaddingValues(6.dp)) { Text("Zmień czas") }
        }
        if (choose) TimerDialog(options, reminder, { choose = false }, ::begin)
        return
    }
    var now by remember(timer) { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    val left = timer.seconds(now)
    val halfway = timer.reminderDue(now)
    LaunchedEffect(timer) {
        while (timer.deadline != null && timer.remaining(now) > 0L) {
            delay(250)
            now = SystemClock.elapsedRealtime()
        }
    }
    LaunchedEffect(halfway, left == 0L) {
        if (left == 0L || halfway) {
            if (left == 0L) stop = false
            val tone = runCatching { ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80) }.getOrNull()
            try { tone?.startTone(if (halfway) ToneGenerator.TONE_PROP_BEEP else ToneGenerator.TONE_PROP_BEEP2, 650); delay(800) }
            finally { tone?.release() }
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (!compact) Text("Krok ${timer.step}", style = MaterialTheme.typography.labelMedium)
            Text("%02d:%02d".format(left / 60, left % 60), fontSize = if (compact) 17.sp else 21.sp, lineHeight = 24.sp,
                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
        FilledTonalButton({ set(timer.toggle(SystemClock.elapsedRealtime())) }, contentPadding = PaddingValues(horizontal = if (compact) 6.dp else 14.dp),
            modifier = Modifier.heightIn(min = 48.dp)) { Text(if (timer.deadline == null) "Wznów" else "Pauza") }
        IconButton({ stop = true }, Modifier.semantics { contentDescription = "Zatrzymaj minutnik" }) {
            Glyph(Mark.Close, color = MaterialTheme.colorScheme.error)
        }
    }
    if (left == 0L) AlertDialog(onDismissRequest = { set(null) },
        title = { Text("Czas minął") }, text = { Text("Sprawdź potrawę. Minutnik z kroku ${timer.step} zakończył odliczanie.") },
        dismissButton = {
            if (timer.initialSeconds > 0) TextButton({
                set(KitchenTimer.startSeconds(timer.step, timer.initialSeconds, SystemClock.elapsedRealtime(), timer.reminder))
            }) { Text("Powtórz") }
        },
        confirmButton = { Button({ set(null) }) { Text("Rozumiem") } })
    else if (stop) AlertDialog(onDismissRequest = { stop = false },
        title = { Text("Zatrzymać minutnik z kroku ${timer.step}?") },
        dismissButton = { TextButton({ stop = false }) { Text("Anuluj") } },
        confirmButton = { Button({ stop = false; set(null) }) { Text("Zatrzymaj") } })
    else if (halfway) {
        val acknowledge = { set(timer.copy(reminder = null)) }
        AlertDialog(onDismissRequest = acknowledge,
            title = { Text("Połowa czasu · krok ${timer.step}") },
            text = { Text("${timer.reminder}. Minutnik nadal odlicza czas.") },
            confirmButton = { Button(acknowledge) { Text("Rozumiem") } })
    }
}

@Composable
private fun TimerDialog(
    options: List<TimerOption>,
    reminder: String?,
    dismiss: () -> Unit,
    begin: (Int, String?) -> Unit,
) {
    var selected by rememberSaveable { mutableIntStateOf(0) }
    val option = options.getOrNull(selected)
    var minutes by rememberSaveable { mutableStateOf(option?.range?.first?.toString().orEmpty()) }
    var edited by rememberSaveable { mutableStateOf(false) }
    var remind by rememberSaveable { mutableStateOf(true) }
    val secondsMode = option?.inSeconds == true
    val duration = if (secondsMode) minutes.toIntOrNull()?.takeIf { it in 1..86400 }
        else timerMinutes(minutes)?.times(60)
    val invalid = edited && duration == null
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text("Ustaw minutnik") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (options.size > 1) Column(Modifier.selectableGroup()) {
                    options.forEachIndexed { index, item ->
                        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            .selectable(selected == index, role = Role.RadioButton) {
                                selected = index
                                minutes = item.range.first.toString()
                                edited = false
                            }, verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected == index, onClick = null)
                            Spacer(Modifier.width(10.dp))
                            Text("${index + 1}. ${item.action} · ${item.label}", fontWeight = FontWeight.Medium)
                        }
                    }
                }
                if (option != null && !option.fixed) {
                    if (options.size == 1) Text("W przepisie · ${option.label}")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        option.shortcuts.forEach { value ->
                            OutlinedButton({ minutes = value.toString() }, Modifier.weight(1f).heightIn(min = 48.dp),
                                contentPadding = PaddingValues(2.dp)) { Text("$value ${option.unit}") }
                        }
                    }
                }
                OutlinedTextField(minutes, { minutes = it; edited = true }, Modifier.fillMaxWidth(),
                    label = { Text(if (secondsMode) "Sekundy (1–86400)" else "Minuty (1–1440)") }, singleLine = true, isError = invalid,
                    supportingText = if (invalid) {{ Text(if (secondsMode) "Podaj od 1 do 86400 sekund." else "Wpisz pełną liczbę minut od 1 do 1440.") }} else null,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number))
                if (reminder != null && selected == 0) {
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(remind, role = Role.Checkbox) { remind = it },
                        verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(remind, onCheckedChange = null)
                        Spacer(Modifier.width(10.dp))
                        Text("Przypomnij w połowie · $reminder")
                    }
                }
            }
        },
        dismissButton = { TextButton(dismiss) { Text("Anuluj") } },
        confirmButton = {
            Button({ if (duration != null) begin(duration, reminder.takeIf { selected == 0 && remind }) },
                enabled = duration != null) { Text("Uruchom") }
        },
    )
}
