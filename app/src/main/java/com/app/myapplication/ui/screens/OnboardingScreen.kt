package com.app.myapplication.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.myapplication.R
import com.app.myapplication.ui.components.Ms
import com.app.myapplication.ui.components.Stitch
import com.app.myapplication.ui.components.StitchBasicField
import com.app.myapplication.ui.components.StitchButton
import com.app.myapplication.ui.components.StitchButtonKind
import com.app.myapplication.ui.components.StitchDialog
import com.app.myapplication.ui.components.StitchPill
import com.app.myapplication.ui.theme.StitchType

/** Ledger defaults chosen in the mock "Set up your ledger" onboarding card. */
data class LedgerDefaults(
    val displayName: String,
    val currencyCode: String,
    val monthlyBudgetMinor: Long,
    val leadDays: Int,
    val biometricLock: Boolean
)

/**
 * Stitch mock `OnboardingCard`: a 376dp white squircle dialog with display name,
 * 4-chip currency grid, 4-chip budget cap grid, 3-chip alert grid, biometric
 * checkbox and Skip / Save & continue pills.
 */
@Composable
fun OnboardingCard(
    initialName: String = "Nitish Rao",
    onDismiss: () -> Unit,
    onSave: (LedgerDefaults) -> Unit
) {
    var name by rememberSaveable { mutableStateOf(initialName.ifBlank { "Nitish Rao" }) }
    var currency by rememberSaveable { mutableStateOf("USD") }
    var budget by rememberSaveable { mutableStateOf("60") }
    var alert by rememberSaveable { mutableStateOf("2d") }
    var biometric by rememberSaveable { mutableStateOf(true) }

    StitchDialog(onDismiss = onDismiss, maxWidth = 376.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.onb_title),
                        style = StitchType.display(
                            size = 17.sp,
                            weight = FontWeight.SemiBold,
                            lineHeight = 22.sp,
                            tracking = (-0.2).sp
                        ),
                        color = Stitch.ink,
                        maxLines = 2
                    )
                    StitchPill(
                        text = stringResource(R.string.onb_quick_setup),
                        container = Stitch.emeraldPill,
                        content = Stitch.emeraldInk,
                        textSize = 10.5.sp,
                        weight = FontWeight.SemiBold,
                        horizontalPadding = 8.dp,
                        verticalPadding = 2.dp
                    )
                }
                Spacer(Modifier.size(2.dp))
                Text(
                    text = stringResource(R.string.onb_subtitle),
                    style = StitchType.sans(12.sp, FontWeight.Normal, lineHeight = 17.sp),
                    color = Stitch.slate
                )
            }
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Stitch.canvas)
                    .clickable(role = Role.Button, onClick = onDismiss),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Ms.Close,
                    contentDescription = stringResource(R.string.close_label),
                    tint = Stitch.slate,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Stitch.canvas)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.onb_display_name),
                style = StitchType.sans(12.5.sp, FontWeight.SemiBold, lineHeight = 17.sp),
                color = Stitch.ink,
                maxLines = 1
            )
            StitchBasicField(
                value = name,
                onValueChange = { name = it },
                modifier = Modifier.weight(1f),
                placeholder = "Nitish Rao",
                style = StitchType.sans(13.sp, FontWeight.Medium, lineHeight = 17.sp).copy(textAlign = TextAlign.End)
            )
        }

        OnboardingChoiceGroup(
            label = stringResource(R.string.onb_currency),
            options = listOf(
                "USD" to "USD $",
                "INR" to "INR ₹",
                "EUR" to "EUR €",
                "GBP" to "GBP £"
            ),
            selected = currency,
            columns = 4,
            onSelect = { currency = it }
        )

        OnboardingChoiceGroup(
            label = stringResource(R.string.onb_budget_cap),
            options = listOf(
                "40" to stringResource(R.string.onb_budget_40),
                "60" to stringResource(R.string.onb_budget_60),
                "100" to stringResource(R.string.onb_budget_100),
                "none" to stringResource(R.string.onb_no_cap)
            ),
            selected = budget,
            columns = 4,
            onSelect = { budget = it }
        )

        OnboardingChoiceGroup(
            label = stringResource(R.string.onb_alert),
            options = listOf(
                "24h" to stringResource(R.string.onb_alert_24h),
                "2d" to stringResource(R.string.onb_alert_2d),
                "1w" to stringResource(R.string.onb_alert_1w)
            ),
            selected = alert,
            columns = 3,
            onSelect = { alert = it }
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Stitch.canvas)
                .clickable(role = Role.Checkbox) { biometric = !biometric }
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Ms.Fingerprint,
                    contentDescription = null,
                    tint = Stitch.emeraldInk,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.onb_biometric_lock),
                    style = StitchType.sans(12.5.sp, FontWeight.SemiBold, lineHeight = 17.sp),
                    color = Stitch.ink,
                    maxLines = 2
                )
            }
            val boxShape = RoundedCornerShape(5.dp)
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(boxShape)
                    .background(if (biometric) Stitch.emeraldSolid else Stitch.card)
                    .then(
                        if (biometric) Modifier else Modifier.border(1.dp, Stitch.slate.copy(alpha = 0.35f), boxShape)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (biometric) {
                    Icon(
                        imageVector = Ms.Check,
                        contentDescription = null,
                        tint = Stitch.onEmeraldSolid,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Stitch.canvas)
                    .clickable(role = Role.Button, onClick = onDismiss)
                    .padding(horizontal = 16.dp, vertical = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.onb_skip),
                    style = StitchType.sans(13.sp, FontWeight.SemiBold, lineHeight = 17.sp),
                    color = Stitch.ink,
                    maxLines = 1
                )
            }
            StitchButton(
                label = stringResource(R.string.onb_save_continue),
                onClick = {
                    val budgetMinor = when (budget) {
                        "40" -> 4_000L
                        "60" -> 6_000L
                        "100" -> 10_000L
                        else -> 0L
                    }
                    val leadDays = when (alert) {
                        "24h" -> 1
                        "1w" -> 7
                        else -> 2
                    }
                    onSave(
                        LedgerDefaults(
                            displayName = name.trim().ifBlank { "Nitish Rao" },
                            currencyCode = currency,
                            monthlyBudgetMinor = budgetMinor,
                            leadDays = leadDays,
                            biometricLock = biometric
                        )
                    )
                },
                modifier = Modifier.weight(1f),
                kind = StitchButtonKind.EMERALD_INK,
                textSize = 13.sp,
                height = 40.dp,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
private fun OnboardingChoiceGroup(
    label: String,
    options: List<Pair<String, String>>,
    selected: String,
    columns: Int,
    onSelect: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label.uppercase(),
            style = StitchType.sans(
                size = 11.sp,
                weight = FontWeight.SemiBold,
                lineHeight = 14.sp,
                tracking = 1.0.sp
            ),
            color = Stitch.slate,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            options.chunked(columns).forEach { rowOptions ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rowOptions.forEach { (value, text) ->
                        val active = value == selected
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) Stitch.obsidian else Stitch.canvas)
                                .clickable(role = Role.RadioButton) { onSelect(value) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = text,
                                style = StitchType.sans(
                                    size = 12.sp,
                                    weight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                    lineHeight = 16.sp,
                                    tabular = true
                                ),
                                color = if (active) Stitch.card else Stitch.ink,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
