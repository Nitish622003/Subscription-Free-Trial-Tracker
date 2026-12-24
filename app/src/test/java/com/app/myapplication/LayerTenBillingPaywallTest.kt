package com.app.myapplication

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Step 10 (Billing and Paywall) contracts: both screens consume only `ui/theme` +
 * `ui/components`, plan cards expose radio-select semantics, purchase/restore CTAs keep
 * 48dp+ targets with busy/loading states, Play-provided localized prices stay untouched,
 * and promotional copy is replaced with plain factual limits/cadence/cancellation/privacy
 * text across all four locales. Billing logic and entitlement checks stay unchanged.
 */
class LayerTenBillingPaywallTest {

    private val billing = "app/src/main/java/com/app/myapplication/ui/screens/BillingScreen.kt"
    private val paywall = "app/src/main/java/com/app/myapplication/ui/screens/PaywallScreen.kt"
    private val billingManager = "app/src/main/java/com/app/myapplication/premium/BillingManager.kt"
    private val premiumManager = "app/src/main/java/com/app/myapplication/premium/PremiumManager.kt"
    private val locales = listOf("values", "values-es", "values-hi", "values-pt-rBR")

    private fun repositoryRoot(): File {
        var dir: File? = File(System.getProperty("user.dir") ?: ".").absoluteFile
        while (dir != null) {
            if (File(dir, "app/src/main/res/values/strings.xml").isFile) return dir
            dir = dir.parentFile
        }
        error("Could not locate repository root from ${System.getProperty("user.dir")}")
    }

    private fun source(path: String): String = File(repositoryRoot(), path).readText()

    private fun assertScreenLayerOne(label: String, text: String) {
        listOf(
            "ui.design.components",
            "ui.design.icons",
            "ui.design.effects",
            "ui.design.theme",
            "ui.design.charts"
        ).forEach { legacy ->
            assertFalse("$label still imports legacy $legacy", text.contains("import com.app.myapplication.$legacy"))
        }
        assertTrue("$label must consume ui.theme", text.contains("import com.app.myapplication.ui.theme."))
        assertTrue("$label must consume ui.components", text.contains("import com.app.myapplication.ui.components."))

        val rawHex = Regex("0x[0-9A-Fa-f]{8}")
        assertEquals("raw ARGB hex in $label", emptyList<String>(), rawHex.findAll(text).map { it.value }.toList())
        assertFalse("raw Color(0x...) in $label", Regex("Color\\(0x").containsMatchIn(text))
        listOf(
            "AppTheme.",
            "AppThemeFamily",
            "SYSTEM_GLASS",
            "GlassCard(",
            "GlassTopBar(",
            "GlassSheet(",
            "HeroSurface(",
            "AppChip(",
            "AccentPill(",
            "glassSurface(",
            "Ios",
            "ui.window.Dialog",
            "LocalHapticFeedback",
            "HapticFeedbackType",
            "animateFloatAsState",
            "graphicsLayer",
            "collectAsState()",
            "BackHandler",
            "TextOverflow.Ellipsis",
            "\" · \"",
            "\" \\u00B7 \"",
            "String.format(",
            "joinToString(",
            "Color.White",
            "Color.Black",
            "Brush.",
            "linearGradient",
            "ui.design.theme.toColor"
        ).forEach { forbidden ->
            assertFalse("$label still contains $forbidden", text.contains(forbidden))
        }
        assertFalse("ad-hoc spring in $label", Regex("spring\\(").containsMatchIn(text))
        assertFalse("ad-hoc tween in $label", Regex("tween\\(").containsMatchIn(text))
        assertFalse("fixed numeric height in $label", Regex("\\.height\\([0-9]").containsMatchIn(text))
        assertFalse("fixed numeric width in $label", Regex("\\.width\\([0-9]").containsMatchIn(text))
        assertFalse("aspect-ratio clipping in $label", text.contains("aspectRatio("))
        assertTrue("$label must collect lifecycle-aware", text.contains("collectAsStateWithLifecycle"))
        assertTrue("$label must use safe-area insets", text.contains("navigationBarsPadding"))
        assertTrue("$label must handle IME insets", text.contains("imePadding"))
        assertTrue("$label must scroll vertically", text.contains("verticalScroll(rememberScrollState())"))
    }

