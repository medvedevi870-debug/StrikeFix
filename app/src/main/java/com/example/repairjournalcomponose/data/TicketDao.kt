package com.example.repairjournalcomponose.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface TicketDao {
    @Query("SELECT * FROM tickets ORDER BY createdAt DESC")
    fun getAll(): Flow<List<Ticket>>

    @Query("SELECT * FROM tickets WHERE id = :id")
    fun observeById(id: Long): Flow<Ticket?>

    @Query("SELECT * FROM tickets WHERE id = :id")
    suspend fun getById(id: Long): Ticket?

    @Upsert
    suspend fun upsert(ticket: Ticket): Long

    @Delete
    suspend fun delete(ticket: Ticket)
}
