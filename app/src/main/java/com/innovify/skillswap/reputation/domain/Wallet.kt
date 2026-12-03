package com.innovify.skillswap.reputation.domain

// WalletResource: respuesta de GET api/v1/wallets/{userId} (saldo de SkillCredits)
data class Wallet(
    var id: Int,
    var walletOwnerId: Int,
    var balance: Int
)

// CreditTransactionResource: un movimiento de GET api/v1/wallets/{userId}/transactions.
// type: "Earned" (ganó créditos al resolver un caso) o "Redeemed" (canjeó un beneficio).
// amount siempre llega positivo; el signo lo da el tipo. createdAt viene en UTC.
// The title and the type label shown to the Student are built in reputation/presentation/WalletLabels.kt.
data class CreditTransaction(
    var id: Int,
    var walletId: Int,
    var amount: Int,
    var type: String,
    var description: String?,
    var relatedCaseId: Int?,
    var createdAt: String?,
    var redemptionItem: String?,
    var relatedDemonstrationId: Int? = null
) {
    fun isEarned(): Boolean = type == "Earned"

    // "+40" si ganó, "−40" si canjeó
    fun signedAmount(): String = (if (isEarned()) "+" else "−") + amount
}
