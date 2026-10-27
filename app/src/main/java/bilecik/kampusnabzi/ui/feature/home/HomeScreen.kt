package bilecik.kampusnabzi.ui.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import bilecik.kampusnabzi.R
import bilecik.kampusnabzi.ui.components.KampusTopBar
import bilecik.kampusnabzi.ui.theme.KampusNabziTheme

@Composable
fun HomeScreen(
    onCreateNeed: () -> Unit,
    onNeedClick: (needId: String) -> Unit,
) {
    Scaffold(
        topBar = { KampusTopBar(title = stringResource(R.string.home_title)) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onCreateNeed,
                icon = { Icon(painterResource(R.drawable.ic_add), contentDescription = null) },
                text = { Text(stringResource(R.string.home_create_need)) },
            )
        },
    ) { innerPadding ->
        // Geçici içerik: liste veri katmanı geldiğinde NeedCard'larla değişecek.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(stringResource(R.string.home_placeholder))
            OutlinedButton(onClick = { onNeedClick("ornek-1") }) {
                Text(stringResource(R.string.home_sample_detail))
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreview() {
    KampusNabziTheme {
        HomeScreen(onCreateNeed = {}, onNeedClick = {})
    }
}
