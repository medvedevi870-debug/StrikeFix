package com.example.repairjournalcomponose.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

class TicketRepository(private val dao: TicketDao) {
    val allTickets: Flow<List<Ticket>> = dao.getAll()

    fun observeTicket(id: Long): Flow<Ticket?> = dao.observeById(id)

    suspend fun getTicket(id: Long): Ticket? = dao.getById(id)

    suspend fun save(ticket: Ticket): Long = dao.upsert(ticket)

    suspend fun delete(ticket: Ticket) {
        dao.delete(ticket)
        val mediaPaths = listOfNotNull(
            ticket.imagePath,
            ticket.issueVideoPath,
            ticket.repairVideoPath
        )
        if (mediaPaths.isNotEmpty()) {
            withContext(Dispatchers.IO) {
                mediaPaths.forEach { path ->
                    runCatching {
                        val file = File(path)
                        if (file.exists()) {
                            file.delete()
                        }
                    }
                }
            }
        }
    }
}
