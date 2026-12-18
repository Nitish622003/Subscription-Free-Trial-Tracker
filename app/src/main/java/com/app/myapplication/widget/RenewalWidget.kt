package com.app.myapplication.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionSendBroadcast
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.app.myapplication.MainActivity
import com.app.myapplication.data.AppDatabase
import com.app.myapplication.domain.DateUtils
import com.app.myapplication.domain.MoneyUtils
import com.app.myapplication.domain.SpendCalculator
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import com.app.myapplication.notifications.MarkPaidReceiver
import com.app.myapplication.ui.theme.darkScheme
import com.app.myapplication.ui.theme.lightScheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

data class WidgetRow(val id: Long, val name: String, val amountText: String, val whenText: String, val urgent: Boolean, val markPaidLabel: String)
data class WidgetPalette(val background: Color, val surface: Color, val ink: Color, val muted: Color, val primary: Color, val onPrimary: Color, val outline: Color, val urgent: Color)
data class WidgetData(val monthlyText: String, val subtitle: String, val rows: List<WidgetRow>, val emptyText: String, val palette: WidgetPalette)

class RenewalWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data: WidgetData = withContext(Dispatchers.IO) { loadWidgetData(context) }
        provideContent { WidgetContent(data) }
    }
}

@Composable
private fun WidgetContent(data: WidgetData) {
    fun cp(c: Color) = ColorProvider(day = c, night = c)
    val ink = cp(data.palette.ink)
    val muted = cp(data.palette.muted)
    val green = cp(data.palette.primary)
    val red = cp(data.palette.urgent)
    val context = androidx.compose.ui.platform.LocalContext.current
    val appNameUpper = androidx.compose.ui.res.stringResource(com.app.myapplication.R.string.app_name).uppercase()
    val openApp = actionStartActivity(Intent(context, MainActivity::class.java))
    Column(
        modifier = GlanceModifier.fillMaxSize().background(cp(data.palette.background)).padding(14.dp).clickable(openApp),
        verticalAlignment = Alignment.Top
    ) {
        Text(appNameUpper, style = TextStyle(color = green, fontSize = 11.sp, fontWeight = FontWeight.Bold))
        Spacer(GlanceModifier.size(4.dp))
        Text(data.monthlyText, style = TextStyle(color = ink, fontSize = 20.sp, fontWeight = FontWeight.Bold))
        Text(data.subtitle, style = TextStyle(color = muted, fontSize = 12.sp))
        Spacer(GlanceModifier.size(10.dp))
        if (data.rows.isEmpty()) {
            Text(data.emptyText, style = TextStyle(color = muted, fontSize = 13.sp))
        } else {
            data.rows.forEachIndexed { idx, row ->
                if (idx > 0) {
                    androidx.glance.layout.Box(GlanceModifier.fillMaxWidth().height(1.dp).background(cp(data.palette.outline)), content = {})
                    Spacer(GlanceModifier.size(2.dp))
                }
                Row(
                    GlanceModifier.fillMaxWidth().padding(vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = GlanceModifier.defaultWeight().clickable(actionStartActivity(Intent(context, MainActivity::class.java).putExtra("item_id", row.id)))
                    ) {
                        Text(row.name, style = TextStyle(color = ink, fontSize = 13.sp, fontWeight = FontWeight.Medium))
                        Text(row.whenText, style = TextStyle(color = if (row.urgent) red else muted, fontSize = 11.sp))
                    }
                    Spacer(GlanceModifier.size(8.dp))
                    Text(row.amountText, style = TextStyle(color = ink, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                    Spacer(GlanceModifier.size(8.dp))
                    val markPaidIntent = Intent(context, MarkPaidReceiver::class.java)
                        .setAction("com.app.myapplication.ACTION_MARK_PAID")
                        .putExtra("item_id", row.id)
                    Text(
                        row.markPaidLabel,
                        style = TextStyle(color = cp(data.palette.onPrimary), fontSize = 11.sp, fontWeight = FontWeight.Bold),
                        modifier = GlanceModifier
                            .background(green)
                            .cornerRadius(8.dp)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .clickable(actionSendBroadcast(markPaidIntent))
                    )
                }
            }
        }
    }
}



private suspend fun widgetPalette(context: Context): WidgetPalette {
    val settings = com.app.myapplication.data.SettingsRepository(context)
    val mode = settings.themeMode.first()
    val key = settings.appThemeKey.first()
    val theme = com.app.myapplication.ui.theme.AppThemeId.fromKey(key)
    val dark = when (mode) {
        com.app.myapplication.data.SettingsRepository.THEME_DARK -> true
        com.app.myapplication.data.SettingsRepository.THEME_LIGHT -> false
        else -> (context.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES
    }
    val scheme: androidx.compose.material3.ColorScheme = if (dark) theme.darkScheme() else theme.lightScheme()
    return WidgetPalette(
        background = scheme.background,
        surface = scheme.surface,
        ink = scheme.onBackground,
        muted = scheme.onSurfaceVariant,
        primary = scheme.primary,
        onPrimary = scheme.onPrimary,
        outline = scheme.outlineVariant,
        urgent = scheme.error
    )
}

private suspend fun loadWidgetData(context: Context): WidgetData {
    val dao = AppDatabase.getInstance(context).renewalDao()
    val items = runCatching { dao.getAllOnce() }.getOrElse { emptyList() }
    val active = items.filter { it.isActive }
    val totals = SpendCalculator.totals(active, LocalDate.now())
    val primary = totals.firstOrNull()
    val monthlyText = if (primary != null) MoneyUtils.format(primary.monthlyMinor, primary.currencyCode) + context.getString(com.app.myapplication.R.string.widget_month_suffix) else context.getString(com.app.myapplication.R.string.widget_no_spend)
    val subtitle = if (primary != null) primary.currencyCode + " · " + MoneyUtils.format(primary.yearlyMinor, primary.currencyCode) + context.getString(com.app.myapplication.R.string.widget_year_suffix) else context.getString(com.app.myapplication.R.string.widget_add_sub)
    val locale = androidx.core.os.ConfigurationCompat.getLocales(context.resources.configuration).get(0) ?: Locale.ROOT
    val fmt = DateTimeFormatter.ofPattern("d MMM", locale)
    val paidLabel = context.getString(com.app.myapplication.R.string.widget_mark_paid)
    val rows = active.sortedWith(compareBy({ it.nextRenewalEpochDay }, { it.name })).take(3).map { item ->
        val date = java.time.LocalDate.ofEpochDay(item.nextRenewalEpochDay)
        val days = DateUtils.daysUntil(date, LocalDate.now())
        WidgetRow(
            id = item.id,
            name = item.name,
            amountText = if (item.costMinor > 0) MoneyUtils.format(item.costMinor, item.currencyCode) else context.getString(com.app.myapplication.R.string.widget_free),
            whenText = DateUtils.relativeLabel(days) + " · " + date.format(fmt),
            urgent = days in 0..2,
            markPaidLabel = paidLabel
        )
    }
    return WidgetData(monthlyText, subtitle, rows, context.getString(com.app.myapplication.R.string.widget_upcoming_empty), widgetPalette(context))
}

suspend fun updateAllWidgets(context: Context) {
    runCatching {
        val manager = GlanceAppWidgetManager(context)
        val widget = RenewalWidget()
        manager.getGlanceIds(RenewalWidget::class.java).forEach { widget.update(context, it) }
    }
}
