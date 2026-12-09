package org.koitharu.mybms.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import kotlinx.serialization.serializer
import org.koitharu.mybms.ui.dashboard.DashboardScreen
import org.koitharu.mybms.ui.scanner.ScannerScreen

@Composable
fun MainNavHost() {
    val backStack = rememberSerializable(serializer = serializer()) {
        NavBackStack<NavDestination>(NavDestination.Scanner)
    }
    CompositionLocalProvider(LocalNavBackStack provides backStack) {
        NavDisplay(
            backStack = backStack.ifEmpty { NavBackStack(NavDestination.Scanner) },
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
            entryProvider = entryProvider {
                entry<NavDestination.Scanner> {
                    ScannerScreen()
                }
                entry<NavDestination.Dashboard> {
                    DashboardScreen(it.bms)
                }
            },
        )
    }
}
