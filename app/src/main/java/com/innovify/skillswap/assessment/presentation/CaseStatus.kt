package com.innovify.skillswap.assessment.presentation

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavHostController
import com.innovify.skillswap.R
import com.innovify.skillswap.shared.application.Texts
import com.innovify.skillswap.shared.presentation.components.rememberTexts
import com.innovify.skillswap.assessment.application.VerificationCaseViewModel
import com.innovify.skillswap.assessment.domain.MAX_REPORT_REASON
import com.innovify.skillswap.assessment.domain.ReportReasonProblem
import com.innovify.skillswap.assessment.domain.VerificationCase
import com.innovify.skillswap.assessment.domain.canReport
import com.innovify.skillswap.assessment.domain.reportReasonProblem
import com.innovify.skillswap.assessment.domain.VerificationCaseDetail
import com.innovify.skillswap.assessment.domain.isHttpUrl
import com.innovify.skillswap.shared.presentation.components.OfflineBanner
import com.innovify.skillswap.shared.presentation.components.localDate
import com.innovify.skillswap.shared.presentation.design.CardBorder
import com.innovify.skillswap.shared.presentation.design.FlowChip
import com.innovify.skillswap.shared.presentation.design.FlowHeadline
import com.innovify.skillswap.shared.presentation.design.FlowIcons
import com.innovify.skillswap.shared.presentation.design.FlowLoading
import com.innovify.skillswap.shared.presentation.design.FlowScaffold
import com.innovify.skillswap.shared.presentation.design.FlowTopBar
import com.innovify.skillswap.shared.presentation.design.IconBadge
import com.innovify.skillswap.shared.presentation.design.InfoCard
import com.innovify.skillswap.shared.presentation.design.OutlinedSurface
import com.innovify.skillswap.shared.presentation.design.PrimaryActionButton
import com.innovify.skillswap.shared.presentation.design.ProgressStep
import com.innovify.skillswap.shared.presentation.design.SecondaryActionButton
import com.innovify.skillswap.shared.presentation.design.SectionHeader
import com.innovify.skillswap.shared.presentation.design.StepStatus
import com.innovify.skillswap.shared.presentation.theme.Error
import com.innovify.skillswap.shared.presentation.theme.ErrorContainer
import com.innovify.skillswap.shared.presentation.theme.NeutralSurface
import com.innovify.skillswap.shared.presentation.theme.SkillBlue
import com.innovify.skillswap.shared.presentation.theme.SkillBlueContainer
import com.innovify.skillswap.shared.presentation.theme.SkillBlueDark
import com.innovify.skillswap.shared.presentation.theme.Success
import com.innovify.skillswap.shared.presentation.theme.SuccessContainer
import com.innovify.skillswap.shared.presentation.theme.TextPrimary
import com.innovify.skillswap.shared.presentation.theme.TextSecondary
import com.innovify.skillswap.shared.presentation.theme.Warning
import com.innovify.skillswap.shared.presentation.theme.WarningContainer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Status of the four timeline steps of a case (Figma 20):
 * case opened, verifier assigned, review with the rubric, decision (Failed when rejected).
 */
fun caseTimeline(case: VerificationCase): List<StepStatus> {
    val resolved = case.status == "Resolved"
    val assigned = when {
        case.status == "Pending" -> StepStatus.Active
        else -> StepStatus.Done
    }
    val review = when {
        resolved -> StepStatus.Done
        case.status == "Assigned" -> StepStatus.Active
        else -> StepStatus.Pending
    }
    val decision = when {
        resolved && case.decision == "Approved" -> StepStatus.Done
        resolved -> StepStatus.Failed
        else -> StepStatus.Pending
    }
    return listOf(StepStatus.Done, assigned, review, decision)
}

/** Kind of evidence the case reviews: quiz, mini-project or (medium-risk) certificate. */
fun caseTypeLabel(texts: Texts, caseType: String): String = when (caseType) {
    "MiniProject" -> texts.get(R.string.case_type_project)
    "Certificate" -> texts.get(R.string.case_type_certificate)
    else -> texts.get(R.string.quiz_title)
}

