package org.koitharu.mybms.ui.dashboard.widgets

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import org.koitharu.bmslib.util.format
import org.koitharu.mybms.R
import org.koitharu.bmslib.model.BatteryUsagePoint
import kotlin.Double.Companion.NaN

@Composable
fun VoltageHistoryWidget(
    modifier: Modifier = Modifier,
    isLoading: Boolean,
    voltage: Double,
    usage: ImmutableList<BatteryUsagePoint>,
) = DashboardWidget(
    modifier = Modifier
        .fillMaxWidth()
        .aspectRatio(1.4f)
        .then(modifier),
    isLoading = isLoading,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                top = DashboardWidgetDefaults.outerPadding,
                start = DashboardWidgetDefaults.outerPadding,
                end = DashboardWidgetDefaults.outerPadding,
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = stringResource(R.string.voltage),
            style = MaterialTheme.typography.titleSmall,
        )
        Text(
            text = if (voltage.isNaN()) {
                "-"
            } else {
                stringResource(R.string.template_voltage, voltage.format(2))
            },
            style = MaterialTheme.typography.titleMedium,
            color = colorResource(R.color.fine_blue),
            fontWeight = FontWeight.Bold,
        )
    }
    VoltageChart(
        points = usage,
        modifier = Modifier
            .fillMaxSize()
            .padding(DashboardWidgetDefaults.outerPadding),
        lineColor = colorResource(R.color.fine_blue),
        outlineColor = MaterialTheme.colorScheme.outline,
    )
}

@Composable
private fun VoltageChart(
    points: ImmutableList<BatteryUsagePoint>,
    modifier: Modifier = Modifier,
    lineColor: Color = Color.Blue,
    outlineColor: Color = Color.Gray,
) {
    if (points.size < 2) return

    Canvas(modifier = modifier) {
        val minX = points.minOf { it.timestamp }
        val maxX = points.maxOf { it.timestamp }
        val minY = points.minOf { it.voltage } - 1.0
        val maxY = points.maxOf { it.voltage } + 1.0

        val rangeX = (maxX - minX).let { if (it == 0L) 1f else it.toFloat() }
        val rangeY = (maxY - minY).let { if (it == 0.0) 1f else it.toFloat() }

        val path = Path()

        points.forEachIndexed { index, (val timestamp, val voltage) ->
            val cx = ((timestamp - minX) / rangeX) * size.width
            val cy = size.height - (((voltage - minY) / rangeY) * size.height).toFloat()

            if (index == 0) {
                path.moveTo(cx, cy)
            } else {
                path.lineTo(cx, cy)
            }
        }

        drawLine(
            color = outlineColor,
            start = Offset(0f, 0f),
            end = Offset(0f, size.height)
        )
        drawLine(
            color = outlineColor,
            start = Offset(0f, size.height),
            end = Offset(size.width, size.height)
        )

        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(
                width = 2.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        path.lineTo(size.width, size.height)
        path.lineTo(0f, size.height)
        path.close()

        clipPath(path) {
            drawRect(
                brush = Brush.verticalGradient(listOf(lineColor, Color.Transparent)),
            )
        }
    }
}

@Preview
@Composable
private fun PreviewVoltageHistoryWidget() = DashboardWidgetPreview {
    VoltageHistoryWidget(
        isLoading = false,
        voltage = 12.7,
        usage = persistentListOf(
            BatteryUsagePoint(
                timestamp = 10L,
                voltage = 13.05,
                current = NaN,
            ),
            BatteryUsagePoint(
                timestamp = 20L,
                voltage = 13.06,
                current = NaN,
            ),
            BatteryUsagePoint(
                timestamp = 30L,
                voltage = 12.0,
                current = NaN,
            ),
            BatteryUsagePoint(
                timestamp = 40L,
                voltage = 12.4,
                current = NaN,
            ),
        ),
    )
}