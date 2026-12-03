package com.innovify.skillswap.reputation.presentation

import com.innovify.skillswap.R
import com.innovify.skillswap.reputation.domain.CreditTransaction
import com.innovify.skillswap.shared.application.Texts

// Names of the redeemable benefits (values of "redemptionItem" in the backend).
private val REDEMPTION_LABELS = mapOf(
    "Badge" to R.string.wallet_item_badge,
    "ContributionCertificate" to R.string.wallet_item_contribution_certificate,
    "AdvancedPathUnlock" to R.string.wallet_item_advanced_path,
    "SponsoredCertification" to R.string.wallet_item_sponsored_certification
)

/** Title built from the movement data in the phone's language (the backend description is not shown). */
fun transactionTitle(texts: Texts, transaction: CreditTransaction): String = with(transaction) {
    when {
        isEarned() && relatedCaseId != null -> texts.get(R.string.wallet_title_case_resolved, relatedCaseId!!)
        isEarned() && relatedDemonstrationId != null -> texts.get(R.string.wallet_title_demonstration_reviewed)
        isEarned() -> texts.get(R.string.wallet_title_earned)
        else -> REDEMPTION_LABELS[redemptionItem]?.let { texts.get(R.string.wallet_title_redeemed_item, texts.get(it)) }
            ?: texts.get(R.string.wallet_title_redeemed)
    }
}

fun transactionTypeLabel(texts: Texts, transaction: CreditTransaction): String =
    texts.get(if (transaction.isEarned()) R.string.wallet_type_earned else R.string.wallet_type_redeemed)
