package bilecik.kampusnabzi.ui.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import bilecik.kampusnabzi.R
import bilecik.kampusnabzi.data.fake.SampleNeeds
import bilecik.kampusnabzi.data.model.NeedCategory
import bilecik.kampusnabzi.ui.components.CategoryFilterChip
import bilecik.kampusnabzi.ui.components.ErrorState
import bilecik.kampusnabzi.ui.components.LoadingState
import bilecik.kampusnabzi.ui.components.MessageState
import bilecik.kampusnabzi.ui.components.NeedCard
import bilecik.kampusnabzi.ui.components.PulseHeader
import bilecik.kampusnabzi.ui.components.emoji
import bilecik.kampusnabzi.ui.components.labelRes
import bilecik.kampusnabzi.ui.theme.KampusNabziTheme

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onCreateNeed: () -> Unit,
    onNeedClick: (needId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HomeContent(
        state = state,
        onCreateNeed = onCreateNeed,
        onNeedClick = onNeedClick,
        onCategorySelect = viewModel::selectCategory,
        onRefresh = viewModel::refresh,
        onRetry = viewModel::retry,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeContent(
    state: HomeUiState,
    onCreateNeed: () -> Unit,
    onNeedClick: (needId: String) -> Unit,
    onCategorySelect: (NeedCategory?) -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val fabExpanded by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 } }

    Scaffold(
        modifier = modifier,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onCreateNeed,
                expanded = fabExpanded,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                icon = { Icon(painterResource(R.drawable.ic_add), contentDescription = null) },
                text = { Text(stringResource(R.string.home_create_need)) },
            )
        },
    ) { innerPadding ->
        when {
            state.isLoading -> LoadingState(Modifier.padding(innerPadding))
            state.isError && state.needs.isEmpty() -> ErrorState(
                onRetry = onRetry,
                modifier = Modifier.padding(innerPadding),
            )
            else -> PullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = onRefresh,
                modifier = Modifier.padding(innerPadding),
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "pulse") {
                        PulseHeader(
                            openCount = state.openCount,
                            inProgressCount = state.inProgressCount,
                            resolvedCount = state.resolvedCount,
                        )
                    }
                    item(key = "filters") {
                        CategoryFilters(
                            selected = state.selectedCategory,
                            onSelect = onCategorySelect,
                        )
                    }
                    if (state.needs.isEmpty()) {
                        item(key = "empty") {
                            MessageState(
                                emoji = "🌱",
                                title = stringResource(R.string.home_empty_title),
                                message = stringResource(R.string.home_empty_message),
                                actionLabel = stringResource(R.string.home_create_need),
                                onAction = onCreateNeed,
                            )
                        }
                    } else {
                        items(state.needs, key = { it.id }) { need ->
                            NeedCard(
                                need = need,
                                onClick = { onNeedClick(need.id) },
                                modifier = Modifier.animateItem(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryFilters(
    selected: NeedCategory?,
    onSelect: (NeedCategory?) -> Unit,
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            CategoryFilterChip(
                label = stringResource(R.string.category_all),
                selected = selected == null,
                onClick = { onSelect(null) },
            )
        }
        items(NeedCategory.entries) { category ->
            CategoryFilterChip(
                label = stringResource(category.labelRes),
                emoji = category.emoji,
                selected = selected == category,
                onClick = { onSelect(if (selected == category) null else category) },
            )
        }
    }
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun HomeContentPreview() {
    val needs = SampleNeeds.create()
    KampusNabziTheme {
        HomeContent(
            state = HomeUiState(
                isLoading = false,
                needs = needs,
                openCount = 5,
                inProgressCount = 2,
                resolvedCount = 2,
            ),
            onCreateNeed = {},
            onNeedClick = {},
            onCategorySelect = {},
            onRefresh = {},
            onRetry = {},
        )
    }
}

@Preview(showBackground = true, heightDp = 600)
@Composable
private fun HomeContentEmptyPreview() {
    KampusNabziTheme {
        HomeContent(
            state = HomeUiState(isLoading = false, selectedCategory = NeedCategory.FOOD),
            onCreateNeed = {},
            onNeedClick = {},
            onCategorySelect = {},
            onRefresh = {},
            onRetry = {},
        )
    }
}
