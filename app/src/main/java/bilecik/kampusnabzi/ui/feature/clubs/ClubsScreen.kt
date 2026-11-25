package bilecik.kampusnabzi.ui.feature.clubs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import bilecik.kampusnabzi.R
import bilecik.kampusnabzi.data.fake.SampleClubs
import bilecik.kampusnabzi.ui.components.ClubCard
import bilecik.kampusnabzi.ui.components.ErrorState
import bilecik.kampusnabzi.ui.components.EventCard
import bilecik.kampusnabzi.ui.components.LoadingState
import bilecik.kampusnabzi.ui.components.color
import bilecik.kampusnabzi.ui.components.emoji
import bilecik.kampusnabzi.ui.theme.KampusNabziTheme

@Composable
fun ClubsScreen(
    viewModel: ClubsViewModel,
    onClubClick: (clubId: String) -> Unit,
    onAddClub: () -> Unit,
    onAddEvent: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ClubsContent(
        state = state,
        onClubClick = onClubClick,
        onToggleAttendance = viewModel::toggleAttendance,
        onRefresh = viewModel::refresh,
        onRetry = viewModel::retry,
        onAddClub = onAddClub,
        onAddEvent = onAddEvent,
        modifier = modifier,
    )
}

@Composable
fun ClubsContent(
    state: ClubsUiState,
    onClubClick: (clubId: String) -> Unit,
    onToggleAttendance: (eventId: String) -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onAddClub: () -> Unit,
    onAddEvent: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        modifier = modifier,
        floatingActionButton = {
            Box {
                ExtendedFloatingActionButton(
                    onClick = { menuOpen = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    icon = { Icon(painterResource(R.drawable.ic_add), contentDescription = null) },
                    text = { Text(stringResource(R.string.clubs_add_menu)) },
                )
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("🎭  " + stringResource(R.string.clubs_add)) },
                        onClick = {
                            menuOpen = false
                            onAddClub()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("📅  " + stringResource(R.string.events_add)) },
                        onClick = {
                            menuOpen = false
                            onAddEvent()
                        },
                    )
                }
            }
        },
    ) { innerPadding ->
        ClubsBody(
            state = state,
            onClubClick = onClubClick,
            onToggleAttendance = onToggleAttendance,
            onRefresh = onRefresh,
            onRetry = onRetry,
            modifier = Modifier.padding(innerPadding),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ClubsBody(
    state: ClubsUiState,
    onClubClick: (clubId: String) -> Unit,
    onToggleAttendance: (eventId: String) -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        state.isLoading -> LoadingState(modifier)
        state.isError && state.clubs.isEmpty() -> ErrorState(onRetry = onRetry, modifier = modifier)
        else -> PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = onRefresh,
            modifier = modifier,
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                // Alttaki boşluk "Kulüp ekle" butonu son kartı örtmesin diye.
                contentPadding = PaddingValues(top = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "events-title") {
                    SectionTitle(stringResource(R.string.clubs_upcoming_events))
                }
                item(key = "events") {
                    if (state.upcomingEvents.isEmpty()) {
                        Text(
                            text = stringResource(R.string.clubs_empty_events),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    } else {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(state.upcomingEvents, key = { it.event.id }) { item ->
                                EventCard(
                                    event = item.event,
                                    clubLabel = "${item.club.category.emoji} ${item.club.name}",
                                    accentColor = item.club.category.color,
                                    onToggleAttendance = { onToggleAttendance(item.event.id) },
                                    modifier = Modifier.width(300.dp),
                                )
                            }
                        }
                    }
                }
                item(key = "clubs-title") {
                    SectionTitle(
                        text = stringResource(R.string.clubs_all_clubs),
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                items(state.clubs, key = { it.id }) { club ->
                    ClubCard(
                        club = club,
                        onClick = { onClubClick(club.id) },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        modifier = modifier.padding(horizontal = 16.dp),
    )
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun ClubsContentPreview() {
    val clubs = SampleClubs.clubs
    val events = SampleClubs.createEvents().map { event ->
        ClubEventItem(event, clubs.first { it.id == event.clubId })
    }
    KampusNabziTheme {
        ClubsContent(
            state = ClubsUiState(isLoading = false, clubs = clubs, upcomingEvents = events),
            onClubClick = {},
            onToggleAttendance = {},
            onRefresh = {},
            onRetry = {},
            onAddClub = {},
            onAddEvent = {},
        )
    }
}
