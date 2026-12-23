package com.example.repairjournalcomponose.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.example.repairjournalcomponose.data.BoopFacePresets
import com.example.repairjournalcomponose.data.BoopFaceSettingsStore
import com.example.repairjournalcomponose.data.EyeStyle
import com.example.repairjournalcomponose.data.MascotAccessory
import com.example.repairjournalcomponose.data.MascotMood
import com.example.repairjournalcomponose.data.MascotRenderMode
import com.example.repairjournalcomponose.data.MascotShape
import com.example.repairjournalcomponose.data.MouthStyle
import com.example.repairjournalcomponose.ui.BoopFaceMascot
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BoopFaceSettingsScreen(
    navController: NavController,
    settingsStore: BoopFaceSettingsStore
) {
    val config by settingsStore.config.collectAsStateWithLifecycle()
    var previewReaction by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(previewReaction) {
        if (previewReaction != null) {
            delay(1800L)
            previewReaction = null
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Настройки BoopFace", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    IconButton(onClick = { settingsStore.reset() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Сбросить настройки")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                    actionIconContentColor = MaterialTheme.colorScheme.primary
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            // Закреплённый интерактивный предпросмотр сверху
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BoopFaceMascot(
                        config = config,
                        sizeOverride = config.sizeDp.coerceAtMost(124f).dp,
                        onBoop = { phrase -> previewReaction = phrase }
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = previewReaction ?: if (config.showGreeting) config.greetingText else "BoopFace",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (config.fullScreenReaction) {
                                "Поводи пальцем по экрану или нажми на лицо"
                            } else {
                                "Нажми на лицо, чтобы сделать «буп»"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Готовые пресеты
                SettingsCard(title = "Быстрые пресеты") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(BoopFacePresets.presets) { preset ->
                            ElevatedAssistChip(
                                onClick = { settingsStore.applyPreset(preset) },
                                label = { Text(preset.name, fontWeight = FontWeight.Medium) },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(preset.config.faceColor)
                                    )
                                }
                            )
                        }
                    }
                }

                // 2. Основные переключатели и реакция на весь экран
                SettingsCard(title = "Интерактивность и экран") {
                    SettingsSwitchRow(
                        title = "Показывать BoopFace",
                        subtitle = "Отображать маскота на главном экране",
                        checked = config.enabled,
                        onCheckedChange = { v -> settingsStore.update { it.copy(enabled = v) } }
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    SettingsSwitchRow(
                        title = "Реакция на весь экран",
                        subtitle = "Следит глазами и головой за касаниями в любой точке экрана",
                        checked = config.fullScreenReaction,
                        onCheckedChange = { v -> settingsStore.update { it.copy(fullScreenReaction = v) } }
                    )
                    SettingsSwitchRow(
                        title = "Реакция на тапы по экрану",
                        subtitle = "Лёгкий живой отклик при нажатиях на кнопки и карточки",
                        checked = config.reactToScreenTaps,
                        enabled = config.fullScreenReaction,
                        onCheckedChange = { v -> settingsStore.update { it.copy(reactToScreenTaps = v) } }
                    )
                    SettingsSwitchRow(
                        title = "Плавающий режим на всех экранах",
                        subtitle = "Перетаскиваемый мини-маскот поверх форм, деталей и фильтров",
                        checked = config.floatingEverywhere,
                        enabled = config.enabled,
                        onCheckedChange = { v -> settingsStore.update { it.copy(floatingEverywhere = v) } }
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    SettingsSliderRow(
                        title = "Чувствительность слежения",
                        valueLabel = "${(config.trackingSensitivity * 100).roundToInt()}%",
                        value = config.trackingSensitivity,
                        valueRange = 0.3f..2.0f,
                        onValueChange = { v -> settingsStore.update { it.copy(trackingSensitivity = v) } }
                    )
                    SettingsSliderRow(
                        title = "Пружинистость и живость",
                        valueLabel = "${(config.bounciness * 100).roundToInt()}%",
                        value = config.bounciness,
                        valueRange = 0.3f..1.8f,
                        onValueChange = { v -> settingsStore.update { it.copy(bounciness = v) } }
                    )
                    SettingsSwitchRow(
                        title = "Естественное моргание",
                        checked = config.blinkingEnabled,
                        onCheckedChange = { v -> settingsStore.update { it.copy(blinkingEnabled = v) } }
                    )
                    SettingsSwitchRow(
                        title = "Анимация дыхания и покоя",
                        checked = config.idleAnimationEnabled,
                        onCheckedChange = { v -> settingsStore.update { it.copy(idleAnimationEnabled = v) } }
                    )
                    SettingsSwitchRow(
                        title = "Виброотклик при «бупе»",
                        checked = config.hapticOnBoop,
                        onCheckedChange = { v -> settingsStore.update { it.copy(hapticOnBoop = v) } }
                    )
                }

                // 3. Внешний вид (форма, глаза, рот, настроение, аксессуар)
                SettingsCard(title = "Внешний вид") {
                    SectionLabel("Форма")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MascotShape.entries.forEach { shape ->
                            FilterChip(
                                selected = config.shape == shape,
                                onClick = { settingsStore.update { it.copy(shape = shape) } },
                                label = { Text(shape.label, fontSize = 12.sp) },
                                shape = RoundedCornerShape(8.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    SectionLabel("Глаза")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        EyeStyle.entries.forEach { eye ->
                            FilterChip(
                                selected = config.eyeStyle == eye,
                                onClick = { settingsStore.update { it.copy(eyeStyle = eye) } },
                                label = { Text(eye.label, fontSize = 12.sp) },
                                shape = RoundedCornerShape(8.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    SectionLabel("Рот")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MouthStyle.entries.forEach { mouth ->
                            FilterChip(
                                selected = config.mouthStyle == mouth,
                                onClick = { settingsStore.update { it.copy(mouthStyle = mouth) } },
                                label = { Text(mouth.label, fontSize = 12.sp) },
                                shape = RoundedCornerShape(8.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    SectionLabel("Настроение")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MascotMood.entries.forEach { mood ->
                            FilterChip(
                                selected = config.mood == mood,
                                onClick = { settingsStore.update { it.copy(mood = mood) } },
                                label = { Text(mood.label, fontSize = 12.sp) },
                                shape = RoundedCornerShape(8.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    SectionLabel("Аксессуар")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MascotAccessory.entries.forEach { acc ->
                            FilterChip(
                                selected = config.accessory == acc,
                                onClick = { settingsStore.update { it.copy(accessory = acc) } },
                                label = { Text(acc.label, fontSize = 12.sp) },
                                shape = RoundedCornerShape(8.dp)
                            )
                        }
                    }
                }

                // 4. Цвета и размер
                SettingsCard(title = "Цвета и размер") {
                    SectionLabel("Цвет маскота")
                    Spacer(modifier = Modifier.height(8.dp))
                    ColorPaletteRow(
                        colors = BoopFacePresets.facePalette,
                        selectedArgb = config.faceColorArgb,
                        onSelect = { argb -> settingsStore.update { it.copy(faceColorArgb = argb) } }
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    SettingsSwitchRow(
                        title = "Автоцвет глаз и рта",
                        subtitle = "Автоматически подбирает контраст под цвет лица",
                        checked = config.useAutoFeatureColor,
                        onCheckedChange = { v -> settingsStore.update { it.copy(useAutoFeatureColor = v) } }
                    )
                    if (!config.useAutoFeatureColor) {
                        Spacer(modifier = Modifier.height(6.dp))
                        ColorPaletteRow(
                            colors = BoopFacePresets.featurePalette,
                            selectedArgb = config.featureColorArgb,
                            onSelect = { argb -> settingsStore.update { it.copy(featureColorArgb = argb) } }
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    SettingsSwitchRow(
                        title = "Румянец (щёчки)",
                        checked = config.blushEnabled,
                        onCheckedChange = { v -> settingsStore.update { it.copy(blushEnabled = v) } }
                    )
                    if (config.blushEnabled) {
                        Spacer(modifier = Modifier.height(6.dp))
                        ColorPaletteRow(
                            colors = BoopFacePresets.blushPalette,
                            selectedArgb = config.blushColorArgb,
                            onSelect = { argb -> settingsStore.update { it.copy(blushColorArgb = argb) } }
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    SettingsSwitchRow(
                        title = "Свечение вокруг маскота",
                        checked = config.glowEnabled,
                        onCheckedChange = { v -> settingsStore.update { it.copy(glowEnabled = v) } }
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    SettingsSliderRow(
                        title = "Размер на главном экране",
                        valueLabel = "${config.sizeDp.roundToInt()} dp",
                        value = config.sizeDp,
                        valueRange = 72f..160f,
                        onValueChange = { v -> settingsStore.update { it.copy(sizeDp = v) } }
                    )
                }

                // 5. Текст приветствия и движок рендера
                SettingsCard(title = "Приветствие и движок") {
                    SettingsSwitchRow(
                        title = "Показывать приветствие",
                        checked = config.showGreeting,
                        onCheckedChange = { v -> settingsStore.update { it.copy(showGreeting = v) } }
                    )
                    if (config.showGreeting) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = config.greetingText,
                            onValueChange = { text -> settingsStore.update { it.copy(greetingText = text) } },
                            singleLine = true,
                            label = { Text("Фраза рядом с маскотом") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(BoopFacePresets.greetings) { phrase ->
                                SuggestionChip(
                                    onClick = { settingsStore.update { it.copy(greetingText = phrase) } },
                                    label = { Text(phrase, fontSize = 12.sp) }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    SectionLabel("Движок отрисовки")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 6.dp)
                    ) {
                        MascotRenderMode.entries.forEach { mode ->
                            FilterChip(
                                selected = config.renderMode == mode,
                                onClick = { settingsStore.update { it.copy(renderMode = mode) } },
                                label = { Text(mode.label, fontSize = 12.sp) },
                                shape = RoundedCornerShape(8.dp)
                            )
                        }
                    }
                    Text(
                        text = if (config.renderMode == MascotRenderMode.NATIVE) {
                            "Встроенный движок поддерживает все 100% настроек, 60fps анимации и реакцию на весь экран."
                        } else {
                            "Загружает assets/boopface/avatar.html и пробрасывает туда касания со всего экрана и JSON-конфиг."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                OutlinedButton(
                    onClick = { settingsStore.reset() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Сбросить настройки по умолчанию", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                }
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled
        )
    }
}

@Composable
private fun SettingsSliderRow(
    title: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange
        )
    }
}

@Composable
private fun ColorPaletteRow(
    colors: List<Int>,
    selectedArgb: Int,
    onSelect: (Int) -> Unit
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(colors) { argb ->
            val color = Color(argb)
            val isSelected = argb == selectedArgb
            val checkColor = if (color.luminance() > 0.5f) Color.Black else Color.White
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(
                        width = if (isSelected) 3.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                        shape = CircleShape
                    )
                    .clickable { onSelect(argb) },
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = checkColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
