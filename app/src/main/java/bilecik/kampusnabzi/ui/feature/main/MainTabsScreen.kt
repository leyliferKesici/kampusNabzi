package bilecik.kampusnabzi.ui.feature.main

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import bilecik.kampusnabzi.R
import kotlinx.coroutines.launch

enum class MainTab(@StringRes val labelRes: Int, val emoji: String) {
    NEEDS(R.string.tab_needs, "💬"),
    CLUBS(R.string.tab_clubs, "🎭"),
    MAP(R.string.tab_map, "🗺️"),
}

/**
 * Uygulamanın ana ekranı: üstte sekmeler, altta kaydırılabilir sayfalar.
 * Sekme içerikleri dışarıdan verilir; bu ekran yalnızca yerleşimden sorumludur.
 */
@Composable
fun MainTabsScreen(
    tabContent: @Composable (tab: MainTab, modifier: Modifier) -> Unit,
) {
    val tabs = MainTab.entries
    val pagerState = rememberPagerState { tabs.size }
    val scope = rememberCoroutineScope()

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            PrimaryTabRow(
                selectedTabIndex = pagerState.currentPage,
                modifier = Modifier.statusBarsPadding(),
            ) {
                tabs.forEachIndexed { index, tab ->
                    Tab(
                        selected = pagerState.currentPage == index,
                        onClick = { scope.launch { pagerState.animateScrollToPage(index) } },
                        text = { Text("${tab.emoji} ${stringResource(tab.labelRes)}") },
                    )
                }
            }
        }
        HorizontalPager(
            state = pagerState,
            // Durum çubuğu boşluğunu sekmeler aldı; sayfalardaki Scaffold'lar tekrar eklemesin.
            modifier = Modifier
                .weight(1f)
                .consumeWindowInsets(WindowInsets.statusBars),
            beyondViewportPageCount = 1,
        ) { page ->
            tabContent(tabs[page], Modifier.fillMaxSize())
        }
    }
}
