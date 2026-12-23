package com.example.repairjournalcomponose.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.repairjournalcomponose.data.Ticket
import com.example.repairjournalcomponose.data.TicketCategory
import com.example.repairjournalcomponose.data.TicketPriority
import com.example.repairjournalcomponose.data.TicketRepository
import com.example.repairjournalcomponose.data.TicketStatus
import com.example.repairjournalcomponose.data.UserAccount
import com.example.repairjournalcomponose.data.UserRole
import com.example.repairjournalcomponose.data.roleEnum
import com.example.repairjournalcomponose.data.statusEnum
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class TechTaskTab(val label: String) {
    ALL("Все задачи"),
    NEW("Новые"),
    MY_IN_PROGRESS("Мои в работе"),
    DONE("Выполненные")
}

enum class EmployeeTicketScope(val label: String) {
    MINE("Мои заявки"),
    ALL("Все заявки")
}

data class TicketStats(
    val newCount: Int = 0,
    val inProgressCount: Int = 0,
    val doneCount: Int = 0,
    val videoReportsCount: Int = 0
)

sealed interface TicketDetailState {
    data object Loading : TicketDetailState
    data object NotFound : TicketDetailState
    data class Success(val ticket: Ticket) : TicketDetailState
}

private data class FilterCriteria(
    val query: String,
    val category: TicketCategory?,
    val priority: TicketPriority?,
    val status: TicketStatus?
)

class TicketViewModel(private val repository: TicketRepository) : ViewModel() {
    private val _currentUser = MutableStateFlow<UserAccount?>(null)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _filterCategory = MutableStateFlow<TicketCategory?>(null)
    val filterCategory: StateFlow<TicketCategory?> = _filterCategory.asStateFlow()

    private val _filterPriority = MutableStateFlow<TicketPriority?>(null)
    val filterPriority: StateFlow<TicketPriority?> = _filterPriority.asStateFlow()

    private val _filterStatus = MutableStateFlow<TicketStatus?>(null)
    val filterStatus: StateFlow<TicketStatus?> = _filterStatus.asStateFlow()

    private val _techTaskTab = MutableStateFlow(TechTaskTab.ALL)
    val techTaskTab: StateFlow<TechTaskTab> = _techTaskTab.asStateFlow()

    private val _employeeScope = MutableStateFlow(EmployeeTicketScope.MINE)
    val employeeScope: StateFlow<EmployeeTicketScope> = _employeeScope.asStateFlow()

    private val filterCriteria: Flow<FilterCriteria> = combine(
        _searchQuery,
        _filterCategory,
        _filterPriority,
        _filterStatus
    ) { query, cat, prio, stat ->
        FilterCriteria(query, cat, prio, stat)
    }