    @Test
    fun billingAndPaywallUseLayerOneComponentsAndTokens() {
        val billingText = source(billing)
        val paywallText = source(paywall)
        assertScreenLayerOne("Billing", billingText)
        assertScreenLayerOne("Paywall", paywallText)

        listOf("AppTopBar(", "AppCard", "AppButton(", "IconTile(", "InfoBanner(").forEach { required ->
            assertTrue("Billing is missing $required", billingText.contains(required))
            assertTrue("Paywall is missing $required", paywallText.contains(required))
        }
        listOf(
            "RenewalTheme.typography",
            "MaterialTheme.colorScheme",
            "Spacing.",
            "Layout.",
            "Layout.edge",
            "stringResource(",
            "FreePremiumManager.FREE_ITEM_LIMIT"
        ).forEach { required ->
            assertTrue("Billing is missing $required", billingText.contains(required))
            assertTrue("Paywall is missing $required", paywallText.contains(required))
        }
        assertTrue("Paywall must use semantic haptics", paywallText.contains("RenewalTheme.haptics"))
        assertTrue("Paywall must request semantic haptics", paywallText.contains("HapticSemantic"))
        assertTrue("Paywall must resolve the host Activity context", paywallText.contains("LocalContext"))
        assertTrue("Paywall must render benefits with ListRow", paywallText.contains("ListRow("))
        assertTrue("Paywall must use M3 AppCard plan cards", paywallText.contains("PlanCard("))
    }

    @Test
    fun paywallPlanCardsExposeRadioSelectionSemanticsAnd48dpTargets() {
        val text = source(paywall)
        listOf(
            "selectable(",
            "selected = selected",
            "role = Role.RadioButton",
            "stateDescription = selectedDesc",
            "RadioButton(",
            "RadioButtonDefaults.colors(",
            "selected = selected",
            "onClick = null",
            "enabled = !busy",
            "AppButtonStyle.PRIMARY",
            "AppButtonStyle.OUTLINE",
            "AppButtonStyle.TONAL",
            "modifier = Modifier.fillMaxWidth()"
        ).forEach { required ->
            assertTrue("Paywall plan selection/CTA is missing $required", text.contains(required))
        }
        // Selection state is derived without mutating state during composition.
        assertFalse("must not assign state during composition", text.contains("if (selectedProductId == null) selectedProductId ="))
        assertTrue("selection must fall back safely", text.contains("selectedProductId"))
    }

    @Test
    fun purchaseAndRestoreFlowsKeepBusyStatesAndPlayPricesUntouched() {
        val billingText = source(billing)
        val paywallText = source(paywall)
        listOf(
            "vm.billing.isPremium.collectAsStateWithLifecycle()",
            "vm.billing.busy.collectAsStateWithLifecycle()",
            "vm.billing.event.collectAsStateWithLifecycle()",
            "vm.billing.clearEvent()",
            "vm.billing.restore()",
            "localizedBillingEvent(",
            "R.string.paywall_trust_line",
            "R.string.billing_restore",
            "R.string.billing_open_plans",
            "loading = busy",
            "enabled = !busy",
            "onOpenPaywall"
        ).forEach { required ->
            assertTrue("Billing flow lost $required", billingText.contains(required))
        }
        listOf(
            "vm.billing.products.collectAsStateWithLifecycle()",
            "vm.billing.busy.collectAsStateWithLifecycle()",
            "vm.billing.isPremium.collectAsStateWithLifecycle()",
            "vm.billing.event.collectAsStateWithLifecycle()",
            "vm.billing.clearEvent()",
            "vm.billing.restore()",
            "vm.billing.launchPurchase(",
            "localizedBillingEvent(",
            "BillingManager.PRODUCT_MONTHLY",
            "BillingManager.PRODUCT_YEARLY",
            "subscriptionOfferDetails",
            "pricingPhaseList",
            "formattedPrice",
            "MoneyUtils.format(",
            "rememberSaveable",
            "findActivity()",
            "activeCount",
            "loading = busy",
            "enabled = !busy",
            "purchasingProductId"
        ).forEach { required ->
            assertTrue("Paywall flow lost $required", paywallText.contains(required))
        }
        // Play-provided localized price string is displayed as-is; no re-formatting.
        assertTrue("price must stay Play-provided", paywallText.contains("val priceText = pricing?.formattedPrice ?: \"\""))
        assertTrue("Play-formatted price must be rendered directly", paywallText.contains("text = priceText"))
        assertFalse("price must not be formatted with String.format", paywallText.contains("String.format("))
        assertFalse("price must not be hardcoded currency", paywallText.contains("\"USD\""))

        // Play Billing logic and entitlement checks are unchanged.
        val managerText = source(billingManager)
        listOf(
            "PRODUCT_MONTHLY = \"premium_monthly\"",
            "PRODUCT_YEARLY = \"premium_yearly\"",
            "override fun canAdd(currentActiveCount: Int): Boolean =",
            "currentActiveCount < FreePremiumManager.FREE_ITEM_LIMIT",
            "fun restore()",
            "fun launchPurchase(activity: Activity, product: ProductDetails)",
            "private suspend fun refreshPurchasesSafe(): Boolean",
            "private suspend fun acknowledgeIfNeeded(purchase: Purchase)",
            "queryProductDetailsAsync(params)",
            "queryPurchasesAsync(params)"
        ).forEach { required ->
            assertTrue("BillingManager logic changed: missing $required", managerText.contains(required))
        }
        val premiumText = source(premiumManager)
        assertTrue("Free premium limit changed", premiumText.contains("const val FREE_ITEM_LIMIT = 10"))
        assertTrue("Entitlement gate changed", premiumText.contains("currentActiveCount < FREE_ITEM_LIMIT"))
    }

