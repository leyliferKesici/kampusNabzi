package bilecik.kampusnabzi.ui.feature.clubs

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import bilecik.kampusnabzi.R
import bilecik.kampusnabzi.data.fake.SampleClubs
import bilecik.kampusnabzi.data.model.Club
import bilecik.kampusnabzi.data.model.ClubLink
import bilecik.kampusnabzi.ui.components.ClubAvatar
import bilecik.kampusnabzi.ui.components.EventCard
import bilecik.kampusnabzi.ui.components.KampusTopBar
import bilecik.kampusnabzi.ui.components.LoadingState
import bilecik.kampusnabzi.ui.components.MessageState
import bilecik.kampusnabzi.ui.components.UnverifiedBadge
import bilecik.kampusnabzi.ui.components.color
import bilecik.kampusnabzi.ui.components.emoji
import bilecik.kampusnabzi.ui.components.labelRes
import bilecik.kampusnabzi.ui.components.readableOnSurface
import bilecik.kampusnabzi.ui.theme.KampusNabziTheme

@Composable
fun ClubDetailScreen(
    viewModel: ClubDetailViewModel,
    onBack: () -> Unit,
    onAddEvent: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    ClubDetailContent(
        state = state,
        onBack = onBack,
        onToggleAttendance = viewModel::toggleAttendance,
        onOpenLink = { url -> openLink(context, url) },
        onAddEvent = onAddEvent,
        onErrorShown = viewModel::errorShown,
    )
}

/** Linki ilgili uygulamada (Instagram, WhatsApp) ya da tarayıcıda açar. */
private fun openLink(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, R.string.club_link_open_error, Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun ClubDetailContent(
    state: ClubDetailUiState,
    onBack: () -> Unit,
    onToggleAttendance: (eventId: String) -> Unit,
    onOpenLink: (url: String) -> Unit,
    onAddEvent: () -> Unit,
    onErrorShown: () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val errorMessage = stringResource(R.string.club_error)
    LaunchedEffect(state.hasError) {
        if (state.hasError) {
            snackbarHostState.showSnackbar(errorMessage)
            onErrorShown()
        }
    }

    Scaffold(
        topBar = {
            KampusTopBar(
                title = state.club?.name ?: stringResource(R.string.club_detail_title),
                onBack = onBack,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        val club = state.club
        when {
            state.isLoading -> LoadingState(Modifier.padding(innerPadding))
            club == null -> MessageState(
                emoji = "🔍",
                title = stringResource(R.string.club_detail_title),
                message = stringResource(R.string.club_not_found),
                modifier = Modifier.padding(innerPadding),
            )
            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "header") { ClubHeader(club) }
                if (club.links.isNotEmpty()) {
                    item(key = "links") { ClubLinks(club.links, onOpenLink) }
                }
                item(key = "events-title") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.club_detail_events),
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.weight(1f),
                        )
                        // Yalnızca kulübü ekleyen kişi etkinlik ekleyebilir.
                        if (club.isMine) {
                            FilledTonalButton(onClick = onAddEvent) {
                                Text("📅  " + stringResource(R.string.events_add))
                            }
                        }
                    }
                }
                if (state.events.isEmpty()) {
                    item(key = "no-events") {
                        Text(
                            text = stringResource(R.string.club_detail_no_events),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    items(state.events, key = { it.id }) { event ->
                        EventCard(
                            event = event,
                            accentColor = club.category.color,
                            onToggleAttendance = { onToggleAttendance(event.id) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClubLinks(
    links: List<ClubLink>,
    onOpenLink: (url: String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.club_detail_links),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(top = 8.dp),
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            links.forEach { link ->
                FilledTonalButton(onClick = { onOpenLink(link.url) }) {
                    Text("${link.type.emoji}  ${stringResource(link.type.labelRes)}")
                }
            }
        }
    }
}

@Composable
private fun ClubHeader(club: Club) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ClubAvatar(club.category, size = 80.dp)
        Text(club.name, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        if (!club.isVerified) UnverifiedBadge()
        Text(
            text = stringResource(club.category.labelRes) + " · " +
                pluralStringResource(R.plurals.club_member_count, club.memberCount, club.memberCount),
            style = MaterialTheme.typography.labelLarge,
            color = club.category.color.readableOnSurface(),
        )
        Text(
            text = club.description,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
    }
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun ClubDetailContentPreview() {
    val club = SampleClubs.clubs.first()
    KampusNabziTheme {
        ClubDetailContent(
            state = ClubDetailUiState(
                isLoading = false,
                club = club,
                events = SampleClubs.createEvents().filter { it.clubId == club.id },
            ),
            onBack = {},
            onToggleAttendance = {},
            onOpenLink = {},
            onAddEvent = {},
            onErrorShown = {},
        )
    }
}
