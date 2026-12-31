package io.github.abdelrahmanzaher74.medicalcenter

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Uses the app on a phone against the real site, with its real database. The site runs on the computer next to the emulator. */
@RunWith(AndroidJUnit4::class)
class WholeAppTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private val app get() = (compose.activity.application as MedicalCenterApp).container
    private fun text(id: Int) = compose.activity.getString(id)
    private fun has(text: String) = compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
    private fun wait(text: String) = compose.waitUntil("\"$text\" on the screen", 60_000) { has(text) }
    private fun wait(id: Int) = wait(text(id))
    private fun last(text: String): SemanticsNodeInteraction {
        wait(text)
        return compose.onAllNodesWithText(text, substring = true).let { it[it.fetchSemanticsNodes().lastIndex] }
    }
    /** Scrolls the list until the text is on the screen. The list may still be on its way from the site. */
    private fun inList(text: String): SemanticsNodeInteraction {
        compose.waitUntil("\"$text\" in the list", 60_000) {
            runCatching { compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(text, substring = true)) }.isSuccess
        }
        return last(text)
    }
    private fun type(label: Int, value: String) = compose.onNode(hasText(text(label)) and hasSetTextAction()).performScrollTo().performTextInput(value)
    private fun signOut() {
        compose.onNodeWithContentDescription(text(R.string.account)).performClick()
        last(text(R.string.sign_out)).performClick()
        wait(R.string.try_as)
    }

    @After fun leaveNobodySignedIn() = compose.runOnUiThread { app.session.end() }

    @Test fun aNewPatientBooksAndTheDoctorSeesIt() {
        val name = "Phone Test ${System.currentTimeMillis() % 1_000_000}"
        wait(R.string.try_as)
        last(text(R.string.new_patient)).performScrollTo().performClick()
        wait(R.string.full_name)
        type(R.string.full_name, name)
        type(R.string.username, "phone-${System.nanoTime()}")
        type(R.string.password, "for this test only")
        last(text(R.string.create_account)).performScrollTo().performClick()

        // Book the last free time on the doctor's third working day from now
        wait(R.string.no_visits)
        last(text(R.string.book)).performClick()
        inList("Dr. Sara Adel").performClick()
        wait(R.string.book_now)
        val formats = Formats(compose.activity.resources.configuration.locales[0])
        val day = Clinic.openDays(runBlocking { app.api.doctors() }.first { it.id == 1 }.days)[2]
        compose.onNodeWithText("${formats.weekday(day)}\n${formats.shortDay(day).substringAfter(' ')}").performClick()
        wait(formats.day(day))
        compose.waitUntil("a free time", 60_000) { compose.onAllNodesWithText(" PM", substring = true).fetchSemanticsNodes().isNotEmpty() }
        last(" PM").performScrollTo().performClick()
        compose.onNode(hasText(text(R.string.book_now)) and isEnabled()).performClick()
        wait(R.string.message_booked)
        wait("Dr. Sara Adel")
        signOut()

        // The doctor finds the patient on that day and opens the file
        last(text(R.string.a_doctor_can)).performScrollTo().performClick()
        wait(R.string.my_schedule)
        while (!has(formats.day(day))) {
            compose.onNodeWithContentDescription(text(R.string.next_day)).performClick()
            compose.waitForIdle()
        }
        inList(name).performClick()
        wait(R.string.write_on_the_day)
        last(text(R.string.whole_file)).performScrollTo().performClick()
        inList(text(R.string.add_disease)).performClick()
        last("Diabetes").performClick()
        compose.waitUntil("the disease in the file", 30_000) { has("Diabetes") }
        compose.onNodeWithContentDescription(text(R.string.back)).performClick()

        // The doctor asks for an operation, and takes it back
        wait(R.string.write_on_the_day)
        last(text(R.string.ask_operation)).performScrollTo().performClick()
        wait(R.string.send_to_reception)
        type(R.string.operation, "Operation of $name")
        last(text(R.string.send_to_reception)).performScrollTo().performClick()
        wait(R.string.message_asked)
        wait(R.string.write_on_the_day)
        compose.onNodeWithContentDescription(text(R.string.back)).performClick()
        wait(R.string.today)
        last(text(R.string.operations)).performClick()
        inList("Operation of $name")
        inList(text(R.string.take_back)).performScrollTo()
        compose.runOnUiThread { app.background.launch { app.api.operations().filter { it.patient == name }.forEach { app.api.takeBackOperation(it.id) } } }
        last(text(R.string.my_schedule)).performClick()

        // Then the doctor changes an earlier visit: a medicine that was not added yet, and the note
        wait(R.string.today)
        last(text(R.string.today)).performClick()
        var shown = Clinic.today()
        fun waitForVisits() = compose.waitUntil("the visits of $shown", 60_000) {
            has(formats.day(shown)) && compose.onAllNodes(hasScrollToNodeAction()).fetchSemanticsNodes().isNotEmpty()
        }
        do {
            shown = shown.minusDays(1)
            compose.onNodeWithContentDescription(text(R.string.previous_day)).performClick()
            waitForVisits()
        } while (!has(text(R.string.status_done)) && shown > Clinic.today().minusDays(7))
        inList(text(R.string.status_done)).performClick()
        wait(R.string.add_medicine)
        type(R.string.medicine, "Syrup for $name")
        type(R.string.dose, "Twice a day")
        val note = "Written on a phone, $name. "
        type(R.string.note, note)
        last(text(R.string.save)).performScrollTo().performClick()
        wait(R.string.message_saved)
        waitForVisits()
        inList(note.trim())
        signOut()
    }

    @Test fun aWrongPasswordIsExplained() {
        wait(R.string.try_as)
        type(R.string.username, "nobody-here")
        type(R.string.password, "wrong password")
        last(text(R.string.sign_in)).performScrollTo().performClick()
        wait(R.string.problem_wrong_password)
    }

    @Test fun theSignInIsKeptEncrypted() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val safe = PhoneSafe(context)
        safe.write("a secret, سر")
        assertEquals("a secret, سر", PhoneSafe(context).read())
        val saved = context.getSharedPreferences("session", 0).all.values.single().toString()
        assertNotNull(saved)
        assertEquals("the text itself is not in the file", false, saved.contains("secret"))
        safe.write(null)
        assertNull(PhoneSafe(context).read())
    }
}
