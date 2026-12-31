package io.github.abdelrahmanzaher74.medicalcenter

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role as ButtonRole
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import java.time.LocalDate

private const val LONGEST_NOTE = 1000

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleScreen(
    day: LocalDate, today: LocalDate, visits: Loaded<List<DoctorVisit>>, busy: Boolean, account: @Composable () -> Unit,
    openDay: (LocalDate) -> Unit, reload: () -> Unit, openFile: (DoctorVisit) -> Unit, setResult: (DoctorVisit, Status, String) -> Unit,
) {
    var writing by rememberSaveable { mutableStateOf<Int?>(null) }
    val formats = formats()
    Scaffold(topBar = { TopAppBar({ Text(stringResource(R.string.my_schedule)) }, actions = { account() }) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                PictureButton(R.drawable.before, stringResource(R.string.previous_day)) { openDay(day.minusDays(1)) }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Heading(formats.day(day))
                    if (day == today) Quiet(stringResource(R.string.today)) else TextButton({ openDay(today) }) { Text(stringResource(R.string.today)) }
                }
                PictureButton(R.drawable.after, stringResource(R.string.next_day)) { openDay(day.plusDays(1)) }
            }
            Reading(visits, reload, Modifier.weight(1f)) { all ->
                PullToRefreshBox(visits.loading, reload, Modifier.weight(1f)) {
                    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, 8.dp, 20.dp, 32.dp)) {
                        if (all.isEmpty()) item { Quiet(stringResource(R.string.no_patients)) }
                        items(all, { it.id }) { visit ->
                            VisitRow(visit.status, formats.time(visit.startsAt), null) {
                                Column(Modifier.fillMaxWidth().clickable(role = ButtonRole.Button) { openFile(visit) }) {
                                    Text(visit.patient, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
                                    listOfNotNull(visit.birthDate?.let { age(it) }, visit.service?.let(::whole)).forEach { Quiet(it) }
                                }
                                if (!visit.note.isNullOrBlank() && writing != visit.id) Text(whole(visit.note), Modifier.padding(vertical = 4.dp))
                                StatusWord(visit.status)
                                // The site accepts a result on the day of the visit or after it
                                if (visit.status == Status.CANCELLED || day > today) return@VisitRow
                                if (writing != visit.id) Results(visit, busy, { writing = visit.id }) { setResult(visit, it, visit.note.orEmpty()) }
                                else NoteForm(visit, busy, { writing = null }) { note ->
                                    writing = null
                                    setResult(visit, Status.DONE, note)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Results(visit: DoctorVisit, busy: Boolean, write: () -> Unit, set: (Status) -> Unit) = FlowRow(Modifier.padding(top = 6.dp), Arrangement.spacedBy(8.dp)) {
    if (visit.status == Status.BOOKED) {
        OutlinedButton(write, enabled = !busy) { Text(stringResource(R.string.done)) }
        TextButton({ set(Status.NO_SHOW) }, enabled = !busy) { Text(stringResource(R.string.did_not_come)) }
    } else {
        if (visit.status == Status.DONE) TextButton(write, enabled = !busy) { Text(stringResource(R.string.edit_note)) }
        TextButton({ set(Status.BOOKED) }, enabled = !busy) { Text(stringResource(R.string.back_to_booked)) }
    }
}

/** The note is written inside the visit, so the doctor still sees whose visit it is. */
@Composable
private fun NoteForm(visit: DoctorVisit, busy: Boolean, close: () -> Unit, save: (String) -> Unit) = Column(Modifier.padding(top = 8.dp)) {
    var note by rememberSaveable { mutableStateOf(visit.note.orEmpty()) }
    OutlinedTextField(
        note, { note = it.take(LONGEST_NOTE) }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.note)) }, minLines = 3,
        supportingText = { Text(stringResource(R.string.note_hint)) }, shape = MaterialTheme.shapes.medium,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button({ save(note) }, enabled = !busy) { Text(stringResource(if (visit.status == Status.DONE) R.string.save else R.string.finish_visit)) }
        TextButton(close) { Text(stringResource(R.string.close)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FileScreen(
    name: String, file: Loaded<PatientFile>, diseases: List<Disease>, busy: Boolean,
    back: () -> Unit, reload: () -> Unit, setDisease: (Disease, Boolean) -> Unit,
) {
    val formats = formats()
    Scaffold(
        topBar = { TopAppBar({ Text(name) }, navigationIcon = { PictureButton(R.drawable.back, stringResource(R.string.back), onClick = back) }) },
    ) { padding ->
        Reading(file, reload, Modifier.fillMaxSize().padding(padding)) { patient ->
            LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(20.dp, 8.dp, 20.dp, 32.dp)) {
                item {
                    FlowRow(Modifier.padding(bottom = 24.dp), Arrangement.spacedBy(28.dp), Arrangement.spacedBy(14.dp)) {
                        Fact(R.string.age, patient.birthDate?.let { age(it) })
                        Fact(R.string.gender, when (patient.gender) { "F" -> stringResource(R.string.female); "M" -> stringResource(R.string.male); else -> null })
                        Fact(R.string.blood_type, patient.bloodType?.let(::whole))
                        Fact(R.string.phone, patient.phone?.let(::whole))
                    }
                }
                item {
                    Heading(stringResource(R.string.diseases))
                    if (patient.diseases.isEmpty()) Quiet(stringResource(R.string.no_diseases))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        patient.diseases.forEach { disease ->
                            InputChip(true, { setDisease(disease, false) }, { Text(disease.name) }, enabled = !busy, trailingIcon = {
                                Picture(R.drawable.close, stringResource(R.string.remove, disease.name), Modifier.padding(4.dp))
                            })
                        }
                    }
                    AddDisease(diseases - patient.diseases.toSet(), busy) { setDisease(it, true) }
                }
                item { Heading(stringResource(R.string.visits_with_you), Modifier.padding(top = 24.dp, bottom = 10.dp)) }
                items(patient.visits, { it.id }) { visit ->
                    VisitRow(visit.status, formats.shortDay(visit.startsAt.toLocalDate()), formats.time(visit.startsAt)) {
                        visit.service?.let { Quiet(whole(it)) }
                        if (!visit.note.isNullOrBlank()) Text(whole(visit.note))
                        StatusWord(visit.status)
                    }
                }
            }
        }
    }
}

@Composable
private fun Fact(label: Int, value: String?) = Column {
    Quiet(stringResource(label))
    Text(value ?: stringResource(R.string.unknown), style = MaterialTheme.typography.titleSmall)
}

@Composable
private fun AddDisease(others: List<Disease>, busy: Boolean, add: (Disease) -> Unit) {
    var open by remember { mutableStateOf(false) }
    if (others.isEmpty()) return
    TextButton({ open = true }, enabled = !busy, contentPadding = PaddingValues(0.dp)) { Text(stringResource(R.string.add_disease)) }
    DropdownMenu(open, { open = false }) {
        others.forEach { disease -> DropdownMenuItem({ Text(disease.name) }, { open = false; add(disease) }) }
    }
}
