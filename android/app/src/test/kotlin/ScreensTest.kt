package io.github.abdelrahmanzaher74.medicalcenter

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ViewRootForTest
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
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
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
    private fun show(screen: @Composable () -> Unit) = compose.setContent { MedicalCenterTheme(screen) }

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

    private val visits = listOf(
        PatientVisit(1, at(1, 14), Status.BOOKED, "Dr. Sara Adel", "Cardiologist", 500.0),
        PatientVisit(2, at(3, 11, 30), Status.BOOKED, "Dr. Tarek Fouad", "Dermatologist", 350.0),
        PatientVisit(3, at(-1, 9), Status.DONE, "Dr. Hana Samir", "Family doctor", 200.0, "Heart check (ECG)"),
        PatientVisit(4, at(-4, 16), Status.NO_SHOW, "Dr. Omar Nabil", "Pediatrician", 350.0),
        PatientVisit(5, at(-6, 12), Status.CANCELLED, "Dr. Mariam Lotfy", "Orthopedic surgeon", 450.0),
    )
    private val doctors = listOf(
        Doctor(1, "Dr. Sara Adel", "Cardiologist", "Cardiology", 500.0, listOf(1, 3, 7)), Doctor(2, "Dr. Omar Nabil", "Pediatrician", "Pediatrics", 350.0, listOf(2)),
        Doctor(3, "Dr. Hana Samir", "Family doctor", "General Medicine", 200.0), Doctor(4, "Dr. Tarek Fouad", "Dermatologist", "Dermatology", 350.0),
    )
    private val patients = listOf(
        DoctorVisit(10, at(0, 9), Status.DONE, 2, "أحمد محمود", LocalDate.of(1999, 11, 3), "Ultrasound scan", "Blood pressure is better. Continue the same medicine."),
        DoctorVisit(11, at(0, 9, 30), Status.BOOKED, 4, "Laila Mostafa", LocalDate.of(1975, 8, 30)),
        DoctorVisit(12, at(0, 10), Status.BOOKED, 6, "فاطمة إبراهيم", LocalDate.of(1957, 12, 25), "X-ray"),
    )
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

    @Test fun appointments() {
        val cancelled = mutableListOf<Int>()
        show { AppointmentsScreen(Loaded(visits), false, now, { AccountMenu(null) {} }, {}, {}) { cancelled += it.id } }
        picture("appointments")
        compose.onAllNodesWithText(text(R.string.cancel_visit))[0].performClick()
        node(R.string.cancel_question).assertIsDisplayed()
        assertEquals("nothing happens before the answer", emptyList<Int>(), cancelled)
        compose.onAllNodesWithText(text(R.string.cancel_visit)).let { it[it.fetchSemanticsNodes().lastIndex] }.performClick()
        assertEquals(listOf(1), cancelled)
    }

    @Test fun appointmentsWithoutAConnection() {
        var again = 0
        show { AppointmentsScreen(Loaded(problem = Failure.OFFLINE), false, now, {}, { again++ }, {}) {} }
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
        val results = mutableListOf<Triple<Int, Status, String>>()
        show { ScheduleScreen(today, today, Loaded(patients), false, { AccountMenu(null) {} }, {}, {}, {}) { visit, status, note -> results += Triple(visit.id, status, note) } }
        picture("schedule")
        firstInList(R.string.did_not_come, hasClickAction()).performClick()
        firstInList(R.string.done, hasClickAction()).performClick()
        firstInList(R.string.note, hasSetTextAction()).performTextInput("Rest")
        picture("note")
        firstInList(R.string.finish_visit, hasClickAction()).performClick()
        assertEquals(listOf(Triple(11, Status.NO_SHOW, ""), Triple(11, Status.DONE, "Rest")), results)
    }

    @Test fun tomorrowsVisitsCannotBeFinished() {
        show { ScheduleScreen(today.plusDays(1), today, Loaded(patients), false, {}, {}, {}, {}) { _, _, _ -> } }
        assertEquals(0, compose.onAllNodesWithText(text(R.string.did_not_come)).fetchSemanticsNodes().size)
    }

    @Test fun patientFile() {
        val changes = mutableListOf<Pair<String, Boolean>>()
        val file = PatientFile(2, "أحمد محمود", LocalDate.of(1999, 11, 3), "M", "01900000002", "A+", diseases.take(1), patients.take(1))
        show { FileScreen(file.name, Loaded(file), diseases, false, {}, {}) { disease, has -> changes += disease.name to has } }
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
