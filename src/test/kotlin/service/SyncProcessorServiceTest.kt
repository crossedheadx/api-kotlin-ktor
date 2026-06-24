package service

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import model.PosTransaction
import model.SyncRepository
import model.TransactionState
import kotlin.test.Test
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue

class SyncProcessorServiceTest {
    private val repository = mockk<SyncRepository>()
    private val service = SyncProcessorService(repository)
    
    @Test
    fun `processTransaction should return true if save and update succeed` () = runTest{
        val transaction = PosTransaction("TX-1", 1, TransactionState.PENDING, "payload")
        
        coEvery { repository.saveTransaction(transaction) } returns true
        coEvery { repository.updateTransactionState("TX-1", TransactionState.SYNCED, 1) } returns true
        
        val result = service.processTransaction(transaction)

        assertTrue(result)
        
        coVerify(exactly = 1) { repository.saveTransaction(transaction) }
        coVerify(exactly = 1) { repository.updateTransactionState("TX-1", TransactionState.SYNCED, 1) }

    }
    
    @Test
    fun `processTransaction should isolate CONFLICT if optimistic version fails`() = runTest {
        // Arrange
        val transaction = PosTransaction("TX-3", 1, TransactionState.PENDING, "payload")
        
        // Il salvataggio iniziale ha successo
        coEvery { repository.saveTransaction(transaction) } returns true
        // Ma l'update verso SYNCED fallisce (Optimistic Locking)
        coEvery { repository.updateTransactionState("TX-3", TransactionState.SYNCED, 1) } returns false
        // Il fallback verso CONFLICT ha successo
        coEvery { repository.updateTransactionState("TX-3", TransactionState.CONFLICT, 1) } returns true

        // Act
        val result = service.processTransaction(transaction)

        // Assert
        assertFalse(result) // fails for the client
        coVerify(exactly = 1) { repository.updateTransactionState("TX-3", TransactionState.CONFLICT, 1) }
    }
}