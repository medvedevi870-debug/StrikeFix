package com.example.repairjournalcomponose.data

enum class TicketCategory(val label: String) {
    COMPUTER("Компьютер"),
    NETWORK("Сеть"),
    PROJECTOR("Проектор"),
    PERIPHERALS("Периферия"),
    FURNITURE("Мебель"),
    OTHER("Другое");

    companion object {
        fun fromLabel(label: String): TicketCategory =
            entries.find { it.label == label } ?: OTHER
    }
}

enum class TicketPriority(val label: String) {
    NORMAL("Обычный"),
    HIGH("Высокий");

    companion object {
        fun fromLabel(label: String): TicketPriority =
            entries.find { it.label == label } ?: NORMAL
    }
}

enum class TicketStatus(val label: String) {
    DRAFT("Черновик"),
    NEW("Новая"),
    IN_PROGRESS("В работе"),
    DONE("Выполнена");

    fun nextStatus(): TicketStatus? = when (this) {
        DRAFT -> NEW
        NEW -> IN_PROGRESS
        IN_PROGRESS -> DONE
        DONE -> null
    }

    fun nextActionLabel(): String? = when (this) {
        DRAFT -> "Опубликовать"
        NEW -> "Взять в работу"
        IN_PROGRESS -> "Отметить выполненной"
        DONE -> null
    }

    companion object {
        fun fromLabel(label: String): TicketStatus =
            entries.find { it.label == label } ?: DRAFT
    }
}
