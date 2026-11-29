package dev.zoltex.h2eau.ui

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.zoltex.h2eau.R
import dev.zoltex.h2eau.ui.components.card
import dev.zoltex.h2eau.ui.components.pressable
import dev.zoltex.h2eau.ui.components.rememberHaptics
import dev.zoltex.h2eau.ui.theme.H2Colors
import dev.zoltex.h2eau.ui.theme.H2Type
import java.util.Locale

object AppLanguage {
    val TAGS = listOf("fr", "en", "de")
    private const val PREFS = "language"
    private const val KEY = "tag"

    fun current(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
            ?: Locale.getDefault().language.takeIf { it in TAGS }
            ?: "fr"

    fun select(activity: Activity, tag: String) {
        activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, tag).apply()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            activity.getSystemService(LocaleManager::class.java).applicationLocales = LocaleList.forLanguageTags(tag)
        } else {
            activity.recreate()
        }
    }

    fun wrap(base: Context): Context {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return base
        val tag = base.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null) ?: return base
        val configuration = Configuration(base.resources.configuration).apply { setLocale(Locale.forLanguageTag(tag)) }
        return base.createConfigurationContext(configuration)
    }
}

@Composable
fun LanguagePicker(selected: String, onSelect: (String) -> Unit) {
    val haptics = rememberHaptics()
    val names = mapOf(
        "fr" to stringResource(R.string.language_fr),
        "en" to stringResource(R.string.language_en),
        "de" to stringResource(R.string.language_de),
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AppLanguage.TAGS.forEach { tag ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .card(radius = 16.dp, border = if (tag == selected) H2Colors.Accent else H2Colors.Border)
                    .pressable {
                        haptics.light()
                        onSelect(tag)
                    }
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Flag(tag)
                Spacer(Modifier.width(16.dp))
                Text(names.getValue(tag), style = H2Type.BodyStrong.copy(color = if (tag == selected) H2Colors.Accent else H2Colors.White))
            }
        }
    }
}

@Composable
private fun Flag(tag: String) {
    Canvas(
        Modifier
            .size(width = 40.dp, height = 28.dp)
            .clip(RoundedCornerShape(5.dp)),
    ) {
        val w = size.width
        val h = size.height
        when (tag) {
            "fr" -> listOf(Color(0xFF0055A4), Color.White, Color(0xFFEF4135)).forEachIndexed { i, color ->
                drawRect(color, Offset(w * i / 3f, 0f), Size(w / 3f + 1f, h))
            }
            "de" -> listOf(Color.Black, Color(0xFFDD0000), Color(0xFFFFCE00)).forEachIndexed { i, color ->
                drawRect(color, Offset(0f, h * i / 3f), Size(w, h / 3f + 1f))
            }
            else -> {
                val red = Color(0xFFC8102E)
                drawRect(Color(0xFF012169))
                drawLine(Color.White, Offset(0f, 0f), Offset(w, h), strokeWidth = h * 0.3f)
                drawLine(Color.White, Offset(w, 0f), Offset(0f, h), strokeWidth = h * 0.3f)
                drawLine(red, Offset(0f, 0f), Offset(w, h), strokeWidth = h * 0.1f)
                drawLine(red, Offset(w, 0f), Offset(0f, h), strokeWidth = h * 0.1f)
                drawRect(Color.White, Offset(w / 2f - h * 0.17f, 0f), Size(h * 0.34f, h))
                drawRect(Color.White, Offset(0f, h * 0.33f), Size(w, h * 0.34f))
                drawRect(red, Offset(w / 2f - h * 0.1f, 0f), Size(h * 0.2f, h))
                drawRect(red, Offset(0f, h * 0.4f), Size(w, h * 0.2f))
            }
        }
    }
}
