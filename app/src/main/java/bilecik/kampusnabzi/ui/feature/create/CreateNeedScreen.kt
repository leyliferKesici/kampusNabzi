package bilecik.kampusnabzi.ui.feature.create

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import bilecik.kampusnabzi.R
import bilecik.kampusnabzi.data.model.NeedCategory
import bilecik.kampusnabzi.data.model.NeedDraft
import bilecik.kampusnabzi.ui.components.CategoryFilterChip
import bilecik.kampusnabzi.ui.components.KampusTopBar
import bilecik.kampusnabzi.ui.components.emoji
import bilecik.kampusnabzi.ui.components.labelRes
import bilecik.kampusnabzi.ui.theme.KampusNabziTheme

@Composable
fun CreateNeedScreen(
    viewModel: CreateNeedViewModel,
    onBack: () -> Unit,
    onCreated: (needId: String) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.createdNeedId) {
        state.createdNeedId?.let(onCreated)
    }

    CreateNeedContent(
        state = state,
        onBack = onBack,
        onTitleChange = viewModel::onTitleChange,
        onDescriptionChange = viewModel::onDescriptionChange,
        onCategorySelect = viewModel::onCategorySelect,
        onSubmit = viewModel::submit,
        onErrorShown = viewModel::errorShown,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateNeedContent(
    state: CreateNeedUiState,
    onBack: () -> Unit,
    onTitleChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onCategorySelect: (NeedCategory) -> Unit,
    onSubmit: () -> Unit,
    onErrorShown: () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val genericError = stringResource(R.string.create_error)
    LaunchedEffect(state.hasError) {
        if (state.hasError) {
            snackbarHostState.showSnackbar(state.errorMessage ?: genericError)
            onErrorShown()
        }
    }

    Scaffold(
        topBar = { KampusTopBar(title = stringResource(R.string.create_title), onBack = onBack) },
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
            LimitedTextField(
                value = state.title,
                onValueChange = onTitleChange,
                label = stringResource(R.string.create_field_title),
                placeholder = stringResource(R.string.create_field_title_hint),
                minLength = NeedDraft.TITLE_MIN,
                maxLength = NeedDraft.TITLE_MAX,
                showMinError = state.title.isNotBlank() && !state.isTitleValid,
                singleLine = true,
            )
            LimitedTextField(
                value = state.description,
                onValueChange = onDescriptionChange,
                label = stringResource(R.string.create_field_description),
                placeholder = stringResource(R.string.create_field_description_hint),
                minLength = NeedDraft.DESCRIPTION_MIN,
                maxLength = NeedDraft.DESCRIPTION_MAX,
                showMinError = state.description.isNotBlank() && !state.isDescriptionValid,
                singleLine = false,
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.create_field_category),
                    style = MaterialTheme.typography.titleSmall,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeedCategory.entries.forEach { category ->
                        CategoryFilterChip(
                            label = stringResource(category.labelRes),
                            emoji = category.emoji,
                            selected = state.category == category,
                            onClick = { onCategorySelect(category) },
                        )
                    }
                }
            }

            PrivacyNote()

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
                    Text(stringResource(R.string.create_submit))
                }
            }
        }
    }
}

@Composable
private fun LimitedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    minLength: Int,
    maxLength: Int,
    showMinError: Boolean,
    singleLine: Boolean,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 5,
        isError = showMinError,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = if (singleLine) ImeAction.Next else ImeAction.Default,
        ),
        supportingText = {
            Row {
                Text(
                    text = if (showMinError) stringResource(R.string.create_min_length, minLength) else "",
                    modifier = Modifier.weight(1f),
                )
                Text(text = "${value.length}/$maxLength", textAlign = TextAlign.End)
            }
        },
    )
}

@Composable
private fun PrivacyNote() {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Text("🔒", style = MaterialTheme.typography.titleLarge)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.create_privacy_title),
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = stringResource(R.string.create_privacy_message),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun CreateNeedContentPreview() {
    KampusNabziTheme {
        CreateNeedContent(
            state = CreateNeedUiState(
                title = "Kütüphane",
                description = "Hafta sonları kütüphane kapalı olduğu için çalışacak yer bulamıyoruz.",
                category = NeedCategory.ACADEMIC,
            ),
            onBack = {},
            onTitleChange = {},
            onDescriptionChange = {},
            onCategorySelect = {},
            onSubmit = {},
            onErrorShown = {},
        )
    }
}
