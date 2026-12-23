package com.example.repairjournalcomponose.data

import android.content.Context
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.security.MessageDigest

enum class UserRole(val label: String, val shortLabel: String, val description: String) {
    EMPLOYEE(
        label = "Сотрудник",
        shortLabel = "Сотрудник",
        description = "Создание заявок, фото и видео проблем, просмотр видеоотчётов о починке"
    ),
    TECHNICIAN(
        label = "Тех. отдел",
        shortLabel = "Тех. часть",
        description = "Очередь задач, взятие в работу, запись и выгрузка видеоотчётов пользователю"
    );

    companion object {
        fun fromName(raw: String): UserRole =
            entries.find { it.name == raw } ?: EMPLOYEE
    }
}

@Entity(
    tableName = "users",
    indices = [Index(value = ["email"], unique = true)]
)
data class UserAccount(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val email: String,
    val passwordHash: String,
    val role: String,
    val department: String = ""
)

val UserAccount.roleEnum: UserRole
    get() = UserRole.fromName(role)

fun hashPassword(raw: String): String {
    val bytes = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
    return bytes.joinToString("") { "%02x".format(it) }
}

class AuthSessionStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getSavedUserId(): Long? {
        if (!prefs.getBoolean(KEY_REMEMBER, false)) return null
        val id = prefs.getLong(KEY_USER_ID, -1L)
        return id.takeIf { it > 0L }
    }

    fun saveSession(userId: Long, rememberMe: Boolean) {
        prefs.edit()
            .putLong(KEY_USER_ID, if (rememberMe) userId else -1L)
            .putBoolean(KEY_REMEMBER, rememberMe)
            .apply()
    }

    fun clearSession() {
        prefs.edit()
            .remove(KEY_USER_ID)
            .putBoolean(KEY_REMEMBER, false)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "repair_auth_session_prefs"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_REMEMBER = "remember_me"
    }
}
