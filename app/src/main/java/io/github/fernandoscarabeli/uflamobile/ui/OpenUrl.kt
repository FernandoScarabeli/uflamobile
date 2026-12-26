package io.github.fernandoscarabeli.uflamobile.ui

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import io.github.fernandoscarabeli.uflamobile.R

/** Abre um endereço no navegador, fora do app. */
@Composable
fun rememberOpenUrl(): (String) -> Unit {
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    return remember(uriHandler, context) {
        { url ->
            try {
                uriHandler.openUri(url)
            } catch (_: IllegalArgumentException) {
                Toast.makeText(context, R.string.no_browser, Toast.LENGTH_LONG).show()
            }
        }
    }
}
