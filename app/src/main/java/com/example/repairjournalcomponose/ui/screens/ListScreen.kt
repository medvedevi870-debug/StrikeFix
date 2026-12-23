package com.example.repairjournalcomponose.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.example.repairjournalcomponose.data.BoopFaceSettingsStore
import com.example.repairjournalcomponose.data.MascotMood
import com.example.repairjournalcomponose.data.Ticket
import com.example.repairjournalcomponose.data.TicketStatus
import com.example.repairjournalcomponose.data.UserAccount
import com.example.repairjournalcomponose.data.UserRole
import com.example.repairjournalcomponose.data.roleEnum
import com.example.repairjournalcomponose.data.statusEnum
import com.example.repairjournalcomponose.ui.BoopFaceMascot
import com.example.repairjournalcomponose.ui.theme.StatusDoneColor
import com.example.repairjournalcomponose.ui.theme.StatusDraftColor
import com.example.repairjournalcomponose.ui.theme.StatusInProgressColor
import com.example.repairjournalcomponose.ui.theme.StatusNewColor
import com.example.repairjournalcomponose.viewmodel.EmployeeTicketScope
import com.example.repairjournalcomponose.viewmodel.TechTaskTab
import com.example.repairjournalcomponose.viewmodel.TicketViewModel
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListScreen(
    navController: NavController,
    viewModel: TicketViewModel,
    boopFaceStore: BoopFaceSettingsStore,
    currentUser: UserAccount,
    onLogout: () -> Unit
) {
    val tickets by viewModel.tickets.collectAsStateWithLifecycle()
    val query by viewModel.searchQuery.collectAsStateWithLifecycle()
    val hasAnyTickets by viewModel.hasAnyTickets.collectAsStateWithLifecycle()
    val hasActiveFilters by viewModel.hasActiveFilters.collectAsStateWithLifecycle()
    val techTab by viewModel.techTaskTab.collectAsStateWithLifecycle()
    val empScope by viewModel.employeeScope.collectAsStateWithLifecycle()
    val stats by viewModel.ticketStats.collectAsStateWithLifecycle()
    val boopConfig by boopFaceStore.config.collectAsStateWithLifecycle()

    val isTech = currentUser.roleEnum == UserRole.TECHNICIAN

    var tempBoopPhrase by remember { mutableStateOf<String?>(null) }
    var showAccountDialog by remember { mutableStateOf(false) }

    LaunchedEffect(tempBoopPhrase) {
        if (tempBoopPhrase != null) {
            delay(1800L)
            tempBoopPhrase = null
        }
    }

    if (showAccountDialog) {
        AlertDialog(
            onDismissRequest = { showAccountDialog = false },
            title = { Text("Профиль аккаунта") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(currentUser.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("Роль: ${currentUser.roleEnum.label}", color = MaterialTheme.colorScheme.primary)
                    Text("Email: ${currentUser.email}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (currentUser.department.isNotBlank()) {
                        Text("Отдел: ${currentUser.department}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showAccountDialog = false
                        onLogout()
                    }
                ) {
                    Text("Выйти / Сменить аккаунт", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAccountDialog = false }) {
                    Text("Закрыть")
                }
            }
        )
    }

    val contextMood = when {
        tickets.isEmpty() && hasAnyTickets -> MascotMood.SLEEPY
        query.isNotBlank() -> MascotMood.SURPRISED
        isTech && stats.newCount > 0 -> MascotMood.PLAYFUL
        else -> MascotMood.HAPPY
    }

    val greetingLine = tempBoopPhrase ?: if (isTech && boopConfig.greetingText == "Привет! Что случилось?") {
        "Задач новых: ${stats.newCount}, в работе: ${stats.inProgressCount}"
    } else {
        boopConfig.greetingText
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (isTech) "Задачи тех. отдела" else "Журнал заявок",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (isTech) Icons.Default.Build else Icons.Default.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${currentUser.name} • ${currentUser.roleEnum.shortLabel}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            navController.navigate("boopface_settings") { launchSingleTop = true }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Face,
                            contentDescription = "Настройки BoopFace",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = { showAccountDialog = true }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Аккаунт / Выход",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { navController.navigate("form") { launchSingleTop = true } },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(12.dp),
                text = {
                    Text(
                        if (isTech) "Новая задача" else "Создать заявку",
                        fontWeight = FontWeight.Bold
                    )
                },
                icon = { Icon(Icons.Default.Add, contentDescription = null) }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            // Маскот BoopFace
            if (boopConfig.enabled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BoopFaceMascot(
                        config = boopConfig,
                        contextMood = contextMood,
                        onBoop = { phrase -> tempBoopPhrase = phrase }
                    )
                    if (boopConfig.showGreeting) {
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = greetingLine,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                    IconButton(
                        onClick = {
                            navController.navigate("boopface_settings") { launchSingleTop = true }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Кастомизация BoopFace",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            // Панель статистики и вкладок для Тех. отдела ИЛИ переключение области для Сотрудника
            if (isTech) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatMiniCard("Новые", stats.newCount, StatusNewColor, Modifier.weight(1f))
                    StatMiniCard("В работе", stats.inProgressCount, StatusInProgressColor, Modifier.weight(1f))
                    StatMiniCard("Видео", stats.videoReportsCount, StatusDoneColor, Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(TechTaskTab.entries) { tab ->
                        FilterChip(
                            selected = techTab == tab,
                            onClick = { viewModel.updateTechTaskTab(tab) },
                            label = { Text(tab.label, fontSize = 12.sp) },
                            shape = RoundedCornerShape(8.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    EmployeeTicketScope.entries.forEach { scopeOption ->
                        FilterChip(
                            selected = empScope == scopeOption,
                            onClick = { viewModel.updateEmployeeScope(scopeOption) },
                            label = { Text(scopeOption.label, fontSize = 12.sp) },
                            shape = RoundedCornerShape(8.dp)
                        )
                    }
                }
            }

            // Поиск + кнопка фильтров
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { viewModel.updateSearch(it) },
                    singleLine = true,
                    placeholder = {
                        Text(
                            if (isTech) "Поиск задач, кабинетов, авторов..." else "Поиск по названию, кабинету...",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { viewModel.updateSearch("") }) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Очистить поиск",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = { navController.navigate("filters") { launchSingleTop = true } },
                    modifier = Modifier
                        .background(
                            if (hasActiveFilters) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            RoundedCornerShape(12.dp)
                        )
                        .size(56.dp)
                ) {
                    BadgedBox(
                        badge = {
                            if (hasActiveFilters) {
                                Badge(containerColor = MaterialTheme.colorScheme.primary)
                            }
                        }
                    ) {
                        Icon(
                            Icons.Default.FilterList,
                            contentDescription = "Фильтры",
                            tint = if (hasActiveFilters) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (tickets.isEmpty()) {
                val isFiltered = hasAnyTickets && (query.isNotBlank() || hasActiveFilters || (isTech && techTab != TechTaskTab.ALL))
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 72.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .background(
                                MaterialTheme.colorScheme.primaryContainer,
                                RoundedCornerShape(20.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isFiltered) Icons.Default.SearchOff else Icons.Default.Inbox,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = when {
                            isFiltered -> "Ничего не найдено"
                            isTech -> "Активных задач пока нет"
                            else -> "Заявок пока нет"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = when {
                            isFiltered -> "Попробуйте изменить параметры поиска или фильтры"
                            isTech -> "Когда сотрудники опубликуют заявки, они появятся здесь"
                            else -> "Нажмите «Создать заявку», чтобы добавить первую запись"
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    if (isFiltered) {
                        Spacer(modifier = Modifier.height(12.dp))
                        TextButton(onClick = { viewModel.resetSearchAndFilters() }) {
                            Text("Сбросить поиск и фильтры", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(tickets, key = { it.id }) { ticket ->
                        TicketCard(ticket = ticket, isTech = isTech) {
                            navController.navigate("detail/${ticket.id}") {
                                launchSingleTop = true
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMiniCard(
    title: String,
    count: Int,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = accent
            )
            Text(
                text = title,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun TicketCard(ticket: Ticket, isTech: Boolean, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                if (ticket.imagePath != null) {
                    AsyncImage(
                        model = ticket.imagePath,
                        contentDescription = "Фото заявки",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(
                        imageVector = if (ticket.issueVideoPath != null) Icons.Default.Videocam else Icons.Default.Image,
                        contentDescription = null,
                        tint = if (ticket.issueVideoPath != null) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(32.dp)
                    )
                }
                if (ticket.issueVideoPath != null && ticket.imagePath != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(4.dp)
                            .background(Color.Black.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                            .padding(2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Videocam,
                            contentDescription = "Есть видео",
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        ticket.title,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    StatusBadge(ticket.statusEnum)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Кабинет: ${ticket.cabinet} • ${ticket.category}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    if (isTech) {
                        "От: ${ticket.authorName} • ${ticket.priority}"
                    } else {
                        val techInfo = ticket.assignedTechName?.let { " • Мастер: $it" } ?: ""
                        "Приоритет: ${ticket.priority}$techInfo"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                // Индикатор видеоотчёта о починке
                if (ticket.repairVideoSentToUser && ticket.repairVideoPath != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .background(StatusDoneColor.copy(alpha = 0.14f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = StatusDoneColor,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isTech) "Видеоотчёт выгружен" else "Готов видеоотчёт о починке",
                            color = StatusDoneColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else if (isTech && ticket.repairVideoPath != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .background(StatusInProgressColor.copy(alpha = 0.14f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Videocam,
                            contentDescription = null,
                            tint = StatusInProgressColor,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Видео записано (не выгружено)",
                            color = StatusInProgressColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StatusBadge(status: TicketStatus) {
    val color = when (status) {
        TicketStatus.NEW -> StatusNewColor
        TicketStatus.IN_PROGRESS -> StatusInProgressColor
        TicketStatus.DONE -> StatusDoneColor
        TicketStatus.DRAFT -> StatusDraftColor
    }
    Box(
        modifier = Modifier
            .background(color.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            status.label,
            color = color,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold
        )
    }
}
