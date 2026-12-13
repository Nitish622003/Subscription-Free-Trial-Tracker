package com.app.myapplication.premium

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** Free-tier gate. [FREE_ITEM_LIMIT] is tunable; -1 means unlimited (disabled in dev builds if changed). */
interface PremiumManager {
    val isPremium: Flow<Boolean>
    fun canAdd(currentActiveCount: Int): Boolean
}

/** Default v1 impl: no billing yet, so premium is always false and the free limit applies. */
class FreePremiumManager : PremiumManager {
    override val isPremium: Flow<Boolean> = MutableStateFlow(false)
    override fun canAdd(currentActiveCount: Int): Boolean = currentActiveCount < FREE_ITEM_LIMIT
    companion object { const val FREE_ITEM_LIMIT = 10 }
}