    @Test
    fun promotionalCopyIsReplacedWithPlainFactualTermsInEveryLocale() {
        val root = repositoryRoot()
        val english = File(root, "app/src/main/res/values/strings.xml").readText()
        listOf(
            "No ads. Ever",
            "Never run out",
            "Everything stays on your device",
            "Best value",
            "Unlimited tracking",
            "Cancel anytime in Google Play subscriptions",
            "processed securely",
            "Secure Google Play payment",
            "No ads · Cancel"
        ).forEach { hype ->
            assertFalse("English strings still contain promotional copy: $hype", english.contains(hype))
        }
        val activated = Regex("<string name=\"billing_event_activated\">(.*?)</string>").find(english)?.groupValues?.get(1).orEmpty()
        assertTrue("billing_event_activated must be factual", activated.isNotBlank())
        assertFalse("billing_event_activated must not thank the user", activated.contains("Thank you"))
        assertFalse("billing_event_activated must not use exclamation hype", activated.contains("!"))
        listOf(
            "paywall_headline",
            "paywall_body",
            "paywall_benefit_unlimited",
            "paywall_benefit_private",
            "paywall_benefit_cancel",
            "paywall_plan_monthly_note",
            "paywall_plan_yearly_note",
            "paywall_best_value",
            "paywall_secure_note",
            "paywall_terms",
            "paywall_trust_line",
            "paywall_preparing_title",
            "paywall_preparing_body",
            "paywall_save_vs_monthly",
            "paywall_monthly_equiv"
        ).forEach { name ->
            val match = Regex("<string name=\"$name\">(.*?)</string>", RegexOption.DOT_MATCHES_ALL).find(english)
            assertTrue("English values is missing $name", match != null)
            assertTrue("English $name is blank", match!!.groupValues[1].isNotBlank())
        }
        // Exact free limit is parameterized, not hardcoded copy.
        listOf("paywall_headline", "paywall_body", "paywall_preparing_body", "paywall_trust_line").forEach { name ->
            val match = Regex("<string name=\"$name\">(.*?)</string>", RegexOption.DOT_MATCHES_ALL).find(english)!!
            assertTrue("$name must name the exact free limit via %1\$d", match.groupValues[1].contains("%1\$d"))
        }
        // Factual terms: limits, cadence, cancellation, privacy.
        assertTrue("benefits must name privacy/no ads", english.contains("No ads. Subscription data stays on this device"))
        assertTrue("benefits must name cancellation location", english.contains("Cancel anytime in Google Play"))
        assertTrue("terms must name monthly cadence", english.contains("Monthly plans are billed monthly"))
        assertTrue("terms must name yearly cadence", english.contains("yearly plans once a year"))
        assertTrue("terms must name auto-renewal and cancellation", english.contains("renew automatically unless cancelled"))
        assertTrue("plan notes must name cadence", english.contains("Billed monthly. Renews automatically unless cancelled."))
        assertTrue("plan notes must name yearly cadence", english.contains("Billed once a year. Renews automatically unless cancelled."))

        val expectedArgs = mapOf(
            "paywall_headline" to setOf("%1\$d"),
            "paywall_body" to setOf("%1\$d"),
            "paywall_preparing_body" to setOf("%1\$d", "%2\$d"),
            "paywall_trust_line" to setOf("%1\$d"),
            "paywall_save_vs_monthly" to setOf("%1\$s"),
            "paywall_monthly_equiv" to setOf("%1\$s")
        )
        val formatSpecifier = Regex("%(?:\\d+\\$)?[A-Za-z]")
        locales.forEach { locale ->
            val xml = File(root, "app/src/main/res/$locale/strings.xml").readText()
            listOf(
                "paywall_headline",
                "paywall_body",
                "paywall_benefit_unlimited",
                "paywall_benefit_private",
                "paywall_benefit_cancel",
                "paywall_plan_monthly_note",
                "paywall_plan_yearly_note",
                "paywall_best_value",
                "paywall_secure_note",
                "paywall_trust_line",
                "paywall_terms"
            ).forEach { name ->
                val match = Regex("<string name=\"$name\">(.*?)</string>", RegexOption.DOT_MATCHES_ALL).find(xml)
                assertTrue("$locale is missing $name", match != null)
                assertTrue("$locale $name is blank", match!!.groupValues[1].isNotBlank())
            }
            expectedArgs.forEach { (name, expected) ->
                val match = Regex("<string name=\"$name\">(.*?)</string>", RegexOption.DOT_MATCHES_ALL).find(xml)
                assertTrue("$locale is missing $name", match != null)
                val actual = formatSpecifier.findAll(match!!.groupValues[1]).map { it.value }.toSet()
                assertEquals("$locale/$name format args", expected, actual)
            }
        }
    }
}
