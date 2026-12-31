package io.github.abdelrahmanzaher74.medicalcenter

import java.io.IOException
import java.net.SocketTimeoutException
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encodeToString
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response

enum class Role { ADMIN, RECEPTION, DOCTOR, PATIENT }
enum class Status { BOOKED, DONE, CANCELLED, NO_SHOW }
/** Where a patient is between the door and the doctor, on the day of the visit. */
enum class Place { WAITING, INSIDE }
enum class Stage { REQUESTED, PLANNED, RUNNING, DONE, CANCELLED }

@Serializable
data class Me(val username: String, val name: String, val role: Role, val demo: Boolean = false)

@Serializable
data class SignedIn(val token: String, val me: Me)

/** [days] are the weekdays the doctor works, from 1 for Monday to 7 for Sunday. */
@Serializable
data class Doctor(
    val id: Int, val name: String, val specialization: String? = null, val department: String = "", val price: Double? = null, val days: List<Int> = emptyList(),
)

@Serializable
data class Medicine(val id: Int, val name: String, val dose: String, val howLong: String? = null)

/** While the patient waits, [ahead] counts the people the doctor sees before them. */
@Serializable
data class PatientVisit(
    val id: Int, @Serializable(TimeText::class) val startsAt: LocalDateTime, val status: Status, val doctor: String,
    val specialization: String? = null, val price: Double? = null, val service: String? = null, val doctorId: Int = 0,
    val place: Place? = null, val ahead: Int? = null, val medicines: List<Medicine> = emptyList(),
)

@Serializable
data class DoctorVisit(
    val id: Int, @Serializable(TimeText::class) val startsAt: LocalDateTime, val status: Status, val patientId: Int, val patient: String,
    @Serializable(DayText::class) val birthDate: LocalDate? = null, val service: String? = null, val note: String? = null,
    val place: Place? = null, val medicines: List<Medicine> = emptyList(),
)

/** An operation of the patient who is signed in. Without [startsAt], reception did not choose its time yet. */
@Serializable
data class PatientOperation(
    val id: Int, val name: String, val status: Stage, @Serializable(TimeText::class) val startsAt: LocalDateTime? = null, val minutes: Int,
    val room: String? = null, val doctorId: Int, val doctor: String, val price: Double? = null, val instructions: String? = null,
)

@Serializable
data class DoctorOperation(
    val id: Int, val name: String, val status: Stage, val urgent: Boolean = false, @Serializable(TimeText::class) val startsAt: LocalDateTime? = null,
    val minutes: Int, val room: String? = null, val patientId: Int, val patient: String, val requestNote: String? = null, val report: String? = null,
)

/** [operation] is its name, or null when the bill is for a visit. */
@Serializable
data class Bill(
    val id: Int, @Serializable(TimeText::class) val createdAt: LocalDateTime, val doctor: String, val operation: String? = null, val service: String? = null,
    val amount: Double, val paid: Double, val left: Double, val payments: List<Payment> = emptyList(),
)

@Serializable
data class Payment(val amount: Double, val method: String, @Serializable(TimeText::class) val paidAt: LocalDateTime, val returned: Boolean = false)

@Serializable
data class Disease(val id: Int, val name: String)

@Serializable
data class PatientFile(
    val id: Int, val name: String, @Serializable(DayText::class) val birthDate: LocalDate? = null, val gender: String? = null, val phone: String? = null,
    val bloodType: String? = null, val diseases: List<Disease> = emptyList(), val visits: List<DoctorVisit> = emptyList(),
    val operations: List<DoctorOperation> = emptyList(),
)

/** The site refused, or could not be reached. [code] is one of the API's codes, or [OFFLINE] or [NO_SERVER]. */
class Failure(val code: String) : Exception(code) {
    companion object {
        const val OFFLINE = "offline"
        const val NO_SERVER = "no_server"
        const val SIGNED_OUT = "signed_out"
    }
}

/**
 * Talks to the site's API, which docs/api.md describes.
 *
 * The free host puts the site to sleep when nobody uses it, and waking up takes a while. During that time the host itself
 * answers, or keeps the call waiting. So the app reads again until the site answers, and wakes the site before a call that changes
 * something, because such a call must not be sent twice.
 */
