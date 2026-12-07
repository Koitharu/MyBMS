package org.koitharu.mybms.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import org.koitharu.bmslib.model.BmsDescriptor
import org.koitharu.mybms.R
import org.koitharu.mybms.ui.common.rememberSnackbarErrorHandler
import org.koitharu.mybms.ui.dashboard.ConnectionState.CONNECTED
import org.koitharu.mybms.ui.dashboard.ConnectionState.CONNECTING
import org.koitharu.mybms.ui.dashboard.ConnectionState.DISCONNECTED
import org.koitharu.mybms.ui.dashboard.widgets.BatteryPercentWidget
import org.koitharu.mybms.ui.dashboard.widgets.PowerWidget
import kotlin.Double.Companion.NaN

@Composable
fun DashboardScreen(
    bms: BmsDescriptor,
) {
    val viewModel = hiltViewModel<DashboardViewModel, DashboardViewModel.Factory> {
        it.create(bms)
    }
    val errorHandler = rememberSnackbarErrorHandler()
    val state by viewModel.collectState()
    DashboardContent(
        state = state,
        snackbarHostState = errorHandler.snackbarHostState
    )
}

@Composable
private fun DashboardContent(
    state: DashboardState,
    snackbarHostState: SnackbarHostState,
) = Scaffold(
    modifier = Modifier.fillMaxSize(),
    snackbarHost = {
        SnackbarHost(snackbarHostState)
    },
    topBar = {
        TopAppBar(
            title = {
                Text(state.bms.displayName)
            },
            subtitle = {
                Text(
                    stringResource(
                        when (state.connectionState) {
                            CONNECTING -> R.string.connecting_
                            CONNECTED -> R.string.connected
                            DISCONNECTED -> R.string.not_connected
                        }
                    )
                )
            }
        )
    },
) { innerPadding ->
    LazyVerticalStaggeredGrid(
        modifier = Modifier.fillMaxSize(),
        contentPadding = innerPadding + PaddingValues(12.dp),
        verticalItemSpacing = 8.dp,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        columns = StaggeredGridCells.Adaptive(180.dp),
    ) {
        item(key = "percent") {
            BatteryPercentWidget(
                percent = state.telemetry?.socPercent ?: -1,
                voltage = state.telemetry?.voltageVolts ?: NaN,
                isCharging = state.telemetry?.isCharging == true
            )
        }
        item(key = "power") {
            PowerWidget(
                currentAmps = state.telemetry?.currentAmps ?: NaN,
                powerWatts = state.telemetry?.powerWatts ?: NaN,
            )
        }
    }
}