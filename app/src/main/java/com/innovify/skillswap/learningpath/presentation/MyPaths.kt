package com.innovify.skillswap.learningpath.presentation

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavHostController
import com.innovify.skillswap.R
import com.innovify.skillswap.shared.presentation.components.rememberTexts
import com.innovify.skillswap.learningpath.domain.LearningPath
import com.innovify.skillswap.learningpath.domain.NEW_PATH_ALLOWED
import com.innovify.skillswap.learningpath.domain.NEW_PATH_NEEDS_PAUSE
import com.innovify.skillswap.learningpath.domain.NEW_PATH_TOTAL_LIMIT
import com.innovify.skillswap.learningpath.domain.activePathCount
import com.innovify.skillswap.learningpath.domain.canResumePath
import com.innovify.skillswap.learningpath.domain.completedNodeCount
import com.innovify.skillswap.subscription.domain.isPremium
import com.innovify.skillswap.learningpath.domain.newPathDecision
import com.innovify.skillswap.learningpath.domain.nodeCount
import com.innovify.skillswap.learningpath.domain.totalPathCount
import com.innovify.skillswap.shared.presentation.theme.Error
import com.innovify.skillswap.shared.presentation.theme.NeutralBorder
import com.innovify.skillswap.shared.presentation.theme.NeutralSurface
import com.innovify.skillswap.shared.presentation.theme.SkillBlue
import com.innovify.skillswap.shared.presentation.theme.SkillBlueContainer
import com.innovify.skillswap.shared.presentation.theme.Success
import com.innovify.skillswap.shared.presentation.theme.SuccessContainer
import com.innovify.skillswap.shared.presentation.theme.TextSecondary
import com.innovify.skillswap.shared.presentation.theme.Warning
import com.innovify.skillswap.shared.presentation.theme.WarningContainer
import com.innovify.skillswap.learningpath.application.LearningPathViewModel
import com.innovify.skillswap.subscription.application.SubscriptionViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.innovify.skillswap.shared.presentation.components.ScreenTopBar
import com.innovify.skillswap.shared.presentation.components.StatusChip
import com.innovify.skillswap.shared.presentation.components.OfflineBanner
import com.innovify.skillswap.subscription.presentation.MyPlan
import com.innovify.skillswap.subscription.presentation.PlanLimitCard
import com.innovify.skillswap.subscription.presentation.PlanQuotaCard
import com.innovify.skillswap.subscription.presentation.QuotaItem

