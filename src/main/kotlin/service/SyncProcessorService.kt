package service

import kotlinx.coroutines.delay
import model.PosTransaction
import model.SyncRepository
import model.TransactionState
import kotlin.math.min
import kotlin.math.pow
import kotlin.random.Random

class SyncProcessorService(private val repository: SyncRepository) {

    suspend fun processTransaction(transaction: PosTransaction): Boolean {
        val maxAttempts = 6
        val baseDelay = 100.0 //ms base delay  
        val maxDelay = 1600.0 //ms max delay 
        val exponentFactor = 2.0

        for (attempt in 1..maxAttempts) {
            try {
                val isSaved = repository.saveTransaction(transaction)

                if (isSaved) {
                    val isUpdated = repository.updateTransactionState(
                        id = transaction.id,
                        newState = TransactionState.SYNCED,
                        version = transaction.version
                    )
                    //if not updated state change to conflict
                    if (!isUpdated) {
                        repository.updateTransactionState(
                            id = transaction.id,
                            newState = TransactionState.CONFLICT,
                            version = transaction.version
                        )
                        return false
                    }
                    return true
                } else {
                    val existing = repository.getTransaction(transaction.id) ?: return false

                    // if doc exists, idempotent write complete, so continue else update with CONFLICT state 
                    return if (existing.version == transaction.version) {
                        true
                    } else {
                        repository.updateTransactionState(
                            id = transaction.id,
                            newState = TransactionState.CONFLICT,
                            version = transaction.version
                        )
                        false
                    }
                }

            } catch (e: Exception) {
                // last attempt launch exception
                if (attempt == maxAttempts) {
                    throw e
                }

                val di = min(maxDelay, baseDelay * exponentFactor.pow(attempt - 1))

                val sleepTime = (di / 2) + Random.nextDouble(0.0, di / 2)
                delay(sleepTime.toLong())
            }
        }
        return false
    }

}