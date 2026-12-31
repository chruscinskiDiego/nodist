package com.nodist.ui.navigation

import android.net.Uri

object NodistRoutes {
    const val ONBOARDING = "onboarding"
    const val DASHBOARD = "dashboard"
    const val APPS = "apps"
    const val ARG_PACKAGE_NAME = "packageName"
    const val RULES_PATTERN = "rules/{$ARG_PACKAGE_NAME}"

    fun rules(packageName: String): String = "rules/${Uri.encode(packageName)}"
}