class Api(
    private val server: HttpUrl,
    private val token: () -> String?,
    private val patience: Long = 100_000,
    private val pause: Long = 3_000,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS).readTimeout(patience, TimeUnit.MILLISECONDS).callTimeout(patience, TimeUnit.MILLISECONDS)
        .build()
    @Volatile private var lastAnswer = 0L

    suspend fun signIn(username: String, password: String): SignedIn = send("POST", "login", mapOf("username" to username, "password" to password))
    suspend fun signUp(name: String, username: String, password: String, phone: String): SignedIn =
        send("POST", "signup", mapOf("name" to name, "username" to username, "password" to password, "phone" to phone))
    suspend fun signOut(token: String) = send<Unit>("POST", "logout", token = token)

    suspend fun doctors(): List<Doctor> = send("GET", "doctors")
    suspend fun freeTimes(doctorId: Int, day: LocalDate): List<LocalDateTime> = send<List<String>>("GET", "doctors/$doctorId/slots?date=$day").map(LocalDateTime::parse)
    suspend fun appointments(): List<PatientVisit> = send("GET", "appointments")
    suspend fun book(doctorId: Int, at: LocalDateTime) = send<Unit>("POST", "appointments", mapOf("doctorId" to "$doctorId", "startsAt" to "$at"))
    suspend fun cancel(appointmentId: Int) = send<Unit>("POST", "appointments/$appointmentId/cancel")

    suspend fun myOperations(): List<PatientOperation> = send("GET", "operations")
    suspend fun bills(): List<Bill> = send("GET", "bills")

    suspend fun schedule(day: LocalDate): List<DoctorVisit> = send("GET", "schedule?date=$day")
    suspend fun setResult(appointmentId: Int, result: Status, note: String) =
        send<Unit>("POST", "appointments/$appointmentId/result", mapOf("result" to result.name, "note" to note))
    suspend fun callIn(appointmentId: Int) = send<Unit>("POST", "appointments/$appointmentId/call")
    suspend fun addMedicine(appointmentId: Int, name: String, dose: String, howLong: String) =
        send<Unit>("POST", "appointments/$appointmentId/medicines", mapOf("name" to name, "dose" to dose, "howLong" to howLong))
    suspend fun removeMedicine(appointmentId: Int, medicineId: Int) = send<Unit>("DELETE", "appointments/$appointmentId/medicines/$medicineId")
    suspend fun operations(): List<DoctorOperation> = send("GET", "operations")
    suspend fun askForOperation(patientId: Int, name: String, minutes: Int, urgent: Boolean, note: String) =
        send<Unit>("POST", "operations", mapOf("patientId" to "$patientId", "name" to name, "minutes" to "$minutes", "urgent" to "$urgent", "note" to note))
    suspend fun takeBackOperation(id: Int) = send<Unit>("POST", "operations/$id/cancel")
    suspend fun startOperation(id: Int) = send<Unit>("POST", "operations/$id/start")
    suspend fun finishOperation(id: Int, report: String) = send<Unit>("POST", "operations/$id/finish", mapOf("report" to report))
    suspend fun patient(id: Int): PatientFile = send("GET", "patients/$id")
    suspend fun diseases(): List<Disease> = send("GET", "diseases")
    suspend fun setDisease(patientId: Int, diseaseId: Int, has: Boolean) =
        send<Unit>(if (has) "PUT" else "DELETE", "patients/$patientId/diseases/$diseaseId")

    /** Waits until the site answers. Does nothing when it answered a short while ago. */
    suspend fun wake() {
        if (clock() - lastAnswer > STAYS_AWAKE) read("health")
    }

    private suspend inline fun <reified T> send(method: String, path: String, body: Map<String, String>? = null, token: String? = token()): T {
        val text = if (method == "GET") read("api/v1/$path", token) else {
            wake()
            once(method, "api/v1/$path", body, token) ?: throw Failure(Failure.NO_SERVER)
        }
        @Suppress("UNCHECKED_CAST")
        if (T::class == Unit::class) return Unit as T
        return try {
            json.decodeFromString<T>(text)
        } catch (e: IllegalArgumentException) {
            throw Failure("server")
        }
    }

    private suspend fun read(path: String, token: String? = null): String {
        val giveUpAt = clock() + patience
        while (true) {
            once("GET", path, null, token)?.let { return it }
            if (clock() + pause > giveUpAt) throw Failure(Failure.NO_SERVER)
            delay(pause)
        }
    }

    /** One call. Returns null when something between the app and the site answered in its place. */
    private suspend fun once(method: String, path: String, body: Map<String, String>?, token: String?): String? {
        val request = Request.Builder().url(server.resolve("/$path")!!)
            .header("Accept-Language", Locale.getDefault().toLanguageTag()) // the made-up records come in Arabic too
            .method(method, if (method == "GET") null else json.encodeToString(body.orEmpty()).toRequestBody(JSON))
        token?.let { request.header("Authorization", "Bearer $it") }
        val answer = try {
            client.newCall(request.build()).answer()
        } catch (e: IOException) {
            throw Failure(if (e is SocketTimeoutException || e.message == "timeout") Failure.NO_SERVER else Failure.OFFLINE)
        }
        if (!answer.isFromSite(path)) return null
        lastAnswer = clock()
        if (answer.status in 200..299) return answer.text
        throw Failure(try { json.decodeFromString<Refusal>(answer.text).code } catch (e: IllegalArgumentException) { "server" })
    }

    private class Answer(val status: Int, val type: String?, val byHost: Boolean, val text: String) {
        /** Railway, the host, answers in JSON too while the site wakes up. It marks those answers, and the site itself never sends 502 to 504. */
        fun isFromSite(path: String) =
            !byHost && status !in 502..504 && (type?.startsWith("application/json") == true || path == "health" && text == "ok")
    }

    private suspend fun Call.answer(): Answer = suspendCancellableCoroutine { waiting ->
        waiting.invokeOnCancellation { cancel() }
        enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) = waiting.resumeWithException(e)
            override fun onResponse(call: Call, response: Response) {
                val answer = try {
                    response.use { Answer(it.code, it.header("Content-Type"), it.header("X-Railway-Fallback") != null, it.body.string()) }
                } catch (e: IOException) {
                    return waiting.resumeWithException(e)
                }
                waiting.resume(answer)
            }
        })
    }

    @Serializable
    private data class Refusal(val code: String)

    private companion object {
        const val STAYS_AWAKE = 10 * 60_000L
        val JSON = "application/json".toMediaType()
        val json = Json { ignoreUnknownKeys = true }
    }
}

object TimeText : KSerializer<LocalDateTime> {
    override val descriptor = PrimitiveSerialDescriptor("Time", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: LocalDateTime) = encoder.encodeString(value.toString())
    override fun deserialize(decoder: Decoder): LocalDateTime = LocalDateTime.parse(decoder.decodeString())
}

object DayText : KSerializer<LocalDate> {
    override val descriptor = PrimitiveSerialDescriptor("Day", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: LocalDate) = encoder.encodeString(value.toString())
    override fun deserialize(decoder: Decoder): LocalDate = LocalDate.parse(decoder.decodeString())
}
