package com.pennywiseai.tracker.ui.pcexport

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.util.Base64
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import com.pennywiseai.tracker.data.pcexport.PcAppearance
import com.pennywiseai.tracker.data.pcexport.PcCategory
import com.pennywiseai.tracker.data.pcexport.PcPersonalization
import com.pennywiseai.tracker.data.pcexport.PcPersonalizationSource
import com.pennywiseai.tracker.data.pcexport.toSvgPath
import com.pennywiseai.tracker.data.preferences.ThemeStyle
import com.pennywiseai.tracker.data.preferences.UserPreferencesRepository
import com.pennywiseai.tracker.data.repository.CategoryRepository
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
    override suspend fun read(merchants: Collection<String>): PcPersonalization {
        val brands = merchants.distinct()
            .mapNotNull { name -> BrandIcons.brandKey(name)?.let { name to it } }
            .toMap()
        return PcPersonalization(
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
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class PcPersonalizationModule {
    @Binds
    abstract fun source(reader: PcPersonalizationReader): PcPersonalizationSource
}
