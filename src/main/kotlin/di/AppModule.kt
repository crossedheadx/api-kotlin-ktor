package di

import model.PosTransaction
import model.SyncRepository
import org.koin.dsl.module
import com.couchbase.client.kotlin.Cluster
import kotlinx.coroutines.runBlocking
import model.CouchbaseSyncRepository
import service.SyncProcessorService

val appModule = module {
    single {
        val dbHost = System.getenv("DB_HOST") ?: "localhost"
        val dbUser = System.getenv("DB_USER") ?: ""
        val dbPassword = System.getenv("DB_PASSWORD") ?: ""

        runBlocking {
            Cluster.connect(dbHost, dbUser, dbPassword)
        }

        //fake obj in order to compile
        //"CouchbaseClusterConnectedTo-\$dbHost"
    }

    single<SyncRepository> {
        // pass here cluster instance
        CouchbaseSyncRepository(cluster = get())

    }

    //inject reepository inside Processor Service via get()
    single {
        SyncProcessorService(repository = get())
    }
}
