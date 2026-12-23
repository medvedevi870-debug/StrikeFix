package com.example.repairjournalcomponose.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tickets")
data class Ticket(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String,
    val cabinet: String,
    val category: String,
    val priority: String,
    val status: String,
    val imagePath: String? = null,
    val issueVideoPath: String? = null,
    val authorId: Long = 0L,
    val authorName: String = "Сотрудник",
    val authorEmail: String = "",
    val assignedTechId: Long? = null,
    val assignedTechName: String? = null,
    val repairComment: String = "",
    val repairVideoPath: String? = null,
    val repairVideoSentToUser: Boolean = false,
    val repairVideoSentAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

val Ticket.categoryEnum: TicketCategory
    get() = TicketCategory.fromLabel(category)

val Ticket.priorityEnum: TicketPriority
    get() = TicketPriority.fromLabel(priority)

val Ticket.statusEnum: TicketStatus
    get() = TicketStatus.fromLabel(status)
