package com.innovify.skillswap.finaldemonstration.presentation

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavHostController
import com.innovify.skillswap.R
import com.innovify.skillswap.finaldemonstration.domain.FinalDemonstration
import com.innovify.skillswap.finaldemonstration.domain.isFarEnoughAhead
import com.innovify.skillswap.shared.application.Texts
import com.innovify.skillswap.shared.presentation.components.rememberTexts
import java.util.Locale
import com.innovify.skillswap.shared.presentation.theme.Error
import com.innovify.skillswap.shared.presentation.theme.ErrorContainer
import com.innovify.skillswap.shared.presentation.theme.NeutralBorder
import com.innovify.skillswap.shared.presentation.theme.NeutralSurface
import com.innovify.skillswap.shared.presentation.theme.SkillBlue
import com.innovify.skillswap.shared.presentation.theme.SkillBlueContainer
import com.innovify.skillswap.shared.presentation.theme.Success
import com.innovify.skillswap.shared.presentation.theme.SuccessContainer
import com.innovify.skillswap.shared.presentation.theme.TextSecondary
import com.innovify.skillswap.shared.presentation.theme.Warning
import com.innovify.skillswap.shared.presentation.theme.WarningContainer
import com.innovify.skillswap.finaldemonstration.application.FinalDemonstrationViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import com.innovify.skillswap.shared.presentation.components.ScreenTopBar
import com.innovify.skillswap.shared.presentation.components.StatusChip
import com.innovify.skillswap.shared.presentation.components.localDate
import com.innovify.skillswap.shared.presentation.components.OfflineBanner
import com.innovify.skillswap.finaldemonstration.presentation.DemonstrationVideo

