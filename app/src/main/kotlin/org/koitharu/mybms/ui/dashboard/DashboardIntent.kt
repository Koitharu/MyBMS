package org.koitharu.mybms.ui.dashboard

sealed interface DashboardIntent {

    data object Connect : DashboardIntent

    data object Disconnect : DashboardIntent
}