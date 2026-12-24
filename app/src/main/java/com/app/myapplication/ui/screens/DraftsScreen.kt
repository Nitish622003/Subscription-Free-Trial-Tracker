package com.app.myapplication.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.app.myapplication.R
import com.app.myapplication.data.DetectedDraft
import com.app.myapplication.domain.MoneyUtils
import com.app.myapplication.ui.AppViewModel
import com.app.myapplication.ui.components.AppButton
import com.app.myapplication.ui.components.AppButtonStyle
import com.app.myapplication.ui.components.AppCard
import com.app.myapplication.ui.components.AppIcons
import com.app.myapplication.ui.components.AppTopBar
import com.app.myapplication.ui.components.DateFmt
import com.app.myapplication.ui.components.EmptyState
import com.app.myapplication.ui.components.IconTile
import com.app.myapplication.ui.components.SkeletonList
import com.app.myapplication.ui.components.StatusPill
import com.app.myapplication.ui.theme.DenseCardPadding
import com.app.myapplication.ui.theme.Layout
import com.app.myapplication.ui.theme.RenewalTheme
import com.app.myapplication.ui.theme.Spacing
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun DraftsScreen(vm: AppViewModel, onBack: () -> Unit) {
    // Loading is the first emission of Room's own flow, so a cold start shows a
    // skeleton instead of a false empty state.
    val draftsState by vm.repo.observePendingDrafts()
        .collectAsStateWithLifecycle<List<DetectedDraft>?>(initialValue = null)
    val pending = draftsState

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
    ) {
        AppTopBar(
            title = stringResource(R.string.drafts_title),
            onBack = onBack,
            backContentDescription = stringResource(R.string.back_label),
            actions = {
                if (!pending.isNullOrEmpty()) {
                    StatusPill(
                        text = pending.size.toString(),
                        container = MaterialTheme.colorScheme.primary,
                        content = MaterialTheme.colorScheme.onPrimary,
                        icon = AppIcons.Receipt,
                        modifier = Modifier.padding(end = Spacing.xs)
                    )
                }
            }
        )

        when {
            pending == null -> {
                SkeletonList(
                    count = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Layout.edge, vertical = Spacing.sm)
                )
            }

            pending.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyState(
                        title = stringResource(R.string.drafts_empty_title),
                        body = stringResource(R.string.drafts_empty_body),
                        icon = AppIcons.Scan,
                        modifier = Modifier.padding(bottom = Spacing.xxl)
                    )
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = Layout.edge,
                        end = Layout.edge,
                        top = Spacing.sm,
                        bottom = Spacing.xxxl
                    ),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    items(pending, key = { it.id }, contentType = { "draft" }) { draft ->
                        DraftCard(
                            draft = draft,
                            onAdd = { vm.confirmDraft(draft) },
                            onDismiss = { vm.dismissDraft(draft) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DraftCard(
    draft: DetectedDraft,
    onAdd: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val dateFormatter = DateFmt
    val createdLabel = draftCreatedLabel(draft.createdAtEpochMs)
    val parsedNameLine = draft.parsedName
        ?.takeIf { it.isNotBlank() }
        ?.let { stringResource(R.string.draft_name_line, it) }
    val parsedAmountLine = draft.parsedCostMinor
        ?.let {
            stringResource(
                R.string.draft_amount_line,
                MoneyUtils.format(it, draft.parsedCurrencyCode ?: MoneyUtils.defaultCurrencyCode())
            )
        }
    val parsedDateLine = draft.parsedEpochDay
        ?.let { stringResource(R.string.draft_date_line, LocalDate.ofEpochDay(it).format(dateFormatter)) }
    val hasParsed = parsedNameLine != null || parsedAmountLine != null || parsedDateLine != null

    AppCard(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.Top) {
            IconTile(
                icon = AppIcons.Receipt,
                container = colors.primaryContainer,
                content = colors.onPrimaryContainer,
                size = 44.dp
            )
            Spacer(Modifier.width(Spacing.sm))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = AppIcons.Globe,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(Spacing.xs))
                    Text(
                        text = prettyPackage(draft.sourcePackage),
                        style = RenewalTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    text = draft.title,
                    style = RenewalTheme.typography.titleSmall,
                    color = colors.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (draft.text.isNotBlank()) {
                    Spacer(Modifier.height(Spacing.xs))
                    Text(
                        text = draft.text,
                        style = RenewalTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (hasParsed) {
            Spacer(Modifier.height(Spacing.md))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RenewalTheme.shapes.shape)
                    .background(colors.surfaceContainerHigh)
                    .padding(DenseCardPadding),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs)
            ) {
                if (parsedNameLine != null) {
                    DraftDetailRow(icon = AppIcons.Tag, text = parsedNameLine)
                }
                if (parsedAmountLine != null) {
                    DraftDetailRow(icon = AppIcons.Wallet, text = parsedAmountLine, emphasize = true)
                }
                if (parsedDateLine != null) {
                    DraftDetailRow(icon = AppIcons.Calendar, text = parsedDateLine)
                }
            }
        }

        Spacer(Modifier.height(Spacing.sm))
        StatusPill(
            text = createdLabel,
            container = colors.tertiaryContainer,
            content = colors.onTertiaryContainer,
            icon = AppIcons.Clock
        )

        Spacer(Modifier.height(Spacing.md))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            AppButton(
                label = stringResource(R.string.add_action),
                onClick = onAdd,
                modifier = Modifier.weight(1f),
                style = AppButtonStyle.PRIMARY,
                icon = AppIcons.Plus
            )
            AppButton(
                label = stringResource(R.string.dismiss_action),
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
                style = AppButtonStyle.DANGER
            )
        }
    }
}

@Composable
private fun DraftDetailRow(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier,
    emphasize: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (emphasize) colors.primary else colors.onSurfaceVariant,
            modifier = Modifier.size(15.dp)
        )
        Spacer(Modifier.width(Spacing.xs))
        Text(
            text = text,
            style = if (emphasize) RenewalTheme.typography.titleSmall else RenewalTheme.typography.bodySmall,
            color = if (emphasize) colors.primary else colors.onSurface,
            maxLines = 2
        )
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
