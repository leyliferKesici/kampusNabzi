package bilecik.kampusnabzi.ui.feature.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import bilecik.kampusnabzi.R
import bilecik.kampusnabzi.data.fake.SampleClubs
import bilecik.kampusnabzi.data.fake.SampleEvents
import bilecik.kampusnabzi.data.fake.SampleNeeds
import bilecik.kampusnabzi.data.fake.SampleReports
import bilecik.kampusnabzi.data.model.Report
import bilecik.kampusnabzi.data.model.ReportTargetType
import bilecik.kampusnabzi.ui.components.KampusTopBar
import bilecik.kampusnabzi.ui.components.clubSummary
import bilecik.kampusnabzi.ui.components.emoji
import bilecik.kampusnabzi.ui.components.labelRes
import bilecik.kampusnabzi.ui.components.rememberRelativeTime
import bilecik.kampusnabzi.ui.theme.KampusNabziTheme
import bilecik.kampusnabzi.ui.theme.KampusTheme
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val EventTimeFormatter = DateTimeFormatter.ofPattern("d MMMM EEEE HH:mm", Locale.forLanguageTag("tr-TR"))

@Composable
fun AdminScreen(
    viewModel: AdminViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    AdminContent(
        state = state,
        onBack = onBack,
        onKeyChange = viewModel::onKeyChange,
        onSignIn = viewModel::signIn,
        onSignOut = viewModel::signOut,
        onVerifyClub = viewModel::verifyClub,
        onRemoveClub = viewModel::removeClub,
        onVerifyEvent = viewModel::verifyEvent,
        onRemoveEvent = viewModel::removeEvent,
        onRemoveNeed = viewModel::removeNeed,
        onErrorShown = viewModel::errorShown,
        onResolveReport = viewModel::resolveReport,
        onRemoveReportedContent = viewModel::removeReportedContent,
    )
}

/** Kaldırma onayı bekleyen içerik. */
private data class RemoveRequest(val title: String, val isClub: Boolean, val remove: () -> Unit)

