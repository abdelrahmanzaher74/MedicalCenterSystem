package io.github.abdelrahmanzaher74.medicalcenter

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.LocalDateTime

private val listPadding = PaddingValues(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 96.dp)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppointmentsScreen(
    visits: Loaded<List<PatientVisit>>, busy: Boolean, now: LocalDateTime, account: @Composable () -> Unit, tabs: @Composable () -> Unit,
    reload: () -> Unit, book: () -> Unit, cancel: (PatientVisit) -> Unit,
) {
    var asking by remember { mutableStateOf<PatientVisit?>(null) }
    val formats = formats()
    Scaffold(
        topBar = { TopAppBar({ Text(stringResource(R.string.my_appointments)) }, actions = { account() }) },
        bottomBar = tabs,
        floatingActionButton = {
            // The version of this button with "text" and "icon" hides its text from screen readers
            ExtendedFloatingActionButton(book, containerColor = MaterialTheme.colorScheme.primary) {
                Picture(R.drawable.add, null)
                Spacer(Modifier.width(12.dp))
                Text(stringResource(R.string.book))
            }
        },
    ) { padding ->
        Reading(visits, reload, Modifier.fillMaxSize().padding(padding)) { all ->
            val (coming, earlier) = all.partition { it.status == Status.BOOKED && (it.startsAt > now || it.place != null) }
            PullToRefreshBox(visits.loading, reload, Modifier.fillMaxSize().padding(padding)) {
                LazyColumn(Modifier.fillMaxSize(), contentPadding = listPadding) {
                    all.filter { it.place != null }.minByOrNull { it.startsAt }?.let { visit -> item { WaitingLine(visit) } }
                    item { Heading(stringResource(R.string.coming_up), Modifier.padding(vertical = 10.dp)) }
                    if (coming.isEmpty()) item { Quiet(stringResource(if (all.isEmpty()) R.string.no_visits else R.string.nothing_coming)) }
                    items(coming.sortedBy { it.startsAt }, { it.id }) { visit ->
                        Entry(formats.time(visit.startsAt), formats.shortDay(visit.startsAt.toLocalDate()), colorOf(visit.doctorId)) {
                            About(visit)
                            if (visit.place != null) StatusChip(visit.status, visit.place)
                            else TextButton({ asking = visit }, enabled = !busy, contentPadding = PaddingValues(0.dp)) {
                                Text(stringResource(R.string.cancel_visit), color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                    if (earlier.isNotEmpty()) item { Heading(stringResource(R.string.earlier), Modifier.padding(top = 18.dp, bottom = 10.dp)) }
                    items(earlier.sortedByDescending { it.startsAt }, { it.id }) { visit ->
                        Entry(formats.time(visit.startsAt), formats.shortDay(visit.startsAt.toLocalDate()), Mood.OFF.shade) {
                            About(visit)
                            StatusChip(visit.status)
                            Prescription(visit.medicines)
                        }
                    }
                }
            }
        }
    }
    asking?.let { visit ->
        AlertDialog(
            { asking = null },
            title = { Text(stringResource(R.string.cancel_question)) },
            text = { Text("${visit.doctor}\n${formats.day(visit.startsAt.toLocalDate())}\n${formats.time(visit.startsAt)}") },
            confirmButton = {
                TextButton({ asking = null; cancel(visit) }) { Text(stringResource(R.string.cancel_visit), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton({ asking = null }) { Text(stringResource(R.string.keep)) } },
        )
    }
}

/** For a patient who sits outside: how many people are before them. A screen reader says it again when it changes. */
@Composable
private fun WaitingLine(visit: PatientVisit) = Mood.NOW.shade.let { shade ->
    Surface(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp), MaterialTheme.shapes.large, shade.back, shade.ink) {
        Column(Modifier.padding(18.dp, 14.dp).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
            val before = visit.ahead ?: 0
            Text(
                when {
                    visit.place == Place.INSIDE -> stringResource(R.string.your_turn)
                    before == 0 -> stringResource(R.string.you_are_next)
                    else -> pluralStringResource(R.plurals.before_you, before, "$before")
                },
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                if (visit.place == Place.INSIDE) stringResource(R.string.your_turn_more, visit.doctor)
                else stringResource(if (before == 0) R.string.you_are_next_more else R.string.before_you_more),
            )
        }
    }
}

@Composable
private fun About(visit: PatientVisit) {
    Text(visit.doctor, style = MaterialTheme.typography.titleSmall)
    listOfNotNull(visit.specialization, visit.service).forEach { Quiet(whole(it)) }
}

@Composable
private fun Prescription(medicines: List<Medicine>) {
    if (medicines.isEmpty()) return
    var open by rememberSaveable { mutableStateOf(false) }
    TextButton({ open = !open }, contentPadding = PaddingValues(0.dp)) {
        Picture(R.drawable.pill, null)
        Spacer(Modifier.width(8.dp))
        Text(stringResource(if (open) R.string.hide_prescription else R.string.prescription))
    }
    if (open) Medicines(medicines)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatientOperationsScreen(operations: Loaded<List<PatientOperation>>, account: @Composable () -> Unit, tabs: @Composable () -> Unit, reload: () -> Unit) {
    val formats = formats()
    Scaffold(topBar = { TopAppBar({ Text(stringResource(R.string.my_operations)) }, actions = { account() }) }, bottomBar = tabs) { padding ->
        Reading(operations, reload, Modifier.fillMaxSize().padding(padding)) { all ->
            PullToRefreshBox(operations.loading, reload, Modifier.fillMaxSize().padding(padding)) {
                LazyColumn(Modifier.fillMaxSize(), contentPadding = listPadding) {
                    if (all.isEmpty()) item { Quiet(stringResource(R.string.no_operations)) }
                    items(all, { it.id }) { operation ->
                        val at = operation.startsAt
                        Entry(
                            if (at == null) stringResource(R.string.no_time) else formats.time(at), at?.let { formats.shortDay(it.toLocalDate()) },
                            if (operation.status == Stage.DONE || at == null) Mood.OFF.shade else colorOf(operation.doctorId),
                        ) {
                            Text(whole(operation.name), style = MaterialTheme.typography.titleSmall)
                            Quiet(listOfNotNull(operation.doctor, operation.room).joinToString(" · ", transform = ::whole))
                            Quiet(listOfNotNull(length(operation.minutes), operation.price?.let { money(it) }).joinToString(" · "))
                            if (at == null) Text(stringResource(R.string.reception_chooses), style = MaterialTheme.typography.bodyMedium)
                            if (operation.status == Stage.PLANNED && operation.instructions != null) Text(whole(operation.instructions), Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyMedium)
                            StageChip(operation.status)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillsScreen(bills: Loaded<List<Bill>>, account: @Composable () -> Unit, tabs: @Composable () -> Unit, reload: () -> Unit) {
    val formats = formats()
    Scaffold(topBar = { TopAppBar({ Text(stringResource(R.string.my_bills)) }, actions = { account() }) }, bottomBar = tabs) { padding ->
        Reading(bills, reload, Modifier.fillMaxSize().padding(padding)) { all ->
            PullToRefreshBox(bills.loading, reload, Modifier.fillMaxSize().padding(padding)) {
                LazyColumn(Modifier.fillMaxSize(), contentPadding = listPadding) {
                    if (all.isEmpty()) item { Quiet(stringResource(R.string.no_bills)) } else item {
                        val left = all.sumOf { it.left }
                        Text(if (left > 0) stringResource(R.string.left_to_pay, money(left)) else stringResource(R.string.all_paid), style = MaterialTheme.typography.titleLarge)
                        Text(
                            stringResource(if (left > 0) R.string.pay_at_reception else R.string.nothing_left), Modifier.padding(bottom = 16.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    items(all, { it.id }) { bill -> BillEntry(bill, formats) }
                }
            }
        }
    }
}

@Composable
private fun BillEntry(bill: Bill, formats: Formats) = Entry(
    money(bill.amount), formats.shortDay(bill.createdAt.toLocalDate()), (if (bill.left > 0) Mood.WAITING else Mood.OFF).shade,
) {
    Text(whole(bill.operation ?: stringResource(R.string.a_visit)), style = MaterialTheme.typography.titleSmall)
    Quiet(listOfNotNull(bill.doctor, bill.service).joinToString(" · ", transform = ::whole))
    bill.payments.forEach {
        val line = if (it.returned) R.string.given_back else R.string.paid_on
        Quiet(stringResource(line, money(it.amount), formats.shortDay(it.paidAt.toLocalDate()), whole(it.method)))
    }
    if (bill.left > 0) Chip(stringResource(R.string.left, money(bill.left)), Mood.WAITING) else Chip(R.string.paid, Mood.GOOD)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DoctorsScreen(doctors: Loaded<List<Doctor>>, reload: () -> Unit, back: () -> Unit, choose: (Doctor) -> Unit) = Scaffold(
    topBar = { TopAppBar({ Text(stringResource(R.string.choose_doctor)) }, navigationIcon = { PictureButton(R.drawable.back, stringResource(R.string.back), onClick = back) }) },
) { padding ->
    Reading(doctors, reload, Modifier.fillMaxSize().padding(padding)) { all ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(all, { it.id }) { doctor ->
                val shade = colorOf(doctor.id)
                Card({ choose(doctor) }, colors = CardDefaults.cardColors(shade.back, shade.ink)) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(doctor.name, style = MaterialTheme.typography.titleMedium)
                            Text(doctor.specialization ?: doctor.department, style = MaterialTheme.typography.bodyMedium)
                        }
                        if (doctor.price != null) Text(money(doctor.price), style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TimesScreen(
    doctor: String, about: String, price: Double?, days: List<LocalDate>, day: LocalDate?, times: Loaded<List<LocalDateTime>>, chosen: LocalDateTime?, busy: Boolean,
    back: () -> Unit, reload: () -> Unit, chooseDay: (LocalDate) -> Unit, chooseTime: (LocalDateTime) -> Unit, book: () -> Unit,
) {
    val formats = formats()
    Scaffold(
        topBar = {
            TopAppBar(
                {
                    Column {
                        Text(doctor, style = MaterialTheme.typography.titleMedium)
                        Quiet(about)
                    }
                },
                navigationIcon = { PictureButton(R.drawable.back, stringResource(R.string.back), onClick = back) },
            )
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest, shadowElevation = 6.dp) {
                Column(Modifier.navigationBarsPadding().padding(20.dp, 14.dp), Arrangement.spacedBy(10.dp)) {
                    if (chosen != null) Text("${formats.day(chosen.toLocalDate())}\n${formats.time(chosen)}", style = MaterialTheme.typography.titleSmall)
                    if (price != null) Quiet(stringResource(R.string.pay_at_center, money(price)))
                    MainButton(stringResource(R.string.book_now), busy, enabled = chosen != null, onClick = book)
                }
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())) {
            if (day == null) return@Column Text(stringResource(R.string.no_days), Modifier.padding(20.dp))
            LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(days) { each ->
                    Choice(each == day, { if (each != day) chooseDay(each) }) {
                        Text("${formats.weekday(each)}\n${formats.shortDay(each).substringAfter(' ')}", Modifier.padding(vertical = 8.dp), textAlign = TextAlign.Center)
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            Heading(formats.day(day), Modifier.padding(horizontal = 20.dp))
            Reading(times, reload) { free ->
                if (free.isEmpty()) return@Reading Text(stringResource(R.string.no_times), Modifier.padding(20.dp))
                FlowRow(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(4.dp)) {
                    free.forEach { time -> Choice(time == chosen, { chooseTime(time) }, !busy) { Text(formats.time(time), Modifier.padding(vertical = 6.dp)) } }
                }
            }
        }
    }
}
