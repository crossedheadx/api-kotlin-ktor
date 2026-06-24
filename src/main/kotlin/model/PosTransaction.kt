package model

import kotlinx.serialization.Serializable

enum class TransactionState {
    PENDING,
    SYNCING,
    SYNCED,
    CONFLICT
}

@Serializable
data class PosTransaction(
    val id: String,
    val version: Int,
    val state: TransactionState,
    val payload: String
)