    val roleVisibleTickets: StateFlow<List<Ticket>> = combine(
        repository.allTickets,
        _currentUser,
        _employeeScope
    ) { all, user, empScope ->
        if (user == null) return@combine emptyList()
        when (user.roleEnum) {
            UserRole.TECHNICIAN -> {
                // Тех. отдел видит все опубликованные задачи + собственные черновики, если создал сам
                all.filter { ticket ->
                    ticket.statusEnum != TicketStatus.DRAFT || ticket.authorId == user.id
                }
            }

            UserRole.EMPLOYEE -> {
                if (empScope == EmployeeTicketScope.MINE) {
                    all.filter { ticket ->
                        ticket.authorId == user.id || ticket.authorId == 0L
                    }
                } else {
                    all.filter { ticket ->
                        ticket.statusEnum != TicketStatus.DRAFT || ticket.authorId == user.id
                    }
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val hasAnyTickets: StateFlow<Boolean> = roleVisibleTickets
        .map { it.isNotEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val ticketStats: StateFlow<TicketStats> = roleVisibleTickets
        .map { list ->
            TicketStats(
                newCount = list.count { it.statusEnum == TicketStatus.NEW },
                inProgressCount = list.count { it.statusEnum == TicketStatus.IN_PROGRESS },
                doneCount = list.count { it.statusEnum == TicketStatus.DONE },
                videoReportsCount = list.count { it.repairVideoSentToUser && it.repairVideoPath != null }
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TicketStats())

    val hasActiveFilters: StateFlow<Boolean> = combine(
        _filterCategory,
        _filterPriority,
        _filterStatus
    ) { cat, prio, stat ->
        cat != null || prio != null || stat != null
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val tickets: StateFlow<List<Ticket>> = combine(
        roleVisibleTickets,
        filterCriteria,
        _currentUser,
        _techTaskTab
    ) { baseList, criteria, user, tab ->
        val trimmedQuery = criteria.query.trim()
        val tabFiltered = if (user?.roleEnum == UserRole.TECHNICIAN) {
            when (tab) {
                TechTaskTab.ALL -> baseList
                TechTaskTab.NEW -> baseList.filter { it.statusEnum == TicketStatus.NEW }
                TechTaskTab.MY_IN_PROGRESS -> baseList.filter {
                    it.statusEnum == TicketStatus.IN_PROGRESS &&
                        (it.assignedTechId == null || it.assignedTechId == user.id)
                }
                TechTaskTab.DONE -> baseList.filter { it.statusEnum == TicketStatus.DONE }
            }
        } else {
            baseList
        }

        tabFiltered.filter { ticket ->
            (trimmedQuery.isBlank() ||
                ticket.title.contains(trimmedQuery, ignoreCase = true) ||
                ticket.cabinet.contains(trimmedQuery, ignoreCase = true) ||
                ticket.description.contains(trimmedQuery, ignoreCase = true) ||
                ticket.authorName.contains(trimmedQuery, ignoreCase = true)) &&
                (criteria.category == null || ticket.category == criteria.category.label) &&
                (criteria.priority == null || ticket.priority == criteria.priority.label) &&
                (criteria.status == null || ticket.status == criteria.status.label)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setCurrentUser(user: UserAccount?) {
        _currentUser.value = user
    }

    fun updateSearch(query: String) {
        _searchQuery.value = query
    }

    fun updateTechTaskTab(tab: TechTaskTab) {
        _techTaskTab.value = tab
    }

    fun updateEmployeeScope(scope: EmployeeTicketScope) {
        _employeeScope.value = scope
    }

    fun updateFilters(
        category: TicketCategory?,
        priority: TicketPriority?,
        status: TicketStatus?
    ) {
        _filterCategory.value = category
        _filterPriority.value = priority
        _filterStatus.value = status
    }

    fun resetFilters() {
        _filterCategory.value = null
        _filterPriority.value = null
        _filterStatus.value = null
    }

    fun resetSearchAndFilters() {
        _searchQuery.value = ""
        _techTaskTab.value = TechTaskTab.ALL
        resetFilters()
    }

    fun saveTicket(ticket: Ticket, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.save(ticket)
            onSuccess()
        }
    }

    fun deleteTicket(ticket: Ticket, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.delete(ticket)
            onSuccess()
        }
    }

    fun takeTaskInWork(ticket: Ticket, technician: UserAccount, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.save(
                ticket.copy(
                    status = TicketStatus.IN_PROGRESS.label,
                    assignedTechId = technician.id,
                    assignedTechName = technician.name
                )
            )
            onSuccess()
        }
    }

    fun saveRepairDraft(
        ticket: Ticket,
        technician: UserAccount,
        videoPath: String?,
        comment: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val nextStatus = if (ticket.statusEnum == TicketStatus.NEW) {
                TicketStatus.IN_PROGRESS.label
            } else {
                ticket.status
            }
            repository.save(
                ticket.copy(
                    status = nextStatus,
                    assignedTechId = ticket.assignedTechId ?: technician.id,
                    assignedTechName = ticket.assignedTechName ?: technician.name,
                    repairVideoPath = videoPath,
                    repairComment = comment.trim(),
                    repairVideoSentToUser = if (videoPath == null) false else ticket.repairVideoSentToUser,
                    repairVideoSentAt = if (videoPath == null) null else ticket.repairVideoSentAt
                )
            )
            onSuccess()
        }
    }

    fun deliverRepairVideoToUser(
        ticket: Ticket,
        technician: UserAccount,
        videoPath: String,
        comment: String,
        markAsDone: Boolean,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val nextStatus = when {
                markAsDone -> TicketStatus.DONE.label
                ticket.statusEnum == TicketStatus.NEW -> TicketStatus.IN_PROGRESS.label
                else -> ticket.status
            }
            repository.save(
                ticket.copy(
                    status = nextStatus,
                    assignedTechId = ticket.assignedTechId ?: technician.id,
                    assignedTechName = ticket.assignedTechName ?: technician.name,
                    repairVideoPath = videoPath,
                    repairComment = comment.trim(),
                    repairVideoSentToUser = true,
                    repairVideoSentAt = System.currentTimeMillis()
                )
            )
            onSuccess()
        }
    }

    fun completeTask(
        ticket: Ticket,
        technician: UserAccount,
        comment: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.save(
                ticket.copy(
                    status = TicketStatus.DONE.label,
                    assignedTechId = ticket.assignedTechId ?: technician.id,
                    assignedTechName = ticket.assignedTechName ?: technician.name,
                    repairComment = comment.trim()
                )
            )
            onSuccess()
        }
    }

    suspend fun getTicketOnce(id: Long): Ticket? = repository.getTicket(id)

    fun observeTicketDetail(id: Long): Flow<TicketDetailState> =
        repository.observeTicket(id).map { ticket ->
            if (ticket != null) TicketDetailState.Success(ticket) else TicketDetailState.NotFound
        }

    companion object {
        fun provideFactory(repository: TicketRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    if (modelClass.isAssignableFrom(TicketViewModel::class.java)) {
                        return TicketViewModel(repository) as T
                    }
                    throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
                }
            }
    }
}
