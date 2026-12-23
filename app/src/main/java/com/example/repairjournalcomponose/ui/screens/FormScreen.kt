package com.example.repairjournalcomponose.ui.screens

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoCamera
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
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.example.repairjournalcomponose.data.Ticket
import com.example.repairjournalcomponose.data.TicketCategory
import com.example.repairjournalcomponose.data.TicketPriority
import com.example.repairjournalcomponose.data.TicketStatus
import com.example.repairjournalcomponose.data.UserAccount
import com.example.repairjournalcomponose.data.UserRole
import com.example.repairjournalcomponose.data.roleEnum
import com.example.repairjournalcomponose.ui.VideoPreviewCard
import com.example.repairjournalcomponose.ui.copyVideoUriToInternalStorage
import com.example.repairjournalcomponose.ui.createVideoCaptureFileAndUri
import com.example.repairjournalcomponose.viewmodel.TicketViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FormScreen(
    navController: NavController,
    viewModel: TicketViewModel,
    currentUser: UserAccount,
    ticketId: Long? = null
) {
    val isEditMode = ticketId != null

    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var cabinet by rememberSaveable { mutableStateOf("") }
    var categoryName by rememberSaveable { mutableStateOf(TicketCategory.COMPUTER.name) }
    var priorityName by rememberSaveable { mutableStateOf(TicketPriority.NORMAL.name) }

    var imagePath by rememberSaveable { mutableStateOf<String?>(null) }
    var initialImagePath by rememberSaveable { mutableStateOf<String?>(null) }

    var issueVideoPath by rememberSaveable { mutableStateOf<String?>(null) }
    var initialVideoPath by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingCaptureVideoPath by rememberSaveable { mutableStateOf<String?>(null) }

    var existingTicket by remember { mutableStateOf<Ticket?>(null) }
    var isInitialized by rememberSaveable { mutableStateOf(!isEditMode) }

    var showValidationErrors by rememberSaveable { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var isCopyingMedia by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(ticketId) {
        if (ticketId != null && !isInitialized) {
            val existing = viewModel.getTicketOnce(ticketId)
            if (existing != null) {
                existingTicket = existing
                title = existing.title
                description = existing.description
                cabinet = existing.cabinet
                categoryName = TicketCategory.fromLabel(existing.category).name
                priorityName = TicketPriority.fromLabel(existing.priority).name
                imagePath = existing.imagePath
                initialImagePath = existing.imagePath
                issueVideoPath = existing.issueVideoPath
                initialVideoPath = existing.issueVideoPath
            }
            isInitialized = true
        }
    }

    fun deleteFileAsync(path: String?) {
        if (path == null) return
        scope.launch(Dispatchers.IO) {
            runCatching {
                val file = File(path)
                if (file.exists()) file.delete()
            }
        }
    }

    fun handleExitWithoutSaving() {
        val currentImg = imagePath
        if (currentImg != null && currentImg != initialImagePath) {
            deleteFileAsync(currentImg)
        }
        val currentVid = issueVideoPath
        if (currentVid != null && currentVid != initialVideoPath) {
            deleteFileAsync(currentVid)
        }
        navController.popBackStack()
    }

    BackHandler(enabled = !isSaving) {
        handleExitWithoutSaving()
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                isCopyingMedia = true
                val copiedPath = copyImageToInternalStorage(context, uri)
                if (copiedPath != null) {
                    val previous = imagePath
                    if (previous != null && previous != initialImagePath) {
                        deleteFileAsync(previous)
                    }
                    imagePath = copiedPath
                } else {
                    snackbarHostState.showSnackbar("Не удалось загрузить фото")
                }
                isCopyingMedia = false
            }
        }
    }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                isCopyingMedia = true
                val copiedPath = copyVideoUriToInternalStorage(context, uri, "issue_video")
                if (copiedPath != null) {
                    val previous = issueVideoPath
                    if (previous != null && previous != initialVideoPath) {
                        deleteFileAsync(previous)
                    }
                    issueVideoPath = copiedPath
                } else {
                    snackbarHostState.showSnackbar("Не удалось прикрепить видео")
                }
                isCopyingMedia = false
            }
        }
    }

    val videoCaptureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CaptureVideo()
    ) { success: Boolean ->
        val capturedPath = pendingCaptureVideoPath
        pendingCaptureVideoPath = null
        if (success && capturedPath != null) {
            val file = File(capturedPath)
            if (file.exists() && file.length() > 0L) {
                val previous = issueVideoPath
                if (previous != null && previous != initialVideoPath && previous != capturedPath) {
                    deleteFileAsync(previous)
                }
                issueVideoPath = capturedPath
            } else {
                deleteFileAsync(capturedPath)
            }
        } else {
            deleteFileAsync(capturedPath)
        }
    }

    val selectedCategory = TicketCategory.valueOf(categoryName)
    val selectedPriority = TicketPriority.valueOf(priorityName)

    val titleError = showValidationErrors && title.isBlank()
    val descriptionError = showValidationErrors && description.isBlank()
    val cabinetError = showValidationErrors && cabinet.isBlank()

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when {
                            isEditMode -> "Редактирование заявки"
                            currentUser.roleEnum == UserRole.TECHNICIAN -> "Новая задача"
                            else -> "Новая заявка"
                        },
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { if (!isSaving) handleExitWithoutSaving() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.background,
                tonalElevation = 2.dp
            ) {
                Button(
                    onClick = {
                        if (isSaving || isCopyingMedia) return@Button
                        showValidationErrors = true
                        if (title.isNotBlank() && description.isNotBlank() && cabinet.isNotBlank()) {
                            isSaving = true
                            val oldImageToDelete = if (initialImagePath != null && initialImagePath != imagePath) {
                                initialImagePath
                            } else {
                                null
                            }
                            val oldVideoToDelete = if (initialVideoPath != null && initialVideoPath != issueVideoPath) {
                                initialVideoPath
                            } else {
                                null
                            }

                            val base = existingTicket
                            val defaultNewStatus = if (currentUser.roleEnum == UserRole.TECHNICIAN) {
                                TicketStatus.NEW.label
                            } else {
                                TicketStatus.DRAFT.label
                            }

                            val ticket = (base ?: Ticket(
                                title = "",
                                description = "",
                                cabinet = "",
                                category = selectedCategory.label,
                                priority = selectedPriority.label,
                                status = defaultNewStatus,
                                authorId = currentUser.id,
                                authorName = currentUser.name,
                                authorEmail = currentUser.email
                            )).copy(
                                id = ticketId ?: 0L,
                                title = title.trim(),
                                description = description.trim(),
                                cabinet = cabinet.trim(),
                                category = selectedCategory.label,
                                priority = selectedPriority.label,
                                imagePath = imagePath,
                                issueVideoPath = issueVideoPath
                            )

                            viewModel.saveTicket(ticket) {
                                deleteFileAsync(oldImageToDelete)
                                deleteFileAsync(oldVideoToDelete)
                                navController.popBackStack()
                            }
                        }
                    },
                    enabled = !isSaving && !isCopyingMedia && isInitialized,
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(16.dp)
                        .height(50.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        when {
                            isSaving -> "Сохранение..."
                            isEditMode -> "Сохранить изменения"
                            currentUser.roleEnum == UserRole.TECHNICIAN -> "Создать задачу"
                            else -> "Сохранить черновик"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        if (!isInitialized) {
            Box(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                "Название *",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                singleLine = true,
                isError = titleError,
                supportingText = if (titleError) {
                    { Text("Укажите название проблемы") }
                } else {
                    null
                },
                placeholder = {
                    Text("Например: Не включается ПК", color = MaterialTheme.colorScheme.onSurfaceVariant)
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                "Описание *",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                isError = descriptionError,
                supportingText = if (descriptionError) {
                    { Text("Опишите проблему подробнее") }
                } else {
                    null
                },
                placeholder = {
                    Text("Опишите проблему подробнее...", color = MaterialTheme.colorScheme.onSurfaceVariant)
                },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                shape = RoundedCornerShape(8.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                "Кабинет *",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedTextField(
                value = cabinet,
                onValueChange = { cabinet = it },
                singleLine = true,
                isError = cabinetError,
                supportingText = if (cabinetError) {
                    { Text("Укажите номер кабинета") }
                } else {
                    null
                },
                placeholder = {
                    Text("Например: 204", color = MaterialTheme.colorScheme.onSurfaceVariant)
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                "Категория *",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            ) {
                TicketCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { categoryName = cat.name },
                        label = { Text(cat.label, fontSize = 12.sp) },
                        shape = RoundedCornerShape(8.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                "Приоритет *",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            ) {
                TicketPriority.entries.forEach { prio ->
                    FilterChip(
                        selected = selectedPriority == prio,
                        onClick = { priorityName = prio.name },
                        label = { Text(prio.label, fontSize = 12.sp) },
                        shape = RoundedCornerShape(8.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))

            // Блок фото
            Text(
                "Фото проблемы",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = !isCopyingMedia,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.PhotoCamera, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        if (imagePath == null) "Добавить фото" else "Заменить фото",
                        fontWeight = FontWeight.Bold
                    )
                }

                if (imagePath != null) {
                    FilledTonalIconButton(
                        onClick = {
                            val current = imagePath
                            if (current != null && current != initialImagePath) {
                                deleteFileAsync(current)
                            }
                            imagePath = null
                        },
                        modifier = Modifier.size(48.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Удалить фото")
                    }
                }
            }

            if (imagePath != null) {
                Spacer(modifier = Modifier.height(10.dp))
                AsyncImage(
                    model = imagePath,
                    contentDescription = "Выбранное фото",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentScale = ContentScale.Crop,
                    onError = { Log.e("FormScreen", "Ошибка загрузки фото: ${it.result.throwable}") }
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Блок видео проблемы
            Text(
                "Видео к отчёту",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        runCatching {
                            val (file, uri) = createVideoCaptureFileAndUri(context, "issue_video")
                            pendingCaptureVideoPath = file.absolutePath
                            videoCaptureLauncher.launch(uri)
                        }.onFailure {
                            scope.launch {
                                snackbarHostState.showSnackbar("Камера недоступна — выберите видео из галереи")
                            }
                        }
                    },
                    enabled = !isCopyingMedia,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.Videocam, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Записать", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }

                OutlinedButton(
                    onClick = {
                        videoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        )
                    },
                    enabled = !isCopyingMedia,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.VideoLibrary, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Из галереи", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }

            if (isCopyingMedia) {
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            issueVideoPath?.let { video ->
                Spacer(modifier = Modifier.height(10.dp))
                VideoPreviewCard(
                    videoPath = video,
                    label = "Видео проблемы",
                    onDelete = {
                        if (video != initialVideoPath) {
                            deleteFileAsync(video)
                        }
                        issueVideoPath = null
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

private suspend fun copyImageToInternalStorage(context: Context, uri: Uri): String? =
    withContext(Dispatchers.IO) {
        val fileName = "photo_${System.currentTimeMillis()}.jpg"
        val file = File(context.filesDir, fileName)
        try {
            val inputStream = context.contentResolver.openInputStream(uri) ?: return@withContext null
            inputStream.use { input ->
                FileOutputStream(file).use { output ->
                    input.copyTo(output)
                }
            }
            file.absolutePath
        } catch (e: Exception) {
            Log.e("FormScreen", "Ошибка копирования фото: ${e.message}", e)
            runCatching { if (file.exists()) file.delete() }
            null
        }
    }
