package route

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import model.PosTransaction
import model.SyncRepository
import org.koin.ktor.ext.inject
import service.SyncProcessorService

fun Application.syncRouting() {
    val syncService by inject<SyncProcessorService>()
    
    routing {
        route("/api/sync") {
            //endpoint to test if it is alive
            get("/ping"){
                call.respondText("Sync Server is UP! YAY!")    
            }
            // try to persist a transaction
            post("/transaction"){
                try {
                    val transaction = call.receive<PosTransaction>()
                    
                    val success = syncService.processTransaction(transaction)
                    
                    if (success) {
                        call.respond(HttpStatusCode.Created, mapOf("status" to "success", "id" to transaction.id))
                    } else {
                        call.respond(HttpStatusCode.InternalServerError, mapOf("status" to "error", "message" to "Failed to save Transaction"))
                    }
                } catch (e: Exception) {
                    call.respond(HttpStatusCode.BadRequest, mapOf("status" to "error", "message" to "Invalid Payload: ${e.localizedMessage}"))
                }
            }
        }
    }
}