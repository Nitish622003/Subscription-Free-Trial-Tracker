package com.app.myapplication.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.app.myapplication.R
import com.app.myapplication.data.DetectedDraft
import com.app.myapplication.domain.MoneyUtils
import com.app.myapplication.domain.RenewalCategory
import com.app.myapplication.ui.AppViewModel
import com.app.myapplication.ui.components.CircleIconButton
import com.app.myapplication.ui.components.Ms
import com.app.myapplication.ui.components.ServiceMonogram
import com.app.myapplication.ui.components.SkeletonList
import com.app.myapplication.ui.components.Stitch
import com.app.myapplication.ui.components.StitchPill
import com.app.myapplication.ui.components.SurfaceCard
import com.app.myapplication.ui.components.rowShape
import com.app.myapplication.ui.theme.AutoSizePresets
import com.app.myapplication.ui.theme.RenewalTheme
import com.app.myapplication.ui.theme.withTnum
import kotlinx.coroutines.launch

private enum class DraftFilter { ALL, AUTO_SAVED, TEMPLATES }

/**
 * Stitch Drafts: back + count pill + emerald Create draft header, filter pills
 * (All / Auto-saved / Templates) with Select toggle, contextual obsidian bulk bar,
 * segmented draft cards (Use draft / Copy / Delete), empty card and delete overlay.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DraftsScreen(
    vm: AppViewModel,
    onBack: () -> Unit,
    onCreateDraft: () -> Unit = {}
) {
    // Loading is the first emission of Room's own flow, so a cold start shows a
    // skeleton instead of a false empty state.
    val draftsState by vm.repo.observePendingDrafts()
        .collectAsStateWithLifecycle<List<DetectedDraft>?>(initialValue = null)
    val pending = draftsState

    var filterName by rememberSaveable { mutableStateOf(DraftFilter.ALL.name) }
    val filter = runCatching { DraftFilter.valueOf(filterName) }.getOrDefault(DraftFilter.ALL)
    var selectionMode by rememberSaveable { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(emptySet<Long>()) }
    var pendingDelete by remember { mutableStateOf<List<DetectedDraft>>(emptyList()) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(pending) {
        val list = pending ?: return@LaunchedEffect
        val ids = list.map { it.id }.toSet()
        val pruned = selectedIds.filter { it in ids }.toSet()
        if (pruned != selectedIds) selectedIds = pruned
        if (list.isEmpty()) selectionMode = false
    }

    val filtered = pending.orEmpty().filter { draft ->
        when (filter) {
            DraftFilter.ALL -> true
            DraftFilter.AUTO_SAVED -> !isTemplateDraft(draft)
            DraftFilter.TEMPLATES -> isTemplateDraft(draft)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Stitch.canvas)
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxHeight()
                .widthIn(max = 412.dp)
                .fillMaxWidth()
        ) {
            DraftsHeader(
                totalCount = pending?.size,
                onBack = onBack,
                onCreateDraft = onCreateDraft
            )

            when {
                pending == null -> {
                    SkeletonList(
                        count = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }

                else -> {
                    val shapes = RenewalTheme.shapes
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        item(key = "toolbar", contentType = "toolbar") {
                            DraftToolbar(
                                filter = filter,
                                onFilterChange = { filterName = it.name },
                                selectionMode = selectionMode,
                                onToggleSelect = {
                                    val next = !selectionMode
                                    selectionMode = next
                                    if (!next) selectedIds = emptySet()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 11.dp)
                            )
                        }

                        if (selectionMode) {
                            item(key = "bulk-bar", contentType = "bulk-bar") {
                                DraftBulkBar(
                                    selectedCount = selectedIds.size,
                                    onSelectAll = {
                                        val visibleIds = filtered.map { it.id }
                                        val visibleSet = visibleIds.toSet()
                                        selectedIds = if (visibleIds.isNotEmpty() && visibleIds.all { it in selectedIds }) {
                                            selectedIds - visibleSet
                                        } else {
                                            selectedIds + visibleSet
                                        }
                                    },
                                    onDone = {
                                        selectionMode = false
                                        selectedIds = emptySet()
                                    },
                                    onDelete = {
                                        val targets = pending.orEmpty().filter { it.id in selectedIds }
                                        if (targets.isNotEmpty()) pendingDelete = targets
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 11.dp)
                                )
                            }
                        }

                        if (filtered.isEmpty()) {
                            item(key = "empty", contentType = "empty") {
                                DraftEmptyCard(
                                    onCreateDraft = onCreateDraft,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        } else {
                            itemsIndexed(
                                items = filtered,
                                key = { _, draft -> draft.id },
                                contentType = { _, _ -> "draft" }
                            ) { index, draft ->
                                val selected = draft.id in selectedIds
                                val draftName = draftDisplayName(draft)
                                val copyName = stringResource(R.string.drafts_copy_name_format, draftName)
                                DraftCard(
                                    draft = draft,
                                    selectionMode = selectionMode,
                                    selected = selected,
                                    shape = shapes.rowShape(index, filtered.size),
                                    onToggle = {
                                        selectedIds = if (selected) {
                                            selectedIds - draft.id
                                        } else {
                                            selectedIds + draft.id
                                        }
                                    },
                                    onLongPress = {
                                        selectionMode = true
                                        selectedIds = selectedIds + draft.id
                                    },
                                    onUse = { vm.confirmDraft(draft) },
                                    onCopy = {
                                        val copy = duplicateDraft(draft, copyName)
                                        scope.launch { vm.repo.insertDraft(copy) }
                                    },
                                    onDelete = { pendingDelete = listOf(draft) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }

        if (pendingDelete.isNotEmpty()) {
            val deleting = pendingDelete
            DeleteDraftsOverlay(
                targets = deleting,
                onDismiss = { pendingDelete = emptyList() },
                onConfirm = {
                    val deletingIds = deleting.map { it.id }.toSet()
                    deleting.forEach { vm.dismissDraft(it) }
                    val remainingDrafts = pending.orEmpty().filter { it.id !in deletingIds }
                    selectedIds = selectedIds - deletingIds
                    if (remainingDrafts.isEmpty()) {
                        selectedIds = emptySet()
                        selectionMode = false
                    }
                    pendingDelete = emptyList()
                }
            )
        }
    }
}

@Composable
private fun DraftsHeader(
    totalCount: Int?,
    onBack: () -> Unit,
    onCreateDraft: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        CircleIconButton(
            icon = Ms.ArrowBack,
            contentDescription = stringResource(R.string.back_label),
            onClick = onBack
        )
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.drafts_screen_title),
                style = RenewalTheme.typography.subScreenTitle,
                color = Stitch.ink,
                maxLines = 1,
                softWrap = false,
                autoSize = AutoSizePresets.subScreenTitle,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (totalCount != null) {
                StitchPill(
                    text = totalCount.toString(),
                    container = Stitch.track,
                    content = Stitch.ink,
                    horizontalPadding = 8.dp,
                    verticalPadding = 2.dp,
                    tabular = true
                )
            }
        }
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(Stitch.emeraldSolid)
                .clickable(role = Role.Button, onClick = onCreateDraft)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Ms.Add,
                contentDescription = null,
                tint = Stitch.onEmeraldSolid,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = stringResource(R.string.drafts_create_action),
                style = RenewalTheme.typography.buttonLabel,
                color = Stitch.onEmeraldSolid,
                maxLines = 1,
                softWrap = false,
                autoSize = AutoSizePresets.button
            )
        }
    }
}

@Composable
private fun DraftToolbar(
    filter: DraftFilter,
    onFilterChange: (DraftFilter) -> Unit,
    selectionMode: Boolean,
    onToggleSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    @OptIn(ExperimentalLayoutApi::class)
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            DraftFilterChip(
                label = stringResource(R.string.filter_all),
                selected = filter == DraftFilter.ALL,
                onClick = { onFilterChange(DraftFilter.ALL) }
            )
            DraftFilterChip(
                label = stringResource(R.string.drafts_filter_auto),
                selected = filter == DraftFilter.AUTO_SAVED,
                onClick = { onFilterChange(DraftFilter.AUTO_SAVED) }
            )
            DraftFilterChip(
                label = stringResource(R.string.drafts_filter_templates),
                selected = filter == DraftFilter.TEMPLATES,
                onClick = { onFilterChange(DraftFilter.TEMPLATES) }
            )
        }
        DraftSelectToggle(selectionMode = selectionMode, onClick = onToggleSelect)
    }
}

@Composable
private fun DraftFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = CircleShape
    val surface = if (selected) {
        Modifier
            .clip(shape)
            .background(Stitch.ink)
    } else {
        Modifier
            .clip(shape)
            .background(Stitch.card)
            .border(1.dp, Stitch.hairline, shape)
    }
    Text(
        text = label,
        style = RenewalTheme.typography.pillText.copy(
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        ),
        color = if (selected) Stitch.card else Stitch.ink,
        maxLines = 1,
        modifier = modifier
            .then(surface)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 10.dp, vertical = 6.dp)
    )
}

@Composable
private fun DraftSelectToggle(
    selectionMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = CircleShape
    val surface = if (selectionMode) {
        Modifier
            .clip(shape)
            .background(Stitch.ink)
    } else {
        Modifier
            .clip(shape)
            .background(Stitch.card)
            .border(1.dp, Stitch.hairline, shape)
    }
    val content = if (selectionMode) Stitch.card else Stitch.ink
    Row(
        modifier = modifier
            .then(surface)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.selected = selectionMode }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Ms.Checklist,
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = stringResource(R.string.drafts_select_action),
            style = RenewalTheme.typography.pillText,
            color = content,
            maxLines = 1
        )
    }
}

@Composable
private fun DraftBulkBar(
    selectedCount: Int,
    onSelectAll: () -> Unit,
    onDone: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RenewalTheme.shapes.shape
    val deleteEnabled = selectedCount > 0
    Row(
        modifier = modifier
            .shadow(
                elevation = 10.dp,
                shape = shape,
                ambientColor = Stitch.ink.copy(alpha = 0.22f),
                spotColor = Stitch.ink.copy(alpha = 0.22f)
            )
            .clip(shape)
            .background(Stitch.obsidian)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = pluralStringResource(R.plurals.bulk_selected_count, selectedCount, selectedCount),
                style = RenewalTheme.typography.rowSubtitle.withTnum().copy(fontWeight = FontWeight.SemiBold),
                color = Stitch.card,
                maxLines = 1
            )
            Text(
                text = stringResource(R.string.bulk_select_all),
                style = RenewalTheme.typography.pillText,
                color = Stitch.card.copy(alpha = 0.80f),
                textDecoration = TextDecoration.Underline,
                maxLines = 1,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .clickable(role = Role.Button, onClick = onSelectAll)
                    .padding(vertical = 4.dp)
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Stitch.card.copy(alpha = 0.10f))
                    .clickable(role = Role.Button, onClick = onDone)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.drafts_done_action),
                    style = RenewalTheme.typography.pillText,
                    color = Stitch.card,
                    maxLines = 1
                )
            }
            Row(
                modifier = Modifier
                    .alpha(if (deleteEnabled) 1f else 0.40f)
                    .clip(CircleShape)
                    .background(Stitch.crimsonSolid)
                    .clickable(enabled = deleteEnabled, role = Role.Button, onClick = onDelete)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Ms.Delete,
                    contentDescription = null,
                    tint = Stitch.onCrimsonSolid,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = stringResource(R.string.drafts_delete_action),
                    style = RenewalTheme.typography.pillText,
                    color = Stitch.onCrimsonSolid,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun DraftEmptyCard(
    onCreateDraft: () -> Unit,
    modifier: Modifier = Modifier
) {
    SurfaceCard(
        modifier = modifier,
        shape = RenewalTheme.shapes.shape,
        contentPadding = PaddingValues(28.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Stitch.canvas),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Ms.Inbox,
                    contentDescription = null,
                    tint = Stitch.slate,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(R.string.drafts_empty_saved_title),
                    style = RenewalTheme.typography.modalTitle,
                    color = Stitch.ink,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.drafts_empty_saved_body),
                    style = RenewalTheme.typography.modalBody,
                    color = Stitch.slate,
                    textAlign = TextAlign.Center
                )
            }
            Row(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .clip(CircleShape)
                    .background(Stitch.emeraldSolid)
                    .clickable(role = Role.Button, onClick = onCreateDraft)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Ms.Add,
                    contentDescription = null,
                    tint = Stitch.onEmeraldSolid,
                    modifier = Modifier.size(17.dp)
                )
                Text(
                    text = stringResource(R.string.drafts_create_action),
                    style = RenewalTheme.typography.buttonLabel,
                    color = Stitch.onEmeraldSolid,
                    maxLines = 1
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DraftCard(
    draft: DetectedDraft,
    selectionMode: Boolean,
    selected: Boolean,
    shape: Shape,
    onToggle: () -> Unit,
    onLongPress: () -> Unit,
    onUse: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val name = draftDisplayName(draft)
    val amount = draftAmount(draft)
    val tag = draftTag(draft, System.currentTimeMillis())
    val isTrial = isTrialDraft(draft)
    val tagLine = if (isTrial) stringResource(R.string.drafts_trial_tag, tag) else tag
    val category = if (isTrial) RenewalCategory.TRIAL else null
    val container = if (selected) Stitch.emeraldPill.copy(alpha = 0.30f) else Stitch.card
    val ringWidth = if (selected) 2.dp else 1.dp
    val ringColor = if (selected) Stitch.emerald else Stitch.hairline

    Column(
        modifier = modifier
            .clip(shape)
            .background(container)
            .border(ringWidth, ringColor, shape)
            .combinedClickable(
                onClick = { if (selectionMode) onToggle() },
                onLongClick = onLongPress
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (selectionMode) {
                    DraftSelectCircle(selected = selected)
                }
                ServiceMonogram(
                    name = name,
                    category = category,
                    size = 40.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = name,
                        style = RenewalTheme.typography.rowTitle,
                        color = Stitch.ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = tagLine,
                        style = RenewalTheme.typography.rowMetaBadge,
                        color = Stitch.slate,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = amount,
                    style = RenewalTheme.typography.rowAmount,
                    color = Stitch.ink,
                    maxLines = 1
                )
                Text(
                    text = stringResource(R.string.rec_monthly),
                    style = RenewalTheme.typography.compactCardMeta,
                    color = Stitch.slate,
                    maxLines = 1
                )
            }
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Stitch.track)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                DraftActionPill(
                    label = stringResource(R.string.drafts_use_action),
                    icon = Ms.EditNote,
                    container = Stitch.emeraldPill,
                    content = Stitch.emeraldInk,
                    onClick = onUse,
                    horizontalPadding = 12.dp,
                    verticalPadding = 6.dp,
                    iconSize = 15.dp,
                    iconGap = 5.dp,
                    textWeight = FontWeight.SemiBold
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    DraftActionPill(
                        label = stringResource(R.string.drafts_copy_action),
                        icon = Ms.ContentCopy,
                        container = Stitch.canvas,
                        content = Stitch.ink,
                        onClick = onCopy,
                        horizontalPadding = 9.dp,
                        verticalPadding = 6.dp,
                        iconSize = 14.dp,
                        iconGap = 4.dp,
                        textWeight = FontWeight.SemiBold
                    )
                    DraftActionPill(
                        label = stringResource(R.string.drafts_delete_action),
                        icon = Ms.Delete,
                        container = Stitch.crimsonPill,
                        content = Stitch.crimsonInk,
                        onClick = onDelete,
                        horizontalPadding = 9.dp,
                        verticalPadding = 6.dp,
                        iconSize = 14.dp,
                        iconGap = 4.dp,
                        textWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun DraftSelectCircle(
    selected: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(if (selected) Stitch.emeraldSolid else Stitch.card)
            .then(
                if (selected) {
                    Modifier
                } else {
                    Modifier.border(2.dp, Stitch.slate.copy(alpha = 0.40f), CircleShape)
                }
            )
            .semantics { this.selected = selected },
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Icon(
                imageVector = Ms.Check,
                contentDescription = null,
                tint = Stitch.onEmeraldSolid,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
private fun DraftActionPill(
    label: String,
    icon: ImageVector,
    container: Color,
    content: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 10.dp,
    verticalPadding: Dp = 6.dp,
    iconSize: Dp = 14.dp,
    iconGap: Dp = 4.dp,
    textWeight: FontWeight = FontWeight.SemiBold
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(container)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(iconGap)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(iconSize)
        )
        Text(
            text = label,
            style = RenewalTheme.typography.pillText.copy(fontWeight = textWeight),
            color = content,
            maxLines = 1,
            softWrap = false,
            autoSize = AutoSizePresets.pill
        )
    }
}

@Composable
private fun DeleteDraftsOverlay(
    targets: List<DetectedDraft>,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val cardShape = RenewalTheme.shapes.shape
    val multiple = targets.size > 1
    val firstName = targets.firstOrNull()?.let { draftDisplayName(it) }
        ?: stringResource(R.string.drafts_untitled)
    val title = if (multiple) {
        pluralStringResource(R.plurals.drafts_delete_title, targets.size, targets.size)
    } else {
        stringResource(R.string.drafts_delete_single_title, firstName)
    }
    val subtitle = if (multiple) {
        stringResource(R.string.drafts_delete_multiple_subtitle)
    } else {
        stringResource(R.string.drafts_delete_single_subtitle)
    }
    val perMonthSuffix = stringResource(R.string.stats_per_month_short)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Stitch.scrim)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 356.dp)
                .shadow(
                    elevation = 24.dp,
                    shape = cardShape,
                    ambientColor = Stitch.obsidianCore.copy(alpha = 0.28f),
                    spotColor = Stitch.obsidianCore.copy(alpha = 0.28f)
                )
                .clip(cardShape)
                .background(Stitch.card)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Stitch.crimsonPill),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Ms.DeleteOutline,
                        contentDescription = null,
                        tint = Stitch.crimsonInk,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = title,
                        style = RenewalTheme.typography.modalTitle,
                        color = Stitch.ink
                    )
                    Text(
                        text = subtitle,
                        style = RenewalTheme.typography.rowSubtitle,
                        color = Stitch.slate
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 140.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Stitch.canvas)
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                targets.forEach { draft ->
                    val name = draftDisplayName(draft)
                    val amount = draftAmount(draft)
                    val category = if (isTrialDraft(draft)) RenewalCategory.TRIAL else null
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ServiceMonogram(
                                name = name,
                                category = category,
                                size = 28.dp
                            )
                            Text(
                                text = name,
                                style = RenewalTheme.typography.rowSubtitle.copy(fontWeight = FontWeight.SemiBold),
                                color = Stitch.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = amount + perMonthSuffix,
                            style = RenewalTheme.typography.rowMetaBadge.copy(fontWeight = FontWeight.SemiBold),
                            color = Stitch.slate,
                            maxLines = 1
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(Stitch.canvas)
                        .clickable(role = Role.Button, onClick = onDismiss)
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.drafts_keep_action),
                        style = RenewalTheme.typography.buttonLabel,
                        color = Stitch.ink,
                        maxLines = 1
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(Stitch.crimsonSolid)
                        .clickable(role = Role.Button, onClick = onConfirm)
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.drafts_delete_action),
                        style = RenewalTheme.typography.buttonLabel,
                        color = Stitch.onCrimsonSolid,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Draft model -> mock presentation mapping
// ---------------------------------------------------------------------------

@Composable
private fun draftDisplayName(draft: DetectedDraft): String =
    draft.parsedName?.takeIf { it.isNotBlank() }
        ?: draft.title.trim().ifBlank { stringResource(R.string.drafts_untitled) }

private fun draftAmount(draft: DetectedDraft): String {
    val currency = draft.parsedCurrencyCode ?: MoneyUtils.defaultCurrencyCode()
    return MoneyUtils.format(draft.parsedCostMinor ?: 0L, currency)
}

/** Templates have no notification source package (mirrors the mock's `kind: 'template'`). */
private fun isTemplateDraft(draft: DetectedDraft): Boolean = draft.sourcePackage.isBlank()

