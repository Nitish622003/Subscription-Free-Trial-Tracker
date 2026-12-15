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
import androidx.glance.appwidget.action.actionStartActivity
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
import kotlinx.coroutines.withContext

data class WidgetRow(val id: Long, val name: String, val amountText: String, val whenText: String, val urgent: Boolean)
data class WidgetData(val monthlyText: String, val subtitle: String, val rows: List<WidgetRow>, val emptyText: String)

private val WidgetDateFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())

class RenewalWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data: WidgetData = withContext(Dispatchers.IO) { loadWidgetData(context) }
        provideContent { WidgetContent(data) }
    }
}

@Composable
private fun WidgetContent(data: WidgetData) {
    fun cp(c: Color) = ColorProvider(day = c, night = c)
    val ink = cp(Color(0xFF1C2420))
    val muted = cp(Color(0xFF5F6B63))
    val green = cp(Color(0xFF17614A))
    val red = cp(Color(0xFFB3271E))
    val context = androidx.compose.ui.platform.LocalContext.current
    val appNameUpper = androidx.compose.ui.res.stringResource(com.app.myapplication.R.string.app_name).uppercase()
    val openApp = actionStartActivity(Intent(context, MainActivity::class.java))
    Column(
        modifier = GlanceModifier.fillMaxSize().background(cp(Color(0xFFFAF8F4))).padding(14.dp).clickable(openApp),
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
                    androidx.glance.layout.Box(GlanceModifier.fillMaxWidth().height(1.dp).background(cp(Color(0xFFE6E1D6))), content = {})
                    Spacer(GlanceModifier.size(2.dp))
                }
                Row(
                    GlanceModifier.fillMaxWidth().padding(vertical = 5.dp)
                        .clickable(actionStartActivity(Intent(context, MainActivity::class.java).putExtra("item_id", row.id))),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(row.name, style = TextStyle(color = ink, fontSize = 13.sp, fontWeight = FontWeight.Medium), modifier = GlanceModifier.defaultWeight())
                    Text(row.whenText, style = TextStyle(color = if (row.urgent) red else muted, fontSize = 12.sp))
                    Spacer(GlanceModifier.size(8.dp))
                    Text(row.amountText, style = TextStyle(color = ink, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}

private fun GlanceModifier.defaultWeight(): GlanceModifier = this



private suspend fun loadWidgetData(context: Context): WidgetData {
    val dao = AppDatabase.getInstance(context).renewalDao()
    val items = runCatching { dao.getAllOnce() }.getOrElse { emptyList() }
    val active = items.filter { it.isActive }
    val totals = SpendCalculator.totals(active, LocalDate.now())
    val primary = totals.firstOrNull()
    val monthlyText = if (primary != null) MoneyUtils.format(primary.monthlyMinor, primary.currencyCode) + context.getString(com.app.myapplication.R.string.widget_month_suffix) else context.getString(com.app.myapplication.R.string.widget_no_spend)
    val subtitle = if (primary != null) primary.currencyCode + " · " + MoneyUtils.format(primary.yearlyMinor, primary.currencyCode) + context.getString(com.app.myapplication.R.string.widget_year_suffix) else context.getString(com.app.myapplication.R.string.widget_add_sub)
    val fmt = WidgetDateFmt
    val rows = active.sortedWith(compareBy({ it.nextRenewalEpochDay }, { it.name })).take(3).map { item ->
        val date = java.time.LocalDate.ofEpochDay(item.nextRenewalEpochDay)
        val days = DateUtils.daysUntil(date, LocalDate.now())
        WidgetRow(
            id = item.id,
            name = item.name,
            amountText = if (item.costMinor > 0) MoneyUtils.format(item.costMinor, item.currencyCode) else context.getString(com.app.myapplication.R.string.widget_free),
            whenText = DateUtils.relativeLabel(days) + " · " + date.format(fmt),
            urgent = days in 0..2
        )
    }
    return WidgetData(monthlyText, subtitle, rows, context.getString(com.app.myapplication.R.string.widget_upcoming_empty))
}

suspend fun updateAllWidgets(context: Context) {
    runCatching {
        val manager = GlanceAppWidgetManager(context)
        val widget = RenewalWidget()
        manager.getGlanceIds(RenewalWidget::class.java).forEach { widget.update(context, it) }
    }
}
