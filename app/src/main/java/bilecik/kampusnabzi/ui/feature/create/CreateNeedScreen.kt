package bilecik.kampusnabzi.ui.feature.create

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import bilecik.kampusnabzi.R
import bilecik.kampusnabzi.ui.components.KampusTopBar
import bilecik.kampusnabzi.ui.theme.KampusNabziTheme

@Composable
fun CreateNeedScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = { KampusTopBar(title = stringResource(R.string.create_title), onBack = onBack) },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(stringResource(R.string.create_placeholder))
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CreateNeedScreenPreview() {
    KampusNabziTheme {
        CreateNeedScreen(onBack = {})
    }
}