private fun isTrialDraft(draft: DetectedDraft): Boolean {
    val combined = draft.title + " " + draft.text + " " + (draft.parsedName ?: "")
    return combined.contains("trial", ignoreCase = true)
}

@Composable
private fun draftTag(draft: DetectedDraft, nowMs: Long): String =
    if (isTemplateDraft(draft)) {
        stringResource(R.string.drafts_saved_template_tag)
    } else {
        autoSavedTag(draft.createdAtEpochMs, nowMs)
    }

@Composable
private fun autoSavedTag(createdAtMs: Long, nowMs: Long): String {
    val elapsedMs = (nowMs - createdAtMs).coerceAtLeast(0L)
    val minutes = (elapsedMs / 60_000L).coerceAtLeast(1L)
    return when {
        minutes < 60L -> stringResource(R.string.drafts_auto_saved_mins, minutes.toInt())
        minutes < 60L * 24L -> stringResource(R.string.drafts_auto_saved_hours, (minutes / 60L).toInt())
        else -> stringResource(R.string.drafts_auto_saved_days, (minutes / (60L * 24L)).toInt())
    }
}

/** Duplicate follows the mock's Copy: "<name> (Copy)", template kind, newest first. */
private fun duplicateDraft(draft: DetectedDraft, copyName: String): DetectedDraft = draft.copy(
    id = 0L,
    sourcePackage = "",
    parsedName = copyName,
    createdAtEpochMs = System.currentTimeMillis(),
    status = "pending"
)
