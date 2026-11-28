package bilecik.kampusnabzi.ui.feature.main

import androidx.annotation.StringRes
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.Alignment
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import bilecik.kampusnabzi.R
import bilecik.kampusnabzi.ui.theme.KampusTheme
import kotlinx.coroutines.launch

enum class MainTab(@StringRes val labelRes: Int, val emoji: String) {
    NEEDS(R.string.tab_needs, "💬"),
    CLUBS(R.string.tab_clubs, "🎭"),
    MAP(R.string.tab_map, "🗺️"),
}

/**
 * Uygulamanın ana ekranı: üstte bordo şerit ve sekmeler, altta kaydırılabilir sayfalar.
 * Sekme içerikleri dışarıdan verilir; bu ekran yalnızca yerleşimden sorumludur.
 * Uygulama adına uzun basmak [onTitleLongPress]'i çağırır (gizli yönetici girişi).
 * Sağdaki ⋮ menüsünden uygulama hatası bildirilir ([onReportBug]).
 */
@Composable
fun MainTabsScreen(
    onTitleLongPress: () -> Unit = {},
    onReportBug: () -> Unit = {},
    tabContent: @Composable (tab: MainTab, modifier: Modifier) -> Unit,
) {
    val tabs = MainTab.entries
    val pagerState = rememberPagerState { tabs.size }
    val scope = rememberCoroutineScope()
    val barColor = KampusTheme.topBarColors.container
    val onBarColor = KampusTheme.topBarColors.content
    val currentOnTitleLongPress by rememberUpdatedState(onTitleLongPress)
    var menuOpen by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = barColor, contentColor = onBarColor) {
            Column(modifier = Modifier.statusBarsPadding()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 20.dp, top = 12.dp, end = 8.dp)
                            .pointerInput(Unit) { detectTapGestures(onLongPress = { currentOnTitleLongPress() }) },
                    )
                    Box(modifier = Modifier.padding(top = 8.dp, end = 4.dp)) {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(painterResource(R.drawable.ic_more_vert), stringResource(R.string.action_more))
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.report_app_menu)) },
                                onClick = {
                                    menuOpen = false
                                    onReportBug()
                                },
                            )
                        }
                    }
                }
                // Sekme çizgisi temanın ana rengini kullanır; bordo zeminde görünsün diye beyaz yapılır.
                MaterialTheme(colorScheme = MaterialTheme.colorScheme.copy(primary = onBarColor)) {
                    PrimaryTabRow(
                        selectedTabIndex = pagerState.currentPage,
                        containerColor = Color.Transparent,
                        contentColor = onBarColor,
                        divider = {},
                    ) {
                        tabs.forEachIndexed { index, tab ->
                            Tab(
                                selected = pagerState.currentPage == index,
                                onClick = { scope.launch { pagerState.animateScrollToPage(index) } },
                                selectedContentColor = onBarColor,
                                unselectedContentColor = onBarColor.copy(alpha = 0.7f),
                                text = { Text("${tab.emoji} ${stringResource(tab.labelRes)}") },
                            )
                        }
                    }
                }
            }
        }
        HorizontalPager(
            state = pagerState,
            // Durum çubuğu boşluğunu üst şerit aldı; sayfalardaki Scaffold'lar tekrar eklemesin.
            modifier = Modifier
                .weight(1f)
                .consumeWindowInsets(WindowInsets.statusBars),
            beyondViewportPageCount = 1,
        ) { page ->
            tabContent(tabs[page], Modifier.fillMaxSize())
        }
    }
}