// Texto y colores del estado del caso (nunca solo color: el chip siempre lleva texto)
private class CaseLook(val label: String, val message: String, val color: Color, val container: Color)

private fun lookOf(texts: Texts, case: VerificationCase): CaseLook {
    return when {
        case.status == "Resolved" && case.decision == "Approved" -> CaseLook(
            texts.get(R.string.case_status_approved), texts.get(R.string.case_message_approved),
            Success, SuccessContainer
        )
        case.status == "Resolved" -> CaseLook(
            texts.get(R.string.case_status_rejected),
            texts.get(if (case.canAppeal()) R.string.case_message_rejected_appeal else R.string.case_message_rejected_final),
            Error, ErrorContainer
        )
        case.status == "Assigned" -> CaseLook(
            texts.get(R.string.demo_status_in_review), texts.get(R.string.case_message_in_review),
            SkillBlueDark, SkillBlueContainer
        )
        else -> CaseLook(
            texts.get(R.string.case_status_waiting), texts.get(R.string.case_message_waiting),
            Warning, WarningContainer
        )
    }
}

// WF-08 (mock-up 20 "Estado del caso"): estado, línea de tiempo, notas del Verificador, preguntas falladas,
// evidencia adjunta y apelación.
@Composable
fun CaseStatus(viewModel: VerificationCaseViewModel, context: Context, nav: NavHostController) {

    val caseId = viewModel.selectedCaseId
    var loading by remember { mutableStateOf(true) }
    var appealing by remember { mutableStateOf(false) }
    var confirmAppeal by remember { mutableStateOf(false) }
    var showEvidence by remember { mutableStateOf(false) }
    var evidenceUrl by remember { mutableStateOf("") }
    var evidenceError by remember { mutableStateOf<String?>(null) }
    var attaching by remember { mutableStateOf(false) }
    // R3: reporte de la decisión (una vez por caso)
    var showReport by remember { mutableStateOf(false) }
    var reportReason by remember { mutableStateOf("") }
    var reportError by remember { mutableStateOf<String?>(null) }
    var reporting by remember { mutableStateOf(false) }

    // Lee el caso del backend (la red va en hilo IO, como en la plantilla del profe)
    fun load() {
        if (caseId == null) {
            loading = false
            return
        }
        loading = true
        viewModel.viewModelScope.launch(Dispatchers.IO) {
            val ok = viewModel.loadCase(caseId)
            withContext(Dispatchers.Main) {
                loading = false
                if (!ok) Toast.makeText(context, viewModel.errorMessage, Toast.LENGTH_LONG).show()
            }
        }
    }

    LaunchedEffect(caseId) { load() }

    // Solo se muestra el detalle del caso que se pidió (no uno anterior)
    val detail = viewModel.caseDetail?.takeIf { it.verificationCase.id == caseId }
    val case = detail?.verificationCase
    val online = viewModel.connectivity.isOnline
    val texts = rememberTexts()

    FlowScaffold(
        topBar = {
            FlowTopBar(
                title = if (case != null) stringResource(R.string.case_title_id, case.id) else stringResource(R.string.case_title),
                onBack = { nav.popBackStack() }
            ) {
                // Actualizar: vuelve a leer el caso
                if (loading && case != null) {
                    CircularProgressIndicator(
                        color = SkillBlue,
                        strokeWidth = 2.dp,
                        modifier = Modifier
                            .padding(14.dp)
                            .size(20.dp)
                    )
                } else if (case != null) {
                    IconButton(onClick = { load() }, enabled = online) {
                        Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.common_refresh), tint = TextPrimary)
                    }
                }
            }
        },
        bottomBar = when {
            case == null -> null
            // Apelación: solo un caso rechazado y una sola vez
            case.canAppeal() -> {
                {
                    PrimaryActionButton(
                        text = stringResource(
                            when {
                                appealing -> R.string.common_sending
                                !online -> R.string.case_error_appeal_offline
                                else -> R.string.case_appeal
                            }
                        ),
                        enabled = !appealing && online,
                        loading = appealing,
                        onClick = { confirmAppeal = true }
                    )
                }
            }
            // US26: evidencia adicional (repositorio o portafolio) mientras el caso siga abierto; no en un caso de certificado
            case.acceptsEvidence() -> {
                {
                    PrimaryActionButton(
                        text = stringResource(if (!online) R.string.case_attach_offline else R.string.case_add_evidence),
                        enabled = !attaching && online,
                        loading = attaching,
                        icon = Icons.Filled.Add,
                        onClick = {
                            evidenceError = null
                            showEvidence = true
                        }
                    )
                }
            }
            else -> null
        }
    ) {
        OfflineBanner(viewModel.connectivity, viewModel.showingCache)

        if (detail == null || case == null) {
            if (loading) {
                FlowLoading(stringResource(R.string.case_loading))
            } else {
                Text(text = stringResource(R.string.case_load_failed), style = MaterialTheme.typography.bodyLarge)
                SecondaryActionButton(
                    text = stringResource(R.string.common_retry),
                    onClick = { load() },
                    modifier = Modifier.padding(top = 16.dp)
                )
            }
            return@FlowScaffold
        }

        val look = lookOf(texts, case)
        val typeLabel = caseTypeLabel(texts, case.caseType)
        FlowChip(text = look.label, color = look.color, container = look.container)
        FlowHeadline(
            title = look.message,
            subtitle = "$typeLabel · ${case.skillTag}",
            modifier = Modifier.padding(top = 12.dp)
        )

        // Línea de tiempo del caso con las fechas que manda el backend
        val steps = caseTimeline(case)
        val attempt = detail.attempt
        Column(modifier = Modifier.padding(top = 24.dp)) {
            ProgressStep(
                status = steps[0],
                title = stringResource(R.string.case_step_opened),
                detail = stringResource(R.string.case_step_opened_on, localDate(case.openedAt, texts)) +
                    (attempt?.let { " · " + stringResource(R.string.case_step_quiz_failed, it.score, it.totalQuestions) } ?: ""),
                connector = true
            )
            ProgressStep(
                status = steps[1],
                title = stringResource(R.string.case_step_assigned),
                detail = if (steps[1] == StepStatus.Active) stringResource(R.string.case_step_waiting)
                else (case.assignedAt?.let { localDate(it, texts) + " · " } ?: "") + stringResource(R.string.case_step_anonymous),
                connector = true
            )
            ProgressStep(
                status = steps[2],
                title = stringResource(R.string.case_step_review),
                detail = when {
                    case.status == "Resolved" -> stringResource(R.string.case_step_review_done)
                    case.reviewDueAt != null -> stringResource(R.string.case_step_review_due, localDate(case.reviewDueAt, texts))
                    else -> stringResource(R.string.common_pending)
                },
                connector = true
            )
            val resolvedOn = case.resolvedAt?.let { " · " + stringResource(R.string.case_step_resolved_on, localDate(it, texts)) } ?: ""
            ProgressStep(
                status = steps[3],
                title = stringResource(R.string.case_step_decision),
                detail = when (steps[3]) {
                    StepStatus.Done -> stringResource(R.string.case_status_approved) + resolvedOn
                    StepStatus.Failed -> stringResource(R.string.case_status_rejected) + resolvedOn
                    else -> stringResource(R.string.case_step_decision_pending)
                },
                connector = true,
                isLast = true
            )
        }

        // Notas del Verificador (solo cuando ya resolvió)
        if (!case.rubricNotes.isNullOrBlank()) {
            SectionHeader(title = stringResource(R.string.case_verifier_notes), modifier = Modifier.padding(top = 8.dp))
            InfoCard(icon = Icons.Filled.Info, body = case.rubricNotes ?: "", container = NeutralSurface)
        }

        // Quiz: se muestran las preguntas falladas (el backend no manda la respuesta correcta)
        val failed = detail.failedQuestions
        if (case.caseType != "MiniProject" && !failed.isNullOrEmpty()) {
            SectionHeader(title = stringResource(R.string.result_failed_questions), modifier = Modifier.padding(top = 8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                failed.forEach { item ->
                    OutlinedSurface {
                        Text(
                            text = "${item.position}. ${item.question}",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = stringResource(R.string.case_wrong_answer, item.answers.getOrNull(item.selectedAnswer) ?: "—"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Error,
                            modifier = Modifier.padding(top = 5.dp)
                        )
                    }
                }
            }
        }

        EvidenceCard(detail)
        if (case.status != "Resolved") {
            Text(
                text = stringResource(R.string.case_evidence_until_decision),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        if (case.appealCount >= VerificationCase.MAX_APPEALS) {
            InfoCard(
                icon = Icons.Filled.Info,
                body = stringResource(R.string.case_appeal_sent_info),
                container = SkillBlueContainer,
                modifier = Modifier.padding(top = 16.dp)
            )
        }

        // R3: una decisión resuelta se puede reportar una vez; un Verificador senior la revisa
        val reported = case.reported || case.id in viewModel.reportedCaseIds
        if (case.canReport(alreadyReported = reported)) {
            SecondaryActionButton(
                text = stringResource(if (online) R.string.case_report else R.string.case_report_offline),
                enabled = online && !reporting,
                icon = Icons.Filled.Warning,
                onClick = {
                    reportError = null
                    showReport = true
                },
                modifier = Modifier.padding(top = 16.dp)
            )
        } else if (reported) {
            InfoCard(
                icon = Icons.Filled.Info,
                body = stringResource(R.string.case_report_sent_info),
                container = SkillBlueContainer,
                modifier = Modifier.padding(top = 16.dp)
            )
        }
    }

    // R3: motivo del reporte (1 a 1000 caracteres)
    if (showReport && case != null && caseId != null) {
        AlertDialog(
            onDismissRequest = { if (!reporting) showReport = false },
            title = { Text(text = stringResource(R.string.case_report_title)) },
            text = {
                Column {
                    Text(
                        text = stringResource(R.string.case_report_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = reportReason,
                        label = { Text(text = stringResource(R.string.case_report_reason)) },
                        minLines = 3,
                        enabled = !reporting,
                        isError = reportError != null,
                        supportingText = {
                            Text(text = reportError ?: "${reportReason.trim().length} / $MAX_REPORT_REASON")
                        },
                        onValueChange = {
                            reportReason = it
                            reportError = null
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !reporting && online,
                    onClick = {
                        when (reportReasonProblem(reportReason)) {
                            ReportReasonProblem.Empty -> reportError = context.getString(R.string.case_report_reason_empty)
                            ReportReasonProblem.TooLong -> reportError = context.getString(R.string.case_report_reason_too_long)
                            null -> {
                                reporting = true
                                viewModel.viewModelScope.launch(Dispatchers.IO) {
                                    val ok = viewModel.reportDecision(caseId, reportReason)
                                    withContext(Dispatchers.Main) {
                                        reporting = false
                                        if (ok) reportReason = ""
                                        // Tras enviarlo (o si el backend dice que ya no se puede) se cierra el diálogo
                                        if (ok || caseId in viewModel.reportedCaseIds) showReport = false
                                        Toast.makeText(
                                            context,
                                            if (ok) context.getString(R.string.case_report_sent) else viewModel.errorMessage,
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            }
                        }
                    }
                ) {
                    Text(
                        text = stringResource(
                            when {
                                reporting -> R.string.common_sending
                                !online -> R.string.case_report_offline
                                else -> R.string.case_report_send
                            }
                        )
                    )
                }
            },
            dismissButton = {
                TextButton(enabled = !reporting, onClick = { showReport = false }) {
                    Text(text = stringResource(R.string.common_cancel))
                }
            }
        )
    }

    // US26: enlace de evidencia adicional (repositorio o portafolio)
    if (showEvidence && case != null && caseId != null) {
        AlertDialog(
            onDismissRequest = { if (!attaching) showEvidence = false },
            title = { Text(text = stringResource(R.string.case_add_evidence)) },
            text = {
                Column {
                    Text(
                        text = stringResource(
                            if (case.caseType == "MiniProject") R.string.case_evidence_hint_project
                            else R.string.case_evidence_hint_quiz
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = evidenceUrl,
                        label = { Text(text = "https://…") },
                        singleLine = true,
                        enabled = !attaching,
                        isError = evidenceError != null,
                        supportingText = { if (evidenceError != null) Text(text = evidenceError ?: "") },
                        onValueChange = {
                            evidenceUrl = it
                            evidenceError = null
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !attaching && online,
                    onClick = {
                        if (!isHttpUrl(evidenceUrl)) {
                            evidenceError = context.getString(R.string.case_error_evidence_url)
                        } else {
                            attaching = true
                            viewModel.viewModelScope.launch(Dispatchers.IO) {
                                val ok = viewModel.attachEvidence(caseId, evidenceUrl)
                                withContext(Dispatchers.Main) {
                                    attaching = false
                                    if (ok) {
                                        evidenceUrl = ""
                                        showEvidence = false
                                    }
                                    Toast.makeText(
                                        context,
                                        if (ok) context.getString(R.string.case_evidence_attached) else viewModel.errorMessage,
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        }
                    }
                ) {
                    Text(
                        text = stringResource(
                            when {
                                attaching -> R.string.case_attaching
                                !online -> R.string.case_attach_offline
                                else -> R.string.case_attach_link
                            }
                        )
                    )
                }
            },
            dismissButton = {
                TextButton(enabled = !attaching, onClick = { showEvidence = false }) {
                    Text(text = stringResource(R.string.common_cancel))
                }
            }
        )
    }

    // Confirmación: la apelación solo se puede usar una vez
    if (confirmAppeal && caseId != null) {
        AlertDialog(
            onDismissRequest = { confirmAppeal = false },
            title = { Text(text = stringResource(R.string.case_appeal_question)) },
            text = { Text(text = stringResource(R.string.case_appeal_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmAppeal = false
                    appealing = true
                    viewModel.viewModelScope.launch(Dispatchers.IO) {
                        val ok = viewModel.appealCase(caseId)
                        withContext(Dispatchers.Main) {
                            appealing = false
                            Toast.makeText(
                                context,
                                if (ok) context.getString(R.string.case_appeal_sent) else viewModel.errorMessage,
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }) {
                    Text(text = stringResource(R.string.case_appeal))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmAppeal = false }) {
                    Text(text = stringResource(R.string.common_cancel))
                }
            }
        )
    }
}

// "Evidencia adjunta": el intento del quiz (automático) y el enlace del repositorio o portafolio
@Composable
private fun EvidenceCard(detail: VerificationCaseDetail) {
    val case = detail.verificationCase
    val attempt = detail.attempt
    val url = case.evidenceUrl?.takeIf { it.isNotBlank() }
    val texts = rememberTexts()
    SectionHeader(title = stringResource(R.string.case_evidence_title), modifier = Modifier.padding(top = 8.dp))
    OutlinedSurface {
        var rows = 0
        if (case.caseType != "MiniProject" && attempt != null) {
            EvidenceRow(
                icon = FlowIcons.Document,
                title = stringResource(R.string.case_evidence_attempt, attempt.score, attempt.totalQuestions),
                detail = stringResource(R.string.case_evidence_auto, localDate(attempt.completedAt, texts))
            )
            rows++
        }
        if (url != null) {
            if (rows > 0) HorizontalDivider(color = CardBorder, modifier = Modifier.padding(vertical = 12.dp))
            EvidenceRow(
                icon = FlowIcons.Link,
                title = url,
                detail = stringResource(
                    if (case.caseType == "MiniProject") R.string.case_evidence_repo else R.string.case_evidence_current
                ),
                link = true
            )
            rows++
        }
        if (rows == 0) {
            Text(
                text = stringResource(
                    if (case.caseType == "MiniProject") R.string.case_evidence_repo_none else R.string.case_evidence_none
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun EvidenceRow(icon: ImageVector, title: String, detail: String, link: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconBadge(icon = icon, tint = if (link) SkillBlueDark else TextPrimary, container = if (link) SkillBlueContainer else NeutralSurface, size = 36)
        Column(
            Modifier
                .weight(1f)
                .padding(start = 12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (link) SkillBlueDark else TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(text = detail, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
    }
}
