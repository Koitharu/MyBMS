package org.koitharu.mybms.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dagger.hilt.android.AndroidEntryPoint
import org.koitharu.mybms.ui.navigation.MainNavHost
import org.koitharu.mybms.ui.theme.MyBMSTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyBMSTheme {
                MainNavHost()
            }
        }
    }
}
