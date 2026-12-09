package org.koitharu.mybms.ui.common

import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import org.koitharu.mybms.R
import org.koitharu.mybms.ui.common.compose.IconButtonWithTooltip
import org.koitharu.mybms.ui.navigation.LocalNavBackStack

@Composable
fun HomeAsUpButton() {
    val backStack = LocalNavBackStack.current
    IconButtonWithTooltip(
        tooltip = stringResource(R.string.back),
        onClick = { backStack.removeLastOrNull() },
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_arrow_back),
            contentDescription = stringResource(R.string.back)
        )
    }
}