// US28 · Programación de la demostración final: modalidad, fecha y hora; luego muestra su estado y el resultado.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Demonstration(viewModel: FinalDemonstrationViewModel, context: Context, nav: NavHostController) {

    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var working by remember { mutableStateOf(false) }
    // true: tras una demostración rechazada, el Estudiante quiere programar otra
    var scheduleAnother by remember { mutableStateOf(false) }
    var modality by rememberSaveable { mutableStateOf("AdvancedProject") }
    var chosen by remember { mutableStateOf<LocalDateTime?>(null) }
    var formError by remember { mutableStateOf<String?>(null) }
    // Qué calendario está abierto: "schedule" (formulario) o "reschedule" (mover la programada)
    var pickFor by remember { mutableStateOf<String?>(null) }
    var confirmCancel by remember { mutableStateOf(false) }

    fun load() {
        loading = true
        error = null
        // La red va en hilo IO (como en la plantilla del profe)
        viewModel.viewModelScope.launch(Dispatchers.IO) {
            val ok = viewModel.loadDemonstration()
            withContext(Dispatchers.Main) {
                loading = false
                error = if (ok) null else viewModel.errorMessage
            }
        }
    }

    // Ejecuta una acción de red y avisa el resultado
    fun act(success: String, action: suspend () -> Boolean) {
        working = true
        viewModel.viewModelScope.launch(Dispatchers.IO) {
            val ok = action()
            withContext(Dispatchers.Main) {
                working = false
                Toast.makeText(context, if (ok) success else viewModel.errorMessage, Toast.LENGTH_LONG).show()
                if (ok) {
                    scheduleAnother = false
                    chosen = null
                }
            }
        }
    }

    LaunchedEffect(Unit) { load() }

    val demo = viewModel.demonstration
    val showForm = demo == null || (scheduleAnother && demo.status == "Rejected")

    // The Verificador is shown by public username; it is read again only when the assigned one changes
    LaunchedEffect(demo?.verifierUserId) {
        viewModel.verifierUsername = null
        demo?.verifierUserId?.let { id -> withContext(Dispatchers.IO) { viewModel.loadVerifierUsername(id) } }
    }

    if (pickFor != null) {
        DateTimeDialogs(
            initial = chosen ?: LocalDateTime.now().plusDays(2).withHour(10).withMinute(0).withSecond(0).withNano(0),
            onDismiss = { pickFor = null },
            onPicked = { moment ->
                val target = pickFor
                pickFor = null
                if (target == "reschedule") {
                    val instant = moment.atZone(ZoneId.systemDefault()).toInstant()
                    if (!isFarEnoughAhead(instant)) {
                        Toast.makeText(context, context.getString(R.string.demo_too_soon), Toast.LENGTH_LONG).show()
                    } else {
                        act(context.getString(R.string.demo_rescheduled)) { viewModel.rescheduleDemonstration(instant) }
                    }
                } else {
                    chosen = moment
                    formError = null
                }
            }
        )
    }

    if (confirmCancel) {
        AlertDialog(
            onDismissRequest = { confirmCancel = false },
            title = { Text(text = stringResource(R.string.demo_cancel_title)) },
            text = { Text(text = stringResource(R.string.demo_cancel_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmCancel = false
                    act(context.getString(R.string.demo_cancelled)) { viewModel.cancelDemonstration() }
                }) { Text(text = stringResource(R.string.plan_cancel_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmCancel = false }) { Text(text = stringResource(R.string.common_back)) }
            }
        )
    }

    val texts = rememberTexts()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = 40.dp, bottom = 32.dp, start = 16.dp, end = 24.dp)
    ) {
        ScreenTopBar(title = stringResource(R.string.demo_title), onBack = { nav.popBackStack() })
        OfflineBanner(viewModel.connectivity, viewModel.showingCache)

        Column(modifier = Modifier.padding(start = 8.dp)) {
            if (loading) {
                Text(text = stringResource(R.string.common_loading), style = MaterialTheme.typography.bodyLarge)
            } else if (error != null) {
                Text(text = error ?: "", style = MaterialTheme.typography.bodyMedium, color = Error)
                Button(
                    enabled = viewModel.connectivity.isOnline,
                    onClick = { load() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp)
                        .height(52.dp)
                ) {
                    Text(
                        text = stringResource(
                            if (viewModel.connectivity.isOnline) R.string.common_retry else R.string.common_needs_internet
                        )
                    )
                }
            } else if (showForm) {
                // ---------------------------------------------------- PROGRAMAR
                Text(text = stringResource(R.string.demo_schedule_title), style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = stringResource(R.string.demo_schedule_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                )

                Text(
                    text = stringResource(R.string.demo_modality),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                ModalityCard(
                    selected = modality == "AdvancedProject",
                    enabled = !working,
                    title = modalityLabel(texts, "AdvancedProject"),
                    description = stringResource(R.string.demo_modality_project_body),
                    onSelect = { modality = "AdvancedProject" }
                )
                ModalityCard(
                    selected = modality == "SupervisedExam",
                    enabled = !working,
                    title = modalityLabel(texts, "SupervisedExam"),
                    description = stringResource(R.string.demo_modality_exam_body),
                    onSelect = { modality = "SupervisedExam" }
                )

                Text(
                    text = stringResource(R.string.demo_date_time),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(top = 8.dp, bottom = 8.dp)
                )
                OutlinedButton(
                    enabled = !working,
                    onClick = { pickFor = "schedule" },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text(
                        text = chosen?.format(DateTimeFormatter.ofPattern(stringResource(R.string.format_date_time), Locale.US))
                            ?: stringResource(R.string.demo_pick_date_time)
                    )
                }
                Text(
                    text = formError ?: stringResource(R.string.demo_ahead_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (formError != null) Error else TextSecondary,
                    modifier = Modifier.padding(top = 4.dp)
                )

                Button(
                    enabled = !working && viewModel.connectivity.isOnline,
                    onClick = {
                        val moment = chosen
                        if (moment == null) {
                            formError = context.getString(R.string.demo_error_pick_moment)
                        } else {
                            val instant = moment.atZone(ZoneId.systemDefault()).toInstant()
                            if (!isFarEnoughAhead(instant)) {
                                formError = context.getString(R.string.demo_too_soon)
                            } else {
                                act(context.getString(R.string.demo_scheduled)) { viewModel.scheduleDemonstration(modality, instant) }
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 24.dp)
                        .height(52.dp)
                ) {
                    Text(
                        text = stringResource(
                            when {
                                working -> R.string.demo_scheduling
                                !viewModel.connectivity.isOnline -> R.string.demo_schedule_offline
                                else -> R.string.demo_schedule
                            }
                        )
                    )
                }
                if (demo != null) {
                    TextButton(onClick = { scheduleAnother = false }, modifier = Modifier.padding(top = 8.dp)) {
                        Text(text = stringResource(R.string.demo_back_to_result))
                    }
                }
            } else if (demo != null) {
                // ---------------------------------------------------- ESTADO
                val look = lookOf(texts, demo)
                StatusChip(text = look.label, color = look.color, container = look.container)
                Text(
                    text = modalityLabel(texts, demo.modality),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(top = 12.dp)
                )
                Text(
                    text = look.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                )

                Card(
                    colors = CardDefaults.cardColors(containerColor = NeutralSurface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        DetailRow(stringResource(R.string.demo_date_time), localDate(demo.scheduledAt, texts))
                        DetailRow(stringResource(R.string.demo_skill), demo.skillTag.replace('-', ' '))
                        DetailRow(stringResource(R.string.demo_verifier), verifierLabel(texts, viewModel.verifierUsername))
                        if (demo.hasVideo) {
                            DetailRow(stringResource(R.string.demo_video_sent), localDate(demo.videoSubmittedAt, texts))
                        }
                        if (demo.isReviewed()) {
                            DetailRow(stringResource(R.string.demo_score), "${demo.score ?: "—"} / 100")
                            DetailRow(
                                stringResource(R.string.demo_feedback),
                                demo.feedback?.ifBlank { null } ?: stringResource(R.string.demo_no_feedback)
                            )
                        }
                    }
                }

                if (demo.canUploadVideo()) {
                    Button(
                        enabled = !working,
                        onClick = { nav.navigate("DemonstrationVideo") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 24.dp)
                            .height(52.dp)
                    ) { Text(text = stringResource(if (demo.hasVideo) R.string.demo_replace_video else R.string.demo_record_video)) }
                }
                if (demo.canReschedule()) {
                    OutlinedButton(
                        enabled = !working && viewModel.connectivity.isOnline,
                        onClick = { pickFor = "reschedule" },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                            .height(52.dp)
                    ) { Text(text = stringResource(R.string.demo_reschedule)) }
                    TextButton(
                        enabled = !working && viewModel.connectivity.isOnline,
                        onClick = { confirmCancel = true },
                        modifier = Modifier.padding(top = 4.dp)
                    ) { Text(text = stringResource(R.string.demo_cancel_button), color = Error) }
                }
                if (demo.status == "Rejected") {
                    Button(
                        onClick = { scheduleAnother = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 24.dp)
                            .height(52.dp)
                    ) { Text(text = stringResource(R.string.demo_schedule_another)) }
                }
                TextButton(enabled = !working, onClick = { load() }, modifier = Modifier.padding(top = 8.dp)) {
                    Text(text = stringResource(R.string.demo_refresh_status))
                }
            }
        }
    }

}

// Texto y colores del estado (nunca solo color: el chip siempre lleva texto)
private class StatusLook(val label: String, val message: String, val color: Color, val container: Color)

private fun lookOf(texts: Texts, demo: FinalDemonstration): StatusLook {
    val label = demonstrationStatusLabel(texts, demo.status)
    return when (demo.status) {
        "Scheduled" -> StatusLook(label, texts.get(R.string.demo_message_scheduled), SkillBlue, SkillBlueContainer)
        "VideoSubmitted" -> StatusLook(label, texts.get(R.string.demo_message_in_review), Warning, WarningContainer)
        "Approved" -> StatusLook(label, texts.get(R.string.demo_message_approved), Success, SuccessContainer)
        "Rejected" -> StatusLook(label, texts.get(R.string.demo_message_rejected), Error, ErrorContainer)
        else -> StatusLook(label, "", TextSecondary, NeutralSurface)
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
            modifier = Modifier.weight(0.4f)
        )
        Text(text = value, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(0.6f))
    }
}

// Tarjeta de una modalidad: radio + nombre + descripción
@Composable
private fun ModalityCard(selected: Boolean, enabled: Boolean, title: String, description: String, onSelect: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (selected) SkillBlueContainer else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) SkillBlue else NeutralBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .clickable(enabled = enabled, onClick = onSelect)
    ) {
        Row(modifier = Modifier.padding(12.dp)) {
            RadioButton(selected = selected, onClick = onSelect, enabled = enabled)
            Column(modifier = Modifier.padding(start = 4.dp, top = 12.dp)) {
                Text(text = title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
    }
}

// Primero el calendario (desde mañana) y luego la hora. Devuelve la fecha y hora elegidas en la zona del teléfono.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateTimeDialogs(initial: LocalDateTime, onDismiss: () -> Unit, onPicked: (LocalDateTime) -> Unit) {
    var step by remember { mutableStateOf(0) }
    var date by remember { mutableStateOf(initial.toLocalDate()) }

    if (step == 0) {
        val today = LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val state = rememberDatePickerState(
            initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis >= today
            }
        )
        DatePickerDialog(
            onDismissRequest = onDismiss,
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        date = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                        step = 1
                    }
                }) { Text(text = stringResource(R.string.common_next)) }
            },
            dismissButton = { TextButton(onClick = onDismiss) { Text(text = stringResource(R.string.common_cancel)) } }
        ) {
            DatePicker(state = state)
        }
    } else {
        val time = rememberTimePickerState(initialHour = initial.hour, initialMinute = 0, is24Hour = true)
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(text = stringResource(R.string.demo_pick_time)) },
            text = { TimePicker(state = time) },
            confirmButton = {
                TextButton(onClick = {
                    onPicked(LocalDateTime.of(date, LocalTime.of(time.hour, time.minute)))
                }) { Text(text = stringResource(R.string.common_accept)) }
            },
            dismissButton = { TextButton(onClick = { step = 0 }) { Text(text = stringResource(R.string.common_back)) } }
        )
    }
}
