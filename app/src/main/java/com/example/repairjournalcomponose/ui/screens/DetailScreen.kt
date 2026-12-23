package com.example.repairjournalcomponose.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.example.repairjournalcomponose.data.TicketStatus
import com.example.repairjournalcomponose.data.UserAccount
import com.example.repairjournalcomponose.data.UserRole
import com.example.repairjournalcomponose.data.roleEnum
import com.example.repairjournalcomponose.data.statusEnum
import com.example.repairjournalcomponose.ui.VideoPreviewCard
import com.example.repairjournalcomponose.ui.copyVideoUriToInternalStorage
import com.example.repairjournalcomponose.ui.createVideoCaptureFileAndUri
import com.example.repairjournalcomponose.ui.saveVideoToDeviceGallery
import com.example.repairjournalcomponose.ui.shareVideoFile
import com.example.repairjournalcomponose.ui.theme.StatusDoneColor
import com.example.repairjournalcomponose.viewmodel.TicketDetailState
import com.example.repairjournalcomponose.viewmodel.TicketViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    navController: NavController,
    ticketId: Long,
    viewModel: TicketViewModel,
    currentUser: UserAccount
) {
    val detailFlow = remember(ticketId) { viewModel.observeTicketDetail(ticketId) }
    val detailState by detailFlow.collectAsStateWithLifecycle(initialValue = TicketDetailState.Loading)

    val ticket = (detailState as? TicketDetailState.Success)?.ticket
    val isTech = currentUser.roleEnum == UserRole.TECHNICIAN
    val isOwner = ticket != null && (ticket.authorId == currentUser.id || ticket.authorId == 0L)

    var showDeleteDialog by remember { mutableStateOf(false) }
    var isUpdating by remember { mutableStateOf(false) }
    var isProcessingVideo by remember { mutableStateOf(false) }

    // Локальные поля тех. специалиста для комментария и записи видеоотчёта
    var repairComment by rememberSaveable(ticketId) { mutableStateOf("") }
    var commentInitialized by rememberSaveable(ticketId) { mutableStateOf(false) }
    var pendingCapturePath by rememberSaveable(ticketId) { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(ticket?.id, ticket?.repairComment) {
        if (ticket != null && !commentInitialized) {
            repairComment = ticket.repairComment
            commentInitialized = true
        }
    }

    fun deleteFileAsync(path: String?) {
        if (path == null) return
        scope.launch(Dispatchers.IO) {
            runCatching {
                val f = File(path)
                if (f.exists()) f.delete()
            }
        }
    }

    val repairVideoCaptureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CaptureVideo()
    ) { success: Boolean ->
        val capturedPath = pendingCapturePath
        pendingCapturePath = null
        val t = ticket
        if (success && capturedPath != null && t != null) {
            val f = File(capturedPath)
            if (f.exists() && f.length() > 0L) {
                val oldVideo = t.repairVideoPath
                viewModel.saveRepairDraft(
                    ticket = t,
                    technician = currentUser,
                    videoPath = capturedPath,
                    comment = repairComment
                ) {
                    if (oldVideo != null && oldVideo != capturedPath) {
                        deleteFileAsync(oldVideo)
                    }
                    scope.launch {
                        snackbarHostState.showSnackbar("Видеоотчёт записан! Нажмите «Выгрузить пользователю».")
                    }
                }
            } else {
                deleteFileAsync(capturedPath)
            }
        } else {
            deleteFileAsync(capturedPath)
        }
    }

    val repairVideoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        val t = ticket ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            scope.launch {
                isProcessingVideo = true
                val copied = copyVideoUriToInternalStorage(context, uri, "repair_report")
                if (copied != null) {
                    val oldVideo = t.repairVideoPath
                    viewModel.saveRepairDraft(
                        ticket = t,
                        technician = currentUser,
                        videoPath = copied,
                        comment = repairComment
                    ) {
                        if (oldVideo != null && oldVideo != copied) {
                            deleteFileAsync(oldVideo)
                        }
                        scope.launch {
                            snackbarHostState.showSnackbar("Видеоотчёт прикреплён! Можно выгружать пользователю.")
                        }
                    }
                } else {
                    snackbarHostState.showSnackbar("Не удалось загрузить видео")
                }
                isProcessingVideo = false
            }
        }
    }

    if (showDeleteDialog && ticket != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Удалить черновик?") },
            text = { Text("Заявка «${ticket.title}» будет удалена без возможности восстановления.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        isUpdating = true
                        viewModel.deleteTicket(ticket) {
                            navController.popBackStack()
                        }
                    }
                ) {
                    Text("Удалить", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Отмена")
                }
            }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (ticket != null) {
                            if (isTech) "Задача №${ticket.id}" else "Заявка №${ticket.id}"
                        } else {
                            "Заявка"
                        }
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    if (ticket?.statusEnum == TicketStatus.DRAFT && isOwner) {
                        IconButton(
                            onClick = {
                                navController.navigate("form?id=${ticket.id}") {
                                    launchSingleTop = true
                                }
                            },
                            enabled = !isUpdating
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "Редактировать")
                        }
                        IconButton(
                            onClick = { showDeleteDialog = true },
                            enabled = !isUpdating
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Удалить")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                    actionIconContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        bottomBar = {
            if (ticket != null) {
                val status = ticket.statusEnum
                val bottomAction: Pair<String, () -> Unit>? = when {
                    // Сотрудник может только опубликовать свой черновик
                    !isTech && status == TicketStatus.DRAFT && isOwner -> {
                        "Опубликовать заявку" to {
                            isUpdating = true
                            viewModel.saveTicket(ticket.copy(status = TicketStatus.NEW.label)) {
                                isUpdating = false
                                scope.launch {
                                    snackbarHostState.showSnackbar("Заявка отправлена в тех. отдел")
                                }
                            }
                        }
                    }
                    // Тех. отдел может опубликовать свой черновик, взять новую задачу в работу или завершить
                    isTech && status == TicketStatus.DRAFT -> {
                        "Опубликовать задачу" to {
                            isUpdating = true
                            viewModel.saveTicket(ticket.copy(status = TicketStatus.NEW.label)) {
                                isUpdating = false
                            }
                        }
                    }
                    isTech && status == TicketStatus.NEW -> {
                        "Взять задачу в работу" to {
                            isUpdating = true
                            viewModel.takeTaskInWork(ticket, currentUser) {
                                isUpdating = false
                                scope.launch {
                                    snackbarHostState.showSnackbar("Задача взята в работу")
                                }
                            }
                        }
                    }
                    isTech && status == TicketStatus.IN_PROGRESS -> {
                        "Завершить задачу" to {
                            isUpdating = true
                            viewModel.completeTask(ticket, currentUser, repairComment) {
                                isUpdating = false
                                scope.launch {
                                    snackbarHostState.showSnackbar("Задача отмечена выполненной")
                                }
                            }
                        }
                    }
                    else -> null
                }

                if (bottomAction != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.background,
                        tonalElevation = 2.dp
                    ) {
                        Button(
                            onClick = {
                                if (!isUpdating) bottomAction.second()
                            },
                            enabled = !isUpdating && !isProcessingVideo,
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(16.dp)
                                .height(50.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(bottomAction.first, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                    }
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        when (val state = detailState) {
            TicketDetailState.Loading -> {
                Box(
                    modifier = Modifier
                        .padding(padding)
                        .fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            TicketDetailState.NotFound -> {
                Column(
                    modifier = Modifier
                        .padding(padding)
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        "Заявка не найдена",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Возможно, она была удалена.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { navController.popBackStack() },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Вернуться к списку")
                    }
                }
            }

            is TicketDetailState.Success -> {
                val t = state.ticket
                val dateFormat = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()) }
                val formattedDate = remember(t.createdAt) { dateFormat.format(Date(t.createdAt)) }
                val formattedVideoSentAt = remember(t.repairVideoSentAt) {
                    t.repairVideoSentAt?.let { dateFormat.format(Date(it)) }
                }

                Column(
                    modifier = Modifier
                        .padding(padding)
                        .fillMaxSize()
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusBadge(t.statusEnum)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Приоритет: ${t.priority}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                    }

                    Text(
                        t.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("Кабинет: ${t.cabinet}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                            Text("Категория: ${t.category}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                            Text("Автор: ${t.authorName}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                            if (!t.assignedTechName.isNullOrBlank()) {
                                Text(
                                    "Исполнитель: ${t.assignedTechName}",
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                            }
                            Text("Создана: $formattedDate", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                        }
                    }

                    Text(
                        "Описание проблемы",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(t.description, color = MaterialTheme.colorScheme.onSurface)

                    if (t.imagePath != null) {
                        Text(
                            "Фото проблемы",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        AsyncImage(
                            model = t.imagePath,
                            contentDescription = "Фото заявки",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(210.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentScale = ContentScale.Crop
                        )
                    }

                    if (t.issueVideoPath != null) {
                        Text(
                            "Видео проблемы",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        VideoPreviewCard(
                            videoPath = t.issueVideoPath,
                            label = "Видео проблемы (заявка №${t.id})",
                            onShare = {
                                shareVideoFile(
                                    context = context,
                                    videoPath = t.issueVideoPath,
                                    subject = "Видео по заявке №${t.id}: ${t.title}",
                                    messageText = "Заявка №${t.id} (${t.cabinet}): ${t.title}"
                                )
                            },
                            onSaveToGallery = {
                                scope.launch {
                                    val saved = saveVideoToDeviceGallery(context, t.issueVideoPath, "issue_${t.id}")
                                    snackbarHostState.showSnackbar(
                                        if (saved) "Видео сохранено в Галерею (Movies/RepairJournal)"
                                        else "Используйте «Поделиться» для экспорта на этой версии Android"
                                    )
                                }
                            }
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                    // ==========================================
                    // ПАНЕЛЬ ТЕХ. ОТДЕЛА: ЗАПИСЬ И ВЫГРУЗКА ВИДЕО
                    // ==========================================
                    if (isTech) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Build,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        "Видеоотчёт о починке (Тех. отдел)",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                if (t.repairVideoSentToUser) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                StatusDoneColor.copy(alpha = 0.14f),
                                                RoundedCornerShape(10.dp)
                                            )
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = StatusDoneColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = buildString {
                                                append("Видео выгружено пользователю (${t.authorName})")
                                                if (formattedVideoSentAt != null) {
                                                    append(" • $formattedVideoSentAt")
                                                }
                                            },
                                            color = StatusDoneColor,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = repairComment,
                                    onValueChange = { repairComment = it },
                                    label = { Text("Комментарий о проделанной работе") },
                                    placeholder = { Text("Например: Заменён блок питания, всё проверено...") },
                                    minLines = 2,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp)
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            runCatching {
                                                val (file, uri) = createVideoCaptureFileAndUri(context, "repair_report")
                                                pendingCapturePath = file.absolutePath
                                                repairVideoCaptureLauncher.launch(uri)
                                            }.onFailure {
                                                scope.launch {
                                                    snackbarHostState.showSnackbar("Камера недоступна — выберите видео из галереи")
                                                }
                                            }
                                        },
                                        enabled = !isProcessingVideo,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(46.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        ),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Записать", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            repairVideoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                            )
                                        },
                                        enabled = !isProcessingVideo,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(46.dp),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Default.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Из галереи", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    }
                                }

                                if (isProcessingVideo) {
                                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                }

                                val currentRepairVideo = t.repairVideoPath
                                if (currentRepairVideo != null) {
                                    VideoPreviewCard(
                                        videoPath = currentRepairVideo,
                                        label = "Видеоотчёт о починке (задача №${t.id})",
                                        onDelete = {
                                            viewModel.saveRepairDraft(
                                                ticket = t,
                                                technician = currentUser,
                                                videoPath = null,
                                                comment = repairComment
                                            ) {
                                                deleteFileAsync(currentRepairVideo)
                                            }
                                        },
                                        onShare = {
                                            shareVideoFile(
                                                context = context,
                                                videoPath = currentRepairVideo,
                                                subject = "Видеоотчёт о починке: ${t.title}",
                                                messageText = buildString {
                                                    append("Починка по заявке №${t.id} (${t.cabinet}): ${t.title}")
                                                    if (repairComment.isNotBlank()) {
                                                        append("\nКомментарий: ${repairComment.trim()}")
                                                    }
                                                }
                                            )
                                        },
                                        onSaveToGallery = {
                                            scope.launch {
                                                val saved = saveVideoToDeviceGallery(context, currentRepairVideo, "repair_${t.id}")
                                                snackbarHostState.showSnackbar(
                                                    if (saved) "Видеоотчёт сохранён в Галерею (Movies/RepairJournal)"
                                                    else "Используйте «Поделиться» для экспорта файла"
                                                )
                                            }
                                        }
                                    )

                                    Button(
                                        onClick = {
                                            if (isUpdating) return@Button
                                            isUpdating = true
                                            viewModel.deliverRepairVideoToUser(
                                                ticket = t,
                                                technician = currentUser,
                                                videoPath = currentRepairVideo,
                                                comment = repairComment,
                                                markAsDone = t.statusEnum != TicketStatus.DONE
                                            ) {
                                                isUpdating = false
                                                scope.launch {
                                                    snackbarHostState.showSnackbar(
                                                        "Видеоотчёт выгружен пользователю ${t.authorName}!"
                                                    )
                                                }
                                            }
                                        },
                                        enabled = !isUpdating && !isProcessingVideo,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = StatusDoneColor,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Default.CloudUpload, contentDescription = null)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            if (t.repairVideoSentToUser) {
                                                "Обновить и выгрузить повторно"
                                            } else {
                                                "Выгрузить видео пользователю"
                                            },
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        // ==========================================
                        // ПАНЕЛЬ СОТРУДНИКА: ПОЛУЧЕННЫЙ ВИДЕООТЧЁТ
                        // ==========================================
                        if (t.repairVideoSentToUser && t.repairVideoPath != null) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, StatusDoneColor.copy(alpha = 0.5f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = StatusDoneColor
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                "Видеоотчёт о починке от тех. отдела",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            if (formattedVideoSentAt != null) {
                                                Text(
                                                    "Выгружено: $formattedVideoSentAt",
                                                    fontSize = 12.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }

                                    if (t.repairComment.isNotBlank()) {
                                        Text(
                                            text = t.repairComment,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontSize = 14.sp
                                        )
                                    }

                                    VideoPreviewCard(
                                        videoPath = t.repairVideoPath,
                                        label = "Отчёт о починке (заявка №${t.id})",
                                        onShare = {
                                            shareVideoFile(
                                                context = context,
                                                videoPath = t.repairVideoPath,
                                                subject = "Видеоотчёт о починке: ${t.title}",
                                                messageText = t.repairComment.ifBlank { "Видеоотчёт по заявке №${t.id}" }
                                            )
                                        },
                                        onSaveToGallery = {
                                            scope.launch {
                                                val saved = saveVideoToDeviceGallery(context, t.repairVideoPath, "repair_${t.id}")
                                                snackbarHostState.showSnackbar(
                                                    if (saved) "Видео сохранено в Галерею (Movies/RepairJournal)"
                                                    else "Используйте «Поделиться» для сохранения видео"
                                                )
                                            }
                                        }
                                    )
                                }
                            }
                        } else if (t.statusEnum == TicketStatus.IN_PROGRESS || t.repairComment.isNotBlank()) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        "Статус от тех. отдела",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = t.repairComment.ifBlank {
                                            "Специалист работает над заявкой. Когда тех. отдел выгрузит видео о починке, оно появится здесь."
                                        },
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}
