package com.example.repairjournalcomponose.data

import android.content.Context
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

enum class MascotRenderMode(val label: String) {
    NATIVE("Интерактивный"),
    WEBVIEW("WebView (HTML)")
}

enum class MascotShape(val label: String) {
    CIRCLE("Круг"),
    SQUIRCLE("Квадрат"),
    CAT("Котик"),
    ROBOT("Робот"),
    BLOB("Облачко")
}

enum class EyeStyle(val label: String) {
    CLASSIC("Классика"),
    KAWAII("Блики"),
    HAPPY("Дуги"),
    STAR("Звёздочки"),
    CYBER("Кибер"),
    WINK("Подмиг")
}

enum class MouthStyle(val label: String) {
    SMILE("Улыбка"),
    CAT("Кошачий :3"),
    OPEN("Радость :D"),
    NEUTRAL("Спокойный"),
    SURPRISED("Ой :o"),
    SMIRK("Хитрый")
}

enum class MascotMood(val label: String) {
    AUTO("Авто"),
    HAPPY("Весёлый"),
    CALM("Спокойный"),
    PLAYFUL("Игривый"),
    SLEEPY("Сонный"),
    SURPRISED("Удивлённый"),
    COOL("Крутой"),
    GRUMPY("Ворчливый")
}

enum class MascotAccessory(val label: String) {
    NONE("Нет"),
    GLASSES("Очки"),
    SUNGLASSES("Тёмные очки"),
    HEADPHONES("Наушники"),
    CROWN("Корона"),
    ANTENNA("Антенна"),
    BANDAID("Пластырь"),
    HALO("Нимб")
}

data class BoopFaceConfig(
    val enabled: Boolean = true,
    val renderMode: MascotRenderMode = MascotRenderMode.NATIVE,
    val shape: MascotShape = MascotShape.SQUIRCLE,
    val eyeStyle: EyeStyle = EyeStyle.KAWAII,
    val mouthStyle: MouthStyle = MouthStyle.SMILE,
    val mood: MascotMood = MascotMood.AUTO,
    val accessory: MascotAccessory = MascotAccessory.NONE,
    val faceColorArgb: Int = 0xFFFF6600.toInt(),
    val useAutoFeatureColor: Boolean = true,
    val featureColorArgb: Int = 0xFF1E1E1E.toInt(),
    val blushEnabled: Boolean = true,
    val blushColorArgb: Int = 0xFFFF5C8A.toInt(),
    val glowEnabled: Boolean = true,
    val sizeDp: Float = 112f,
    val fullScreenReaction: Boolean = true,
    val reactToScreenTaps: Boolean = true,
    val trackingSensitivity: Float = 1.15f,
    val bounciness: Float = 1.0f,
    val blinkingEnabled: Boolean = true,
    val idleAnimationEnabled: Boolean = true,
    val hapticOnBoop: Boolean = true,
    val floatingEverywhere: Boolean = false,
    val showGreeting: Boolean = true,
    val greetingText: String = "Привет! Что случилось?"
) {
    val faceColor: Color get() = Color(faceColorArgb)
    val featureColor: Color get() = Color(featureColorArgb)
    val blushColor: Color get() = Color(blushColorArgb)

    fun toJsJson(darkTheme: Boolean): String {
        fun hex(argb: Int): String = String.format("#%06X", 0xFFFFFF and argb)
        return JSONObject().apply {
            put("dark", darkTheme)
            put("shape", shape.name.lowercase())
            put("eyeStyle", eyeStyle.name.lowercase())
            put("mouthStyle", mouthStyle.name.lowercase())
            put("mood", mood.name.lowercase())
            put("accessory", accessory.name.lowercase())
            put("faceColor", hex(faceColorArgb))
            put("featureColor", hex(featureColorArgb))
            put("useAutoFeatureColor", useAutoFeatureColor)
            put("blushEnabled", blushEnabled)
            put("blushColor", hex(blushColorArgb))
            put("glowEnabled", glowEnabled)
            put("sizeDp", sizeDp.toDouble())
            put("fullScreenReaction", fullScreenReaction)
            put("reactToScreenTaps", reactToScreenTaps)
            put("trackingSensitivity", trackingSensitivity.toDouble())
            put("bounciness", bounciness.toDouble())
            put("blinkingEnabled", blinkingEnabled)
            put("idleAnimationEnabled", idleAnimationEnabled)
        }.toString()
    }
}

data class BoopFacePreset(
    val name: String,
    val config: BoopFaceConfig
)

