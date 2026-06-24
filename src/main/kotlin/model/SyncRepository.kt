package model

interface SyncRepository {
    //idempotent write on new transaction
    suspend fun saveTransaction(transaction: PosTransaction): Boolean
    //get transaction from ID
    suspend fun getTransaction(id: String): PosTransaction?
    //status update
    suspend fun updateTransactionState(id: String, newState: TransactionState, version: Int): Boolean 
}