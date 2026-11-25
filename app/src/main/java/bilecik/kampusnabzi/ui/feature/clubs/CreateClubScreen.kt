package bilecik.kampusnabzi.ui.feature.clubs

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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import bilecik.kampusnabzi.R
import bilecik.kampusnabzi.data.model.ClubCategory
import bilecik.kampusnabzi.data.model.ClubDraft
import bilecik.kampusnabzi.data.model.ClubLinkType
import bilecik.kampusnabzi.ui.components.CategoryFilterChip
import bilecik.kampusnabzi.ui.components.KampusTopBar
import bilecik.kampusnabzi.ui.components.LimitedTextField
import bilecik.kampusnabzi.ui.components.PrivacyNote
import bilecik.kampusnabzi.ui.components.emoji
import bilecik.kampusnabzi.ui.components.invalidMessageRes
import bilecik.kampusnabzi.ui.components.labelRes
import bilecik.kampusnabzi.ui.theme.KampusNabziTheme

@Composable
fun CreateClubScreen(
    viewModel: CreateClubViewModel,
    onBack: () -> Unit,
    onCreated: (clubId: String) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.createdClubId) {
        state.createdClubId?.let(onCreated)
    }

    CreateClubContent(
        state = state,
        onBack = onBack,
        onNameChange = viewModel::onNameChange,
        onDescriptionChange = viewModel::onDescriptionChange,
        onCategorySelect = viewModel::onCategorySelect,
        onLinkTypeChange = viewModel::onLinkTypeChange,
        onLinkUrlChange = viewModel::onLinkUrlChange,
        onAddLink = viewModel::addLink,
        onRemoveLink = viewModel::removeLink,
        onSubmit = viewModel::submit,
        onErrorShown = viewModel::errorShown,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateClubContent(
    state: CreateClubUiState,
    onBack: () -> Unit,
    onNameChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onCategorySelect: (ClubCategory) -> Unit,
    onLinkTypeChange: (index: Int, ClubLinkType) -> Unit,
    onLinkUrlChange: (index: Int, String) -> Unit,
    onAddLink: () -> Unit,
    onRemoveLink: (index: Int) -> Unit,
    onSubmit: () -> Unit,
    onErrorShown: () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val errorMessage = stringResource(R.string.club_create_error)
    LaunchedEffect(state.hasError) {
        if (state.hasError) {
            snackbarHostState.showSnackbar(errorMessage)
            onErrorShown()
        }
    }

    Scaffold(
        topBar = {
            KampusTopBar(
                title = stringResource(if (state.isEditing) R.string.club_edit_title else R.string.club_create_title),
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
            LimitedTextField(
                value = state.name,
                onValueChange = onNameChange,
                label = stringResource(R.string.club_field_name),
                placeholder = stringResource(R.string.club_field_name_hint),
                minLength = ClubDraft.NAME_MIN,
                maxLength = ClubDraft.NAME_MAX,
                showMinError = state.name.isNotBlank() && !state.isNameValid,
                singleLine = true,
            )
            LimitedTextField(
                value = state.description,
                onValueChange = onDescriptionChange,
                label = stringResource(R.string.club_field_description),
                placeholder = stringResource(R.string.club_field_description_hint),
                minLength = ClubDraft.DESCRIPTION_MIN,
                maxLength = ClubDraft.DESCRIPTION_MAX,
                showMinError = state.description.isNotBlank() && !state.isDescriptionValid,
                singleLine = false,
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.club_field_category), style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ClubCategory.entries.forEach { category ->
                        CategoryFilterChip(
                            label = stringResource(category.labelRes),
                            emoji = category.emoji,
                            selected = state.category == category,
                            onClick = { onCategorySelect(category) },
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.club_field_links), style = MaterialTheme.typography.titleSmall)
                Text(
                    text = stringResource(R.string.club_field_links_hint, ClubDraft.LINKS_MIN, ClubDraft.LINKS_MAX),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                state.links.forEachIndexed { index, link ->
                    LinkRow(
                        link = link,
                        canRemove = state.links.size > ClubDraft.LINKS_MIN,
                        onTypeChange = { onLinkTypeChange(index, it) },
                        onUrlChange = { onLinkUrlChange(index, it) },
                        onRemove = { onRemoveLink(index) },
                    )
                }
                if (state.canAddLink) {
                    OutlinedButton(onClick = onAddLink) {
                        Icon(
                            painter = painterResource(R.drawable.ic_add),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(stringResource(R.string.club_link_add), modifier = Modifier.padding(start = 6.dp))
                    }
                }
            }

            PrivacyNote(
                title = stringResource(R.string.club_privacy_title),
                message = stringResource(R.string.club_privacy_message),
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
                    Text(stringResource(if (state.isEditing) R.string.action_save else R.string.club_submit))
                }
            }
        }
    }
}

@Composable
private fun LinkRow(
    link: LinkInput,
    canRemove: Boolean,
    onTypeChange: (ClubLinkType) -> Unit,
    onUrlChange: (String) -> Unit,
    onRemove: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ClubLinkType.entries.forEach { type ->
                    CategoryFilterChip(
                        label = stringResource(type.labelRes),
                        emoji = type.emoji,
                        selected = link.type == type,
                        onClick = { onTypeChange(type) },
                    )
                }
                if (canRemove) {
                    TextButton(onClick = onRemove, modifier = Modifier.weight(1f, fill = false)) {
                        Text(stringResource(R.string.club_link_remove))
                    }
                }
            }
            OutlinedTextField(
                value = link.url,
                onValueChange = onUrlChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.club_link_url)) },
                placeholder = { Text("https://…") },
                singleLine = true,
                isError = link.showError,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
                supportingText = if (link.showError) {
                    { Text(stringResource(link.type.invalidMessageRes)) }
                } else {
                    null
                },
            )
        }
    }
}

@Preview(showBackground = true, heightDp = 1100)
@Composable
private fun CreateClubContentPreview() {
    KampusNabziTheme {
        CreateClubContent(
            state = CreateClubUiState(
                name = "Satranç Kulübü",
                description = "Haftalık turnuvalar ve başlangıç seviyesi eğitimler düzenliyoruz.",
                category = ClubCategory.SPORTS,
                links = listOf(
                    LinkInput(ClubLinkType.INSTAGRAM, "https://instagram.com/ornek.kulup"),
                    LinkInput(ClubLinkType.WHATSAPP, "https://wa.me/905000000000"),
                ),
            ),
            onBack = {},
            onNameChange = {},
            onDescriptionChange = {},
            onCategorySelect = {},
            onLinkTypeChange = { _, _ -> },
            onLinkUrlChange = { _, _ -> },
            onAddLink = {},
            onRemoveLink = {},
            onSubmit = {},
            onErrorShown = {},
        )
    }
}