@Composable
fun AdminContent(
    state: AdminUiState,
    onBack: () -> Unit,
    onKeyChange: (String) -> Unit,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onVerifyClub: (id: String) -> Unit,
    onRemoveClub: (id: String) -> Unit,
    onVerifyEvent: (id: String) -> Unit,
    onRemoveEvent: (id: String) -> Unit,
    onRemoveNeed: (id: String) -> Unit,
    onErrorShown: () -> Unit,
    onResolveReport: (id: String) -> Unit = {},
    onRemoveReportedContent: (Report) -> Unit = {},
) {
    var removeRequest by remember { mutableStateOf<RemoveRequest?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val defaultError = stringResource(R.string.admin_error)
    LaunchedEffect(state.hasError) {
        if (state.hasError) {
            snackbarHostState.showSnackbar(state.errorMessage ?: defaultError)
            onErrorShown()
        }
    }

    Scaffold(
        topBar = {
            KampusTopBar(
                title = stringResource(R.string.admin_title),
                onBack = onBack,
                actions = {
                    if (state.isSignedIn) {
                        TextButton(onClick = onSignOut) {
                            Text(stringResource(R.string.admin_sign_out), color = KampusTheme.topBarColors.content)
                        }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        if (!state.isSignedIn) {
            SignInForm(
                state = state,
                onKeyChange = onKeyChange,
                onSignIn = onSignIn,
                modifier = Modifier.padding(innerPadding),
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                section(
                    key = "reports",
                    title = R.string.admin_reports,
                    count = state.reports.size,
                    emptyText = R.string.admin_no_reports,
                )
                if (state.reports.isNotEmpty()) {
                    item(key = "reports-note") {
                        Text(
                            text = stringResource(R.string.admin_report_codes_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                items(state.reports, key = { "report-${it.id}" }) { report ->
                    ReportCard(
                        report = report,
                        enabled = report.id !in state.busyIds,
                        onRemoveContent = {
                            removeRequest = RemoveRequest(
                                title = report.targetTitle.orEmpty(),
                                isClub = report.targetType == ReportTargetType.CLUB,
                            ) { onRemoveReportedContent(report) }
                        },
                        onResolve = { onResolveReport(report.id) },
                        modifier = Modifier.animateItem(),
                    )
                }
                section(
                    key = "clubs",
                    title = R.string.admin_pending_clubs,
                    count = state.pendingClubs.size,
                    emptyText = R.string.admin_no_pending_clubs,
                )
                items(state.pendingClubs, key = { "club-${it.id}" }) { club ->
                    ModerationCard(
                        title = "${club.category.emoji} ${club.name}",
                        subtitle = clubSummary(club),
                        body = club.description,
                        enabled = club.id !in state.busyIds,
                        onApprove = { onVerifyClub(club.id) },
                        onRemove = { removeRequest = RemoveRequest(club.name, isClub = true) { onRemoveClub(club.id) } },
                        modifier = Modifier.animateItem(),
                    )
                }
                section(
                    key = "events",
                    title = R.string.admin_pending_events,
                    count = state.pendingEvents.size,
                    emptyText = R.string.admin_no_pending_events,
                )
                items(state.pendingEvents, key = { "event-${it.event.id}" }) { pending ->
                    val event = pending.event
                    val time = remember(event.startsAtMillis) {
                        EventTimeFormatter.format(Instant.ofEpochMilli(event.startsAtMillis).atZone(ZoneId.systemDefault()))
                    }
                    ModerationCard(
                        title = event.title,
                        subtitle = listOfNotNull(pending.clubName, "🕒 $time", "📍 ${event.location}").joinToString("\n"),
                        body = event.description,
                        enabled = event.id !in state.busyIds,
                        onApprove = { onVerifyEvent(event.id) },
                        onRemove = { removeRequest = RemoveRequest(event.title, isClub = false) { onRemoveEvent(event.id) } },
                        modifier = Modifier.animateItem(),
                    )
                }
                section(
                    key = "needs",
                    title = R.string.admin_needs,
                    count = state.needs.size,
                    emptyText = R.string.admin_no_needs,
                )
                items(state.needs, key = { "need-${it.id}" }) { need ->
                    val category = stringResource(need.category.labelRes)
                    val status = stringResource(need.status.labelRes)
                    ModerationCard(
                        title = "${need.category.emoji} ${need.title}",
                        subtitle = "$category · $status · ${rememberRelativeTime(need.createdAtMillis)}",
                        body = need.description,
                        enabled = need.id !in state.busyIds,
                        onApprove = null,
                        onRemove = { removeRequest = RemoveRequest(need.title, isClub = false) { onRemoveNeed(need.id) } },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }

    removeRequest?.let { request ->
        AlertDialog(
            onDismissRequest = { removeRequest = null },
            title = { Text(stringResource(R.string.admin_remove_confirm_title)) },
            text = {
                Text(
                    stringResource(
                        if (request.isClub) R.string.admin_remove_club_confirm_message else R.string.admin_remove_confirm_message,
                        request.title,
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = { request.remove(); removeRequest = null }) {
                    Text(stringResource(R.string.admin_remove), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { removeRequest = null }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

private fun LazyListScope.section(key: String, title: Int, count: Int, emptyText: Int) {
    item(key = "$key-title") {
        Text(
            text = "${stringResource(title)} ($count)",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
    if (count == 0) {
        item(key = "$key-empty") {
            Text(
                text = stringResource(emptyText),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SignInForm(
    state: AdminUiState,
    onKeyChange: (String) -> Unit,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("🔐", style = MaterialTheme.typography.displaySmall)
        Text(stringResource(R.string.admin_sign_in_title), style = MaterialTheme.typography.titleLarge)
        Text(
            text = stringResource(R.string.admin_sign_in_message),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        OutlinedTextField(
            value = state.key,
            onValueChange = onKeyChange,
            label = { Text(stringResource(R.string.admin_key_label)) },
            singleLine = true,
            isError = state.isWrongKey,
            supportingText = {
                Text(stringResource(if (state.isWrongKey) R.string.admin_wrong_key else R.string.admin_key_note))
            },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { if (state.canSignIn) onSignIn() }),
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = onSignIn,
            enabled = state.canSignIn,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.admin_sign_in))
        }
    }
}

/**
 * Kullanıcı bildirimi. Paylaşan ve bildiren takma kodla gösterilir. İçerik hâlâ duruyorsa
 * "İçeriği kaldır" çıkar; uygulama hatasında yalnızca "Çözüldü" vardır.
 */
@Composable
private fun ReportCard(
    report: Report,
    enabled: Boolean,
    onRemoveContent: () -> Unit,
    onResolve: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isApp = report.targetType == ReportTargetType.APP
    val contentExists = !isApp && report.targetTitle != null
    val targetLine = when {
        isApp -> stringResource(ReportTargetType.APP.labelRes)
        contentExists -> "${stringResource(report.targetType.labelRes)} · ${report.targetTitle}"
        else -> "${stringResource(report.targetType.labelRes)} · ${stringResource(R.string.admin_report_target_removed)}"
    }
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "${report.reason.emoji} ${stringResource(report.reason.labelRes)}",
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = "$targetLine · ${rememberRelativeTime(report.createdAtMillis)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(text = report.description, style = MaterialTheme.typography.bodyMedium)
            if (!isApp) {
                Text(
                    text = report.authorCode?.let { stringResource(R.string.admin_report_author, it, report.authorReportedCount) }
                        ?: stringResource(R.string.admin_report_author_official),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = stringResource(R.string.admin_report_reporter, report.reporterCode, report.reporterReportCount),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                TextButton(onClick = onResolve, enabled = enabled) {
                    Text(stringResource(if (isApp) R.string.admin_report_close else R.string.admin_report_dismiss))
                }
                if (contentExists) {
                    FilledTonalButton(onClick = onRemoveContent, enabled = enabled) {
                        Text(stringResource(R.string.admin_report_remove_content), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

/** Yönetici listesindeki tek içerik. [onApprove] verilmezse yalnızca Kaldır butonu görünür. */
@Composable
private fun ModerationCard(
    title: String,
    subtitle: String,
    body: String,
    enabled: Boolean,
    onApprove: (() -> Unit)?,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                TextButton(onClick = onRemove, enabled = enabled) {
                    Text(stringResource(R.string.admin_remove), color = MaterialTheme.colorScheme.error)
                }
                if (onApprove != null) {
                    FilledTonalButton(onClick = onApprove, enabled = enabled) {
                        Text(stringResource(R.string.admin_approve))
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AdminSignInPreview() {
    KampusNabziTheme {
        AdminContent(
            state = AdminUiState(key = "yanlis", isWrongKey = true),
            onBack = {}, onKeyChange = {}, onSignIn = {}, onSignOut = {},
            onVerifyClub = {}, onRemoveClub = {}, onVerifyEvent = {}, onRemoveEvent = {}, onRemoveNeed = {},
            onErrorShown = {},
        )
    }
}

@Preview(showBackground = true, heightDp = 1200)
@Composable
private fun AdminPanelPreview() {
    val clubNames = SampleClubs.clubs.associate { it.id to it.name }
    KampusNabziTheme {
        AdminContent(
            state = AdminUiState(
                isSignedIn = true,
                reports = SampleReports.create(System.currentTimeMillis()),
                pendingEvents = SampleEvents.create().filterNot { it.isVerified }.map { PendingEvent(it, clubNames[it.clubId]) },
                needs = SampleNeeds.create().take(2),
            ),
            onBack = {}, onKeyChange = {}, onSignIn = {}, onSignOut = {},
            onVerifyClub = {}, onRemoveClub = {}, onVerifyEvent = {}, onRemoveEvent = {}, onRemoveNeed = {},
            onErrorShown = {},
        )
    }
}
