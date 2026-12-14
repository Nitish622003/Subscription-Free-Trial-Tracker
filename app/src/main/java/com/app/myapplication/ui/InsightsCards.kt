package com.app.myapplication.ui

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.app.myapplication.R
import com.app.myapplication.domain.BudgetGuardrail
import com.app.myapplication.domain.BudgetStatus
import com.app.myapplication.domain.MoneyUtils
import com.app.myapplication.domain.ShareReport
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun BudgetForecastCard(vm: AppViewModel) {
    val items by vm.items.collectAsState()
    val budgetMinor by vm.settings.monthlyBudgetMinor.collectAsState(initial = 0L)
    if (items.isEmpty()) return
    val budget = BudgetGuardrail.stateFor(items, budgetMinor)
    val forecast = BudgetGuardrail.forecast(items, days = 90)
    if (budget == null && forecast == null) return

    Column(Modifier.fillMaxWidth()) {
        SectionHeader(stringResource(R.string.budget_section))
        Spacer(Modifier.height(10.dp))
        Card(
            Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.padding(16.dp)) {
                if (budget != null && budget.status == BudgetStatus.NO_BUDGET) {
                    Text(stringResource(R.string.budget_no_budget_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else if (budget != null) {
                    val statusText = when (budget.status) {
                        BudgetStatus.NEAR_LIMIT -> stringResource(
                            R.string.budget_status_near,
                            MoneyUtils.format(budget.monthlyMinor, budget.currencyCode),
                            MoneyUtils.format(budget.budgetMinor, budget.currencyCode),
                            budget.percentUsed
                        )
                        BudgetStatus.OVER -> stringResource(
                            R.string.budget_status_over,
                            MoneyUtils.format(budget.monthlyMinor, budget.currencyCode),
                            MoneyUtils.format(budget.budgetMinor, budget.currencyCode),
                            budget.percentUsed,
                            MoneyUtils.format(budget.overByMinor, budget.currencyCode)
                        )
                        else -> stringResource(
                            R.string.budget_status_under,
                            MoneyUtils.format(budget.monthlyMinor, budget.currencyCode),
                            MoneyUtils.format(budget.budgetMinor, budget.currencyCode),
                            budget.percentUsed
                        )
                    }
                    val statusColor = when (budget.status) {
                        BudgetStatus.OVER -> MaterialTheme.colorScheme.error
                        BudgetStatus.NEAR_LIMIT -> MaterialTheme.colorScheme.tertiary
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                    Text(statusText, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = statusColor)
                    Spacer(Modifier.height(8.dp))
                    BoxProgress(percent = budget.percentUsed, urgent = budget.status == BudgetStatus.OVER, description = stringResource(R.string.a11y_budget_progress, budget.percentUsed))
                    Spacer(Modifier.height(8.dp))
                    if (budget.status == BudgetStatus.OVER) {
                        Text(stringResource(R.string.budget_status_over_plain, MoneyUtils.format(budget.overByMinor, budget.currencyCode)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    } else {
                        Text(stringResource(R.string.budget_remaining, MoneyUtils.format(budget.remainingMinor, budget.currencyCode)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                if (forecast != null) {
                    Spacer(Modifier.height(14.dp))
                    Text(stringResource(R.string.forecast_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    if (forecast.eventCount == 0) {
                        Text(stringResource(R.string.forecast_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Text(
                            stringResource(R.string.forecast_line, MoneyUtils.format(forecast.totalMinor, forecast.currencyCode), forecast.eventCount),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (forecast.firstName != null && forecast.firstDate != null) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                stringResource(
                                    R.string.forecast_first,
                                    forecast.firstName,
                                    forecast.firstDate.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault()))
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BoxProgress(percent: Int, urgent: Boolean, description: String = "") {
    val targetFraction = (percent.coerceIn(0, 100).toFloat() / 100f)
    val fraction by animateFloatAsState(targetValue = targetFraction, animationSpec = tween(durationMillis = 650), label = "budgetProgress")
    androidx.compose.foundation.layout.Box(
        Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
            .semantics { contentDescription = description }
    ) {
        if (fraction > 0f) {
            androidx.compose.foundation.layout.Box(
                Modifier.fillMaxWidth(fraction).height(8.dp).clip(RoundedCornerShape(999.dp))
                    .background(if (urgent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
            )
        }
    }
}

@Composable
fun YearRecapShareButton(vm: AppViewModel) {
    val items by vm.items.collectAsState()
    if (items.none { it.isActive }) return
    val context = LocalContext.current
    val subject = stringResource(R.string.recap_subject)
    val chooser = stringResource(R.string.recap_chooser_title)
    OutlinedButton(
        onClick = {
            val text = ShareReport.buildYearRecap(items, LocalDate.now())
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, text)
            }
            context.startActivity(Intent.createChooser(intent, chooser))
        },
        modifier = Modifier.fillMaxWidth().height(48.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Text(stringResource(R.string.recap_action), style = MaterialTheme.typography.labelLarge)
    }
}
