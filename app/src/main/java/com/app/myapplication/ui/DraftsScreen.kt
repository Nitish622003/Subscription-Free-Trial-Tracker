package com.app.myapplication.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.app.myapplication.R
import com.app.myapplication.data.DetectedDraft
import com.app.myapplication.domain.MoneyUtils
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun DraftsScreen(vm: AppViewModel, onBack: () -> Unit) {
    val drafts by vm.pendingDrafts.collectAsState()
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back_label)) }
            Text(stringResource(R.string.drafts_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            if (drafts.isNotEmpty()) {
                Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Text(drafts.size.toString(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                }
            }
        }
        if (drafts.isEmpty()) {
            EmptyState(stringResource(R.string.drafts_empty_title), stringResource(R.string.drafts_empty_body))
        } else {
            LazyColumn(Modifier.fillMaxSize().padding(horizontal = 20.dp), contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)) {
                items(drafts, key = { it.id }) { draft -> DraftCard(draft, onAdd = { vm.confirmDraft(draft) }, onDismiss = { vm.dismissDraft(draft) }) }
            }
        }
    }
}

@Composable
private fun DraftCard(draft: DetectedDraft, onAdd: () -> Unit, onDismiss: () -> Unit) {
    Card(
        Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, com.app.myapplication.ui.theme.AppCardShapes.card),
        shape = com.app.myapplication.ui.theme.AppCardShapes.card,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(prettyPackage(draft.sourcePackage), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            Text(draft.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (draft.text.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(draft.text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
            val lines = mutableListOf<String>()
            draft.parsedName?.let { lines.add(stringResource(R.string.draft_name_line, it)) }
            if (draft.parsedCostMinor != null) {
                val cur = draft.parsedCurrencyCode ?: "USD"
                lines.add(stringResource(R.string.draft_amount_line, MoneyUtils.format(draft.parsedCostMinor, cur)))
            }
            draft.parsedEpochDay?.let { lines.add(stringResource(R.string.draft_date_line, LocalDate.ofEpochDay(it).format(DateFmt))) }
            if (lines.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                lines.forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            Spacer(Modifier.height(8.dp))
            Text(draftCreatedLabel(draft.createdAtEpochMs), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            Row {
                FilledTonalButton(onClick = onAdd, modifier = Modifier.weight(1f).height(48.dp)) { Text(stringResource(R.string.add_action)) }
                Spacer(Modifier.size(8.dp))
                TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) { Text(stringResource(R.string.dismiss_action), color = MaterialTheme.colorScheme.error) }
            }
        }
    }
}

private fun prettyPackage(pkg: String): String =
    pkg.removePrefix("com.android.").removePrefix("com.google.android.").removePrefix("com.")

@Composable
private fun draftCreatedLabel(ms: Long): String {
    val date = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate()
    val today = LocalDate.now()
    return when (date) {
        today -> stringResource(R.string.today_label)
        today.minusDays(1) -> stringResource(R.string.yesterday_label)
        else -> date.format(DateFmt)
    }
}
