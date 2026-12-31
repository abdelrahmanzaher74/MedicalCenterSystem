package io.github.abdelrahmanzaher74.medicalcenter

import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

/** The app's side of the API, against a small server that answers what each test needs. */
class ApiTest {
    private val site = MockWebServer()
    private var token: String? = "secret"
    private var now = 0L
    private lateinit var api: Api

    @Before fun start() {
        site.start()
        api = Api(site.url("/"), { token }, patience = 3_000, pause = 20, clock = { now })
        now = 100_000_000
    }

    @After fun stop() = site.close()

    private fun json(text: String, status: Int = 200) = site.enqueue(MockResponse.Builder().code(status).addHeader("Content-Type", "application/json;charset=UTF-8").body(text).build())
    private fun health() = site.enqueue(MockResponse.Builder().addHeader("Content-Type", "text/plain").body("ok").build())
    private fun sleepingHost(status: Int = 503) = site.enqueue(MockResponse.Builder().code(status).addHeader("Content-Type", "text/html").body("<h1>Starting</h1>").build())
    private fun failure(call: suspend () -> Unit): String = try {
        runBlocking { call() }
        "no failure"
    } catch (e: Failure) {
        e.code
    }

    @Test fun readsAppointmentsAndSendsTheToken() = runBlocking {
        json("""[{"id":7,"startsAt":"2026-12-31T10:30:00","status":"NO_SHOW","doctorId":1,"doctor":"Dr. Sara Adel","price":500.00,"payment":"Cash","new":{}}]""")
        val visit = api.appointments().single()
        assertEquals(PatientVisit(7, LocalDateTime.of(2026, 12, 31, 10, 30), Status.NO_SHOW, "Dr. Sara Adel", price = 500.0, doctorId = 1), visit)
        val call = site.takeRequest()
        assertEquals("/api/v1/appointments", call.target)
        assertEquals("Bearer secret", call.headers["Authorization"])
    }

    @Test fun readsTheNewPartsOfAVisit() = runBlocking {
        json("""[{"id":7,"startsAt":"2026-12-31T10:30:00","status":"BOOKED","place":"WAITING","ahead":2,"doctorId":1,"doctor":"د. سارة","medicines":[{"id":4,"name":"Syrup","dose":"1 a day"}]}]""")
        val visit = api.appointments().single()
        assertEquals(Triple(Place.WAITING, 2, listOf(Medicine(4, "Syrup", "1 a day"))), Triple(visit.place, visit.ahead, visit.medicines))
        assertEquals("the made-up records come in the phone's language", java.util.Locale.getDefault().toLanguageTag(), site.takeRequest().headers["Accept-Language"])
    }

    @Test fun readsBillsAndOperations() = runBlocking {
        json("""[{"id":3,"createdAt":"2026-12-31T10:30:00","doctor":"D","operation":"O","amount":900.00,"paid":400,"left":500.0,"payments":[{"amount":400,"method":"Cash","paidAt":"2026-12-31T11:00:00","returned":false}]}]""")
        assertEquals(500.0, api.bills().single().left, 0.0)
        json("""[{"id":5,"name":"O","status":"REQUESTED","minutes":60,"doctorId":1,"doctor":"D"}]""")
        assertNull(api.myOperations().single().startsAt)
        json("""[{"id":5,"name":"O","status":"RUNNING","urgent":true,"startsAt":"2026-12-31T08:00:00","minutes":60,"room":"Room 1","patientId":2,"patient":"P"}]""")
        assertEquals(Stage.RUNNING, api.operations().single().status)
    }

    @Test fun sendsWhatTheDoctorWrites() = runBlocking {
        health()
        repeat(4) { json("""{"ok":true}""") }
        api.addMedicine(7, "Syrup", "1 a day", "")
        api.removeMedicine(7, 4)
        api.askForOperation(2, "O", 90, true, "")
        api.finishOperation(5, "Fine")
        site.takeRequest()
        val calls = List(4) { site.takeRequest() }.map { "${it.method} ${it.target.removePrefix("/api/v1/")} ${it.body?.utf8()}" }
        assertEquals(
            listOf(
                """POST appointments/7/medicines {"name":"Syrup","dose":"1 a day","howLong":""}""", "DELETE appointments/7/medicines/4 {}",
                """POST operations {"patientId":"2","name":"O","minutes":"90","urgent":"true","note":""}""", """POST operations/5/finish {"report":"Fine"}""",
            ), calls,
        )
    }

