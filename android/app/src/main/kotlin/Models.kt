package io.github.abdelrahmanzaher74.medicalcenter

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import okhttp3.HttpUrl

/** The clinic's clock. Appointment times are the clinic's times, wherever the phone is. */
object Clinic {
    private val zone: ZoneId = ZoneId.of("Africa/Cairo")
    fun now(): LocalDateTime = LocalDateTime.now(zone)
    fun today(): LocalDate = LocalDate.now(zone)

    /** The days that can be booked with a doctor who works on these weekdays. The site opens the next 60 days. */
    fun openDays(workdays: List<Int>): List<LocalDate> = (0L..60).map { today().plusDays(it) }.filter { it.dayOfWeek.value in workdays }
}

/** Something that comes from the site. While it is read again, the old [value] stays on the screen. */
data class Loaded<out T>(val value: T? = null, val loading: Boolean = false, val problem: String? = null)

/** A short message at the bottom of the screen: what was done, or the code of what went wrong. */
sealed interface Message {
    enum class Done : Message { BOOKED, CANCELLED, SAVED, ASKED, TAKEN_BACK }
    data class Problem(val code: String) : Message
}

/** What the whole app uses. */
class Container(server: HttpUrl, safe: Safe, val background: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)) {
    val session = Session(safe)
    val api = Api(server, { session.signedIn.value?.token })
    val messages = Channel<Message>(Channel.BUFFERED)
}

/** What all screens share: reading from the site, sending a change, and what to do when that fails. */
abstract class ScreenModel(protected val app: Container) : ViewModel() {
    protected val api = app.api
    protected val session = app.session
    var busy by mutableStateOf(false)
        private set

    protected open fun showProblem(code: String) {
        app.messages.trySend(Message.Problem(code))
    }

    /** Sends a change. A second tap while the first is still on its way does nothing. */
    protected fun send(work: suspend () -> Unit) {
        if (busy) return
        busy = true
        viewModelScope.launch {
            try {
                work()
            } catch (e: Failure) {
                failed(e, ::showProblem)
            } finally {
                busy = false
            }
        }
    }

    /** A [quiet] reading shows nothing while it goes on, and a problem on the way does not matter. The next one comes soon. */
    protected fun <T> read(old: Loaded<T>, show: (Loaded<T>) -> Unit, quiet: Boolean = false, work: suspend () -> T): Job {
        if (!quiet) show(old.copy(loading = true, problem = null))
        return viewModelScope.launch {
            try {
                show(Loaded(work()))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Failure) {
                failed(e) { show(Loaded(old.value, problem = it)) }
            }
        }
    }

    private fun failed(e: Failure, show: (String) -> Unit) {
        if (e.code == Failure.SIGNED_OUT && session.signedIn.value != null) session.end(bySite = true) else show(e.code)
    }
}

class DoorModel(app: Container) : ScreenModel(app) {
    val ended = session.ended
    /** The code of what went wrong with the last try. It stays next to the button. */
    var problem by mutableStateOf<String?>(null)
        private set

    override fun showProblem(code: String) {
        problem = code
    }

    init {
        // The site may be asleep. Waking it now makes the sign-in quicker
        viewModelScope.launch {
            try {
                api.wake()
            } catch (_: Failure) {
                // The sign-in itself says what is wrong
            }
        }
    }

    fun signIn(username: String, password: String) = send {
        problem = null
        session.start(api.signIn(username.trim(), password))
    }
    fun signUp(name: String, username: String, password: String, phone: String) =
        send {
            problem = null
            session.start(api.signUp(name.trim(), username.trim(), password, phone.trim()))
        }
}

class AppointmentsModel(app: Container) : ScreenModel(app) {
    var visits by mutableStateOf(Loaded<List<PatientVisit>>(loading = true))
        private set
    private var reading: Job? = null

    /** The patient sits outside, or is with the doctor. The page then reads again every few seconds. */
    val inLine get() = visits.value.orEmpty().any { it.place != null }

    fun load(quiet: Boolean = false) {
        if (quiet && visits.loading) return
        reading?.cancel()
        reading = read(visits, { visits = it }, quiet) { api.appointments() }
    }

    fun cancel(visit: PatientVisit) = send {
        try {
            api.cancel(visit.id)
            app.messages.trySend(Message.Done.CANCELLED)
        } finally {
            load()
        }
    }
}

/** A page that only shows a list: the patient's operations, or their bills. */
class ListModel<T>(app: Container, private val from: suspend Api.() -> List<T>) : ScreenModel(app) {
    var all by mutableStateOf(Loaded<List<T>>(loading = true))
        private set
    private var reading: Job? = null

    fun load() {
        reading?.cancel()
        reading = read(all, { all = it }) { api.from() }
    }
}

class DoctorsModel(app: Container) : ScreenModel(app) {
    var doctors by mutableStateOf(Loaded<List<Doctor>>(loading = true))
        private set

    init {
        load()
    }

    fun load() {
        read(doctors, { doctors = it }) { api.doctors() }
    }
}

class TimesModel(app: Container, private val doctorId: Int, workdays: List<Int>) : ScreenModel(app) {
    val days = Clinic.openDays(workdays)
    var day by mutableStateOf(days.firstOrNull())
        private set
    var times by mutableStateOf(Loaded<List<LocalDateTime>>(loading = true))
        private set
    var chosen by mutableStateOf<LocalDateTime?>(null)
    var booked by mutableStateOf(false)
        private set
    private var reading: Job? = null

