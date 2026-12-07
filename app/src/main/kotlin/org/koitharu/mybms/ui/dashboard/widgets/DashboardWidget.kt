package org.koitharu.mybms.ui.dashboard.widgets

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.koitharu.mybms.ui.common.compose.shimmerSkeleton
import org.koitharu.mybms.ui.theme.MyBMSTheme

@Composable
fun DashboardWidget(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) = ElevatedCard(
    modifier = modifier,
    content = content,
)

@Composable
fun DashboardWidget(
    modifier: Modifier = Modifier,
    isLoading: Boolean,
    content: @Composable ColumnScope.() -> Unit,
) = DashboardWidget(
    modifier = modifier.shimmerSkeleton(
        isLoading = isLoading,
        shape = CardDefaults.elevatedShape,
    ),
    content = content,
)

@Composable
fun DashboardWidgetPreview(widget: @Composable () -> Unit) = MyBMSTheme {
    Box(
        modifier = Modifier.padding(12.dp),
    ) {
        widget()
    }
}

object DashboardWidgetDefaults {

    val outerPadding = 12.dp
    val innerPadding = 6.dp
}