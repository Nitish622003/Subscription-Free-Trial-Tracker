package com.app.myapplication.data

import com.app.myapplication.domain.Recurrence
import com.app.myapplication.domain.RenewalCategory

data class Template(
    val key: String,
    val name: String,
    val category: RenewalCategory,
    val recurrence: Recurrence,
    val typicalCostMinor: Long? = null,
    val trialDays: Int? = null
)

val CURRENCIES = listOf(
    "USD","EUR","GBP","INR","JPY","AUD","CAD","CHF","CNY","SGD","HKD","NZD",
    "SEK","NOK","DKK","PLN","BRL","MXN","ZAR","AED","SAR","KRW","TRY","IDR",
    "THB","MYR","PHP","VND","NGN","KES"
)

val TEMPLATES: List<Template> = listOf(
    Template("spotify","Spotify",RenewalCategory.SUBSCRIPTION,Recurrence.MONTHLY,1199),
    Template("netflix","Netflix",RenewalCategory.SUBSCRIPTION,Recurrence.MONTHLY,1549),
    Template("youtube_premium","YouTube Premium",RenewalCategory.SUBSCRIPTION,Recurrence.MONTHLY,1399),
    Template("disney_plus","Disney+",RenewalCategory.SUBSCRIPTION,Recurrence.MONTHLY,999),
    Template("hbo_max","Max (HBO)",RenewalCategory.SUBSCRIPTION,Recurrence.MONTHLY,1699),
    Template("hulu","Hulu",RenewalCategory.SUBSCRIPTION,Recurrence.MONTHLY,799),
    Template("apple_music","Apple Music",RenewalCategory.SUBSCRIPTION,Recurrence.MONTHLY,1099),
    Template("amazon_prime","Amazon Prime",RenewalCategory.SUBSCRIPTION,Recurrence.MONTHLY,1499),
    Template("paramount_plus","Paramount+",RenewalCategory.SUBSCRIPTION,Recurrence.MONTHLY,1199),
    Template("peacock","Peacock",RenewalCategory.SUBSCRIPTION,Recurrence.MONTHLY,799),
    Template("apple_tv_plus","Apple TV+",RenewalCategory.SUBSCRIPTION,Recurrence.MONTHLY,999),
    Template("chatgpt","ChatGPT Plus",RenewalCategory.SUBSCRIPTION,Recurrence.MONTHLY,2000),
    Template("claude","Claude Pro",RenewalCategory.SUBSCRIPTION,Recurrence.MONTHLY,2000),
    Template("gemini","Google AI Pro / Gemini",RenewalCategory.SUBSCRIPTION,Recurrence.MONTHLY,1999),
    Template("microsoft365","Microsoft 365",RenewalCategory.SUBSCRIPTION,Recurrence.YEARLY,6999),
    Template("google_one","Google One",RenewalCategory.SUBSCRIPTION,Recurrence.YEARLY,1999),
    Template("icloud_plus","iCloud+",RenewalCategory.SUBSCRIPTION,Recurrence.MONTHLY,99),
    Template("dropbox","Dropbox",RenewalCategory.SUBSCRIPTION,Recurrence.YEARLY,11988),
    Template("notion","Notion",RenewalCategory.SUBSCRIPTION,Recurrence.MONTHLY,1000),
    Template("evernote","Evernote",RenewalCategory.SUBSCRIPTION,Recurrence.YEARLY,8999),
    Template("kindle_unlimited","Kindle Unlimited",RenewalCategory.SUBSCRIPTION,Recurrence.MONTHLY,1199),
    Template("audible","Audible",RenewalCategory.SUBSCRIPTION,Recurrence.MONTHLY,1495),
    Template("duolingo","Duolingo Super",RenewalCategory.SUBSCRIPTION,Recurrence.YEARLY,8399),
    Template("youtube_music","YouTube Music",RenewalCategory.SUBSCRIPTION,Recurrence.MONTHLY,1099),
    Template("deezer","Deezer",RenewalCategory.SUBSCRIPTION,Recurrence.MONTHLY,1099),
    Template("tidal","Tidal",RenewalCategory.SUBSCRIPTION,Recurrence.MONTHLY,1099),
    Template("twitch","Twitch",RenewalCategory.SUBSCRIPTION,Recurrence.MONTHLY,599),
    Template("crunchyroll","Crunchyroll",RenewalCategory.SUBSCRIPTION,Recurrence.MONTHLY,799),
    Template("strava","Strava",RenewalCategory.SUBSCRIPTION,Recurrence.YEARLY,7999),
    Template("headspace","Headspace",RenewalCategory.SUBSCRIPTION,Recurrence.YEARLY,6999),
    Template("calm","Calm",RenewalCategory.SUBSCRIPTION,Recurrence.YEARLY,6999),
    Template("fitbit","Fitbit Premium",RenewalCategory.SUBSCRIPTION,Recurrence.MONTHLY,999),
    Template("chatgpt_trial","ChatGPT free trial",RenewalCategory.TRIAL,Recurrence.ONE_TIME,null,7),
    Template("spotify_trial","Spotify free trial",RenewalCategory.TRIAL,Recurrence.ONE_TIME,null,30),
    Template("netflix_trial","Netflix free trial",RenewalCategory.TRIAL,Recurrence.ONE_TIME,null,7),
    Template("amazon_prime_trial","Amazon Prime free trial",RenewalCategory.TRIAL,Recurrence.ONE_TIME,null,30),
    Template("youtube_premium_trial","YouTube Premium free trial",RenewalCategory.TRIAL,Recurrence.ONE_TIME,null,30),
    Template("disney_trial","Disney+ free trial",RenewalCategory.TRIAL,Recurrence.ONE_TIME,null,7),
    Template("apple_music_trial","Apple Music free trial",RenewalCategory.TRIAL,Recurrence.ONE_TIME,null,30),
    Template("notion_trial","Notion free trial",RenewalCategory.TRIAL,Recurrence.ONE_TIME,null,14),
    Template("gym","Gym membership",RenewalCategory.SUBSCRIPTION,Recurrence.MONTHLY,4000),
    Template("domain","Domain name",RenewalCategory.OTHER,Recurrence.YEARLY,1499),
    Template("web_hosting","Web hosting",RenewalCategory.OTHER,Recurrence.YEARLY,11988),
    Template("vpn","VPN subscription",RenewalCategory.SUBSCRIPTION,Recurrence.YEARLY,5999),
    Template("password_manager","Password manager",RenewalCategory.SUBSCRIPTION,Recurrence.YEARLY,3999),
    Template("antivirus","Antivirus",RenewalCategory.SUBSCRIPTION,Recurrence.YEARLY,4999),
    Template("car_insurance","Car insurance",RenewalCategory.INSURANCE,Recurrence.YEARLY,120000),
    Template("health_insurance","Health insurance",RenewalCategory.INSURANCE,Recurrence.MONTHLY,20000),
    Template("home_insurance","Home insurance",RenewalCategory.INSURANCE,Recurrence.YEARLY,30000),
    Template("phone_plan","Phone plan",RenewalCategory.SUBSCRIPTION,Recurrence.MONTHLY,4500),
    Template("internet","Internet / broadband",RenewalCategory.SUBSCRIPTION,Recurrence.MONTHLY,5000),
    Template("passport","Passport renewal",RenewalCategory.OTHER,Recurrence.YEARLY,12000),
    Template("driving_licence","Driving licence renewal",RenewalCategory.OTHER,Recurrence.YEARLY,5000),
    Template("vehicle_warranty","Vehicle warranty",RenewalCategory.WARRANTY,Recurrence.YEARLY,25000),
    Template("appliance_warranty","Appliance warranty",RenewalCategory.WARRANTY,Recurrence.YEARLY,8000),
    Template("patreon","Patreon",RenewalCategory.SUBSCRIPTION,Recurrence.MONTHLY,500),
    Template("substack","Substack",RenewalCategory.SUBSCRIPTION,Recurrence.MONTHLY,500),
    Template("github_copilot","GitHub Copilot",RenewalCategory.SUBSCRIPTION,Recurrence.MONTHLY,1000),
    Template("adobe_cc","Adobe Creative Cloud",RenewalCategory.SUBSCRIPTION,Recurrence.MONTHLY,5499),
    Template("canva_pro","Canva Pro",RenewalCategory.SUBSCRIPTION,Recurrence.YEARLY,12000),
    Template("todoist","Todoist",RenewalCategory.SUBSCRIPTION,Recurrence.YEARLY,4800)
)
