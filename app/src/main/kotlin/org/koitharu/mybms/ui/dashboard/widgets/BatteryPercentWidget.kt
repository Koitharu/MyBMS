package org.koitharu.mybms.ui.dashboard.widgets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.koitharu.bmslib.util.format
import org.koitharu.mybms.R
import org.koitharu.mybms.ui.common.batteryColor
import org.koitharu.mybms.ui.common.batteryIcon

@Composable
fun BatteryPercentWidget(
    modifier: Modifier = Modifier,
    isLoading: Boolean,
    percent: Int,
    voltage: Double,
    isCharging: Boolean,
) = DashboardWidget(
    isLoading = isLoading,
) {
    Row(
        modifier = Modifier.padding(DashboardWidgetDefaults.outerPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box {
            Icon(
                modifier = Modifier
                    .size(64.dp),
                painter = painterResource(batteryIcon(percent)),
                contentDescription = null,
                tint = colorResource(batteryColor(percent))
            )
            if (isCharging) {
                Surface(
                    modifier = Modifier
                        .size(32.dp)
                        .align(Alignment.BottomEnd),
                    color = CardDefaults.elevatedCardColors().containerColor,
                    shape = CircleShape
                ) {
                    Icon(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp),
                        painter = painterResource(R.drawable.ic_charge),
                        contentDescription = stringResource(R.string.charging),
                    )
                }
            }
        }
        Text(
            text = if (percent < 0) "-" else "$percent%",
            style = MaterialTheme.typography.displayMedium,
        )
    }
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = DashboardWidgetDefaults.outerPadding)
    )
    Text(
        modifier = Modifier.padding(
            all = DashboardWidgetDefaults.outerPadding
        ),
        text = if (voltage.isNaN()) {
            stringResource(R.string.unknown)
        } else {
            stringResource(R.string.template_voltage, voltage.format(2))
        },
        style = MaterialTheme.typography.titleMedium
    )
}

@Composable
@Preview
private fun PreviewBatteryPercentWidget() = DashboardWidgetPreview {
    BatteryPercentWidget(
        isLoading = false,
        percent = 25,
        voltage = 12.9,
        isCharging = false,
    )
}

@Composable
@Preview
private fun PreviewChargingBatteryPercentWidget() = DashboardWidgetPreview {
    BatteryPercentWidget(
        isLoading = false,
        percent = 64,
        voltage = 13.1,
        isCharging = true,
    )
}

@Composable
@Preview
private fun PreviewEmptyBatteryPercentWidget() = DashboardWidgetPreview {
    BatteryPercentWidget(
        isLoading = false,
        percent = -1,
        voltage = Double.NaN,
        isCharging = false,
    )
}