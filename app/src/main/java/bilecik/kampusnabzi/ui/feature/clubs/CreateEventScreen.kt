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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import bilecik.kampusnabzi.R
import bilecik.kampusnabzi.data.fake.SampleClubs
import bilecik.kampusnabzi.data.model.EventDraft
import bilecik.kampusnabzi.ui.components.CategoryFilterChip
import bilecik.kampusnabzi.ui.components.KampusTopBar
import bilecik.kampusnabzi.ui.components.LimitedTextField
import bilecik.kampusnabzi.ui.components.LoadingState
import bilecik.kampusnabzi.ui.components.MessageState
import bilecik.kampusnabzi.ui.components.emoji
import bilecik.kampusnabzi.ui.theme.KampusNabziTheme
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val TurkishLocale = Locale.forLanguageTag("tr-TR")
private val DateFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy, EEEE", TurkishLocale)
private val TimeFormatter = DateTimeFormatter.ofPattern("HH:mm", TurkishLocale)

@Composable
fun CreateEventScreen(
    viewModel: CreateEventViewModel,
    onBack: () -> Unit,
    onAddClub: () -> Unit,
    onCreated: (clubId: String) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.createdForClubId) {
        state.createdForClubId?.let(onCreated)
    }

    CreateEventContent(
        state = state,
        onBack = onBack,
        onAddClub = onAddClub,
        onClubSelect = viewModel::onClubSelect,
        onTitleChange = viewModel::onTitleChange,
        onDateSelect = viewModel::onDateSelect,
        onTimeSelect = viewModel::onTimeSelect,
        onDescriptionChange = viewModel::onDescriptionChange,
        onLocationChange = viewModel::onLocationChange,
        onSubmit = viewModel::submit,
        onErrorShown = viewModel::errorShown,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateEventContent(
    state: CreateEventUiState,
    onBack: () -> Unit,
    onAddClub: () -> Unit,
    onClubSelect: (String) -> Unit,
    onTitleChange: (String) -> Unit,
    onDateSelect: (LocalDate) -> Unit,
    onTimeSelect: (LocalTime) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onLocationChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onErrorShown: () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val errorMessage = stringResource(R.string.event_create_error)
    LaunchedEffect(state.hasError) {
        if (state.hasError) {
            snackbarHostState.showSnackbar(errorMessage)
            onErrorShown()
        }
    }

    Scaffold(
        topBar = {
            KampusTopBar(
                title = stringResource(if (state.isEditing) R.string.event_edit_title else R.string.event_create_title),
                onBack = onBack,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        when {
            state.isLoadingClubs -> LoadingState(Modifier.padding(innerPadding))
            state.myClubs.isEmpty() -> MessageState(
                emoji = "🎭",
                title = stringResource(R.string.event_no_clubs_title),
                message = stringResource(R.string.event_no_clubs_message),
                actionLabel = stringResource(R.string.clubs_add),
                onAction = onAddClub,
                modifier = Modifier.padding(innerPadding),
            )
            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.event_field_club), style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Düzenlemede etkinliğin kulübü değiştirilemez; yalnızca o kulüp gösterilir.
                        val selectable = if (state.isEditing) state.myClubs.filter { it.id == state.clubId } else state.myClubs
                        selectable.forEach { club ->
                            CategoryFilterChip(
                                label = club.name,
                                emoji = club.category.emoji,
                                selected = state.clubId == club.id,
                                onClick = { onClubSelect(club.id) },
                            )
                        }
                    }
                }

                LimitedTextField(
                    value = state.title,
                    onValueChange = onTitleChange,
                    label = stringResource(R.string.event_field_title),
                    placeholder = stringResource(R.string.event_field_title_hint),
                    minLength = EventDraft.TITLE_MIN,
                    maxLength = EventDraft.TITLE_MAX,
                    showMinError = state.title.isNotBlank() && !state.isTitleValid,
                    singleLine = true,
                )

                DateTimeFields(state = state, onDateSelect = onDateSelect, onTimeSelect = onTimeSelect)

                LimitedTextField(
                    value = state.description,
                    onValueChange = onDescriptionChange,
                    label = stringResource(R.string.event_field_description),
                    placeholder = stringResource(R.string.event_field_description_hint),
                    minLength = EventDraft.DESCRIPTION_MIN,
                    maxLength = EventDraft.DESCRIPTION_MAX,
                    showMinError = state.description.isNotBlank() && !state.isDescriptionValid,
                    singleLine = false,
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LimitedTextField(
                        value = state.location,
                        onValueChange = onLocationChange,
                        label = stringResource(R.string.event_field_location),
                        placeholder = stringResource(R.string.event_field_location_hint),
                        minLength = EventDraft.LOCATION_MIN,
                        maxLength = EventDraft.LOCATION_MAX,
                        showMinError = state.location.isNotBlank() && !state.isLocationValid,
                        singleLine = true,
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.locationSuggestions.forEach { place ->
                            SuggestionChip(
                                onClick = { onLocationChange(place) },
                                label = { Text("📍 $place") },
                            )
                        }
                    }
                }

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
                        Text(stringResource(if (state.isEditing) R.string.action_save else R.string.event_submit))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateTimeFields(
    state: CreateEventUiState,
    onDateSelect: (LocalDate) -> Unit,
    onTimeSelect: (LocalTime) -> Unit,
) {
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var showTimePicker by rememberSaveable { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.weight(1f)) {
                Text("📅 " + (state.date?.format(DateFormatter) ?: stringResource(R.string.event_pick_date)))
            }
            OutlinedButton(onClick = { showTimePicker = true }) {
                Text("🕒 " + (state.time?.format(TimeFormatter) ?: stringResource(R.string.event_pick_time)))
            }
        }
        if (state.isInPast) {
            Text(
                text = stringResource(R.string.event_past_time),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }

    if (showDatePicker) {
        val today = LocalDate.now(state.zone)
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = (state.date ?: today).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            selectableDates = object : SelectableDates {
                // Takvim UTC gece yarısı değerleriyle çalışır; bugünden önceki günler seçilemez.
                override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                    !utcDate(utcTimeMillis).isBefore(today)

                override fun isSelectableYear(year: Int): Boolean = year >= today.year
            },
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { onDateSelect(utcDate(it)) }
                    showDatePicker = false
                }) { Text(stringResource(R.string.action_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showTimePicker) {
        val initial = state.time ?: LocalTime.of(18, 0)
        val pickerState = rememberTimePickerState(
            initialHour = initial.hour,
            initialMinute = initial.minute,
            is24Hour = true,
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text(stringResource(R.string.event_field_time)) },
            text = { TimePicker(state = pickerState) },
            confirmButton = {
                TextButton(onClick = {
                    onTimeSelect(LocalTime.of(pickerState.hour, pickerState.minute))
                    showTimePicker = false
                }) { Text(stringResource(R.string.action_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

private fun utcDate(utcMillis: Long): LocalDate = Instant.ofEpochMilli(utcMillis).atZone(ZoneOffset.UTC).toLocalDate()

@Preview(showBackground = true, heightDp = 1000)
@Composable
private fun CreateEventContentPreview() {
    val club = SampleClubs.clubs.first().copy(isMine = true, isVerified = false)
    KampusNabziTheme {
        CreateEventContent(
            state = CreateEventUiState(
                isLoadingClubs = false,
                myClubs = listOf(club),
                clubId = club.id,
                title = "Kotlin atölyesi",
                date = LocalDate.now().plusDays(3),
                time = LocalTime.of(17, 30),
                description = "Bilgisayarını getir, ilk uygulamanı birlikte yazalım.",
                location = "Mühendis",
            ),
            onBack = {},
            onAddClub = {},
            onClubSelect = {},
            onTitleChange = {},
            onDateSelect = {},
            onTimeSelect = {},
            onDescriptionChange = {},
            onLocationChange = {},
            onSubmit = {},
            onErrorShown = {},
        )
    }
}
