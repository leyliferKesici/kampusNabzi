package bilecik.kampusnabzi.ui.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import bilecik.kampusnabzi.R
import bilecik.kampusnabzi.ui.theme.KampusNabziTheme
import bilecik.kampusnabzi.ui.theme.KampusTheme

/** Tüm ekranlarda ortak üst çubuk. [onBack] verilirse geri butonu gösterilir. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KampusTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
) {
    TopAppBar(
        title = { Text(title) },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = KampusTheme.topBarColors.container,
            titleContentColor = KampusTheme.topBarColors.content,
            navigationIconContentColor = KampusTheme.topBarColors.content,
        ),
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_back),
                        contentDescription = stringResource(R.string.action_back),
                    )
                }
            }
        },
    )
}

@Preview
@Composable
private fun KampusTopBarPreview() {
    KampusNabziTheme {
        KampusTopBar(title = "Kampüsün Nabzı", onBack = {})
    }
}
