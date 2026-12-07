package org.koitharu.mybms.ui.common

import android.content.Context
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import org.koitharu.mybms.R

class SnackbarErrorHandler(
    private val context: Context,
) {

    val snackbarHostState = SnackbarHostState()

    suspend fun showErrorMessage(error: Throwable) {
        snackbarHostState.showSnackbar(
            message = error.message ?: context.getString(R.string.error_message_generic)
        )
    }
}

@Composable
fun rememberSnackbarErrorHandler(): SnackbarErrorHandler {
    val context = LocalContext.current
    return remember {
        SnackbarErrorHandler(context)
    }
}