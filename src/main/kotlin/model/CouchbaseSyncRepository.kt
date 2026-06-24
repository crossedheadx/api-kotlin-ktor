package model

import com.couchbase.client.kotlin.Cluster
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString

// DI of cluster
class CouchbaseSyncRepository(private val cluster: Cluster): SyncRepository {
    
    // "pos_sync" must exists in couchbase 
    private val bucket = cluster.bucket("pos_sync")
    private val collection = bucket.defaultCollection()

    override suspend fun saveTransaction(transaction: PosTransaction): Boolean {
        return try {
            val json = Json.encodeToString(transaction)
            collection.insert(transaction.id, json)
            true
        } catch (e: Exception) {
            // if exists return false
            false
        }
    }

    override suspend fun getTransaction(id: String): PosTransaction? {
        return try {
            val result = collection.get(id)
            Json.decodeFromString<PosTransaction>(result.contentAs<String>())
        } catch (e: Exception) {
            null
        }
    }

    override suspend fun updateTransactionState(id: String, newState: TransactionState, version: Int): Boolean {
        return try {
            //get from db
            val doc = collection.get(id)
            //decode into obj like gsonfromjson
            val transaction = Json.decodeFromString<PosTransaction>(doc.contentAs<String>())
            
            // check on optimistic locking 
            //confirms record on server has no been edited when client went offline
            if (transaction.version != version){
                return false
            }
            
            // write down new state for transaction
            val updatedTransaction = transaction.copy(state = newState)
            //jsonify again
            val updatedJson = Json.encodeToString(updatedTransaction)
            // and persist with Compare And Swap or cas
            collection.replace(id, updatedJson, cas = doc.cas)
            
            true
        } catch (e: Exception) {
            false
        }
    }
}