    init {
        load()
    }

    fun choose(other: LocalDate) {
        day = other
        times = Loaded()
        load()
    }

    fun load() {
        val day = day ?: return
        chosen = null
        reading?.cancel()
        reading = read(times, { times = it }) { api.freeTimes(doctorId, day) }
    }

    fun book() {
        val at = chosen ?: return
        send {
            try {
                api.book(doctorId, at)
                booked = true
                app.messages.trySend(Message.Done.BOOKED)
            } catch (e: Failure) {
                if (e.code == "slot_taken") load()
                throw e
            }
        }
    }
}

/** What a doctor has on one day. */
data class DoctorDay(val visits: List<DoctorVisit>, val operations: List<DoctorOperation> = emptyList())

class ScheduleModel(app: Container) : ScreenModel(app) {
    var day: LocalDate by mutableStateOf(Clinic.today())
        private set
    var plan by mutableStateOf(Loaded<DoctorDay>(loading = true))
        private set
    private var reading: Job? = null

    fun open(other: LocalDate) {
        day = other
        plan = Loaded()
        load()
    }

    fun load(quiet: Boolean = false) {
        if (quiet && plan.loading) return
        val day = day
        reading?.cancel()
        reading = read(plan, { plan = it }, quiet) { DoctorDay(api.schedule(day), api.operations().filter { it.startsAt?.toLocalDate() == day }) }
    }

    fun callIn(visit: DoctorVisit, then: () -> Unit) = send {
        try {
            api.callIn(visit.id)
            then()
        } catch (e: Failure) {
            load()
            throw e
        }
    }
}

/** What the doctor typed for one medicine. */
data class NewMedicine(val name: String, val dose: String, val howLong: String)

class VisitModel(app: Container, private val visitId: Int, private val patientId: Int) : ScreenModel(app) {
    var file by mutableStateOf(Loaded<PatientFile>(loading = true))
        private set
    /** Grows with each medicine that reached the site, so the form knows when to become empty. */
    var added by mutableIntStateOf(0)
        private set
    var finished by mutableStateOf(false)
        private set
    private var reading: Job? = null

    fun load() {
        reading?.cancel()
        reading = read(file, { file = it }) { api.patient(patientId) }
    }

    fun add(medicine: NewMedicine) = send { write(medicine) }

    fun remove(medicine: Medicine) = send {
        api.removeMedicine(visitId, medicine.id)
        load()
    }

    private suspend fun write(medicine: NewMedicine) {
        api.addMedicine(visitId, medicine.name.trim(), medicine.dose.trim(), medicine.howLong.trim())
        added++
        load()
    }

    /** Saves the note, and a medicine that was typed but not added yet. [leave] closes the page after it. */
    fun save(result: Status, note: String, typed: NewMedicine?, leave: Boolean) = send {
        if (typed != null) write(typed)
        api.setResult(visitId, result, note.trim())
        app.messages.trySend(Message.Done.SAVED)
        if (leave) finished = true else load()
    }
}

class AskModel(app: Container, private val patientId: Int) : ScreenModel(app) {
    var sent by mutableStateOf(false)
        private set

    fun ask(name: String, minutes: Int, urgent: Boolean, note: String) = send {
        api.askForOperation(patientId, name.trim(), minutes, urgent, note.trim())
        app.messages.trySend(Message.Done.ASKED)
        sent = true
    }
}

class DoctorOperationsModel(app: Container) : ScreenModel(app) {
    var all by mutableStateOf(Loaded<List<DoctorOperation>>(loading = true))
        private set
    private var reading: Job? = null

    fun load() {
        reading?.cancel()
        reading = read(all, { all = it }) { api.operations() }
    }

    private fun change(message: Message, work: suspend () -> Unit) = send {
        try {
            work()
            app.messages.trySend(message)
        } finally {
            load()
        }
    }

    fun takeBack(operation: DoctorOperation) = change(Message.Done.TAKEN_BACK) { api.takeBackOperation(operation.id) }
    fun start(operation: DoctorOperation) = change(Message.Done.SAVED) { api.startOperation(operation.id) }
    fun finish(operation: DoctorOperation, report: String) = change(Message.Done.SAVED) { api.finishOperation(operation.id, report.trim()) }
}

class FileModel(app: Container, private val patientId: Int) : ScreenModel(app) {
    var file by mutableStateOf(Loaded<PatientFile>(loading = true))
        private set
    var diseases by mutableStateOf(Loaded<List<Disease>>(loading = true))
        private set

    fun load() {
        read(file, { file = it }) { api.patient(patientId) }
        if (diseases.value == null) read(diseases, { diseases = it }) { api.diseases() }
    }

    fun setDisease(disease: Disease, has: Boolean) = send {
        api.setDisease(patientId, disease.id, has)
        file.value?.let { old ->
            file = Loaded(old.copy(diseases = old.diseases.filter { it.id != disease.id } + if (has) listOf(disease) else emptyList()))
        }
    }
}

class AccountModel(app: Container) : ScreenModel(app) {
    /** Signs out on the phone at once. The site is told in the background, and it forgets an unused sign-in by itself anyway. */
    fun signOut() {
        val token = session.signedIn.value?.token ?: return
        app.background.launch {
            try {
                api.signOut(token)
            } catch (_: Failure) {
            }
        }
        session.end()
    }
}
