package bilecik.kampusnabzi.ui.feature.report

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import bilecik.kampusnabzi.R
import bilecik.kampusnabzi.data.model.ReportDraft
import bilecik.kampusnabzi.data.model.ReportReason
import bilecik.kampusnabzi.data.model.ReportTargetType
import bilecik.kampusnabzi.ui.components.CategoryFilterChip
import bilecik.kampusnabzi.ui.components.KampusTopBar
import bilecik.kampusnabzi.ui.components.LimitedTextField
import bilecik.kampusnabzi.ui.components.PrivacyNote
import bilecik.kampusnabzi.ui.components.emoji
import bilecik.kampusnabzi.ui.components.labelRes
import bilecik.kampusnabzi.ui.theme.KampusNabziTheme

/** İçerik ya da uygulama hatası bildirme ekranı. Gönderim başarılı olunca teşekkür edip kapanır. */
@Composable
fun ReportScreen(
    viewModel: ReportViewModel,
    targetTitle: String?,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(state.isSent) {
        if (state.isSent) {
            Toast.makeText(context, R.string.report_sent, Toast.LENGTH_SHORT).show()
            onBack()
        }
    }
    ReportContent(
        state = state,
        targetTitle = targetTitle,
        onBack = onBack,
        onReasonSelect = viewModel::onReasonSelect,
        onDescriptionChange = viewModel::onDescriptionChange,
        onSubmit = viewModel::submit,
        onErrorShown = viewModel::errorShown,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportContent(
    state: ReportUiState,
    targetTitle: String?,
    onBack: () -> Unit,
    onReasonSelect: (ReportReason) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onErrorShown: () -> Unit,
) {
    val isApp = state.targetType == ReportTargetType.APP
    val snackbarHostState = remember { SnackbarHostState() }
    val genericError = stringResource(R.string.report_error)
    LaunchedEffect(state.hasError) {
        if (state.hasError) {
            snackbarHostState.showSnackbar(state.errorMessage ?: genericError)
            onErrorShown()
        }
    }

    Scaffold(
        topBar = {
            KampusTopBar(
                title = stringResource(if (isApp) R.string.report_title_app else R.string.report_title_content),
                onBack = onBack,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            if (targetTitle != null) {
                Text(
                    text = stringResource(R.string.report_target, "${stringResource(state.targetType.labelRes)} · $targetTitle"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.report_reason_title), style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    state.reasons.forEach { reason ->
                        CategoryFilterChip(
                            label = stringResource(reason.labelRes),
                            emoji = reason.emoji,
                            selected = state.reason == reason,
                            onClick = { onReasonSelect(reason) },
                        )
                    }
                }
            }

            LimitedTextField(
                value = state.description,
                onValueChange = onDescriptionChange,
                label = stringResource(R.string.report_field_description),
                placeholder = stringResource(
                    if (isApp) R.string.report_field_description_hint_app else R.string.report_field_description_hint_content,
                ),
                minLength = ReportDraft.DESCRIPTION_MIN,
                maxLength = ReportDraft.DESCRIPTION_MAX,
                showMinError = state.description.isNotBlank() && !state.isDescriptionValid,
                singleLine = false,
            )

            PrivacyNote(
                title = stringResource(R.string.report_privacy_title),
                message = stringResource(R.string.report_privacy_message),
            )

            Button(
                onClick = onSubmit,
                enabled = state.canSubmit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
            ) {
                if (state.isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Text(stringResource(R.string.report_submit))
                }
            }
        }
    }
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun ReportContentPreview() {
    KampusNabziTheme {
        ReportContent(
            state = ReportUiState(
                targetType = ReportTargetType.NEED,
                reason = ReportReason.PERSONAL_INFO,
                description = "Açıklamada birinin telefon numarası var.",
            ),
            targetTitle = "İkinci el teknik çizim seti",
            onBack = {}, onReasonSelect = {}, onDescriptionChange = {}, onSubmit = {}, onErrorShown = {},
        )
    }
}
