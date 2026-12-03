package com.innovify.skillswap.assessment.presentation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.innovify.skillswap.R
import com.innovify.skillswap.assessment.domain.StudentReevaluation
import com.innovify.skillswap.shared.application.Texts
import com.innovify.skillswap.shared.presentation.components.rememberTexts
import com.innovify.skillswap.shared.presentation.design.InfoCard
import com.innovify.skillswap.shared.presentation.design.shortDate
import com.innovify.skillswap.shared.presentation.theme.TextSecondary
import com.innovify.skillswap.shared.presentation.theme.Warning
import com.innovify.skillswap.shared.presentation.theme.WarningContainer
import java.time.ZoneId

// "Ordered on Nov 13, 2026. Take the quiz…" with the date in the phone's zone; without the date if unreadable.
fun reevaluationFooter(texts: Texts, createdAt: String?, zone: ZoneId = ZoneId.systemDefault()): String {
    val nextStep = texts.get(R.string.reevaluation_next_step)
    val date = shortDate(texts, createdAt, withYear = true, zone = zone) ?: return nextStep
    return texts.get(R.string.reevaluation_ordered_on, date, nextStep)
}

// Tells the Student why a node went back to "Available": a senior Verifier ordered a reevaluation.
@Composable
fun ReevaluationNotice(reevaluation: StudentReevaluation, modifier: Modifier = Modifier) {
    InfoCard(
        icon = Icons.Filled.Info,
        title = stringResource(R.string.reevaluation_title),
        body = reevaluation.justification,
        tint = Warning,
        container = WarningContainer,
        modifier = modifier
    ) {
        Text(
            text = reevaluationFooter(rememberTexts(), reevaluation.createdAt),
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}
