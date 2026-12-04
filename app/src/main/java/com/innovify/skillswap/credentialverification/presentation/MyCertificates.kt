package com.innovify.skillswap.credentialverification.presentation

import android.content.Context
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavHostController
import com.innovify.skillswap.R
import com.innovify.skillswap.shared.application.Texts
import com.innovify.skillswap.shared.presentation.components.rememberTexts
import com.innovify.skillswap.credentialverification.application.CertificateViewModel
import com.innovify.skillswap.credentialverification.domain.Certificate
import com.innovify.skillswap.credentialverification.domain.CertificateFilter
import com.innovify.skillswap.credentialverification.domain.CertificateStage
import com.innovify.skillswap.credentialverification.domain.filterBy
import com.innovify.skillswap.credentialverification.domain.isInVerifierReview
import com.innovify.skillswap.credentialverification.domain.stage
import com.innovify.skillswap.learningpath.application.LearningPathViewModel
import com.innovify.skillswap.learningpath.application.knownNodes
import com.innovify.skillswap.learningpath.application.nextStep
import com.innovify.skillswap.learningpath.domain.PathNode
import com.innovify.skillswap.shared.presentation.components.OfflineBanner
import com.innovify.skillswap.shared.presentation.design.IconTile
import com.innovify.skillswap.shared.presentation.design.LoadingBlock
import com.innovify.skillswap.shared.presentation.design.MessageBlock
import com.innovify.skillswap.shared.presentation.design.CardBorder
import com.innovify.skillswap.shared.presentation.design.OutlinedSurface
import com.innovify.skillswap.shared.presentation.design.ScreenTitle
import com.innovify.skillswap.shared.presentation.design.StatePill
import com.innovify.skillswap.shared.presentation.design.StudentTab
import com.innovify.skillswap.shared.presentation.design.StudentTabScaffold
import com.innovify.skillswap.shared.presentation.design.openTab
import com.innovify.skillswap.shared.presentation.design.shortDate
import com.innovify.skillswap.shared.presentation.design.tabContentPadding
import com.innovify.skillswap.shared.presentation.theme.Error
import com.innovify.skillswap.shared.presentation.theme.ErrorContainer
import com.innovify.skillswap.shared.presentation.theme.SkillBlueContainer
import com.innovify.skillswap.shared.presentation.theme.SkillBlueDark
import com.innovify.skillswap.shared.presentation.theme.Success
import com.innovify.skillswap.shared.presentation.theme.SuccessContainer
import com.innovify.skillswap.shared.presentation.theme.TextPrimary
import com.innovify.skillswap.shared.presentation.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Figma 17 · Mis certificados: every certificate of the Student with its status, filtered by stage.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyCertificates(
    viewModel: CertificateViewModel,
    learningPathViewModel: LearningPathViewModel,
    context: Context,
    nav: NavHostController
) {
    var loading by remember { mutableStateOf(viewModel.certificates.isEmpty()) }
    var refreshing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var filter by rememberSaveable { mutableStateOf(CertificateFilter.All) }

    fun load(pull: Boolean) {
        if (pull) refreshing = true
        viewModel.viewModelScope.launch(Dispatchers.IO) {
            val ok = viewModel.loadCertificates()
            withContext(Dispatchers.Main) {
                loading = false
                refreshing = false
                error = if (ok) null else viewModel.errorMessage
            }
        }
    }

    // Loads on entering and again when the connection comes back
    LaunchedEffect(viewModel.connectivity.isOnline) { load(pull = false) }

    // "Subir certificado": the certificate is uploaded from the node it validates, so it opens the next step
    // of the path (or Mi ruta when there is no available node).
    fun uploadForNextNode() {
        val next = learningPathViewModel.path?.takeIf { it.status != "Paused" }?.nextStep()
        if (next != null) {
            learningPathViewModel.selectedNode = next
            nav.navigate("Node")
        } else {
            nav.openTab(StudentTab.Path)
        }
    }

    val nodes = knownNodes(learningPathViewModel.path, learningPathViewModel.myPaths)
    val certificates = viewModel.certificates
    val visible = certificates.filterBy(filter)

    StudentTabScaffold(
        selected = StudentTab.Certificates,
        nav = nav,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { uploadForNextNode() },
                containerColor = SkillBlueDark,
                contentColor = Color.White,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.certificates_upload)) }
            )
        }
    ) { inner ->
        PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = { load(pull = true) },
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(
                contentPadding = tabContentPadding(inner, extraBottom = 72.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    OfflineBanner(viewModel.connectivity, false)
                    ScreenTitle(stringResource(R.string.certificates_title))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                    ) {
                        CertificateFilter.entries.forEach { option ->
                            val selected = option == filter
                            FilterChip(
                                selected = selected,
                                onClick = { filter = option },
                                label = { Text(stringResource(filterLabel(option))) },
                                leadingIcon = if (selected) {
                                    { Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SkillBlueContainer,
                                    selectedLabelColor = SkillBlueDark,
                                    selectedLeadingIconColor = SkillBlueDark
                                )
                            )
                        }
                    }
                }

                when {
                    loading -> item { LoadingBlock(stringResource(R.string.certificates_loading)) }

                    error != null && certificates.isEmpty() -> item {
                        MessageBlock(
                            icon = Icons.Filled.Warning,
                            title = stringResource(R.string.certificates_load_failed),
                            body = error ?: "",
                            tint = Error,
                            actionLabel = stringResource(
                                if (viewModel.connectivity.isOnline) R.string.common_retry else R.string.common_needs_internet
                            ),
                            actionEnabled = viewModel.connectivity.isOnline,
                            onAction = { loading = true; load(pull = false) }
                        )
                    }

                    certificates.isEmpty() -> item {
                        MessageBlock(
                            icon = Icons.Filled.Star,
                            title = stringResource(R.string.certificates_empty_title),
                            body = stringResource(R.string.certificates_empty_body),
                            actionLabel = stringResource(R.string.certificates_upload),
                            onAction = { uploadForNextNode() }
                        )
                    }

                    visible.isEmpty() -> item {
                        Text(
                            stringResource(emptyFilterText(filter)),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            modifier = Modifier.padding(vertical = 24.dp)
                        )
                    }

                    else -> items(visible, key = { it.id }) { certificate ->
                        CertificateCard(
                            certificate = certificate,
                            linkedNode = nodes.firstOrNull { it.linkedCertificateId == certificate.id },
                            onUploadAgain = { uploadForNextNode() }
                        )
                    }
                }
            }
        }
    }
}

