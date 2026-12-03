package com.innovify.skillswap.subscription.presentation

import android.content.Context
import android.widget.Toast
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavHostController
import com.innovify.skillswap.R
import com.innovify.skillswap.shared.presentation.components.rememberTexts
import com.innovify.skillswap.subscription.domain.StudentPlan
import com.innovify.skillswap.subscription.domain.canCancel
import com.innovify.skillswap.subscription.domain.isCancelled
import com.innovify.skillswap.subscription.domain.isPremium
import com.innovify.skillswap.shared.presentation.theme.Error
import com.innovify.skillswap.shared.presentation.theme.NeutralSurface
import com.innovify.skillswap.shared.presentation.theme.SkillBlue
import com.innovify.skillswap.shared.presentation.theme.SkillBlueContainer
import com.innovify.skillswap.shared.presentation.theme.Success
import com.innovify.skillswap.shared.presentation.theme.SuccessContainer
import com.innovify.skillswap.shared.presentation.theme.TextSecondary
import com.innovify.skillswap.subscription.application.SubscriptionViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.innovify.skillswap.shared.presentation.components.ScreenTopBar
import com.innovify.skillswap.shared.presentation.components.StatusChip
import com.innovify.skillswap.shared.presentation.components.localDate
import com.innovify.skillswap.shared.presentation.components.OfflineBanner
import com.innovify.skillswap.learningpath.presentation.MyPaths
import com.innovify.skillswap.subscription.presentation.PlanQuotaCard
import com.innovify.skillswap.subscription.presentation.QuotaItem

// US05 · Mi plan: plan vigente (Free o Premium), sus límites, y activar o cancelar Premium (cobro simulado).
@Composable
fun MyPlan(viewModel: SubscriptionViewModel, context: Context, nav: NavHostController) {

    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var working by remember { mutableStateOf(false) }
    var confirmSubscribe by remember { mutableStateOf(false) }
    var confirmCancel by remember { mutableStateOf(false) }

    fun load() {
        loading = true
        error = null
        // La red va en hilo IO (como en la plantilla del profe)
        viewModel.viewModelScope.launch(Dispatchers.IO) {
            val ok = viewModel.loadPlan()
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
            }
        }
    }

    LaunchedEffect(Unit) { load() }

    val plan = viewModel.plan

    if (confirmSubscribe) {
        AlertDialog(
            onDismissRequest = { confirmSubscribe = false },
            title = { Text(text = stringResource(R.string.plan_activate_premium)) },
            text = { Text(text = stringResource(R.string.plan_subscribe_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmSubscribe = false
                    act(context.getString(R.string.plan_subscribed)) { viewModel.subscribe() }
                }) { Text(text = stringResource(R.string.plan_activate)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmSubscribe = false }) { Text(text = stringResource(R.string.common_cancel)) }
            }
        )
    }

    if (confirmCancel) {
        AlertDialog(
            onDismissRequest = { confirmCancel = false },
            title = { Text(text = stringResource(R.string.plan_cancel_subscription)) },
            text = { Text(text = stringResource(R.string.plan_cancel_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmCancel = false
                    act(context.getString(R.string.plan_cancelled)) { viewModel.cancelSubscription() }
                }) { Text(text = stringResource(R.string.plan_cancel_confirm), color = Error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmCancel = false }) { Text(text = stringResource(R.string.common_back)) }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = 40.dp, bottom = 32.dp, start = 16.dp, end = 24.dp)
    ) {
        ScreenTopBar(title = stringResource(R.string.profile_my_plan), onBack = { nav.popBackStack() })
        OfflineBanner(viewModel.connectivity, viewModel.showingCache)

        Column(modifier = Modifier.padding(start = 8.dp)) {
            if (loading && plan == null) {
                Text(text = stringResource(R.string.common_loading), style = MaterialTheme.typography.bodyLarge)
            } else if (plan == null) {
                Text(text = error ?: stringResource(R.string.plan_error_load), color = Error)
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
                PlanContent(plan)
                val subscription = plan.subscription

                if (!plan.isPremium()) {
                    Button(
                        enabled = !working && viewModel.connectivity.isOnline,
                        onClick = { confirmSubscribe = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 24.dp)
                            .height(52.dp)
                    ) {
                        Text(
                            text = stringResource(
                                when {
                                    working -> R.string.plan_activating
                                    !viewModel.connectivity.isOnline -> R.string.common_needs_internet
                                    else -> R.string.plan_activate_premium
                                }
                            )
                        )
                    }
                } else if (subscription != null && subscription.canCancel()) {
                    OutlinedButton(
                        enabled = !working && viewModel.connectivity.isOnline,
                        onClick = { confirmCancel = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 24.dp)
                            .height(52.dp)
                    ) { Text(text = stringResource(if (working) R.string.plan_cancelling else R.string.plan_cancel_subscription)) }
                }

                OutlinedButton(
                    onClick = { nav.navigate("MyPaths") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .height(52.dp)
                ) { Text(text = stringResource(R.string.plan_see_paths)) }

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
private fun PlanContent(plan: StudentPlan) {
    val premium = plan.isPremium()
    val texts = rememberTexts()
    StatusChip(
        text = stringResource(if (premium) R.string.plan_chip_premium else R.string.plan_chip_free),
        color = if (premium) Success else SkillBlue,
        container = if (premium) SuccessContainer else SkillBlueContainer
    )

    val subscription = plan.subscription
    if (premium && subscription != null) {
        val end = localDate(subscription.currentPeriodEnd, texts)
        Text(
            text = stringResource(
                if (subscription.isCancelled()) R.string.plan_cancelled_until else R.string.plan_renews_on, end
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            modifier = Modifier.padding(top = 12.dp)
        )
        if (subscription.price != null) {
            Text(
                text = stringResource(R.string.plan_price, subscription.price.toString(), subscription.currency ?: ""),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
    } else if (!premium) {
        Text(
            text = stringResource(R.string.plan_premium_pitch),
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            modifier = Modifier.padding(top = 12.dp)
        )
    }

    Column(modifier = Modifier.padding(top = 24.dp)) {
        PlanQuotaCard(
            label = stringResource(R.string.plan_limits_label),
            title = null,
            items = listOf(
                QuotaItem(stringResource(R.string.plan_active_at_once), plan.limits.maxActiveRoutes.toString()),
                QuotaItem(stringResource(R.string.plan_total_paths), totalRoutesLabel(texts, plan.limits)),
                QuotaItem(stringResource(R.string.plan_monthly_escalations), plan.limits.monthlyEscalations.toString()),
                QuotaItem(
                    stringResource(R.string.plan_review_deadline),
                    plan.limits.reviewDeadline?.let { reviewDeadlineLabel(texts, it) } ?: "—"
                )
            )
        )
    }
}