object BoopFacePresets {
    val facePalette: List<Int> = listOf(
        0xFFFF6600.toInt(), // Фирменный оранжевый
        0xFFFFB300.toInt(), // Янтарный
        0xFF3B82F6.toInt(), // Синий
        0xFF00C2A8.toInt(), // Мятный
        0xFF8B5CF6.toInt(), // Лавандовый
        0xFFEC4899.toInt(), // Розовый
        0xFFEF4444.toInt(), // Коралловый
        0xFF22C55E.toInt(), // Лаймовый
        0xFF23272F.toInt(), // Графитовый
        0xFFF8FAFC.toInt()  // Белый
    )

    val featurePalette: List<Int> = listOf(
        0xFF1A1A1A.toInt(),
        0xFFFFFFFF.toInt(),
        0xFF00F5D4.toInt(),
        0xFFFFEA00.toInt(),
        0xFFFF3D8B.toInt(),
        0xFF38BDF8.toInt()
    )

    val blushPalette: List<Int> = listOf(
        0xFFFF5C8A.toInt(),
        0xFFFF8A65.toInt(),
        0xFFFFD54F.toInt(),
        0xFF60A5FA.toInt(),
        0xFFC084FC.toInt()
    )

    val greetings: List<String> = listOf(
        "Привет! Что случилось?",
        "Готов чинить всё подряд!",
        "Есть новая поломка?",
        "Тыкни меня на удачу!"
    )

    val presets: List<BoopFacePreset> = listOf(
        BoopFacePreset(
            name = "Классика",
            config = BoopFaceConfig()
        ),
        BoopFacePreset(
            name = "Технарь",
            config = BoopFaceConfig(
                shape = MascotShape.ROBOT,
                eyeStyle = EyeStyle.CYBER,
                mouthStyle = MouthStyle.SMIRK,
                mood = MascotMood.COOL,
                accessory = MascotAccessory.HEADPHONES,
                faceColorArgb = 0xFF23272F.toInt(),
                useAutoFeatureColor = false,
                featureColorArgb = 0xFF00F5D4.toInt(),
                blushEnabled = false,
                glowEnabled = true,
                greetingText = "Система в норме. Что чиним?"
            )
        ),
        BoopFacePreset(
            name = "Котик",
            config = BoopFaceConfig(
                shape = MascotShape.CAT,
                eyeStyle = EyeStyle.KAWAII,
                mouthStyle = MouthStyle.CAT,
                mood = MascotMood.PLAYFUL,
                accessory = MascotAccessory.NONE,
                faceColorArgb = 0xFFFFB300.toInt(),
                useAutoFeatureColor = true,
                blushEnabled = true,
                blushColorArgb = 0xFFFF5C8A.toInt(),
                greetingText = "Мяу! Где сломалось?"
            )
        ),
        BoopFacePreset(
            name = "Мастер",
            config = BoopFaceConfig(
                shape = MascotShape.SQUIRCLE,
                eyeStyle = EyeStyle.CLASSIC,
                mouthStyle = MouthStyle.SMILE,
                mood = MascotMood.AUTO,
                accessory = MascotAccessory.BANDAID,
                faceColorArgb = 0xFF3B82F6.toInt(),
                useAutoFeatureColor = false,
                featureColorArgb = 0xFFFFFFFF.toInt(),
                blushEnabled = true,
                blushColorArgb = 0xFFFF8A65.toInt(),
                greetingText = "Сейчас всё починим!"
            )
        ),
        BoopFacePreset(
            name = "Босс",
            config = BoopFaceConfig(
                shape = MascotShape.CIRCLE,
                eyeStyle = EyeStyle.WINK,
                mouthStyle = MouthStyle.SMIRK,
                mood = MascotMood.COOL,
                accessory = MascotAccessory.CROWN,
                faceColorArgb = 0xFF8B5CF6.toInt(),
                useAutoFeatureColor = false,
                featureColorArgb = 0xFFFFFFFF.toInt(),
                blushEnabled = true,
                blushColorArgb = 0xFFFF5C8A.toInt(),
                greetingText = "Докладывай обстановку!"
            )
        ),
        BoopFacePreset(
            name = "Неон",
            config = BoopFaceConfig(
                shape = MascotShape.BLOB,
                eyeStyle = EyeStyle.STAR,
                mouthStyle = MouthStyle.OPEN,
                mood = MascotMood.HAPPY,
                accessory = MascotAccessory.ANTENNA,
                faceColorArgb = 0xFF23272F.toInt(),
                useAutoFeatureColor = false,
                featureColorArgb = 0xFFFF3D8B.toInt(),
                blushEnabled = true,
                blushColorArgb = 0xFF60A5FA.toInt(),
                glowEnabled = true,
                greetingText = "Полный заряд энергии!"
            )
        )
    )
}

class BoopFaceSettingsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _config = MutableStateFlow(loadConfig())
    val config: StateFlow<BoopFaceConfig> = _config.asStateFlow()

    fun update(transform: (BoopFaceConfig) -> BoopFaceConfig) {
        val updated = transform(_config.value)
        _config.value = updated
        saveConfig(updated)
    }

    fun applyPreset(preset: BoopFacePreset) {
        val current = _config.value
        val updated = preset.config.copy(
            renderMode = current.renderMode,
            fullScreenReaction = current.fullScreenReaction,
            floatingEverywhere = current.floatingEverywhere
        )
        _config.value = updated
        saveConfig(updated)
    }

    fun reset() {
        val defaultConfig = BoopFaceConfig()
        _config.value = defaultConfig
        saveConfig(defaultConfig)
    }

    private fun loadConfig(): BoopFaceConfig {
        val def = BoopFaceConfig()
        return BoopFaceConfig(
            enabled = prefs.getBoolean("enabled", def.enabled),
            renderMode = readEnum("renderMode", def.renderMode),
            shape = readEnum("shape", def.shape),
            eyeStyle = readEnum("eyeStyle", def.eyeStyle),
            mouthStyle = readEnum("mouthStyle", def.mouthStyle),
            mood = readEnum("mood", def.mood),
            accessory = readEnum("accessory", def.accessory),
            faceColorArgb = prefs.getInt("faceColorArgb", def.faceColorArgb),
            useAutoFeatureColor = prefs.getBoolean("useAutoFeatureColor", def.useAutoFeatureColor),
            featureColorArgb = prefs.getInt("featureColorArgb", def.featureColorArgb),
            blushEnabled = prefs.getBoolean("blushEnabled", def.blushEnabled),
            blushColorArgb = prefs.getInt("blushColorArgb", def.blushColorArgb),
            glowEnabled = prefs.getBoolean("glowEnabled", def.glowEnabled),
            sizeDp = prefs.getFloat("sizeDp", def.sizeDp).coerceIn(72f, 160f),
            fullScreenReaction = prefs.getBoolean("fullScreenReaction", def.fullScreenReaction),
            reactToScreenTaps = prefs.getBoolean("reactToScreenTaps", def.reactToScreenTaps),
            trackingSensitivity = prefs.getFloat("trackingSensitivity", def.trackingSensitivity).coerceIn(0.3f, 2.0f),
            bounciness = prefs.getFloat("bounciness", def.bounciness).coerceIn(0.3f, 1.8f),
            blinkingEnabled = prefs.getBoolean("blinkingEnabled", def.blinkingEnabled),
            idleAnimationEnabled = prefs.getBoolean("idleAnimationEnabled", def.idleAnimationEnabled),
            hapticOnBoop = prefs.getBoolean("hapticOnBoop", def.hapticOnBoop),
            floatingEverywhere = prefs.getBoolean("floatingEverywhere", def.floatingEverywhere),
            showGreeting = prefs.getBoolean("showGreeting", def.showGreeting),
            greetingText = prefs.getString("greetingText", def.greetingText) ?: def.greetingText
        )
    }

    private fun saveConfig(c: BoopFaceConfig) {
        prefs.edit()
            .putBoolean("enabled", c.enabled)
            .putString("renderMode", c.renderMode.name)
            .putString("shape", c.shape.name)
            .putString("eyeStyle", c.eyeStyle.name)
            .putString("mouthStyle", c.mouthStyle.name)
            .putString("mood", c.mood.name)
            .putString("accessory", c.accessory.name)
            .putInt("faceColorArgb", c.faceColorArgb)
            .putBoolean("useAutoFeatureColor", c.useAutoFeatureColor)
            .putInt("featureColorArgb", c.featureColorArgb)
            .putBoolean("blushEnabled", c.blushEnabled)
            .putInt("blushColorArgb", c.blushColorArgb)
            .putBoolean("glowEnabled", c.glowEnabled)
            .putFloat("sizeDp", c.sizeDp)
            .putBoolean("fullScreenReaction", c.fullScreenReaction)
            .putBoolean("reactToScreenTaps", c.reactToScreenTaps)
            .putFloat("trackingSensitivity", c.trackingSensitivity)
            .putFloat("bounciness", c.bounciness)
            .putBoolean("blinkingEnabled", c.blinkingEnabled)
            .putBoolean("idleAnimationEnabled", c.idleAnimationEnabled)
            .putBoolean("hapticOnBoop", c.hapticOnBoop)
            .putBoolean("floatingEverywhere", c.floatingEverywhere)
            .putBoolean("showGreeting", c.showGreeting)
            .putString("greetingText", c.greetingText)
            .apply()
    }

    private inline fun <reified T : Enum<T>> readEnum(key: String, default: T): T {
        val raw = prefs.getString(key, null) ?: return default
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
    }

    companion object {
        private const val PREFS_NAME = "boopface_settings_prefs"
    }
}
