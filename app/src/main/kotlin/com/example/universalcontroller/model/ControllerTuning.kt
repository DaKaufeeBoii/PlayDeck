package com.example.universalcontroller.model

import android.content.Context

enum class StickCurve(val label: String, val exponent: Float) {
    LINEAR("Linear", 1.0f),
    PRECISION("Precision", 1.65f),
    AGGRESSIVE("Fast", 0.65f)
}

enum class KeyboardPreset(
    val label: String,
    val summary: String,
    val keyA: Int,
    val keyB: Int,
    val keyX: Int,
    val keyY: Int,
    val keyLb: Int,
    val keyRb: Int,
    val keyLt: Int,
    val keyRt: Int,
    val ltIsShift: Boolean,
    val keyBack: Int,
    val keyStart: Int
) {
    DEFAULT_WASD(
        label = "Default WASD",
        summary = "Sticks=WASD/Arrows · A=Space · B=Back · X=J · Y=K · Start=Esc",
        keyA = 0x2C, keyB = 0x2A, keyX = 0x0D, keyY = 0x0E,
        keyLb = 0x14, keyRb = 0x08, keyLt = 0x00, keyRt = 0x28, ltIsShift = true,
        keyBack = 0x2B, keyStart = 0x29
    ),
    ACTION_PLATFORMER(
        label = "Action / Platformer",
        summary = "Sticks=WASD/Arrows · A=Z · B=X · X=C · Y=V · LB/RB=A/S",
        keyA = 0x1D, keyB = 0x1B, keyX = 0x06, keyY = 0x19,
        keyLb = 0x04, keyRb = 0x16, keyLt = 0x00, keyRt = 0x07, ltIsShift = true,
        keyBack = 0x2B, keyStart = 0x29
    ),
    VISUAL_NOVEL(
        label = "Visual Novel / Ace",
        summary = "A=Enter · B=Backspace · X=Space · Y=Tab · Start=Esc",
        keyA = 0x28, keyB = 0x2A, keyX = 0x2C, keyY = 0x2B,
        keyLb = 0x14, keyRb = 0x08, keyLt = 0x00, keyRt = 0x00, ltIsShift = true,
        keyBack = 0x3A, keyStart = 0x29
    ),
    MENU_BROWSER(
        label = "Menu / Browser",
        summary = "A=Enter · B=Esc · X=Space · Y=F · LB/RB=PgUp/PgDn",
        keyA = 0x28, keyB = 0x29, keyX = 0x2C, keyY = 0x09,
        keyLb = 0x4B, keyRb = 0x4E, keyLt = 0x2A, keyRt = 0x2B, ltIsShift = false,
        keyBack = 0x2A, keyStart = 0x2B
    )
}

data class ControllerTuning(
    val stickDeadzone: Float = 0.06f,
    val stickCurve: StickCurve = StickCurve.LINEAR,
    val controlScale: Float = 1.0f,
    val keyboardPreset: KeyboardPreset = KeyboardPreset.DEFAULT_WASD
)

object TuningPreferences {
    private const val PREFS_NAME = "playdeck_tuning"

    fun load(context: Context): ControllerTuning {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val curve = runCatching {
            StickCurve.valueOf(prefs.getString("stick_curve", StickCurve.LINEAR.name) ?: StickCurve.LINEAR.name)
        }.getOrDefault(StickCurve.LINEAR)
        val kbPreset = runCatching {
            KeyboardPreset.valueOf(prefs.getString("kb_preset", KeyboardPreset.DEFAULT_WASD.name) ?: KeyboardPreset.DEFAULT_WASD.name)
        }.getOrDefault(KeyboardPreset.DEFAULT_WASD)
        return ControllerTuning(
            stickDeadzone = prefs.getFloat("deadzone", 0.06f).coerceIn(0.02f, 0.25f),
            stickCurve = curve,
            controlScale = prefs.getFloat("control_scale", 1.0f).coerceIn(0.80f, 1.20f),
            keyboardPreset = kbPreset
        )
    }

    fun save(context: Context, tuning: ControllerTuning) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putFloat("deadzone", tuning.stickDeadzone)
            .putString("stick_curve", tuning.stickCurve.name)
            .putFloat("control_scale", tuning.controlScale)
            .putString("kb_preset", tuning.keyboardPreset.name)
            .apply()
    }
}
