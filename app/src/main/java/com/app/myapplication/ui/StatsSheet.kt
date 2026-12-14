package com.app.myapplication.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.app.myapplication.domain.MoneyUtils
import com.app.myapplication.domain.SpendCalculator

@Composable
fun StatsSection(vm: AppViewModel) {
    val items by vm.items.collectAsState()
    val totals by vm.totals.collectAsState()
    if (items.isEmpty()) return
    val byCat = SpendCalculator.byCategory(items).filterValues { it > 0 }
    Column(Modifier.fillMaxWidth()) {
        SectionHeader("Spending by category")
        Spacer(Modifier.height(10.dp))
        if (byCat.isEmpty()) {
            Text("No paid active items yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            val max = byCat.values.maxOrNull() ?: 1L
            val currency = totals.firstOrNull()?.currencyCode ?: "USD"
            byCat.entries.sortedByDescending { it.value }.forEach { entry ->
                val minor = entry.value
                if (minor > 0) {
                    val frac = (minor.toFloat() / max.toFloat()).coerceIn(0f, 1f)
                    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(entry.key.label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(104.dp), maxLines = 1)
                        Box(Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(999.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
                            if (frac > 0f) {
                                Box(Modifier.fillMaxWidth(frac).height(6.dp).clip(RoundedCornerShape(999.dp)).background(MaterialTheme.colorScheme.primary))
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(MoneyUtils.format(minor, currency) + "/month", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                }
            }
        }
        val first = totals.firstOrNull()
        if (first != null) {
            Spacer(Modifier.height(8.dp))
            Text("Next 30 days: " + MoneyUtils.format(first.next30DaysMinor, first.currencyCode), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(16.dp))
        AnnualChart(vm)
    }
}
