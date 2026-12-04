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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavHostController
import com.innovify.skillswap.R
import com.innovify.skillswap.finaldemonstration.domain.FinalDemonstration
import com.innovify.skillswap.shared.application.Texts
import com.innovify.skillswap.shared.presentation.components.rememberTexts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import com.innovify.skillswap.finaldemonstration.domain.formatCountdown
import com.innovify.skillswap.shared.presentation.design.FlowIcons
import com.innovify.skillswap.shared.presentation.design.InfoCard
import com.innovify.skillswap.shared.presentation.theme.SkillBlueDark
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import com.innovify.skillswap.shared.presentation.components.ScreenTopBar
import com.innovify.skillswap.shared.presentation.components.StatusChip
import com.innovify.skillswap.shared.presentation.components.localDate
import com.innovify.skillswap.shared.presentation.components.OfflineBanner
import com.innovify.skillswap.finaldemonstration.presentation.DemonstrationVideo

// US28 · Demostración final: el Estudiante elige la modalidad, lee el plazo que tendrá y presiona "Iniciar".
// Luego ve las instrucciones, la cuenta regresiva hasta dueAt, el video y el resultado.
@Composable
fun Demonstration(viewModel: FinalDemonstrationViewModel, context: Context, nav: NavHostController) {

    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var working by remember { mutableStateOf(false) }
    // true: tras una demostración rechazada o vencida, el Estudiante quiere iniciar otra
    var startAnother by remember { mutableStateOf(false) }
    var modality by rememberSaveable { mutableStateOf("AdvancedProject") }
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
                if (ok) startAnother = false
            }
        }
    }

    LaunchedEffect(Unit) { load() }

    val demo = viewModel.demonstration
    val showStart = demo == null || (startAnother && demo.canStartAnother())

    // The Verificador is shown by public username; it is read again only when the assigned one changes
    LaunchedEffect(demo?.verifierUserId) {
        viewModel.verifierUsername = null
        demo?.verifierUserId?.let { id -> withContext(Dispatchers.IO) { viewModel.loadVerifierUsername(id) } }
    }

    // Cuenta regresiva: se actualiza cada segundo mientras la demostración está en curso
    var now by remember { mutableStateOf(Instant.now()) }
    LaunchedEffect(demo?.id, demo?.status) {
        while (demo != null && (demo.isInProgress() || demo.status == "VideoSubmitted")) {
            now = Instant.now()
            delay(1000)
        }
    }
    // Al llegar a cero sin video el backend la marca como vencida al leerla: se vuelve a leer una vez
    val timeUp = demo != null && demo.isInProgress() && !demo.hasVideo && demo.timeLeft(now)?.isZero == true
    LaunchedEffect(timeUp) {
        if (timeUp) {
            delay(2000)
            load()
        }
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
            } else if (showStart) {
                // ---------------------------------------------------- INICIAR
                Text(text = stringResource(R.string.demo_start_title), style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = stringResource(R.string.demo_start_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                )
                // R1: aprobar esta demostración es lo que habilita como Verificador
                InfoCard(
                    icon = FlowIcons.Verified,
                    body = stringResource(R.string.demo_verifier_requirement),
                    container = SkillBlueContainer,
                    modifier = Modifier.padding(bottom = 16.dp)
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

                // Aviso antes de iniciar: cuánto tiempo tendrá desde que presione "Iniciar"
                InfoCard(
                    icon = Icons.Filled.Info,
                    body = startNotice(texts, modality),
                    tint = Warning,
                    container = WarningContainer,
                    modifier = Modifier.padding(top = 4.dp)
                )

                Button(
                    enabled = !working && viewModel.connectivity.isOnline,
                    onClick = { act(context.getString(R.string.demo_started)) { viewModel.startDemonstration(modality) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 24.dp)
                        .height(52.dp)
                ) {
                    Text(
                        text = stringResource(
                            when {
                                working -> R.string.demo_starting
                                !viewModel.connectivity.isOnline -> R.string.demo_start_offline
                                else -> R.string.demo_start
                            }
                        )
                    )
                }
                if (demo != null) {
                    TextButton(onClick = { startAnother = false }, modifier = Modifier.padding(top = 8.dp)) {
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

                // Cuenta regresiva hasta la fecha límite mientras se puede subir el video
                val left = demo.timeLeft(now)
                if (left != null && (demo.isInProgress() || demo.status == "VideoSubmitted")) {
                    InfoCard(
                        icon = Icons.Filled.Info,
                        body = if (left.isZero) stringResource(R.string.demo_time_up)
                        else stringResource(R.string.demo_time_left, formatCountdown(left)),
                        tint = if (left.isZero) Error else SkillBlueDark,
                        container = if (left.isZero) ErrorContainer else SkillBlueContainer,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                }

                // Enunciado fijo de la modalidad que arma el backend con las habilidades de la ruta
                val instructions = demo.instructions?.ifBlank { null }
                if (instructions != null && !demo.isReviewed()) {
                    Text(
                        text = stringResource(R.string.demo_instructions),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Card(
                        colors = CardDefaults.cardColors(containerColor = NeutralSurface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                    ) {
                        Text(
                            text = instructions,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = NeutralSurface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        if (demo.startedAt != null) DetailRow(stringResource(R.string.demo_started_at), localDate(demo.startedAt, texts))
                        if (demo.dueAt != null) DetailRow(stringResource(R.string.demo_due_at), localDate(demo.dueAt, texts))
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

                if (demo.canUploadVideo(now)) {
                    Button(
                        enabled = !working,
                        onClick = { nav.navigate("DemonstrationVideo") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 24.dp)
                            .height(52.dp)
                    ) { Text(text = stringResource(if (demo.hasVideo) R.string.demo_replace_video else R.string.demo_record_video)) }
                }
                if (demo.canCancel()) {
                    TextButton(
                        enabled = !working && viewModel.connectivity.isOnline,
                        onClick = { confirmCancel = true },
                        modifier = Modifier.padding(top = 4.dp)
                    ) { Text(text = stringResource(R.string.demo_cancel_button), color = Error) }
                }
                if (demo.canStartAnother()) {
                    Button(
                        onClick = { startAnother = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 24.dp)
                            .height(52.dp)
                    ) { Text(text = stringResource(R.string.demo_start_another)) }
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
        "Scheduled", "InProgress" -> StatusLook(label, texts.get(R.string.demo_message_in_progress), SkillBlue, SkillBlueContainer)
        "VideoSubmitted" -> StatusLook(label, texts.get(R.string.demo_message_in_review), Warning, WarningContainer)
        "Approved" -> StatusLook(label, texts.get(R.string.demo_message_approved), Success, SuccessContainer)
        "Rejected" -> StatusLook(label, texts.get(R.string.demo_message_rejected), Error, ErrorContainer)
        "Expired" -> StatusLook(label, texts.get(R.string.demo_message_expired), Error, ErrorContainer)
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
