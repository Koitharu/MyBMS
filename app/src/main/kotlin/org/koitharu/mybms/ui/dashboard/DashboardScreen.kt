package org.koitharu.mybms.ui.dashboard

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import org.koitharu.bmslib.model.BmsDescriptor
import org.koitharu.bmslib.model.ConnectionState
import org.koitharu.mybms.R
import org.koitharu.mybms.ui.common.HomeAsUpButton
import org.koitharu.mybms.ui.common.MviIntentHandler
import org.koitharu.mybms.ui.common.compose.IconButtonWithTooltip
import org.koitharu.mybms.ui.common.rememberSnackbarErrorHandler
import org.koitharu.mybms.ui.dashboard.DashboardIntent.Connect
import org.koitharu.mybms.ui.dashboard.DashboardIntent.Disconnect
import org.koitharu.mybms.ui.dashboard.widgets.BatteryPercentWidget
import org.koitharu.mybms.ui.dashboard.widgets.CurrentHistoryWidget
import org.koitharu.mybms.ui.dashboard.widgets.PowerWidget
import org.koitharu.mybms.ui.dashboard.widgets.VoltageHistoryWidget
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
        snackbarHostState = errorHandler.snackbarHostState,
        handleIntent = viewModel,
    )
}

@Composable
private fun DashboardContent(
    state: DashboardState,
    snackbarHostState: SnackbarHostState,
    handleIntent: MviIntentHandler<DashboardIntent>,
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
                            ConnectionState.CONNECTING -> R.string.connecting_
                            ConnectionState.CONNECTED -> R.string.connected
                            ConnectionState.DISCONNECTED_BY_USER,
                            ConnectionState.DISCONNECTED -> R.string.not_connected
                        }
                    )
                )
            },
            navigationIcon = {
                HomeAsUpButton()
            },
            actions = {
                Crossfade(
                    targetState = state.connectionState.isConnectedOrConnecting,
                    animationSpec = tween(durationMillis = 300)
                ) { isConnected ->
                    if (isConnected) {
                        IconButtonWithTooltip(
                            tooltip = stringResource(R.string.disconnect),
                            onClick = { handleIntent(Disconnect) },
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_plug_off),
                                contentDescription = stringResource(R.string.disconnect)
                            )
                        }
                    } else {
                        IconButtonWithTooltip(
                            tooltip = stringResource(R.string.connect),
                            onClick = { handleIntent(Connect) },
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_power_plug),
                                contentDescription = stringResource(R.string.connect)
                            )
                        }
                    }
                }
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
                isLoading = state.isLoading,
                percent = state.telemetry?.socPercent ?: -1,
                current = state.telemetry?.currentAmps ?: NaN,
                isCharging = state.telemetry?.isCharging == true
            )
        }
        item(key = "power") {
            PowerWidget(
                isLoading = state.isLoading,
                currentAmps = state.telemetry?.currentAmps ?: NaN,
                powerWatts = state.telemetry?.powerWatts ?: NaN,
                timeLeft = state.estimatedTimeLeft,
            )
        }
        item(
            key = "voltage",
            span = StaggeredGridItemSpan.FullLine,
        ) {
            VoltageHistoryWidget(
                isLoading = state.isLoading,
                voltage = state.telemetry?.voltageVolts ?: NaN,
                usage = state.usageHistory,
            )
        }
        item(
            key = "current",
            span = StaggeredGridItemSpan.FullLine,
        ) {
            CurrentHistoryWidget(
                isLoading = state.isLoading,
                current = state.telemetry?.currentAmps ?: NaN,
                usage = state.usageHistory,
            )
        }
    }
}