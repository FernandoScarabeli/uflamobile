package io.github.fernandoscarabeli.uflamobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { App() }
    }
}

@Composable
private fun App() {
    AppTheme {
        Surface(Modifier.fillMaxSize(), color = AppTheme.colors.background) {
            Box(contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.app_name), style = AppType.titleLarge)
            }
        }
    }
}