// Mis rutas: todas las rutas del Estudiante con su estado, cuántas permite su plan, y pausar, reanudar o abrir cada una.
@Composable
fun MyPaths(
    viewModel: LearningPathViewModel,
    subscriptionViewModel: SubscriptionViewModel,
    context: Context,
    nav: NavHostController
) {

    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var working by remember { mutableStateOf(false) }
    // Ruta activa que se pausaría para crear otra (null = sin diálogo)
    var pauseToCreate by remember { mutableStateOf<LearningPath?>(null) }
    var limitMessage by remember { mutableStateOf<String?>(null) }

    fun load() {
        loading = true
        error = null
        // La red va en hilo IO (como en la plantilla del profe)
        viewModel.viewModelScope.launch(Dispatchers.IO) {
            val ok = viewModel.loadMyPaths()
            withContext(Dispatchers.Main) {
                loading = false
                error = if (ok) null else viewModel.errorMessage
            }
        }
    }

    // Pausa o reanuda una ruta; si sale bien, onDone (por ejemplo seguir a crear la nueva)
    fun change(pause: Boolean, path: LearningPath, success: String, onDone: () -> Unit = {}) {
        working = true
        viewModel.viewModelScope.launch(Dispatchers.IO) {
            val ok = if (pause) viewModel.pausePath(path.id) else viewModel.resumePath(path.id)
            withContext(Dispatchers.Main) {
                working = false
                Toast.makeText(context, if (ok) success else viewModel.errorMessage, Toast.LENGTH_LONG).show()
                if (ok) onDone()
            }
        }
    }

    LaunchedEffect(Unit) { load() }

    val plan = subscriptionViewModel.plan
    val paths = viewModel.myPaths

    pauseToCreate?.let { active ->
        AlertDialog(
            onDismissRequest = { pauseToCreate = null },
            title = { Text(text = stringResource(R.string.my_paths_pause_title)) },
            text = {
                val maxActive = plan?.limits?.maxActiveRoutes ?: 1
                Text(
                    text = pluralStringResource(R.plurals.my_paths_active_allowed, maxActive, maxActive) + " " +
                        stringResource(R.string.my_paths_pause_body, active.goal)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    pauseToCreate = null
                    change(true, active, context.getString(R.string.my_paths_paused)) { nav.navigate("Goal") }
                }) { Text(text = stringResource(R.string.my_paths_pause_and_create)) }
            },
            dismissButton = {
                TextButton(onClick = { pauseToCreate = null }) { Text(text = stringResource(R.string.common_cancel)) }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = 40.dp, bottom = 32.dp, start = 16.dp, end = 24.dp)
    ) {
        ScreenTopBar(title = stringResource(R.string.profile_my_paths), onBack = { nav.popBackStack() })
        OfflineBanner(viewModel.connectivity, viewModel.showingCache)

        Column(modifier = Modifier.padding(start = 8.dp)) {
            if (loading && plan == null) {
                Text(text = stringResource(R.string.common_loading), style = MaterialTheme.typography.bodyLarge)
            } else if (error != null || plan == null) {
                Text(text = error ?: stringResource(R.string.my_paths_error_load), color = Error)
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
            } else {
                // Cupos del plan
                val limits = plan.limits
                val total = totalPathCount(paths)
                val active = activePathCount(paths)
                val maxTotal = limits.maxTotalRoutes
                PlanQuotaCard(
                    label = stringResource(R.string.plan_quota_label),
                    title = stringResource(if (plan.isPremium()) R.string.plan_monthly else R.string.plan_free),
                    items = listOf(
                        QuotaItem(
                            stringResource(R.string.plan_active_paths),
                            stringResource(R.string.profile_nodes_count, active, limits.maxActiveRoutes),
                            active.toFloat() / limits.maxActiveRoutes
                        ),
                        if (maxTotal == null) QuotaItem(
                            stringResource(R.string.plan_total_paths), stringResource(R.string.plan_total_unlimited, total)
                        )
                        else QuotaItem(
                            stringResource(R.string.plan_total_paths),
                            stringResource(R.string.profile_nodes_count, total, maxTotal),
                            total.toFloat() / maxTotal
                        )
                    )
                )
                if (paths.any { it.advanced }) {
                    Text(
                        text = stringResource(R.string.my_paths_advanced_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                if (!plan.isPremium()) {
                    TextButton(onClick = { nav.navigate("MyPlan") }) { Text(text = stringResource(R.string.my_paths_see_monthly)) }
                }

                if (limitMessage != null) {
                    PlanLimitCard(
                        message = limitMessage ?: "",
                        showUpgrade = !plan.isPremium(),
                        onUpgrade = { nav.navigate("MyPlan") },
                        onContinue = { limitMessage = null }
                    )
                }

                Button(
                    enabled = !working && !loading && viewModel.connectivity.isOnline,
                    onClick = {
                        limitMessage = null
                        when (newPathDecision(limits, paths)) {
                            NEW_PATH_ALLOWED -> nav.navigate("Goal")
                            NEW_PATH_TOTAL_LIMIT -> limitMessage =
                                context.getString(R.string.my_paths_total_limit, limits.maxTotalRoutes ?: total, total)
                            NEW_PATH_NEEDS_PAUSE -> {
                                val active = paths.filter { it.status == "Active" && !it.advanced }
                                if (active.size == 1) {
                                    pauseToCreate = active.first()
                                } else {
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.my_paths_too_many_active, active.size),
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp)
                        .height(52.dp)
                ) {
                    Text(
                        text = stringResource(
                            if (viewModel.connectivity.isOnline) R.string.goal_title else R.string.common_needs_internet
                        )
                    )
                }

                Text(
                    text = stringResource(R.string.my_paths_your_paths),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 24.dp, bottom = 8.dp)
                )
                if (paths.isEmpty()) {
                    Text(
                        text = stringResource(R.string.my_paths_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                paths.forEach { path ->
                    PathCard(
                        path = path,
                        shown = viewModel.path?.id == path.id,
                        busy = working || !viewModel.connectivity.isOnline,
                        onOpen = {
                            viewModel.openPath(path)
                            if (!nav.popBackStack("Path", false)) nav.navigate("Path")
                        },
                        onPause = { change(true, path, context.getString(R.string.my_paths_paused)) },
                        onResume = {
                            if (!canResumePath(limits, paths, path)) {
                                Toast.makeText(
                                    context,
                                    context.resources.getQuantityString(
                                        R.plurals.my_paths_active_allowed, limits.maxActiveRoutes, limits.maxActiveRoutes
                                    ) + " " + context.getString(R.string.my_paths_pause_another),
                                    Toast.LENGTH_LONG
                                ).show()
                            } else {
                                change(false, path, context.getString(R.string.my_paths_resumed))
                            }
                        }
                    )
                }

                TextButton(
                    enabled = !loading && !working && viewModel.connectivity.isOnline,
                    onClick = { load() },
                    modifier = Modifier.padding(top = 8.dp)
                ) { Text(text = stringResource(if (loading) R.string.common_refreshing else R.string.common_refresh)) }
            }
        }
    }

}

@Composable
private fun PathCard(
    path: LearningPath,
    shown: Boolean,
    busy: Boolean,
    onOpen: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit
) {
    val label = pathStatusLabel(rememberTexts(), path.status)
    val look = when (path.status) {
        "Active" -> Triple(label, Success, SuccessContainer)
        "Paused" -> Triple(label, Warning, WarningContainer)
        else -> Triple(label, SkillBlue, SkillBlueContainer)
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(if (shown) 2.dp else 1.dp, if (shown) SkillBlue else NeutralBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusChip(text = look.first, color = look.second, container = look.third)
                if (path.advanced) {
                    StatusChip(text = stringResource(R.string.my_paths_advanced), color = SkillBlue, container = SkillBlueContainer)
                }
                if (shown) StatusChip(text = stringResource(R.string.my_paths_open_now), color = SkillBlue, container = SkillBlueContainer)
            }
            Text(
                text = path.goal,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 3,
                modifier = Modifier.padding(top = 8.dp)
            )
            Text(
                text = stringResource(R.string.my_paths_nodes_completed, path.completedNodeCount(), path.nodeCount()),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                modifier = Modifier.padding(top = 2.dp)
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
            ) {
                OutlinedButton(
                    onClick = onOpen,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) { Text(text = stringResource(R.string.my_paths_open)) }
                if (path.status == "Active") {
                    OutlinedButton(
                        enabled = !busy,
                        onClick = onPause,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                    ) { Text(text = stringResource(R.string.my_paths_pause)) }
                } else if (path.status == "Paused") {
                    Button(
                        enabled = !busy,
                        onClick = onResume,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                    ) { Text(text = stringResource(R.string.my_paths_resume)) }
                }
            }
        }
    }
}
