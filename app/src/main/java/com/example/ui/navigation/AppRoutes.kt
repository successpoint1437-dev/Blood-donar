package com.example.ui.navigation

object AppRoutes {
    const val HOME = "home"
    const val SEARCH = "search"
    const val MAP = "map"
    const val NOTIFICATIONS = "notifications"
    const val PROFILE = "profile"

    const val REGISTRATION = "registration"
    const val DONOR_DASHBOARD = "donor_dashboard"
    const val EMERGENCY_REQUEST = "emergency_request"
    const val DONOR_PROFILE = "donor_profile/{donorId}"
    const val DONATION_HISTORY = "donation_history"
    const val ADMIN_DASHBOARD = "admin_dashboard"
    const val ABOUT_US = "about_us"
    const val CONTACT_US = "contact_us"
    const val AI_ASSISTANT = "ai_assistant"

    fun donorProfile(donorId: String) = "donor_profile/$donorId"

    val bottomBarRoutes = setOf(HOME, SEARCH, MAP, NOTIFICATIONS, PROFILE)
}
