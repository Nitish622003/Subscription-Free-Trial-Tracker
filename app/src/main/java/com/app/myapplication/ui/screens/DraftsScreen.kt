package com.app.myapplication.ui.screens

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.app.myapplication.R
import com.app.myapplication.data.DetectedDraft
import com.app.myapplication.domain.MoneyUtils
import com.app.myapplication.ui.AppViewModel
import com.app.myapplication.ui.design.components.AppButton
import com.app.myapplication.ui.design.components.AppButtonStyle
import com.app.myapplication.ui.design.components.DateFmt
import com.app.myapplication.ui.design.components.EmptyState
import com.app.myapplication.ui.design.components.IconTile
import com.app.myapplication.ui.design.components.SkeletonList
import com.app.myapplication.ui.design.components.StatusPill
import com.app.myapplication.ui.design.effects.GlassCard
import com.app.myapplication.ui.design.effects.GlassTopBar
import com.app.myapplication.ui.design.effects.glassSurface
import com.app.myapplication.ui.design.icons.AppIcons
import com.app.myapplication.ui.design.theme.AppTheme
import com.app.myapplication.ui.design.theme.CardContentPadding
import com.app.myapplication.ui.design.theme.DenseCardPadding
import com.app.myapplication.ui.design.theme.Spacing
import com.app.myapplication.ui.design.theme.toColor
import dev.chrisbanes.haze.HazeState
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun DraftsScreen(vm: AppViewModel, onBack: () -> Unit, hazeState: HazeState? = null) {
    // Null until the first Room emission arrives, so a cold start shows a skeleton instead of a false empty state.
    var drafts by remember { mutableStateOf<List<DetectedDraft>?>(null) }
    LaunchedEffect(vm) {
        vm.pendingDrafts.collect { list -> drafts = list }
    }
    val tokens = AppTheme.tokens
    val pending = drafts

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        GlassTopBar(
            hazeState = hazeState,
            title = stringResource(R.string.drafts_title),
            onBack = onBack,
            backContentDescription = stringResource(R.string.back_label),
            modifier = Modifier.padding(
                start = Spacing.lg,
                end = Spacing.lg,
                top = Spacing.xs,
                bottom = Spacing.xxs
            ),
            actions = {
                if (!pending.isNullOrEmpty()) {
                    StatusPill(
                        text = pending.size.toString(),
                        container = tokens.primary.toColor(),
                        content = tokens.onPrimary.toColor(),
                        icon = AppIcons.Receipt,
                        modifier = Modifier.padding(end = 8.dp)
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
                        .padding(horizontal = Spacing.lg, vertical = Spacing.sm)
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
                        modifier = Modifier.padding(bottom = 48.dp)
                    )
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = Spacing.lg,
                        end = Spacing.lg,
                        top = Spacing.sm,
                        bottom = Spacing.xxxl
                    ),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    items(pending, key = { it.id }) { draft ->
                        DraftCard(
                            draft = draft,
                            hazeState = hazeState,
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
    hazeState: HazeState?,
    onAdd: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = AppTheme.tokens
    val dateFormatter = DateFmt
    val createdLabel = draftCreatedLabel(draft.createdAtEpochMs)
    val parsedNameLine = draft.parsedName
        ?.takeIf { it.isNotBlank() }
        ?.let { stringResource(R.string.draft_name_line, it) }
    val parsedAmountLine = draft.parsedCostMinor
        ?.let { stringResource(R.string.draft_amount_line, MoneyUtils.format(it, draft.parsedCurrencyCode ?: "USD")) }
    val parsedDateLine = draft.parsedEpochDay
        ?.let { stringResource(R.string.draft_date_line, LocalDate.ofEpochDay(it).format(dateFormatter)) }
    val hasParsed = parsedNameLine != null || parsedAmountLine != null || parsedDateLine != null

    GlassCard(
        hazeState = hazeState,
        modifier = modifier.fillMaxWidth(),
        contentPadding = CardContentPadding
    ) {
        Row(verticalAlignment = Alignment.Top) {
            IconTile(
                icon = AppIcons.Receipt,
                container = tokens.primaryContainer.toColor(),
                content = tokens.onPrimaryContainer.toColor(),
                size = 44
            )
            Spacer(Modifier.width(Spacing.sm))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = AppIcons.Globe,
                        contentDescription = null,
                        tint = tokens.muted.toColor(),
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = prettyPackage(draft.sourcePackage),
                        style = AppTheme.type.bodySmall,
                        color = tokens.muted.toColor(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    text = draft.title,
                    style = AppTheme.type.titleSmall,
                    color = tokens.onSurface.toColor(),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (draft.text.isNotBlank()) {
                    Spacer(Modifier.height(Spacing.xs))
                    Text(
                        text = draft.text,
                        style = AppTheme.type.bodySmall,
                        color = tokens.muted.toColor(),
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
                    .glassSurface(hazeState = null, shape = AppTheme.shapes.mdShape)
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusPill(
                text = createdLabel,
                container = tokens.tertiaryContainer.toColor(),
                content = tokens.onTertiaryContainer.toColor(),
                icon = AppIcons.Clock
            )
        }

        Spacer(Modifier.height(Spacing.md))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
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
    val tokens = AppTheme.tokens
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (emphasize) tokens.primary.toColor() else tokens.muted.toColor(),
            modifier = Modifier.size(15.dp)
        )
        Spacer(Modifier.width(Spacing.xs))
        Text(
            text = text,
            style = if (emphasize) AppTheme.type.titleSmall else AppTheme.type.bodySmall,
            color = if (emphasize) tokens.primary.toColor() else tokens.onSurface.toColor(),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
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
