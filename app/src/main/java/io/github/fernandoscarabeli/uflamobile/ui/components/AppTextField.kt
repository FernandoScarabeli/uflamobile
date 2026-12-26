package io.github.fernandoscarabeli.uflamobile.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType

internal val FieldShape = RoundedCornerShape(14.dp)
internal const val DISABLED_FIELD_ALPHA = 0.5f

/** Como o texto aparece. Os dois modos de senha também tiram o copiar e o corretor do teclado. */
enum class TextVisibility { PLAIN, SECRET_HIDDEN, SECRET_SHOWN }

/** Campo de uma linha com rótulo em cima. [trailing] recebe um botão, como o de mostrar a senha. */
@Composable
fun AppTextField(
    state: TextFieldState,
    label: String,
    @DrawableRes icon: Int,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    errorMessage: String? = null,
    isEnabled: Boolean = true,
    visibility: TextVisibility = TextVisibility.PLAIN,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onKeyboardAction: KeyboardActionHandler? = null,
    /** O que o campo guarda, pro gerenciador de senhas do aluno reconhecer. */
    autofillType: ContentType? = null,
    trailing: @Composable (() -> Unit)? = null
) {
    val colors = AppTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val (borderWidth, borderColor) = when {
        errorMessage != null -> 2.dp to colors.error
        isFocused -> 2.dp to colors.accent
        state.text.isEmpty() -> 1.dp to colors.border
        else -> 1.dp to colors.strongBorder
    }

    Column(
        modifier.fillMaxWidth().alpha(if (isEnabled) 1f else DISABLED_FIELD_ALPHA),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // O leitor de tela já lê o rótulo e o erro no próprio campo.
        Text(label, Modifier.clearAndSetSemantics {}, colors.text, style = AppType.labelField)
        val fieldModifier = Modifier.fillMaxWidth().semantics {
            contentDescription = label
            if (autofillType != null) contentType = autofillType
            if (errorMessage != null) error(errorMessage)
        }
        val textStyle = AppType.bodyLarge.copy(color = colors.text)
        val cursor = SolidColor(colors.accent)
        val decorator = TextFieldDecorator { textField ->
            Row(
                Modifier
                    .background(colors.surface, FieldShape)
                    .border(borderWidth, borderColor, FieldShape)
                    .defaultMinSize(minHeight = 50.dp)
                    .padding(start = 17.dp, end = if (trailing == null) 17.dp else 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val iconColor = if (errorMessage != null) colors.error else colors.secondaryText
                Icon(painterResource(icon), null, Modifier.size(22.dp), iconColor)
                Box(Modifier.weight(1f).padding(top = 4.dp)) {
                    if (state.text.isEmpty()) {
                        Text(placeholder, color = colors.tertiaryText, style = AppType.bodyLarge, maxLines = 1)
                    }
                    textField()
                }
                trailing?.invoke()
            }
        }
        if (visibility == TextVisibility.PLAIN) {
            BasicTextField(
                state = state,
                modifier = fieldModifier,
                enabled = isEnabled,
                textStyle = textStyle,
                keyboardOptions = keyboardOptions,
                onKeyboardAction = onKeyboardAction,
                lineLimits = TextFieldLineLimits.SingleLine,
                interactionSource = interactionSource,
                cursorBrush = cursor,
                decorator = decorator
            )
        } else {
            BasicSecureTextField(
                state = state,
                modifier = fieldModifier,
                enabled = isEnabled,
                textStyle = textStyle,
                keyboardOptions = keyboardOptions,
                onKeyboardAction = onKeyboardAction,
                interactionSource = interactionSource,
                cursorBrush = cursor,
                decorator = decorator,
                textObfuscationMode = if (visibility == TextVisibility.SECRET_SHOWN) {
                    TextObfuscationMode.Visible
                } else {
                    TextObfuscationMode.RevealLastTyped
                }
            )
        }
        if (errorMessage != null) {
            Text(errorMessage, Modifier.clearAndSetSemantics {}, colors.error, style = AppType.labelMedium)
        }
    }
}
