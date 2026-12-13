package com.app.myapplication.domain

/** How often a renewal repeats. ONE_TIME is used for free-trial ends and one-off expiry dates. */
enum class Recurrence(val label: String) {
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly"),
    CUSTOM_DAYS("Every X days"),
    ONE_TIME("One-time")
}

/** What kind of date an item tracks. Drives copy, icons and default templates. */
enum class RenewalCategory(val label: String) {
    SUBSCRIPTION("Subscription"),
    TRIAL("Free trial"),
    WARRANTY("Warranty"),
    INSURANCE("Insurance"),
    OTHER("Other renewal")
}
