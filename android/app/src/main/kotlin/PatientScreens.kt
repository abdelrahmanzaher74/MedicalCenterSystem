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
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.LocalDateTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppointmentsScreen(
    visits: Loaded<List<PatientVisit>>, busy: Boolean, now: LocalDateTime, account: @Composable () -> Unit,
    reload: () -> Unit, book: () -> Unit, cancel: (PatientVisit) -> Unit,
) {
    var asking by remember { mutableStateOf<PatientVisit?>(null) }
    val formats = formats()
    Scaffold(
        topBar = { TopAppBar({ Text(stringResource(R.string.my_appointments)) }, actions = { account() }) },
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
            val (coming, earlier) = all.partition { it.status == Status.BOOKED && it.startsAt > now }
            PullToRefreshBox(visits.loading, reload, Modifier.fillMaxSize().padding(padding)) {
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 96.dp)) {
                    item { Heading(stringResource(R.string.coming_up), Modifier.padding(vertical = 10.dp)) }
                    if (coming.isEmpty()) item { Quiet(stringResource(if (all.isEmpty()) R.string.no_visits else R.string.nothing_coming)) }
                    items(coming.sortedBy { it.startsAt }, { it.id }) { visit ->
                        VisitRow(visit.status, formats.shortDay(visit.startsAt.toLocalDate()), formats.time(visit.startsAt)) {
                            About(visit)
                            TextButton({ asking = visit }, enabled = !busy, contentPadding = PaddingValues(0.dp)) {
                                Text(stringResource(R.string.cancel_visit), color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                    if (earlier.isNotEmpty()) item { Heading(stringResource(R.string.earlier), Modifier.padding(top = 28.dp, bottom = 10.dp)) }
                    items(earlier.sortedByDescending { it.startsAt }, { it.id }) { visit ->
                        VisitRow(visit.status, formats.shortDay(visit.startsAt.toLocalDate()), formats.time(visit.startsAt)) {
                            About(visit)
                            StatusWord(visit.status)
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

@Composable
private fun About(visit: PatientVisit) {
    Text(visit.doctor, style = MaterialTheme.typography.titleSmall)
    listOfNotNull(visit.specialization, visit.service).forEach { Quiet(whole(it)) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DoctorsScreen(doctors: Loaded<List<Doctor>>, reload: () -> Unit, back: () -> Unit, choose: (Doctor) -> Unit) = Scaffold(
    topBar = { TopAppBar({ Text(stringResource(R.string.choose_doctor)) }, navigationIcon = { PictureButton(R.drawable.back, stringResource(R.string.back), onClick = back) }) },
) { padding ->
    Reading(doctors, reload, Modifier.fillMaxSize().padding(padding)) { all ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(all, { it.id }) { doctor ->
                Card({ choose(doctor) }, colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceContainerLowest)) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(doctor.name, style = MaterialTheme.typography.titleMedium)
                            Quiet(doctor.specialization ?: doctor.department)
                        }
                        if (doctor.price != null) Text(money(doctor.price), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleSmall)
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
                    FilterChip(each == day, { if (each != day) chooseDay(each) }, {
                        Text("${formats.weekday(each)}\n${formats.shortDay(each).substringAfter(' ')}", Modifier.padding(vertical = 8.dp), textAlign = TextAlign.Center)
                    })
                }
            }
            Spacer(Modifier.height(20.dp))
            Heading(formats.day(day), Modifier.padding(horizontal = 20.dp))
            Reading(times, reload) { free ->
                if (free.isEmpty()) return@Reading Text(stringResource(R.string.no_times), Modifier.padding(20.dp))
                FlowRow(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), Arrangement.spacedBy(8.dp)) {
                    free.forEach { time -> FilterChip(time == chosen, { chooseTime(time) }, { Text(formats.time(time), Modifier.padding(vertical = 6.dp)) }, enabled = !busy) }
                }
            }
        }
    }
}
