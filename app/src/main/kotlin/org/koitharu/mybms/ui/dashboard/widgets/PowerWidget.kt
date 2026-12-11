package org.koitharu.mybms.ui.dashboard.widgets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.koitharu.bmslib.util.format
import org.koitharu.mybms.R
import org.koitharu.mybms.ui.common.formatLocalized
import kotlin.Double.Companion.NaN
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

@Composable
fun PowerWidget(
    isLoading: Boolean,
    currentAmps: Double,
    powerWatts: Double,
    timeLeft: Duration?,
) = DashboardWidget(
    isLoading = isLoading,
) {
    Row(
        modifier = Modifier.padding(
            start = DashboardWidgetDefaults.outerPadding,
            end = DashboardWidgetDefaults.outerPadding,
            top = DashboardWidgetDefaults.outerPadding,
        ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            modifier = Modifier
                .size(32.dp),
            painter = painterResource(R.drawable.ic_current_dc),
            contentDescription = null,
        )
        Text(
            text = if (currentAmps.isNaN()) {
                "-"
            } else {
                stringResource(R.string.template_current, currentAmps.format(1))
            },
            style = MaterialTheme.typography.bodyLarge,
        )
    }
    Row(
        modifier = Modifier.padding(
            top = DashboardWidgetDefaults.innerPadding,
            start = DashboardWidgetDefaults.outerPadding,
            end = DashboardWidgetDefaults.outerPadding,
            bottom = DashboardWidgetDefaults.outerPadding
        ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            modifier = Modifier
                .size(32.dp),
            painter = painterResource(R.drawable.ic_power_plug),
            contentDescription = null,
        )
        Text(
            text = if (powerWatts.isNaN()) {
                "-"
            } else {
                stringResource(R.string.template_watts, powerWatts.format(1))
            },
            style = MaterialTheme.typography.bodyLarge,
        )
    }
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = DashboardWidgetDefaults.outerPadding)
    )
    Text(
        modifier = Modifier.padding(
            all = DashboardWidgetDefaults.outerPadding
        ),
        text = if (timeLeft != null) {
            stringResource(
                R.string.template_time_left,
                timeLeft.formatLocalized(LocalContext.current)
            )
        } else {
            "-"
        },
        style = MaterialTheme.typography.bodyMedium,
    )
}


@Composable
@Preview
private fun PreviewPowerWidget() = DashboardWidgetPreview {
    PowerWidget(
        isLoading = false,
        currentAmps = 20.1,
        powerWatts = 420.0,
        timeLeft = 235.minutes,
    )
}

@Composable
@Preview
private fun PreviewEmptyPowerWidget() = DashboardWidgetPreview {
    PowerWidget(
        isLoading = false,
        currentAmps = NaN,
        powerWatts = NaN,
        timeLeft = null,
    )
}