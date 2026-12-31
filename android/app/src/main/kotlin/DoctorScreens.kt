package io.github.abdelrahmanzaher74.medicalcenter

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role as ButtonRole
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.LocalDate

private const val LONGEST_NOTE = 1000
private const val LONGEST_REPORT = 2000
private val listPadding = PaddingValues(16.dp, 8.dp, 16.dp, 32.dp)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleScreen(
    day: LocalDate, today: LocalDate, plan: Loaded<DoctorDay>, busy: Boolean, account: @Composable () -> Unit, tabs: @Composable () -> Unit,
    openDay: (LocalDate) -> Unit, reload: () -> Unit, open: (DoctorVisit) -> Unit, callIn: (DoctorVisit) -> Unit,
) {
    val formats = formats()
    Scaffold(topBar = { TopAppBar({ Text(stringResource(R.string.my_schedule)) }, actions = { account() }) }, bottomBar = tabs) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                PictureButton(R.drawable.before, stringResource(R.string.previous_day)) { openDay(day.minusDays(1)) }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Heading(formats.day(day))
                    if (day == today) Quiet(stringResource(R.string.today)) else TextButton({ openDay(today) }) { Text(stringResource(R.string.today)) }
                }
                PictureButton(R.drawable.after, stringResource(R.string.next_day)) { openDay(day.plusDays(1)) }
            }
            Reading(plan, reload, Modifier.weight(1f)) { all ->
                PullToRefreshBox(plan.loading, reload, Modifier.weight(1f)) {
                    LazyColumn(Modifier.fillMaxSize(), contentPadding = listPadding) {
                        if (all.visits.isEmpty()) item { Quiet(stringResource(R.string.no_patients)) }
                        // The operations stand between the visits, where they are in the day
                        val times = all.visits.map { it.startsAt to it } + all.operations.map { it.startsAt!! to it }
                        items(times.sortedBy { it.first }, { (_, what) -> if (what is DoctorVisit) "visit ${what.id}" else "operation ${(what as DoctorOperation).id}" }) { (at, what) ->
                            if (what is DoctorVisit) VisitEntry(what, formats.time(at), null, { open(what) }) {
                                if (what.place == Place.WAITING) StepButton(stringResource(R.string.call_in), !busy) { callIn(what) }
                            }
                            if (what is DoctorOperation) OperationEntry(what, formats.time(at), null)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VisitEntry(visit: DoctorVisit, first: String, second: String?, onClick: (() -> Unit)?, more: @Composable () -> Unit = {}) =
    Entry(first, second, mood(visit.status, visit.place).shade, onClick) {
        if (onClick != null) Text(visit.patient, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
        listOfNotNull(if (onClick == null) null else visit.birthDate?.let { age(it) }, visit.service?.let(::whole)).forEach { Quiet(it) }
        if (!visit.note.isNullOrBlank()) Text(whole(visit.note), Modifier.padding(vertical = 2.dp), style = MaterialTheme.typography.bodyMedium)
        if (onClick == null) Medicines(visit.medicines)
        else if (visit.medicines.isNotEmpty()) Quiet(stringResource(R.string.medicine_count, "${visit.medicines.size}"))
        StatusChip(visit.status, visit.place)
        more()
    }

@Composable
private fun OperationEntry(
    operation: DoctorOperation, first: String, second: String?, openFile: (() -> Unit)? = null, named: Boolean = true, more: @Composable () -> Unit = {},
) = Entry(first, second, mood(operation.status).shade) {
    Text(whole(operation.name), style = MaterialTheme.typography.titleMedium)
    if (openFile != null) TextButton(openFile, contentPadding = PaddingValues(0.dp)) { Text(whole(operation.patient)) }
    else if (named) Quiet(whole(operation.patient))
    Quiet(listOfNotNull(operation.room?.let(::whole), length(operation.minutes)).joinToString(" · "))
    (if (operation.status == Stage.REQUESTED) operation.requestNote else operation.report)?.let { Text(whole(it), Modifier.padding(vertical = 2.dp), style = MaterialTheme.typography.bodyMedium) }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        StageChip(operation.status)
        if (operation.urgent && operation.status != Stage.DONE) Chip(R.string.urgent, Mood.BAD)
    }
    more()
}

/** A text that the doctor writes inside a list, so they still see what it belongs to. */
@Composable
private fun TextForm(label: Int, hint: Int, first: String, longest: Int, button: Int, busy: Boolean, close: () -> Unit, save: (String) -> Unit) = Column(Modifier.padding(top = 8.dp)) {
    var text by rememberSaveable { mutableStateOf(first) }
    LongField(label, hint, text, longest) { text = it }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StepButton(stringResource(button), !busy) { save(text) }
        TextButton(close, Modifier.padding(top = 6.dp)) { Text(stringResource(R.string.close)) }
    }
}

@Composable
private fun LongField(label: Int, hint: Int?, text: String, longest: Int, onChange: (String) -> Unit) = OutlinedTextField(
    text, { onChange(it.take(longest)) }, Modifier.fillMaxWidth(), label = { Text(stringResource(label)) }, minLines = 3,
    supportingText = hint?.let { { Text(stringResource(it)) } }, shape = MaterialTheme.shapes.medium, colors = fieldColors(),
    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
)

@Composable
private fun LineField(label: Int, text: String, longest: Int, onChange: (String) -> Unit) = OutlinedTextField(
    text, { onChange(it.take(longest)) }, Modifier.fillMaxWidth(), label = { Text(stringResource(label)) }, singleLine = true, shape = MaterialTheme.shapes.medium, colors = fieldColors(),
    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
)

/** One visit: the doctor writes the prescription and the note here. [added] grows when a medicine reached the site, and its fields are then empty again. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VisitScreen(
    name: String, visitId: Int, file: Loaded<PatientFile>, today: LocalDate, added: Int, busy: Boolean,
    back: () -> Unit, reload: () -> Unit, openFile: () -> Unit, ask: () -> Unit, add: (NewMedicine) -> Unit, remove: (Medicine) -> Unit,
    save: (result: Status, note: String, typed: NewMedicine?, leave: Boolean) -> Unit,
) {
    val formats = formats()
    Scaffold(
        topBar = { TopAppBar({ Text(name) }, navigationIcon = { PictureButton(R.drawable.back, stringResource(R.string.back), onClick = back) }) },
    ) { padding ->
        Reading(file, reload, Modifier.fillMaxSize().padding(padding)) { patient ->
            val visit = patient.visits.firstOrNull { it.id == visitId } ?: return@Reading Text(stringResource(R.string.problem_not_found), Modifier.padding(padding).padding(20.dp))
            var note by rememberSaveable { mutableStateOf(visit.note.orEmpty()) }
            var medicine by rememberSaveable(added) { mutableStateOf("") }
            var dose by rememberSaveable(added) { mutableStateOf("") }
            var howLong by rememberSaveable(added) { mutableStateOf("") }
            val typed = NewMedicine(medicine, dose, howLong)
            fun saveAs(result: Status, leave: Boolean) = save(result, note, typed.takeIf { medicine.isNotBlank() }, leave)

            Column(
                Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding().verticalScroll(rememberScrollState()).padding(16.dp, 4.dp, 16.dp, 32.dp),
                Arrangement.spacedBy(12.dp),
            ) {
                Quiet("${formats.day(visit.startsAt.toLocalDate())} · ${formats.time(visit.startsAt)}")
                StatusChip(visit.status, visit.place)
                Facts(patient, withPhone = false)
                if (patient.diseases.isNotEmpty()) Fact(R.string.diseases, patient.diseases.joinToString(", ") { it.name })
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuietButton(stringResource(R.string.whole_file), onClick = openFile)
                    QuietButton(stringResource(R.string.ask_operation), onClick = ask)
                }
                if (visit.startsAt.toLocalDate() > today) return@Column Text(stringResource(R.string.write_on_the_day))
                if (visit.status == Status.CANCELLED) return@Column
                if (visit.status == Status.NO_SHOW) {
                    return@Column QuietButton(stringResource(R.string.came_after_all), !busy) { save(Status.BOOKED, visit.note.orEmpty(), null, false) }
                }
                Heading(stringResource(R.string.prescription), Modifier.padding(top = 8.dp))
                Medicines(visit.medicines) { PictureButton(R.drawable.close, stringResource(R.string.remove, it.name), enabled = !busy) { remove(it) } }
                LineField(R.string.medicine, medicine, 100) { medicine = it }
                LineField(R.string.dose, dose, 100) { dose = it }
                LineField(R.string.how_long, howLong, 50) { howLong = it }
                QuietButton(stringResource(R.string.add_medicine), !busy && medicine.isNotBlank() && dose.isNotBlank()) { add(typed) }
                LongField(R.string.note, R.string.note_hint, note, LONGEST_NOTE) { note = it }
                MainButton(stringResource(if (visit.status == Status.DONE) R.string.save else R.string.finish_visit), busy, enabled = medicine.isBlank() || dose.isNotBlank()) { saveAs(Status.DONE, true) }
                if (visit.status == Status.BOOKED) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton({ saveAs(Status.BOOKED, false) }, enabled = !busy && (medicine.isBlank() || dose.isNotBlank())) { Text(stringResource(R.string.save_and_stay)) }
                    if (visit.place != Place.INSIDE) TextButton({ save(Status.NO_SHOW, note, null, true) }, enabled = !busy) {
                        Text(stringResource(R.string.did_not_come), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

/** A doctor asks reception for a time in an operating room. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AskScreen(name: String, busy: Boolean, back: () -> Unit, send: (name: String, minutes: Int, urgent: Boolean, note: String) -> Unit) = Scaffold(
    topBar = {
        TopAppBar(
            {
                Column {
                    Text(stringResource(R.string.ask_operation), style = MaterialTheme.typography.titleMedium)
                    Quiet(name)
                }
            },
            navigationIcon = { PictureButton(R.drawable.back, stringResource(R.string.back), onClick = back) },
        )
    },
) { padding ->
    var operation by rememberSaveable { mutableStateOf("") }
    var minutes by rememberSaveable { mutableIntStateOf(60) }
    var urgent by rememberSaveable { mutableStateOf(false) }
    var note by rememberSaveable { mutableStateOf("") }
    Column(
        Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding().verticalScroll(rememberScrollState()).padding(20.dp),
        Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(R.string.ask_operation_why), color = MaterialTheme.colorScheme.onSurfaceVariant)
        LineField(R.string.operation, operation, 100) { operation = it }
        Column {
            Quiet(stringResource(R.string.how_long_it_takes))
            Row(verticalAlignment = Alignment.CenterVertically) {
                PictureButton(R.drawable.less, stringResource(R.string.shorter), enabled = minutes > 30) { minutes -= 30 }
                Text(length(minutes), Modifier.widthIn(min = 110.dp).semantics { liveRegion = LiveRegionMode.Polite }, textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
                PictureButton(R.drawable.add, stringResource(R.string.longer), enabled = minutes < 720) { minutes += 30 }
            }
        }
        Row(Modifier.fillMaxWidth().toggleable(urgent, role = ButtonRole.Switch) { urgent = it }.padding(vertical = 6.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text(stringResource(R.string.urgent))
            Switch(urgent, null)
        }
        LongField(R.string.note_for_reception, null, note, 500) { note = it }
        MainButton(stringResource(R.string.send_to_reception), busy, enabled = operation.isNotBlank()) { send(operation, minutes, urgent, note) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DoctorOperationsScreen(
    operations: Loaded<List<DoctorOperation>>, today: LocalDate, busy: Boolean, account: @Composable () -> Unit, tabs: @Composable () -> Unit, reload: () -> Unit,
    openFile: (DoctorOperation) -> Unit, takeBack: (DoctorOperation) -> Unit, start: (DoctorOperation) -> Unit, finish: (DoctorOperation, String) -> Unit,
) {
    var writing by rememberSaveable { mutableStateOf<Int?>(null) }
    val formats = formats()
    Scaffold(topBar = { TopAppBar({ Text(stringResource(R.string.my_operations)) }, actions = { account() }) }, bottomBar = tabs) { padding ->
        Reading(operations, reload, Modifier.fillMaxSize().padding(padding)) { all ->
            val ahead = all.filter { it.startsAt != null && (it.status == Stage.PLANNED || it.status == Stage.RUNNING) }.sortedBy { it.startsAt }
            val asked = all.filter { it.status == Stage.REQUESTED }
            val done = all.filter { it.startsAt != null && it.status == Stage.DONE }.sortedByDescending { it.startsAt }

            @Composable fun Report(operation: DoctorOperation, button: Int) = TextForm(R.string.report, R.string.report_hint, operation.report.orEmpty(), LONGEST_REPORT, button, busy, { writing = null }) {
                writing = null
                finish(operation, it)
            }
            PullToRefreshBox(operations.loading, reload, Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding()) {
                LazyColumn(Modifier.fillMaxSize(), contentPadding = listPadding) {
                    item { Heading(stringResource(R.string.coming_up), Modifier.padding(vertical = 10.dp)) }
                    if (ahead.isEmpty()) item { Quiet(stringResource(R.string.nothing_planned)) }
                    items(ahead, { it.id }) { operation ->
                        OperationEntry(operation, formats.time(operation.startsAt!!), formats.shortDay(operation.startsAt.toLocalDate()), { openFile(operation) }) {
                            when {
                                writing == operation.id -> Report(operation, R.string.end_operation)
                                operation.status == Stage.RUNNING -> StepButton(stringResource(R.string.end_operation), !busy) { writing = operation.id }
                                operation.startsAt.toLocalDate() <= today -> StepButton(stringResource(R.string.start), !busy) { start(operation) }
                            }
                        }
                    }
                    item { Heading(stringResource(R.string.waiting_for_reception), Modifier.padding(top = 18.dp, bottom = 10.dp)) }
                    if (asked.isEmpty()) item { Quiet(stringResource(R.string.how_to_ask)) }
                    items(asked, { it.id }) { operation ->
                        OperationEntry(operation, stringResource(R.string.no_time), null, { openFile(operation) }) {
                            TextButton({ takeBack(operation) }, enabled = !busy, contentPadding = PaddingValues(0.dp)) {
                                Text(stringResource(R.string.take_back), color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                    if (done.isNotEmpty()) item { Heading(stringResource(R.string.status_done), Modifier.padding(top = 18.dp, bottom = 10.dp)) }
                    items(done, { it.id }) { operation ->
                        OperationEntry(operation, formats.time(operation.startsAt!!), formats.shortDay(operation.startsAt.toLocalDate()), { openFile(operation) }) {
                            if (writing == operation.id) Report(operation, R.string.save)
                            else TextButton({ writing = operation.id }, enabled = !busy, contentPadding = PaddingValues(0.dp)) {
                                Text(stringResource(if (operation.report.isNullOrBlank()) R.string.write_report else R.string.edit_report))
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FileScreen(
    name: String, file: Loaded<PatientFile>, diseases: List<Disease>, busy: Boolean,
    back: () -> Unit, reload: () -> Unit, ask: () -> Unit, setDisease: (Disease, Boolean) -> Unit,
) {
    val formats = formats()
    Scaffold(
        topBar = { TopAppBar({ Text(name) }, navigationIcon = { PictureButton(R.drawable.back, stringResource(R.string.back), onClick = back) }) },
    ) { padding ->
        Reading(file, reload, Modifier.fillMaxSize().padding(padding)) { patient ->
            LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = listPadding) {
                item { Facts(patient, withPhone = true) }
                item {
                    Heading(stringResource(R.string.diseases), Modifier.padding(top = 20.dp))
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
                item { Heading(stringResource(R.string.operations_with_you), Modifier.padding(top = 20.dp, bottom = 10.dp)) }
                items(patient.operations, { "operation ${it.id}" }) { operation ->
                    val at = operation.startsAt
                    OperationEntry(operation, if (at == null) stringResource(R.string.no_time) else formats.time(at), at?.let { formats.shortDay(it.toLocalDate()) }, named = false)
                }
                item { QuietButton(stringResource(R.string.ask_operation), onClick = ask) }
                item { Heading(stringResource(R.string.visits_with_you), Modifier.padding(top = 20.dp, bottom = 10.dp)) }
                items(patient.visits, { "visit ${it.id}" }) { visit -> VisitEntry(visit, formats.time(visit.startsAt), formats.shortDay(visit.startsAt.toLocalDate()), null) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Facts(patient: PatientFile, withPhone: Boolean) = FlowRow(Modifier.padding(top = 4.dp), Arrangement.spacedBy(28.dp), Arrangement.spacedBy(14.dp)) {
    Fact(R.string.age, patient.birthDate?.let { age(it) })
    if (withPhone) Fact(R.string.gender, when (patient.gender) { "F" -> stringResource(R.string.female); "M" -> stringResource(R.string.male); else -> null })
    Fact(R.string.blood_type, patient.bloodType?.let(::whole))
    if (withPhone) Fact(R.string.phone, patient.phone?.let(::whole))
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
