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
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.app.myapplication.R
import com.app.myapplication.data.DetectedDraft
import com.app.myapplication.domain.MoneyUtils
import com.app.myapplication.ui.AppViewModel
import com.app.myapplication.ui.components.CircleIconButton
import com.app.myapplication.ui.components.Monogram
import com.app.myapplication.ui.components.Ms
import com.app.myapplication.ui.components.SkeletonList
import com.app.myapplication.ui.components.Stitch
import com.app.myapplication.ui.components.StitchPill
import com.app.myapplication.ui.components.SurfaceCard
import com.app.myapplication.ui.components.rowShape
import com.app.myapplication.ui.theme.RenewalTheme
import com.app.myapplication.ui.theme.StitchType
import kotlinx.coroutines.launch

private enum class DraftFilter { ALL, AUTO_SAVED, TEMPLATES }

// Mock copy from screens/home-expressive/RenewalsFlagshipDrafts.html that has no string resource.
private const val TrialTagPrefix = "Free trial \u00B7 "
private const val SavedTemplateTag = "Saved template"
private const val AutoSavedPrefix = "Auto-saved "
private const val UntitledDraftName = "Untitled draft"
private const val ZeroAmount = "\$0.00"
private const val CycleMonthly = "Monthly"
private const val UseDraftLabel = "Use draft"
private const val CopyLabel = "Copy"
private const val DraftCopySuffix = " (Copy)"
private const val PerMonthSuffix = "/mo"
private const val DeleteSingleSubtitle = "You can't undo this once it's gone."
private const val DeleteMultipleSubtitle = "You can't undo this once they're gone."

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
                                        val copy = duplicateDraft(draft)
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
                style = StitchType.display(
                    size = 22.sp,
                    weight = FontWeight.Bold,
                    lineHeight = 28.sp,
                    tracking = (-0.3).sp
                ),
                color = Stitch.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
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
                .shadow(
                    elevation = 8.dp,
                    shape = CircleShape,
                    ambientColor = Stitch.emeraldInk.copy(alpha = 0.28f),
                    spotColor = Stitch.emeraldInk.copy(alpha = 0.28f)
                )
                .clip(CircleShape)
                .background(Stitch.emeraldInk)
                .clickable(role = Role.Button, onClick = onCreateDraft)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Ms.Add,
                contentDescription = null,
                tint = Stitch.white,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = stringResource(R.string.drafts_create_action),
                style = StitchType.sans(13.sp, FontWeight.Bold, lineHeight = 17.sp),
                color = Stitch.white,
                maxLines = 1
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
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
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
            .shadow(1.dp, shape, ambientColor = Stitch.shadowTint, spotColor = Stitch.shadowTint)
            .clip(shape)
            .background(Stitch.card)
            .border(1.dp, Stitch.hairline, shape)
    }
    Text(
        text = label,
        style = StitchType.sans(
            size = 12.sp,
            weight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            lineHeight = 16.sp
        ),
        color = if (selected) Stitch.card else Stitch.ink,
        maxLines = 1,
        modifier = modifier
            .then(surface)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 12.dp, vertical = 6.dp)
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
            .shadow(1.dp, shape, ambientColor = Stitch.shadowTint, spotColor = Stitch.shadowTint)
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
            style = StitchType.sans(12.sp, FontWeight.SemiBold, lineHeight = 16.sp),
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
                style = StitchType.display(13.sp, FontWeight.Bold, lineHeight = 17.sp, tabular = true),
                color = Stitch.card,
                maxLines = 1
            )
            Text(
                text = stringResource(R.string.bulk_select_all),
                style = StitchType.sans(12.sp, FontWeight.SemiBold, lineHeight = 16.sp),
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
                    style = StitchType.sans(12.sp, FontWeight.SemiBold, lineHeight = 16.sp),
                    color = Stitch.card,
                    maxLines = 1
                )
            }
            Row(
                modifier = Modifier
                    .alpha(if (deleteEnabled) 1f else 0.40f)
                    .clip(CircleShape)
                    .background(Stitch.crimson)
                    .clickable(enabled = deleteEnabled, role = Role.Button, onClick = onDelete)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Ms.Delete,
                    contentDescription = null,
                    tint = Stitch.card,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = stringResource(R.string.drafts_delete_action),
                    style = StitchType.sans(12.sp, FontWeight.Bold, lineHeight = 16.sp),
                    color = Stitch.card,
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
                    style = StitchType.display(16.sp, FontWeight.Bold, lineHeight = 21.sp),
                    color = Stitch.ink,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.drafts_empty_saved_body),
                    style = StitchType.sans(13.sp, FontWeight.Normal, lineHeight = 18.sp),
                    color = Stitch.slate,
                    textAlign = TextAlign.Center
                )
            }
            Row(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .clip(CircleShape)
                    .background(Stitch.emeraldInk)
                    .clickable(role = Role.Button, onClick = onCreateDraft)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Ms.Add,
                    contentDescription = null,
                    tint = Stitch.white,
                    modifier = Modifier.size(17.dp)
                )
                Text(
                    text = stringResource(R.string.drafts_create_action),
                    style = StitchType.sans(13.sp, FontWeight.Bold, lineHeight = 17.sp),
                    color = Stitch.white,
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
    val tagLine = if (isTrialDraft(draft)) TrialTagPrefix + tag else tag
    val container = if (selected) Stitch.emeraldPill.copy(alpha = 0.30f) else Stitch.card
    val ringWidth = if (selected) 2.dp else 1.dp
    val ringColor = if (selected) Stitch.emerald else Stitch.hairline

    Column(
        modifier = modifier
            .shadow(1.dp, shape, ambientColor = Stitch.shadowTint, spotColor = Stitch.shadowTint)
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
                Monogram(
                    text = draftInitial(name),
                    size = 40.dp,
                    container = Stitch.obsidian,
                    content = Stitch.card,
                    radius = 12.dp,
                    textSize = 15.sp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = name,
                        style = StitchType.display(
                            size = 15.sp,
                            weight = FontWeight.Bold,
                            lineHeight = 20.sp,
                            tracking = (-0.1).sp
                        ),
                        color = Stitch.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = tagLine,
                        style = StitchType.sans(12.sp, FontWeight.Normal, lineHeight = 16.sp),
                        color = Stitch.slate,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = amount,
                    style = StitchType.display(15.sp, FontWeight.Bold, lineHeight = 20.sp, tabular = true),
                    color = Stitch.ink,
                    maxLines = 1
                )
                Text(
                    text = CycleMonthly,
                    style = StitchType.sans(11.sp, FontWeight.Medium, lineHeight = 14.sp),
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
                    label = UseDraftLabel,
                    icon = Ms.EditNote,
                    container = Stitch.emeraldPill,
                    content = Stitch.emeraldInk,
                    onClick = onUse,
                    horizontalPadding = 14.dp,
                    verticalPadding = 6.dp,
                    iconSize = 15.dp,
                    iconGap = 6.dp,
                    textWeight = FontWeight.Bold
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DraftActionPill(
                        label = CopyLabel,
                        icon = Ms.ContentCopy,
                        container = Stitch.canvas,
                        content = Stitch.ink,
                        onClick = onCopy,
                        horizontalPadding = 10.dp,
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
                        horizontalPadding = 10.dp,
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
            .background(if (selected) Stitch.emeraldInk else Stitch.card)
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
                tint = Stitch.card,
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
            style = StitchType.sans(12.sp, textWeight, lineHeight = 16.sp),
            color = content,
            maxLines = 1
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
    val firstName = targets.firstOrNull()?.let(::draftDisplayName) ?: UntitledDraftName
    val title = if (multiple) "Delete ${targets.size} drafts?" else "Delete \"$firstName\"?"
    val subtitle = if (multiple) DeleteMultipleSubtitle else DeleteSingleSubtitle

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Stitch.ink.copy(alpha = 0.45f))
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
                    ambientColor = Stitch.ink.copy(alpha = 0.28f),
                    spotColor = Stitch.ink.copy(alpha = 0.28f)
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
                        style = StitchType.display(
                            size = 17.sp,
                            weight = FontWeight.ExtraBold,
                            lineHeight = 23.sp,
                            tracking = (-0.2).sp
                        ),
                        color = Stitch.ink
                    )
                    Text(
                        text = subtitle,
                        style = StitchType.sans(13.sp, FontWeight.Normal, lineHeight = 18.sp),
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
                            Monogram(
                                text = draftInitial(name),
                                size = 28.dp,
                                container = Stitch.obsidian,
                                content = Stitch.card,
                                radius = 8.dp,
                                textSize = 12.sp
                            )
                            Text(
                                text = name,
                                style = StitchType.sans(13.sp, FontWeight.SemiBold, lineHeight = 18.sp),
                                color = Stitch.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = amount + PerMonthSuffix,
                            style = StitchType.sans(12.sp, FontWeight.SemiBold, lineHeight = 16.sp, tabular = true),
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
                        style = StitchType.sans(13.sp, FontWeight.SemiBold, lineHeight = 18.sp),
                        color = Stitch.ink,
                        maxLines = 1
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(Stitch.crimson)
                        .clickable(role = Role.Button, onClick = onConfirm)
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.drafts_delete_action),
                        style = StitchType.display(13.sp, FontWeight.Bold, lineHeight = 18.sp),
                        color = Stitch.card,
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

private fun draftDisplayName(draft: DetectedDraft): String =
    draft.parsedName?.takeIf { it.isNotBlank() }
        ?: draft.title.trim().ifBlank { UntitledDraftName }

private fun draftAmount(draft: DetectedDraft): String =
    draft.parsedCostMinor?.let { minor ->
        MoneyUtils.format(minor, draft.parsedCurrencyCode ?: MoneyUtils.defaultCurrencyCode())
    } ?: ZeroAmount

private fun draftInitial(name: String): String {
    val first = name.trim().firstOrNull() ?: return "D"
    return first.uppercaseChar().toString()
}

/** Templates have no notification source package (mirrors the mock's `kind: 'template'`). */
private fun isTemplateDraft(draft: DetectedDraft): Boolean = draft.sourcePackage.isBlank()

private fun isTrialDraft(draft: DetectedDraft): Boolean {
    val combined = draft.title + " " + draft.text + " " + (draft.parsedName ?: "")
    return combined.contains("trial", ignoreCase = true)
}

private fun draftTag(draft: DetectedDraft, nowMs: Long): String =
    if (isTemplateDraft(draft)) {
        SavedTemplateTag
    } else {
        autoSavedTag(draft.createdAtEpochMs, nowMs)
    }

private fun autoSavedTag(createdAtMs: Long, nowMs: Long): String {
    val elapsedMs = (nowMs - createdAtMs).coerceAtLeast(0L)
    val minutes = (elapsedMs / 60_000L).coerceAtLeast(1L)
    return when {
        minutes < 60L -> AutoSavedPrefix + minutes + "m ago"
        minutes < 60L * 24L -> AutoSavedPrefix + (minutes / 60L) + "h ago"
        else -> AutoSavedPrefix + (minutes / (60L * 24L)) + "d ago"
    }
}

/** Duplicate follows the mock's Copy: "<name> (Copy)", template kind, newest first. */
private fun duplicateDraft(draft: DetectedDraft): DetectedDraft = draft.copy(
    id = 0L,
    sourcePackage = "",
    parsedName = draftDisplayName(draft) + DraftCopySuffix,
    createdAtEpochMs = System.currentTimeMillis(),
    status = "pending"
)
