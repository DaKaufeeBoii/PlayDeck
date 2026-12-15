package com.example.universalcontroller.model

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

enum class ArtworkPreset(
    val title: String,
    val subtitle: String,
    val previewPrimary: Color,
    val previewSecondary: Color
) {
    CONSOLE_SIGNATURE("Console Signature", "Dynamic console aura & hardware finish", Color(0xFF009AC7), Color(0xFF0A1016)),
    HYRULE_AURORA("Hyrule Twilight", "Emerald & gold geometric sky", Color(0xFF10B981), Color(0xFFFBBF24)),
    INKOPOLIS_SPLAT("Inkopolis Neon", "Electric cyan & magenta splash", Color(0xFF06B6D4), Color(0xFFEC4899)),
    SYNTHWAVE_GRID("Cyber Horizon", "Retro neon grid & horizon glow", Color(0xFF8B5CF6), Color(0xFFF43F5E)),
    COSMIC_NEBULA("Starfield Nebula", "Deep cosmos starlight & aurora", Color(0xFF3B82F6), Color(0xFFA855F7)),
    CARBON_ESPORTS("Carbon Kevlar", "Tactical matte weave & rim LED", Color(0xFF334155), Color(0xFF38BDF8)),
    CUSTOM_GALLERY("Custom Wallpaper", "Your own game art from Gallery", Color(0xFF1E293B), Color(0xFF64748B))
}

data class ControllerThemeConfig(
    val preset: ArtworkPreset = ArtworkPreset.CONSOLE_SIGNATURE,
    val customImagePath: String? = null,
    val backgroundDim: Float = 0.35f,
    val buttonAlpha: Float = 0.88f,
    val showKeyBorders: Boolean = true,
    val customAccentHex: Long? = null
)

object ThemePreferences {
    private const val PREFS_NAME = "playdeck_theme"
    private const val KEY_PRESET = "preset"
    private const val KEY_IMAGE_PATH = "custom_image_path"
    private const val KEY_BG_DIM = "bg_dim"
    private const val KEY_BTN_ALPHA = "btn_alpha"
    private const val KEY_KEY_BORDERS = "key_borders"
    private const val KEY_ACCENT_HEX = "accent_hex"

    fun load(context: Context): ControllerThemeConfig {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val presetName = prefs.getString(KEY_PRESET, ArtworkPreset.CONSOLE_SIGNATURE.name)
        val preset = ArtworkPreset.entries.firstOrNull { it.name == presetName } ?: ArtworkPreset.CONSOLE_SIGNATURE
        val accentRaw = prefs.getLong(KEY_ACCENT_HEX, -1L)
        return ControllerThemeConfig(
            preset = preset,
            customImagePath = prefs.getString(KEY_IMAGE_PATH, null),
            backgroundDim = prefs.getFloat(KEY_BG_DIM, 0.35f).coerceIn(0f, 0.88f),
            buttonAlpha = prefs.getFloat(KEY_BTN_ALPHA, 0.88f).coerceIn(0.25f, 1f),
            showKeyBorders = prefs.getBoolean(KEY_KEY_BORDERS, true),
            customAccentHex = if (accentRaw == -1L) null else accentRaw
        )
    }

    fun save(context: Context, config: ControllerThemeConfig) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PRESET, config.preset.name)
            .putString(KEY_IMAGE_PATH, config.customImagePath)
            .putFloat(KEY_BG_DIM, config.backgroundDim)
            .putFloat(KEY_BTN_ALPHA, config.buttonAlpha)
            .putBoolean(KEY_KEY_BORDERS, config.showKeyBorders)
            .putLong(KEY_ACCENT_HEX, config.customAccentHex ?: -1L)
            .apply()
    }

    suspend fun importGalleryImage(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, boundsOpts)
            }
            val maxDim = max(boundsOpts.outWidth, boundsOpts.outHeight).coerceAtLeast(1)
            var sampleSize = 1
            while (maxDim / sampleSize > 1920) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return@withContext null

            val outFile = File(context.filesDir, "custom_artwork.jpg")
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 88, fos)
            }
            bitmap.recycle()
            outFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }
}
