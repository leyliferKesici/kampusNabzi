package bilecik.kampusnabzi.ui.feature.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import bilecik.kampusnabzi.R
import bilecik.kampusnabzi.data.fake.SampleNeeds
import bilecik.kampusnabzi.data.model.Need
import bilecik.kampusnabzi.data.model.NeedStatus
import bilecik.kampusnabzi.ui.components.CategoryLabel
import bilecik.kampusnabzi.ui.components.KampusTopBar
import bilecik.kampusnabzi.ui.components.LoadingState
import bilecik.kampusnabzi.ui.components.MessageState
import bilecik.kampusnabzi.ui.components.StatusBadge
import bilecik.kampusnabzi.ui.components.StatusProgress
import bilecik.kampusnabzi.ui.components.SupportButton
import bilecik.kampusnabzi.ui.components.labelRes
import bilecik.kampusnabzi.ui.components.rememberRelativeTime
import bilecik.kampusnabzi.ui.components.usesJoinWording
import bilecik.kampusnabzi.ui.theme.KampusNabziTheme
import bilecik.kampusnabzi.ui.theme.KampusTheme

@Composable
fun NeedDetailScreen(
    viewModel: NeedDetailViewModel,
    onBack: () -> Unit,
    /** Başkasının ihtiyacını bildirme ekranını açar; ihtiyacın başlığını alır. */
    onReport: (title: String) -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    NeedDetailContent(
        state = state,
        onBack = onBack,
        onToggleSupport = viewModel::toggleSupport,
        onStatusChange = viewModel::updateStatus,
        onErrorShown = viewModel::errorShown,
        onReport = { state.need?.let { onReport(it.title) } },
    )
}

@Composable
fun NeedDetailContent(
    state: NeedDetailUiState,
    onBack: () -> Unit,
    onToggleSupport: () -> Unit,
    onStatusChange: (NeedStatus) -> Unit,
    onErrorShown: () -> Unit,
    onReport: () -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val errorMessage = stringResource(R.string.detail_error)
    LaunchedEffect(state.hasError) {
        if (state.hasError) {
            snackbarHostState.showSnackbar(errorMessage)
            onErrorShown()
        }
    }

    Scaffold(
        topBar = {
            KampusTopBar(
                title = stringResource(R.string.detail_title),
                onBack = onBack,
                actions = {
                    // Kendi paylaşımını bildirmek anlamsız; buton yalnızca başkalarının ihtiyacında görünür.
                    if (state.need?.isMine == false) {
                        TextButton(onClick = onReport) {
                            Text(stringResource(R.string.action_report), color = KampusTheme.topBarColors.content)
                        }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            state.need?.let { need ->
                Surface(tonalElevation = 3.dp) {
                    SupportButton(
                        isSupportedByMe = need.isSupportedByMe,
                        onClick = onToggleSupport,
                        enabled = !state.isUpdating,
                        isJoin = need.usesJoinWording,
                        modifier = Modifier
                            .navigationBarsPadding()
                            .padding(16.dp),
                    )
                }
            }
        },
    ) { innerPadding ->
        val need = state.need
        when {
            state.isLoading -> LoadingState(Modifier.padding(innerPadding))
            need == null -> MessageState(
                emoji = "🔍",
                title = stringResource(R.string.detail_title),
                message = stringResource(R.string.detail_not_found),
                modifier = Modifier.padding(innerPadding),
            )
            else -> NeedDetailBody(
                need = need,
                isUpdating = state.isUpdating,
                onStatusChange = onStatusChange,
                modifier = Modifier.padding(innerPadding),
            )
        }
    }
}

@Composable
private fun NeedDetailBody(
    need: Need,
    isUpdating: Boolean,
    onStatusChange: (NeedStatus) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            CategoryLabel(need.category)
            Spacer(Modifier.weight(1f))
            StatusBadge(need.status)
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(need.title, style = MaterialTheme.typography.headlineSmall)
            Text(
                text = rememberRelativeTime(need.createdAtMillis),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(need.description, style = MaterialTheme.typography.bodyLarge)

        val join = need.usesJoinWording
        SectionCard(title = stringResource(if (join) R.string.detail_join_title else R.string.detail_support_title)) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = need.supportCount.toString(),
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(if (join) R.string.detail_join_message else R.string.detail_support_message),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
            }
        }

        SectionCard(title = stringResource(R.string.detail_status_title)) {
            StatusProgress(need.status)
        }

        if (need.isMine) {
            SectionCard(title = stringResource(R.string.detail_owner_title)) {
                Text(
                    text = stringResource(R.string.detail_owner_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                StatusSelector(
                    selected = need.status,
                    enabled = !isUpdating,
                    onSelect = onStatusChange,
                )
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            content()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StatusSelector(
    selected: NeedStatus,
    enabled: Boolean,
    onSelect: (NeedStatus) -> Unit,
) {
    val statuses = NeedStatus.entries
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        statuses.forEachIndexed { index, status ->
            SegmentedButton(
                selected = status == selected,
                onClick = { if (status != selected) onSelect(status) },
                enabled = enabled,
                shape = SegmentedButtonDefaults.itemShape(index, statuses.size),
                label = { Text(stringResource(status.labelRes), maxLines = 1) },
            )
        }
    }
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun NeedDetailMinePreview() {
    KampusNabziTheme {
        NeedDetailContent(
            state = NeedDetailUiState(
                isLoading = false,
                need = SampleNeeds.create().first { it.isMine },
            ),
            onBack = {},
            onToggleSupport = {},
            onStatusChange = {},
            onErrorShown = {},
        )
    }
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun NeedDetailPreview() {
    KampusNabziTheme {
        NeedDetailContent(
            state = NeedDetailUiState(
                isLoading = false,
                need = SampleNeeds.create().first { it.status == NeedStatus.IN_PROGRESS },
            ),
            onBack = {},
            onToggleSupport = {},
            onStatusChange = {},
            onErrorShown = {},
        )
    }
}
