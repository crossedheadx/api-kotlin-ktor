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
        
        // initial save have succeed
        coEvery { repository.saveTransaction(transaction) } returns true
        // update intp SYNCED fails (Optimistic Locking)
        coEvery { repository.updateTransactionState("TX-3", TransactionState.SYNCED, 1) } returns false
        // fallback into CONFLICT has succeed
        coEvery { repository.updateTransactionState("TX-3", TransactionState.CONFLICT, 1) } returns true

        // Act
        val result = service.processTransaction(transaction)

        // Assert
        assertFalse(result) // fails for the client
        coVerify(exactly = 1) { repository.updateTransactionState("TX-3", TransactionState.CONFLICT, 1) }
    }
    
    @Test
    fun `processTransaction should isolate CONFLICT if the transaction resended has different version`() = runTest {
         // simulate client which send transaction updated (version 2)
        val incomingTransaction = PosTransaction("TX-4", 2, TransactionState.PENDING, "new_payload_modified")
        
        // simulate  database which contains old transaction (version 1)
        val existingTransaction = PosTransaction("TX-4", 1, TransactionState.SYNCED, "old_payload")
        
        // save (insert) fails because ID exists yet
        coEvery { repository.saveTransaction(incomingTransaction) } returns false
        
        // When service get data to check, returns old record
        coEvery { repository.getTransaction("TX-4") } returns existingTransaction
        
        // simulate update succeed Simuliamo of the CONFLICT state
        coEvery { repository.updateTransactionState("TX-4", TransactionState.CONFLICT, 2) } returns true

        // Act
        val result = service.processTransaction(incomingTransaction)

        // Assert
        assertFalse(result, "Service should return false because of version conflict.")
        
        // Verify method updateTransactionState is called exactly with state CONFLICT
        coVerify(exactly = 1) { repository.updateTransactionState("TX-4", TransactionState.CONFLICT, 2) }
    }
}