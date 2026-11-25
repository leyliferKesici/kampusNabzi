package bilecik.kampusnabzi.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import bilecik.kampusnabzi.R

/** Karakter sayaçlı, en az uzunluk uyarısı veren metin alanı. Form ekranlarında ortak. */
@Composable
fun LimitedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    minLength: Int,
    maxLength: Int,
    showMinError: Boolean,
    singleLine: Boolean,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 5,
        isError = showMinError,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = if (singleLine) ImeAction.Next else ImeAction.Default,
        ),
        supportingText = {
            Row {
                Text(
                    text = if (showMinError) stringResource(R.string.create_min_length, minLength) else "",
                    modifier = Modifier.weight(1f),
                )
                Text(text = "${value.length}/$maxLength", textAlign = TextAlign.End)
            }
        },
    )
}