private fun filterLabel(filter: CertificateFilter): Int = when (filter) {
    CertificateFilter.All -> R.string.certificates_filter_all
    CertificateFilter.Validated -> R.string.certificates_filter_validated
    CertificateFilter.InProgress -> R.string.certificates_filter_in_progress
    CertificateFilter.Rejected -> R.string.certificates_filter_rejected
}

private fun emptyFilterText(filter: CertificateFilter): Int = when (filter) {
    CertificateFilter.Validated -> R.string.certificates_none_validated
    CertificateFilter.InProgress -> R.string.certificates_none_in_progress
    CertificateFilter.Rejected -> R.string.certificates_none_rejected
    CertificateFilter.All -> R.string.certificates_empty_title
}

// Line under the institution: which node it validates, or why it is still waiting / was rejected.
internal fun certificateNote(texts: Texts, certificate: Certificate, linkedNode: PathNode?): String = when (certificate.stage()) {
    CertificateStage.Validated ->
        linkedNode?.let { texts.get(R.string.certificate_note_linked, it.order, it.skillName) }
            ?: texts.get(R.string.certificate_note_not_linked)
    CertificateStage.InProgress -> when {
        certificate.holderNameMismatch -> texts.get(R.string.certificate_note_name_mismatch)
        certificate.isInVerifierReview(linked = linkedNode != null) -> texts.get(R.string.certificate_note_in_verifier_review)
        certificate.status == "Suspicious" || certificate.riskLevel == "Review" || certificate.riskLevel == "HighRisk" ->
            texts.get(R.string.certificate_note_verifier_reviewing)
        else -> texts.get(R.string.certificate_note_reviewing)
    }
    CertificateStage.Rejected -> when {
        !certificate.resolutionNotes.isNullOrBlank() ->
            texts.get(R.string.certificate_note_rejected_reason, certificate.resolutionNotes!!.trim())
        certificate.holderNameMismatch -> texts.get(R.string.certificate_note_rejected_name)
        else -> texts.get(R.string.certificate_note_rejected)
    }
}

// Pill of the card: accepted, in review by a Verifier (medium risk), in progress or rejected.
internal fun certificatePillLabel(texts: Texts, certificate: Certificate, linkedNode: PathNode?): String =
    when (certificate.stage()) {
        CertificateStage.Validated -> texts.get(R.string.certificate_stage_validated)
        CertificateStage.InProgress ->
            if (certificate.isInVerifierReview(linked = linkedNode != null)) texts.get(R.string.certificate_stage_in_review)
            else texts.get(R.string.certificate_stage_in_progress)
        CertificateStage.Rejected -> texts.get(R.string.certificate_status_rejected)
    }

@Composable
private fun CertificateCard(certificate: Certificate, linkedNode: PathNode?, onUploadAgain: () -> Unit) {
    val texts = rememberTexts()
    val stage = certificate.stage()
    val (tint, container) = when (stage) {
        CertificateStage.Validated -> Success to SuccessContainer
        CertificateStage.InProgress -> SkillBlueDark to SkillBlueContainer
        CertificateStage.Rejected -> Error to ErrorContainer
    }
    val subtitle = listOfNotNull(
        certificate.institutionName?.ifBlank { null },
        shortDate(texts, certificate.issueDate, withYear = true)
    ).joinToString(" · ")

    OutlinedSurface(borderColor = if (stage == CertificateStage.Rejected) ErrorContainer else CardBorder) {
        Row(verticalAlignment = Alignment.Top) {
            IconTile(Icons.Filled.Star, tint = tint, container = container)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        certificate.courseName?.ifBlank { null } ?: stringResource(R.string.certificate_default_name),
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    val pill = certificatePillLabel(texts, certificate, linkedNode)
                    when (stage) {
                        CertificateStage.Validated -> StatePill(pill, tint, container, Icons.Filled.CheckCircle)
                        CertificateStage.InProgress -> StatePill(pill, tint, container, Icons.Filled.Refresh)
                        CertificateStage.Rejected -> StatePill(pill, tint, container, Icons.Filled.Close)
                    }
                }
                if (subtitle.isNotEmpty()) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                ) {
                    Text(
                        certificateNote(texts, certificate, linkedNode),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    if (stage == CertificateStage.Rejected) {
                        TextButton(onClick = onUploadAgain, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text(stringResource(R.string.certificates_upload_again), color = SkillBlueDark)
                        }
                    }
                }
            }
        }
    }
}