    @Test fun waitsForASleepingSite() = runBlocking {
        sleepingHost()
        sleepingHost(200)
        sleepingHost(502)
        json("""["2027-01-03T11:00:00"]""")
        assertEquals(listOf(LocalDateTime.of(2027, 1, 3, 11, 0)), api.freeTimes(2, LocalDate.of(2027, 1, 3)))
        assertEquals(4, site.requestCount)
        assertEquals("/api/v1/doctors/2/slots?date=2027-01-03", site.takeRequest().target)
    }

    /** What Railway really sends in the site's place. It is JSON, but not from the site. */
    @Test fun waitsWhenTheHostAnswersInJson() = runBlocking {
        for (status in listOf(502, 404)) {
            val text = """{"status":"error","code":$status,"message":"Application failed to respond","request_id":"x"}"""
            site.enqueue(MockResponse.Builder().code(status).addHeader("Content-Type", "application/json").addHeader("X-Railway-Fallback", "true").body(text).build())
        }
        json("""{"status":"error","code":502}""", 502)
        json("[]")
        assertEquals(emptyList<PatientVisit>(), api.appointments())
        assertEquals(4, site.requestCount)
    }

    @Test fun wakesTheSiteBeforeAChangeAndSendsTheChangeOnce() = runBlocking {
        sleepingHost()
        health()
        json("""{"id":12}""")
        api.book(3, LocalDateTime.of(2027, 1, 3, 11, 0))
        assertEquals(listOf("/health", "/health", "/api/v1/appointments"), List(3) { site.takeRequest() }.map { it.target })

        // The site just answered, so it is awake
        json("""{"ok":true}""")
        api.cancel(12)
        assertEquals("/api/v1/appointments/12/cancel", site.takeRequest().target)
        assertEquals(4, site.requestCount)
    }

    @Test fun neverSendsAChangeTwice() {
        health()
        sleepingHost()
        assertEquals(Failure.NO_SERVER, failure { api.cancel(12) })
        assertEquals(2, site.requestCount)
    }

    @Test fun givesUpOnASiteThatNeverAnswers() {
        repeat(200) { sleepingHost() }
        api = Api(site.url("/"), { token }, patience = 200, pause = 20)
        assertEquals(Failure.NO_SERVER, failure { api.doctors() })
    }

    @Test fun tellsWhyTheSiteRefused() {
        health()
        json("""{"code":"slot_taken","message":"This time is not free any more"}""", 409)
        assertEquals("slot_taken", failure { api.book(1, LocalDateTime.of(2027, 1, 3, 11, 0)) })
        json("""{"code":"signed_out","message":"Sign in first"}""", 401)
        assertEquals(Failure.SIGNED_OUT, failure { api.appointments() })
        json("not json")
        assertEquals("server", failure { api.appointments() })
    }

    @Test fun signsInWithoutAToken() = runBlocking {
        token = null
        health()
        json("""{"token":"new","me":{"username":"demo-doctor","name":"Dr. Sara Adel","role":"DOCTOR","demo":true}}""")
        assertEquals(SignedIn("new", Me("demo-doctor", "Dr. Sara Adel", Role.DOCTOR, true)), api.signIn("demo-doctor", "Demo123"))
        site.takeRequest()
        val call = site.takeRequest()
        assertNull(call.headers["Authorization"])
        assertEquals("""{"username":"demo-doctor","password":"Demo123"}""", call.body?.utf8())
    }

    @Test fun saysWhenThereIsNoConnection() {
        site.close()
        assertEquals(Failure.OFFLINE, failure { api.appointments() })
    }
}
