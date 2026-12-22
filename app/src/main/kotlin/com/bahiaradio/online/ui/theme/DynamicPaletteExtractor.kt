package com.bahiaradio.online.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.compose.ui.graphics.Color
import androidx.palette.graphics.Palette
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object DynamicPaletteExtractor {

    suspend fun extractFromUrl(
        context: Context,
        artworkUrl: String?,
    ): DynamicBackdropColors = withContext(Dispatchers.IO) {
        if (artworkUrl.isNullOrBlank()) return@withContext DynamicBackdropColors()

        val loader = context.applicationContext.imageLoader
        val request = ImageRequest.Builder(context.applicationContext)
            .data(artworkUrl)
            .allowHardware(false)
            .size(160)
            .build()

        val bitmap = runCatching {
            val result = loader.execute(request)
            ((result as? SuccessResult)?.drawable as? BitmapDrawable)?.bitmap
        }.getOrNull() ?: return@withContext DynamicBackdropColors()

        extractFromBitmap(bitmap)
    }

    private fun extractFromBitmap(bitmap: Bitmap): DynamicBackdropColors {
        val palette = Palette.from(bitmap).maximumColorCount(12).generate()

        val primaryInt = palette.getDarkVibrantColor(
            palette.getVibrantColor(
                palette.getDarkMutedColor(0xFF0D2E66.toInt()),
            ),
        )
        val secondaryInt = palette.getDarkMutedColor(
            palette.getMutedColor(
                palette.getDominantColor(0xFF14597A.toInt()),
            ),
        )
        val accentInt = palette.getLightVibrantColor(
            palette.getVibrantColor(0xFF2B82FF.toInt()),
        )

        return DynamicBackdropColors(
            primaryGlow = Color(primaryInt),
            secondaryGlow = Color(secondaryInt),
            accent = Color(accentInt),
        )
    }
}
