package com.pennywiseai.tracker.ui.pcexport

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.os.Build
import android.util.Base64
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toBitmap
import androidx.core.net.toUri
import com.pennywiseai.tracker.data.pcexport.PcAppearance
import com.pennywiseai.tracker.data.pcexport.PcCategory
import com.pennywiseai.tracker.data.pcexport.PcPersonalization
import com.pennywiseai.tracker.data.pcexport.PcPersonalizationSource
import com.pennywiseai.tracker.data.pcexport.toSvgPath
import com.pennywiseai.tracker.data.preferences.DEFAULT_USER_NAME
import com.pennywiseai.tracker.data.preferences.ThemeStyle
import com.pennywiseai.tracker.data.preferences.UserPreferencesRepository
import com.pennywiseai.tracker.data.repository.CategoryRepository
import com.pennywiseai.tracker.ui.components.AvatarHelper
import com.pennywiseai.tracker.ui.icons.BrandIcons
import com.pennywiseai.tracker.ui.icons.CategoryIconLibrary
import com.pennywiseai.tracker.ui.icons.CategoryMapping
import com.pennywiseai.tracker.ui.theme.fixedColorScheme
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import java.io.ByteArrayOutputStream
import javax.inject.Inject

class PcPersonalizationReader @Inject constructor(
    @ApplicationContext private val context: Context,
    private val categoryRepository: CategoryRepository,
    private val userPreferences: UserPreferencesRepository,
) : PcPersonalizationSource {
    /** La foto puede ser un avatar de la app o una imagen del teléfono; si no se puede leer, se omite. */
    private fun photo(uri: String, background: Int): String? = runCatching {
        val avatar = AvatarHelper.resolveAvatarDrawable(uri)
        val source = if (avatar != null) {
            ContextCompat.getDrawable(context, avatar)?.toBitmap(PHOTO_SIZE, PHOTO_SIZE)
        } else {
            context.contentResolver.openInputStream(uri.toUri())?.use(BitmapFactory::decodeStream)
        } ?: return null
        // Se recorta el centro para no deformar la foto y se pinta el color de fondo del perfil.
        val side = minOf(source.width, source.height)
        val square = Rect((source.width - side) / 2, (source.height - side) / 2, (source.width + side) / 2, (source.height + side) / 2)
        val result = createBitmap(PHOTO_SIZE, PHOTO_SIZE)
        Canvas(result).apply {
            if (background != 0) drawColor(background)
            drawBitmap(source, square, Rect(0, 0, PHOTO_SIZE, PHOTO_SIZE), Paint(Paint.FILTER_BITMAP_FLAG))
        }
        val bytes = ByteArrayOutputStream()
        // WebP: pesa poco (el servidor limita la foto) y conserva la transparencia.
        @Suppress("DEPRECATION")
        result.compress(Bitmap.CompressFormat.WEBP, 90, bytes)
        Base64.encodeToString(bytes.toByteArray(), Base64.NO_WRAP)
    }.getOrNull()

    override suspend fun read(merchants: Collection<String>): PcPersonalization {
        val brands = merchants.distinct()
            .mapNotNull { name -> BrandIcons.brandKey(name)?.let { name to it } }
            .toMap()
        val prefs = userPreferences.userPreferences.first()
        return PcPersonalization(
            userName = prefs.userName.takeIf { it.isNotBlank() && it != DEFAULT_USER_NAME },
            photo = prefs.profileImageUri?.let { photo(it, prefs.profileBackgroundColor) },
            categories = categoryRepository.getAllCategories().first().map { category ->
                val icon = CategoryIconLibrary.vectorFor(category.icon)
                    ?: CategoryMapping.builtinIcon(category.name)
                PcCategory(
                    name = category.name,
                    color = category.color,
                    emoji = CategoryIconLibrary.emojiFor(category.icon),
                    iconPath = icon?.toSvgPath(),
                    iconSize = icon?.viewportWidth ?: 24f,
                )
            },
            brands = brands,
            logos = brands.values.distinct().mapNotNull { key -> logo(key)?.let { key to it } }.toMap(),
            appearance = appearance(),
        )
    }

    private fun logo(key: String): String? {
        val drawable = BrandIcons.iconForKey(key)?.let { ContextCompat.getDrawable(context, it) } ?: return null
        val bitmap = Bitmap.createBitmap(LOGO_SIZE, LOGO_SIZE, Bitmap.Config.ARGB_8888)
        drawable.setBounds(0, 0, LOGO_SIZE, LOGO_SIZE)
        drawable.draw(Canvas(bitmap))
        val bytes = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, bytes)
        bitmap.recycle()
        return Base64.encodeToString(bytes.toByteArray(), Base64.NO_WRAP)
    }

    private suspend fun appearance(): PcAppearance {
        val prefs = userPreferences.userPreferences.first()
        // Con Material You el color sale del fondo de pantalla; se manda el que se ve.
        val dynamic = prefs.themeStyle == ThemeStyle.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        val dark = if (dynamic) dynamicDarkColorScheme(context) else prefs.themeStyle.fixedColorScheme(true)
        val light = if (dynamic) dynamicLightColorScheme(context) else prefs.themeStyle.fixedColorScheme(false)
        return PcAppearance(
            mode = when (prefs.isDarkThemeEnabled) {
                true -> "dark"
                false -> "light"
                null -> "system"
            },
            amoled = prefs.isAmoledMode,
            font = prefs.appFont.name,
            redSpending = prefs.redSpending,
            accentDark = dark?.primary?.hex(),
            accentLight = light?.primary?.hex(),
        )
    }

    private fun Color.hex() = "#%06x".format(toArgb() and 0xFFFFFF)

    private companion object {
        const val LOGO_SIZE = 64
        const val PHOTO_SIZE = 384
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class PcPersonalizationModule {
    @Binds
    abstract fun source(reader: PcPersonalizationReader): PcPersonalizationSource
}
