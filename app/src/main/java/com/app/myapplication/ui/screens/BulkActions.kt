package com.app.myapplication.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.app.myapplication.R
import com.app.myapplication.data.RenewalItem
import com.app.myapplication.ui.AppViewModel
import com.app.myapplication.ui.design.components.AppButton
import com.app.myapplication.ui.design.components.AppButtonStyle
import com.app.myapplication.ui.design.components.AppIconButton
import com.app.myapplication.ui.design.components.AppIconButtonStyle
import com.app.myapplication.ui.design.effects.GlassCard
import com.app.myapplication.ui.design.icons.AppIcons
import com.app.myapplication.ui.design.theme.AppTheme
import com.app.myapplication.ui.design.theme.Spacing
import com.app.myapplication.ui.design.theme.toColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

/** Selection state for long-press multi-select on Home and Calendar lists. */
@Stable
class BulkSelectionState {
    var active by mutableStateOf(false)
        private set
    var selectedIds by mutableStateOf(emptySet<Long>())
        private set

    fun start(id: Long) {
        active = true
        selectedIds = selectedIds + id
    }

    fun toggle(id: Long) {
        val next = if (id in selectedIds) selectedIds - id else selectedIds + id
        selectedIds = next
        if (next.isEmpty()) active = false
    }

    fun toggleAll(selectableIds: Set<Long>) {
        val allSelected = selectableIds.isNotEmpty() && selectableIds.all { it in selectedIds }
        selectedIds = if (allSelected) emptySet() else selectableIds
        if (selectedIds.isEmpty()) active = false
    }

    fun prune(validIds: Set<Long>) {
        if (!active) return
        val pruned = selectedIds.filter { it in validIds }.toSet()
        selectedIds = pruned
        if (pruned.isEmpty()) active = false
    }

    fun clear() {
        active = false
        selectedIds = emptySet()
    }
}

@Composable
fun rememberBulkSelectionState(): BulkSelectionState = remember { BulkSelectionState() }

/**
 * Floating multi-select action bar. Long-press a renewal on Home or Calendar to open it;
 * every bulk action routes through the same undoable ViewModel methods as single actions.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BulkSelectionBar(
    vm: AppViewModel,
    items: List<RenewalItem>,
    selectableIds: Set<Long>,
    state: BulkSelectionState,
    modifier: Modifier = Modifier
) {
    if (!state.active) return
    val tokens = AppTheme.tokens
    val haptics = LocalHapticFeedback.current
    val selectedItems = items.filter { it.id in state.selectedIds }
    val selectedCount = selectedItems.size
    val allSelected = selectableIds.isNotEmpty() && selectableIds.all { it in state.selectedIds }
    val closeLabel = stringResource(R.string.bulk_exit_selection)
    LaunchedEffect(items) { state.prune(items.map { it.id }.toSet()) }

    GlassCard(
        hazeState = null,
        modifier = modifier.fillMaxWidth(),
        shape = AppTheme.shapes.xlShape,
        elevation = 12.dp
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = pluralStringResource(R.plurals.bulk_selected_count, selectedCount, selectedCount),
                style = AppTheme.type.titleSmall,
                color = tokens.onSurface.toColor(),
                modifier = Modifier.weight(1f)
            )
            AppButton(
                label = stringResource(
                    if (allSelected) R.string.bulk_clear_selection else R.string.bulk_select_all
                ),
                onClick = { state.toggleAll(selectableIds) },
                style = AppButtonStyle.TEXT,
                compact = true
            )
            AppIconButton(
                icon = AppIcons.Close,
                contentDescription = closeLabel,
                onClick = { state.clear() },
                style = AppIconButtonStyle.GHOST
            )
        }
        Spacer(Modifier.height(Spacing.xs))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs)
        ) {
            AppButton(
                label = stringResource(R.string.mark_paid),
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    vm.markPaidMany(selectedItems)
                    state.clear()
                },
                style = AppButtonStyle.TONAL,
                enabled = selectedItems.any { it.isActive && !it.isCancelled },
                compact = true
            )
            AppButton(
                label = stringResource(R.string.pause_action),
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    vm.pauseMany(selectedItems)
                    state.clear()
                },
                style = AppButtonStyle.OUTLINE,
                enabled = selectedItems.any { it.isActive && !it.isCancelled },
                compact = true
            )
            AppButton(
                label = stringResource(R.string.cancel_label),
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    vm.cancelMany(selectedItems)
                    state.clear()
                },
                style = AppButtonStyle.OUTLINE,
                enabled = selectedItems.any { !it.isCancelled },
                compact = true
            )
            AppButton(
                label = stringResource(R.string.delete_label),
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    vm.deleteMany(selectedItems)
                    state.clear()
                },
                style = AppButtonStyle.DANGER,
                enabled = selectedItems.isNotEmpty(),
                compact = true
            )
        }
    }
}
