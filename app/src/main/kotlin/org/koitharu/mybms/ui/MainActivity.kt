package org.koitharu.mybms.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import dagger.hilt.android.AndroidEntryPoint
import org.koitharu.bmslib.model.BmsDescriptor
import org.koitharu.mybms.ui.dashboard.DashboardScreen
import org.koitharu.mybms.ui.scanner.ScannerScreen
import org.koitharu.mybms.ui.theme.MyBMSTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyBMSTheme {
                MyBMSApp()
            }
        }
    }
}

@PreviewScreenSizes
@Composable
fun MyBMSApp() {
    var bms by remember { mutableStateOf<BmsDescriptor?>(null) }
    bms?.let {
        DashboardScreen(it)
    } ?: ScannerScreen() {
        bms = it
    }
}
