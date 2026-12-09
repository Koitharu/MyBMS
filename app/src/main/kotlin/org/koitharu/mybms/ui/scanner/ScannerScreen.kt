package org.koitharu.mybms.ui.scanner

import android.Manifest
import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import kotlinx.collections.immutable.ImmutableList
import org.koitharu.bmslib.model.BmsDescriptor
import org.koitharu.bmslib.model.BmsProtocol
import org.koitharu.mybms.R
import org.koitharu.mybms.ui.common.EnableBluetoothButton
import org.koitharu.mybms.ui.common.MviIntentHandler
import org.koitharu.mybms.ui.common.compose.EmptyState
import org.koitharu.mybms.ui.common.compose.FlowCollectEffect
import org.koitharu.mybms.ui.common.rememberPermissionsCheck
import org.koitharu.mybms.ui.common.rememberSnackbarErrorHandler
import org.koitharu.mybms.ui.navigation.LocalNavBackStack
import org.koitharu.mybms.ui.navigation.NavDestination
import org.koitharu.mybms.ui.scanner.ScannerEffect.OnError
import org.koitharu.mybms.ui.scanner.ScannerEffect.OpenDashboard

@Composable
fun ScannerScreen() {
    val viewModel = hiltViewModel<ScannerViewModel>()
    val errorHandler = rememberSnackbarErrorHandler()
    val backStack = LocalNavBackStack.current
    FlowCollectEffect(viewModel.effect) { effect ->
        when (effect) {
            is OnError -> errorHandler.showErrorMessage(effect.error)
            is OpenDashboard -> backStack.add(NavDestination.Dashboard(effect.bms))
        }
    }
    val state by viewModel.collectState()
    ScannerContent(
        state = state,
        snackbarHostState = errorHandler.snackbarHostState,
        handleIntent = viewModel,
    )
}

@Composable
private fun ScannerContent(
    state: ScannerState,
    snackbarHostState: SnackbarHostState,
    handleIntent: MviIntentHandler<ScannerIntent>,
) = Scaffold(
    modifier = Modifier.fillMaxSize(),
    snackbarHost = {
        SnackbarHost(snackbarHostState)
    },
    topBar = {
        TopAppBar(
            title = {
                Text(stringResource(R.string.app_name))
            },
            actions = {
                if (state.isScanning) {
                    LoadingIndicator()
                }
            }
        )
    },
) { innerPadding ->
    val hasPermissions by rememberPermissionsCheck(
        permissions = buildSet {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(Manifest.permission.BLUETOOTH_SCAN)
            }
            add(Manifest.permission.ACCESS_FINE_LOCATION)
        },
        ask = true,
    )
    when {
        !hasPermissions -> EmptyState(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            iconResId = R.drawable.ic_board,
            title = stringResource(R.string.no_permissions),
            message = stringResource(R.string.no_permissions_message),
        )

        state.isBluetoothDisabled -> EmptyState(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            iconResId = R.drawable.ic_bluetooth_disabled,
            title = stringResource(R.string.bluetooth_disabled),
            message = stringResource(R.string.bluetooth_disabled_message),
        ) {
            EnableBluetoothButton()
        }

        else -> ScannerList(
            foundDevices = state.foundDevices,
            contentPadding = innerPadding,
            handleIntent = handleIntent
        )
    }
}

@Composable
private fun ScannerList(
    foundDevices: ImmutableList<BmsDescriptor>,
    contentPadding: PaddingValues,
    handleIntent: MviIntentHandler<ScannerIntent>,
) {
    var selectedItem by remember { mutableStateOf<BmsDescriptor?>(null) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
    ) {
        items(
            items = foundDevices,
            key = { it.address },
        ) { bms ->
            BmsItem(bms) {
                bms.protocol?.let { protocol ->
                    handleIntent(ScannerIntent.Connect(bms, protocol))
                } ?: run {
                    selectedItem = bms
                }
            }
        }
    }
    selectedItem?.let { selectedBms ->
        ConnectionDialog(
            bms = selectedBms,
            onDismissRequest = { selectedItem = null },
            onConfirm = { protocol ->
                selectedItem = null
                handleIntent(
                    ScannerIntent.Connect(
                        descriptor = selectedBms,
                        protocolOverride = protocol,
                    )
                )
            }
        )
    }
}

@Composable
private fun BmsItem(
    bms: BmsDescriptor,
    onClick: () -> Unit,
) = Row(
    modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 64.dp)
        .clickable(onClick = onClick),
    verticalAlignment = Alignment.CenterVertically,
) {
    Icon(
        modifier = Modifier.padding(
            start = 12.dp,
        ),
        painter = painterResource(R.drawable.ic_board),
        contentDescription = null,
    )
    Column(
        modifier = Modifier.padding(
            vertical = 8.dp,
            horizontal = 12.dp,
        )
    ) {
        Text(
            text = bms.displayName,
            style = MaterialTheme.typography.titleSmall,
        )
        if (bms.rssi != 0) {
            Text(
                text = stringResource(R.string.template_dbm, bms.rssi),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun ConnectionDialog(
    bms: BmsDescriptor,
    onDismissRequest: () -> Unit,
    onConfirm: (BmsProtocol) -> Unit,
) {
    var protocol by remember { mutableStateOf(bms.protocol) }
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            TextButton(
                enabled = protocol != null,
                onClick = { protocol?.let { onConfirm(it) } },
            ) {
                Text(stringResource(R.string.connect))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismissRequest,
            ) {
                Text(stringResource(android.R.string.cancel))
            }
        },
        title = {
            Text(
                text = stringResource(R.string.connect_to_, bms.displayName)
            )
        },
        text = {
            Column {
                Text(
                    modifier = Modifier.padding(
                        bottom = 16.dp,
                    ),
                    text = stringResource(R.string.select_protocol_message),
                    style = MaterialTheme.typography.titleSmall,
                )
                BmsProtocol.entries.forEach {
                    Row(
                        modifier = Modifier
                            .clickable(onClick = { protocol = it })
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        RadioButton(
                            selected = protocol == it,
                            onClick = null,
                        )
                        Text(
                            text = it.name,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        },
    )
}
