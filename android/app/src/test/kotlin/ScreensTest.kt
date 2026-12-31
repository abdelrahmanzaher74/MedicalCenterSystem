package io.github.abdelrahmanzaher74.medicalcenter

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@Config(qualifiers = "en-rUS-ldltr-w390dp-h844dp-440dpi") class EnglishScreensTest : Screens("en")
@Config(qualifiers = "ar-rEG-ldrtl-w390dp-h844dp-440dpi") class ArabicScreensTest : Screens("ar")
@Config(qualifiers = "ar-rEG-ldrtl-w360dp-h640dp-night-320dpi", fontScale = 1.6f) class LargeDarkArabicScreensTest : Screens("ar-large-dark")

/** Draws every screen on the computer, uses it, and saves a picture in build/screenshots. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class)
abstract class Screens(private val folder: String) {
    @get:Rule val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val now = LocalDateTime.of(2026, 12, 31, 9, 40)
    private val today = now.toLocalDate()
    private fun at(day: Long, hour: Int, minute: Int = 0) = today.plusDays(day).atTime(hour, minute)
    private fun text(id: Int, vararg values: Any) = context.getString(id, *values)
    private fun node(id: Int, vararg values: Any) = compose.onNodeWithText(text(id, *values))
    private fun firstInList(id: Int, kind: SemanticsMatcher): SemanticsNodeInteraction {
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(text(id)) and kind)
        return compose.onAllNodes(hasText(text(id)) and kind).onFirst().performScrollTo()
    }
    private fun show(screen: @Composable () -> Unit) = compose.setContent {
        MedicalCenterTheme { Surface(color = MaterialTheme.colorScheme.background, content = screen) }
    }

    /** Saves a picture of the screen, and checks that a screen reader has a name for every button on it. */
    private fun picture(name: String) {
        compose.waitForIdle()
        val nameless = compose.onAllNodes(hasClickAction()).fetchSemanticsNodes().filter {
            it.config.getOrNull(SemanticsProperties.Text).isNullOrEmpty() && it.config.getOrNull(SemanticsProperties.ContentDescription).isNullOrEmpty()
        }
        assertEquals("buttons without a name", emptyList<Any>(), nameless.map { it.boundsInRoot })
        val screen = (compose.onRoot().fetchSemanticsNode().root as ViewRootForTest).view
        val bitmap = Bitmap.createBitmap(screen.width, screen.height, Bitmap.Config.ARGB_8888)
        compose.runOnIdle { screen.draw(Canvas(bitmap)) }
        val file = File("build/screenshots/$folder/$name.png").apply { parentFile?.mkdirs() }
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** The demo's records come in the language of the phone. What people type stays as it is. */
    private fun demo(english: String, arabic: String) = if (context.resources.configuration.locales[0].language == "ar") arabic else english
    private val repair = demo("Valve repair", "إصلاح صمام القلب")
    private val laila = demo("Laila Mostafa", "ليلى مصطفى")
    private val catheter = demo("Heart catheter", "قسطرة القلب")
    private val pills = listOf(Medicine(1, "Amlodipine 5 mg", "1 tablet every morning", "30 days"), Medicine(2, "Paracetamol 500 mg", "When it hurts, up to 3 a day"))
    private val visits = listOf(
        PatientVisit(1, at(1, 14), Status.BOOKED, "Dr. Sara Adel", "Cardiologist", 500.0, doctorId = 1),
        PatientVisit(2, at(3, 11, 30), Status.BOOKED, "Dr. Tarek Fouad", "Dermatologist", 350.0, doctorId = 4),
        PatientVisit(3, at(-1, 9), Status.DONE, "Dr. Hana Samir", "Family doctor", 200.0, "Heart check (ECG)", 3, medicines = pills),
        PatientVisit(4, at(-4, 16), Status.NO_SHOW, "Dr. Omar Nabil", "Pediatrician", 350.0, doctorId = 2),
        PatientVisit(5, at(-6, 12), Status.CANCELLED, "Dr. Mariam Lotfy", "Orthopedic surgeon", 450.0, doctorId = 5),
    )
    private val myOperations = listOf(
        PatientOperation(1, "Gallbladder removal", Stage.REQUESTED, null, 90, null, 6, "Dr. Khaled Mansour"),
        PatientOperation(2, "Knee arthroscopy", Stage.PLANNED, at(4, 9), 120, "Room 2", 5, "Dr. Mariam Lotfy", 18_000.0, "Do not eat or drink after midnight. Come one hour early."),
        PatientOperation(3, "Mole removal", Stage.DONE, at(-20, 13), 30, "Room 3", 4, "Dr. Tarek Fouad", 1_500.0),
    )
    private val bills = listOf(
        Bill(9, at(0, 9), "Dr. Mariam Lotfy", "Knee arthroscopy", null, 18_000.0, 5_000.0, 13_000.0, listOf(Payment(5_000.0, "Cash", at(0, 9)), Payment(500.0, "Card", at(-1, 9), true))),
        Bill(8, at(-1, 9), "Dr. Hana Samir", null, "Heart check (ECG)", 500.0, 500.0, 0.0, listOf(Payment(500.0, "Card", at(-1, 10)))),
    )
    private val operations = listOf(
        DoctorOperation(1, "Pacemaker check", Stage.REQUESTED, true, null, 60, null, 4, laila, "This week if there is a free room"),
        DoctorOperation(2, catheter, Stage.PLANNED, false, at(0, 12), 90, demo("Room 1", "غرفة 1"), 6, "فاطمة إبراهيم"),
        DoctorOperation(3, repair, Stage.RUNNING, false, at(0, 8), 60, demo("Room 2", "غرفة 2"), 2, "أحمد محمود"),
        DoctorOperation(4, "Pacemaker", Stage.PLANNED, false, at(5, 10), 120, "Room 1", 2, "أحمد محمود"),
        DoctorOperation(5, catheter, Stage.DONE, false, at(-3, 10), 60, "Room 1", 2, "أحمد محمود", null, "No problems. Home the next day."),
    )
    private val doctors = listOf(
        Doctor(1, "Dr. Sara Adel", "Cardiologist", "Cardiology", 500.0, listOf(1, 3, 7)), Doctor(2, "Dr. Omar Nabil", "Pediatrician", "Pediatrics", 350.0, listOf(2)),
        Doctor(3, "Dr. Hana Samir", "Family doctor", "General Medicine", 200.0), Doctor(4, "Dr. Tarek Fouad", "Dermatologist", "Dermatology", 350.0),
    )
    private val patients = listOf(
        DoctorVisit(10, at(0, 9), Status.DONE, 2, "أحمد محمود", LocalDate.of(1999, 11, 3), demo("Ultrasound scan", "أشعة سونار"),
            demo("Blood pressure is better. Continue the same medicine.", "ضغط الدم أفضل. الاستمرار على نفس العلاج."), medicines = pills),
        DoctorVisit(11, at(0, 9, 30), Status.BOOKED, 4, laila, LocalDate.of(1975, 8, 30), place = Place.INSIDE),
        DoctorVisit(12, at(0, 10), Status.BOOKED, 6, "فاطمة إبراهيم", LocalDate.of(1957, 12, 25), demo("X-ray", "أشعة سينية"), place = Place.WAITING),
        DoctorVisit(13, at(0, 14), Status.BOOKED, 1, "Mona Ali", LocalDate.of(1990, 1, 2)),
    )
    private val file = PatientFile(2, "أحمد محمود", LocalDate.of(1999, 11, 3), "M", "01900000002", "A+", listOf(Disease(1, "Diabetes")), patients.take(1), operations.takeLast(1))
    private val diseases = listOf(Disease(1, "Diabetes"), Disease(2, "Hypertension"), Disease(3, "Asthma"))

    @Test fun signIn() {
        val tries = mutableListOf<Pair<String, String>>()
        show { SignInScreen(false, null, false, { username, password -> tries += username to password }) {} }
        picture("sign-in")
        node(R.string.a_doctor).performScrollTo().performClick()
        node(R.string.username).performScrollTo().performTextInput("mona")
        node(R.string.password).performScrollTo().performTextInput("a long password")
        compose.onAllNodesWithText(text(R.string.sign_in))[1].performScrollTo().performClick()
        assertEquals(listOf("demo-doctor" to "Demo123", "mona" to "a long password"), tries)
    }

    @Test fun signInExplainsALongWait() {
        compose.mainClock.autoAdvance = false
        show { SignInScreen(true, null, false, { _, _ -> }) {} }
        compose.mainClock.advanceTimeBy(1_000)
        assertEquals(0, compose.onAllNodesWithText(text(R.string.waking)).fetchSemanticsNodes().size)
        compose.mainClock.advanceTimeBy(4_000)
        assertEquals(1, compose.onAllNodesWithText(text(R.string.waking)).fetchSemanticsNodes().size)
    }

    @Test fun signUpShowsWhatIsWrong() {
        show { SignUpScreen(false, "username_used", {}) { _, _, _, _ -> } }
        node(R.string.problem_username_used).performScrollTo().assertIsDisplayed()
        picture("sign-up")
    }

    private fun patientTabs(here: Int) = @Composable { Tabs(listOf(R.drawable.calendar to R.string.visits, R.drawable.operations to R.string.operations, R.drawable.bill to R.string.bills), here) {} }
    private fun doctorTabs(here: Int) = @Composable { Tabs(listOf(R.drawable.calendar to R.string.my_schedule, R.drawable.operations to R.string.operations), here) {} }

    @Test fun appointments() {
        val cancelled = mutableListOf<Int>()
        show { AppointmentsScreen(Loaded(visits), false, now, { AccountMenu(null) {} }, patientTabs(0), {}, {}) { cancelled += it.id } }
        picture("appointments")
        compose.onAllNodesWithText(text(R.string.cancel_visit))[0].performClick()
        node(R.string.cancel_question).assertIsDisplayed()
        assertEquals("nothing happens before the answer", emptyList<Int>(), cancelled)
        compose.onAllNodesWithText(text(R.string.cancel_visit)).let { it[it.fetchSemanticsNodes().lastIndex] }.performClick()
        assertEquals(listOf(1), cancelled)
        // With large letters the button may stop behind "Book a visit", so this presses it like a screen reader
        firstInList(R.string.prescription, hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Paracetamol", substring = true))
        picture("prescription")
    }

    @Test fun thePatientSeesTheWaitingLine() {
        var visit by mutableStateOf(visits[0].copy(startsAt = at(0, 9), place = Place.WAITING, ahead = 3))
        show { AppointmentsScreen(Loaded(listOf(visit) + visits.drop(1)), false, now, { AccountMenu(null) {} }, patientTabs(0), {}, {}) {} }
        compose.onNodeWithText(context.resources.getQuantityString(R.plurals.before_you, 3, "3")).assertIsDisplayed()
        picture("waiting")
        assertEquals("the visit in the line cannot be cancelled here", 1, compose.onAllNodesWithText(text(R.string.cancel_visit)).fetchSemanticsNodes().size)
        visit = visit.copy(ahead = 0)
        node(R.string.you_are_next).assertIsDisplayed()
        visit = visit.copy(place = Place.INSIDE, ahead = null)
        node(R.string.your_turn).assertIsDisplayed()
    }

    @Test fun patientOperations() {
        show { PatientOperationsScreen(Loaded(myOperations), { AccountMenu(null) {} }, patientTabs(1)) {} }
        node(R.string.reception_chooses).assertIsDisplayed()
        picture("my-operations")
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("midnight", substring = true))
    }

    @Test fun patientBills() {
        var shown by mutableStateOf(bills)
        show { BillsScreen(Loaded(shown), { AccountMenu(null) {} }, patientTabs(2)) {} }
        node(R.string.left_to_pay, text(R.string.price, "13,000")).assertIsDisplayed()
        picture("bills")
        shown = bills.drop(1)
        node(R.string.all_paid).assertIsDisplayed()
        shown = emptyList()
        node(R.string.no_bills).assertIsDisplayed()
    }

    @Test fun appointmentsWithoutAConnection() {
        var again = 0
        show { AppointmentsScreen(Loaded(problem = Failure.OFFLINE), false, now, {}, patientTabs(0), { again++ }, {}) {} }
        picture("offline")
        node(R.string.try_again).performClick()
        assertEquals(1, again)
    }

    @Test fun chooseADoctor() {
        var chosen: Doctor? = null
        show { DoctorsScreen(Loaded(doctors), {}, {}) { chosen = it } }
        picture("doctors")
        compose.onNodeWithText("Dr. Omar Nabil").performClick()
        assertEquals(2, chosen?.id)
    }

    private val days = listOf(3L, 6, 10, 13, 17).map { today.plusDays(it) }
    private val times = listOf(at(3, 11), at(3, 11, 30), at(3, 13), at(3, 13, 30), at(3, 14), at(3, 15, 30))

    @Test fun chooseATime() {
        var chosen: LocalDateTime? = null
        show { TimesScreen("Dr. Sara Adel", "Cardiologist", 500.0, days, days[0], Loaded(times), null, false, {}, {}, {}, { chosen = it }) {} }
        node(R.string.book_now).assertIsNotEnabled()
        compose.onNodeWithText(Formats(context.resources.configuration.locales[0]).time(times[2])).performScrollTo().performClick()
        assertEquals(times[2], chosen)
    }

    @Test fun bookATime() {
        var booked = 0
        show { TimesScreen("Dr. Sara Adel", "Cardiologist", 500.0, days, days[0], Loaded(times), times[2], false, {}, {}, {}, {}) { booked++ } }
        picture("times")
        node(R.string.book_now).assertIsEnabled().performClick()
        assertEquals(1, booked)
    }

    @Test fun schedule() {
        val called = mutableListOf<Int>()
        val opened = mutableListOf<Int>()
        val plan = DoctorDay(patients, operations.filter { it.startsAt?.toLocalDate() == today })
        show { ScheduleScreen(today, today, Loaded(plan), false, { AccountMenu(null) {} }, doctorTabs(0), {}, {}, { opened += it.id }) { called += it.id } }
        picture("schedule")
        firstInList(R.string.call_in, hasClickAction()).performClick()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Mona Ali", substring = true))
        compose.onNodeWithText("Mona Ali").performClick()
        assertEquals(listOf(12), called)
        assertEquals(listOf(13), opened)
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(repair, substring = true))
    }

    private data class Saved(val result: Status, val note: String, val typed: NewMedicine?, val leave: Boolean)

    private fun visit(visit: DoctorVisit, day: LocalDate = today, saved: MutableList<Any> = mutableListOf()) = show {
        var added by remember { mutableIntStateOf(0) }
        VisitScreen(visit.patient, visit.id, Loaded(file.copy(birthDate = visit.birthDate, visits = listOf(visit))), day, added, false, {}, {}, {}, {}, { saved += it; added++ }, { saved += it }) { result, note, typed, leave ->
            saved += Saved(result, note, typed, leave)
        }
    }
    private fun type(label: Int, value: String) = compose.onNode(hasText(text(label)) and hasSetTextAction()).performScrollTo().performTextInput(value)

    @Test fun theDoctorWritesAPrescription() {
        val saved = mutableListOf<Any>()
        visit(patients[1].copy(medicines = pills.take(1)), saved = saved)
        picture("visit")
        node(R.string.add_medicine).performScrollTo().assertIsNotEnabled()
        type(R.string.medicine, "Made-up syrup")
        node(R.string.finish_visit).performScrollTo().assertIsNotEnabled()
        type(R.string.dose, "Twice a day")
        node(R.string.add_medicine).performScrollTo().performClick()
        node(R.string.add_medicine).assertIsNotEnabled()
        type(R.string.medicine, "Not added yet")
        type(R.string.dose, "Once a day")
        type(R.string.note, "Rest")
        node(R.string.finish_visit).performScrollTo()
        picture("visit-end")
        node(R.string.finish_visit).performClick()
        assertEquals(listOf<Any>(NewMedicine("Made-up syrup", "Twice a day", ""), Saved(Status.DONE, "Rest", NewMedicine("Not added yet", "Once a day", ""), true)), saved)
        assertEquals("a patient who is inside did come", 0, compose.onAllNodesWithText(text(R.string.did_not_come)).fetchSemanticsNodes().size)
    }

    @Test fun aPatientWhoDidNotCome() {
        val saved = mutableListOf<Any>()
        visit(patients[3], saved = saved)
        node(R.string.did_not_come).performScrollTo().performClick()
        assertEquals(listOf<Any>(Saved(Status.NO_SHOW, "", null, true)), saved)
    }

    @Test fun aPatientWhoCameAfterAll() {
        val saved = mutableListOf<Any>()
        visit(patients[3].copy(status = Status.NO_SHOW), saved = saved)
        node(R.string.came_after_all).performScrollTo().performClick()
        assertEquals(listOf<Any>(Saved(Status.BOOKED, "", null, false)), saved)
    }

    @Test fun tomorrowsVisitsCannotBeWritten() {
        visit(patients[3], today.minusDays(1))
        node(R.string.write_on_the_day).performScrollTo().assertIsDisplayed()
        assertEquals(0, compose.onAllNodesWithText(text(R.string.did_not_come)).fetchSemanticsNodes().size)
        assertEquals(0, compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size)
    }

    @Test fun askForAnOperation() {
        val asked = mutableListOf<Any>()
        show { AskScreen("Laila Mostafa", false, {}) { name, minutes, urgent, note -> asked.add(listOf(name, minutes, urgent, note)) } }
        node(R.string.send_to_reception).performScrollTo().assertIsNotEnabled()
        type(R.string.operation, "Heart catheter")
        compose.onNodeWithContentDescription(text(R.string.longer)).performScrollTo().performClick().performClick()
        node(R.string.urgent).performScrollTo().performClick()
        type(R.string.note_for_reception, "Mornings only")
        picture("ask")
        node(R.string.send_to_reception).performScrollTo().performClick()
        assertEquals(listOf<Any>(listOf("Heart catheter", 120, true, "Mornings only")), asked)
    }

    @Test fun doctorOperations() {
        val changes = mutableListOf<Any>()
        show {
            DoctorOperationsScreen(
                Loaded(operations), today, false, { AccountMenu(null) {} }, doctorTabs(1), {}, { changes += "file ${it.patientId}" }, { changes += "back ${it.id}" }, { changes += "start ${it.id}" },
            ) { operation, report -> changes += "end ${operation.id} $report" }
        }
        picture("operations")
        firstInList(R.string.end_operation, hasClickAction()).performClick()
        firstInList(R.string.report, hasSetTextAction()).performTextInput("Went well")
        firstInList(R.string.end_operation, hasClickAction()).performClick()
        firstInList(R.string.start, hasClickAction()).performClick()
        assertEquals("only today's operation can start", 1, compose.onAllNodesWithText(text(R.string.start)).fetchSemanticsNodes().size)
        firstInList(R.string.take_back, hasClickAction()).performClick()
        firstInList(R.string.edit_report, hasClickAction()).performClick()
        firstInList(R.string.save, hasClickAction()).performClick()
        assertEquals(listOf<Any>("end 3 Went well", "start 2", "back 1", "end 5 No problems. Home the next day."), changes)
    }

    @Test fun patientFile() {
        val changes = mutableListOf<Pair<String, Boolean>>()
        show { FileScreen(file.name, Loaded(file), diseases, false, {}, {}, {}) { disease, has -> changes += disease.name to has } }
        picture("file")
        compose.onNodeWithText("Diabetes").performClick()
        node(R.string.add_disease).performClick()
        compose.onNodeWithText("Asthma").performClick()
        assertEquals(listOf("Diabetes" to false, "Asthma" to true), changes)
    }

    @Test fun receptionIsSentToTheWebsite() {
        var opened = 0
        show { WebsiteScreen({ AccountMenu(null) {} }) { opened++ } }
        picture("website")
        node(R.string.open_website).performClick()
        assertEquals(1, opened)
    }
}
