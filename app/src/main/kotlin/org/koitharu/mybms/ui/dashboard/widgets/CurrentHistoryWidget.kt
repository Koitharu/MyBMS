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
import org.koitharu.mybms.ui.dashboard.model.ChartPoint
import kotlin.math.absoluteValue

@Composable
fun CurrentHistoryWidget(
    modifier: Modifier = Modifier,
    isLoading: Boolean,
    current: Double,
    usage: ImmutableList<ChartPoint>,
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
            text = stringResource(R.string.current),
            style = MaterialTheme.typography.titleSmall,
        )
        Text(
            text = if (current.isNaN()) {
                "-"
            } else {
                stringResource(R.string.template_current, current.format(1))
            },
            style = MaterialTheme.typography.titleMedium,
            color = colorResource(R.color.fine_red),
            fontWeight = FontWeight.Bold,
        )
    }
    CurrentChart(
        points = usage,
        modifier = Modifier
            .fillMaxSize()
            .padding(DashboardWidgetDefaults.outerPadding),
        lineColor = colorResource(R.color.fine_red),
        outlineColor = MaterialTheme.colorScheme.outline,
    )
}

@Composable
private fun CurrentChart(
    points: ImmutableList<ChartPoint>,
    modifier: Modifier = Modifier,
    lineColor: Color = Color.Blue,
    outlineColor: Color = Color.Gray,
) = Canvas(modifier = modifier) {
    drawLine(
        color = outlineColor,
        start = Offset(0f, 0f),
        end = Offset(0f, size.height)
    )
    drawLine(
        color = outlineColor,
        start = Offset(0f, size.height / 2f),
        end = Offset(size.width, size.height / 2f)
    )

    if (points.size <= 2) {
        return@Canvas
    }
    val minX = points.minOf { it.timestamp }
    val maxX = points.maxOf { it.timestamp }
    val maxY = points.maxOf { it.value.absoluteValue } * 1.1

    val rangeX = (maxX - minX).let { if (it == 0L) 1f else it.toFloat() }
    val rangeY = maxY.let { if (it == 0.0) 1f else it.toFloat() * 2f }

    val path = Path()

    points.forEachIndexed { index, (val timestamp, val value) ->
        val pixelX = (((timestamp - minX) / rangeX) * size.width)
        val pixelY = (size.height / 2f) - ((value / rangeY) * size.height).toFloat()

        if (index == 0) {
            path.moveTo(pixelX, pixelY)
        } else {
            path.lineTo(pixelX, pixelY)
        }
    }

    drawPath(
        path = path,
        color = lineColor,
        style = Stroke(
            width = 2.dp.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )

    path.lineTo(size.width, size.height / 2f)
    path.lineTo(0f, size.height / 2f)
    path.close()

    clipPath(path) {
        drawRect(
            brush = Brush.verticalGradient(listOf(lineColor, Color.Transparent, lineColor)),
        )
    }
}

@Preview
@Composable
private fun PreviewVoltageHistoryWidget() = DashboardWidgetPreview {
    CurrentHistoryWidget(
        isLoading = false,
        current = 5.1,
        usage = persistentListOf(
            ChartPoint(
                timestamp = 10L,
                value = -20.0,
            ),
            ChartPoint(
                timestamp = 20L,
                value = -22.0,
            ),
            ChartPoint(
                timestamp = 30L,
                value = -21.8,
            ),
            ChartPoint(
                timestamp = 40L,
                value = 0.0,
            ),
            ChartPoint(
                timestamp = 60L,
                value = 10.0,
            ),
        ),
    )
}
