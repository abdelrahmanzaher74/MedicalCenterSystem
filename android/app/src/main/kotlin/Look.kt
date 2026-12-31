package io.github.abdelrahmanzaher74.medicalcenter

import android.text.BidiFormatter
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Period
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay

// The same colours as the website
private val Blue = Color(0xFF1266AD)
private val Sun = Color(0xFFF5B92E)
private val Ink = Color(0xFF10303C)
private val Night = Color(0xFF0D3140)

private val Light = lightColorScheme(
    primary = Blue, onPrimary = Color.White, primaryContainer = Color(0xFFE0EEFA), onPrimaryContainer = Color(0xFF0B4D86),
    secondary = Blue, secondaryContainer = Color(0xFFE0EEFA), onSecondaryContainer = Color(0xFF0B4D86), tertiaryContainer = Sun, onTertiaryContainer = Color(0xFF382700),
    background = Color(0xFFEEF3F6), onBackground = Ink, surface = Color(0xFFEEF3F6), onSurface = Ink, onSurfaceVariant = Color(0xFF4D6B78),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color.White, surfaceContainer = Color.White, surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color(0xFFE7EDF0), outline = Color(0xFF728B97), outlineVariant = Color(0xFFD8E3E8), error = Color(0xFFA92D1A),
)
private val Dark = darkColorScheme(
    primary = Color(0xFF8CC3EF), onPrimary = Color(0xFF00274A), primaryContainer = Color(0xFF123F63), onPrimaryContainer = Color(0xFFD2E7FB),
    secondary = Color(0xFF8CC3EF), secondaryContainer = Color(0xFF123F63), onSecondaryContainer = Color(0xFFD2E7FB), tertiaryContainer = Color(0xFF523A05), onTertiaryContainer = Color(0xFFFDEEC4),
    background = Color(0xFF0B1B22), onBackground = Color(0xFFE0EAEE), surface = Color(0xFF0B1B22), onSurface = Color(0xFFE0EAEE), onSurfaceVariant = Color(0xFFA3B9C3),
    surfaceContainerLowest = Color(0xFF14272F), surfaceContainerLow = Color(0xFF14272F), surfaceContainer = Color(0xFF14272F), surfaceContainerHigh = Color(0xFF1A303A),
    surfaceContainerHighest = Color(0xFF22404C), outline = Color(0xFF7C949F), outlineVariant = Color(0xFF294550), error = Color(0xFFFFB4A0),
)

/** A background and the colour that is easy to read on it. */
class Shade(val back: Color, val ink: Color)

/** What is going on with a visit, an operation or a bill. */
enum class Mood(private val light: Shade, private val dark: Shade) {
    COMING(Shade(Color(0xFFE0EEFA), Color(0xFF0B4D86)), Shade(Color(0xFF123F63), Color(0xFFD2E7FB))),
    GOOD(Shade(Color(0xFFDCF3E6), Color(0xFF14693F)), Shade(Color(0xFF0F4429), Color(0xFFCDEEDD))),
    WAITING(Shade(Color(0xFFFDEEC4), Color(0xFF6B4A00)), Shade(Color(0xFF523A05), Color(0xFFFDEEC4))),
    NOW(Shade(Night, Color.White), Shade(Color(0xFF8CC3EF), Color(0xFF00274A))),
    OFF(Shade(Color(0xFFE7EDF0), Color(0xFF4D6B78)), Shade(Color(0xFF22404C), Color(0xFFB4CDD7))),
    BAD(Shade(Color(0xFFFCE6E0), Color(0xFFA92D1A)), Shade(Color(0xFF5E2013), Color(0xFFFCE6E0)));

    val shade: Shade @Composable get() = if (isSystemInDarkTheme()) dark else light
}

private val doctorColors = listOf(
    Color(0xFFCDEEDD) to Color(0xFF0B5030), Color(0xFFD2E7FB) to Color(0xFF0B4273), Color(0xFFFBE6B4) to Color(0xFF5C3F00),
    Color(0xFFE3DBFA) to Color(0xFF3F2C86), Color(0xFFFAD8E5) to Color(0xFF7A2147), Color(0xFFFBDACE) to Color(0xFF74270F),
)

/** Every doctor has one colour, the same one as on the website. */
@Composable
fun colorOf(doctorId: Int): Shade {
    val (tint, ink) = doctorColors[doctorId.mod(doctorColors.size)]
    return if (isSystemInDarkTheme()) Shade(ink, tint) else Shade(tint, ink)
}

private val Plex = FontFamily(Font(R.font.plex_regular), Font(R.font.plex_medium, FontWeight.Medium), Font(R.font.plex_semibold, FontWeight.SemiBold))

@Composable
fun MedicalCenterTheme(content: @Composable () -> Unit) = MaterialTheme(
    colorScheme = if (isSystemInDarkTheme()) Dark else Light,
    shapes = Shapes(small = RoundedCornerShape(10.dp), medium = RoundedCornerShape(12.dp), large = RoundedCornerShape(16.dp)),
    typography = Typography().run {
        copy(
            headlineMedium = TextStyle(fontFamily = Plex, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 38.sp),
            titleLarge = TextStyle(fontFamily = Plex, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 32.sp),
            titleMedium = TextStyle(fontFamily = Plex, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 26.sp),
            titleSmall = TextStyle(fontFamily = Plex, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 23.sp),
            bodyLarge = TextStyle(fontFamily = Plex, fontSize = 16.sp, lineHeight = 25.sp), bodyMedium = TextStyle(fontFamily = Plex, fontSize = 14.sp, lineHeight = 22.sp),
            bodySmall = TextStyle(fontFamily = Plex, fontSize = 12.sp, lineHeight = 18.sp),
            labelLarge = TextStyle(fontFamily = Plex, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 21.sp),
            labelMedium = TextStyle(fontFamily = Plex, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 18.sp),
            labelSmall = TextStyle(fontFamily = Plex, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 16.sp),
        )
    },
    content = content,
)

/** How days, times and money are written in the phone's language. */
class Formats(locale: Locale) {
    private val dayFormat = DateTimeFormatter.ofPattern("EEEE d MMMM", locale)
    private val shortDayFormat = DateTimeFormatter.ofPattern("EEE d MMM", locale)
    private val weekdayFormat = DateTimeFormatter.ofPattern("EEE", locale)
    private val timeFormat = DateTimeFormatter.ofPattern("h:mm a", locale)
    private val amountFormat = DecimalFormat("#,##0.##", DecimalFormatSymbols(Locale.ENGLISH))

    fun day(day: LocalDate): String = dayFormat.format(day)
    fun shortDay(day: LocalDate): String = shortDayFormat.format(day)
    fun weekday(day: LocalDate): String = weekdayFormat.format(day)
    fun time(at: LocalDateTime): String = timeFormat.format(at)
    fun amount(amount: Double): String = amountFormat.format(amount)
}

@Composable
fun formats(): Formats {
    val locale = LocalConfiguration.current.locales[0]
    return remember(locale) { Formats(locale) }
}

@Composable
fun money(amount: Double) = stringResource(R.string.price, formats().amount(amount))

@Composable
fun age(birthDate: LocalDate): String = Period.between(birthDate, Clinic.today()).years.coerceAtLeast(0).let { pluralStringResource(R.plurals.years, it, it.toString()) }

/** How long something takes, like "1 hour" or "2.5 hours". */
@Composable
fun length(minutes: Int): String = when {
    minutes < 60 -> stringResource(R.string.minutes, "$minutes")
    minutes == 60 -> stringResource(R.string.one_hour)
    minutes == 120 -> stringResource(R.string.two_hours)
    else -> stringResource(R.string.hours, formats().amount(minutes / 60.0))
}

/** Keeps English text in one piece on an Arabic screen. Without this, the blood type A+ would read +A. */
fun whole(text: String): String = BidiFormatter.getInstance().unicodeWrap(text)

@StringRes
fun words(problem: String): Int = when (problem) {
    Failure.OFFLINE -> R.string.problem_offline
    Failure.NO_SERVER -> R.string.problem_no_server
    Failure.SIGNED_OUT -> R.string.ended
    "wrong_password" -> R.string.problem_wrong_password
    "slot_taken" -> R.string.problem_slot_taken
    "patient_busy" -> R.string.problem_patient_busy
    "too_many" -> R.string.problem_too_many
    "many_medicines" -> R.string.problem_many_medicines
    "paid" -> R.string.problem_paid
    "not_here" -> R.string.problem_not_here
    "not_planned" -> R.string.problem_not_planned
    "too_late" -> R.string.problem_too_late
    "too_early" -> R.string.problem_too_early
    "not_booked" -> R.string.problem_not_booked
    "username_used" -> R.string.problem_username_used
    "bad_password" -> R.string.problem_bad_password
    "bad_username" -> R.string.problem_bad_username
    "too_many_tries" -> R.string.problem_too_many_tries
    "not_found" -> R.string.problem_not_found
    "forbidden" -> R.string.problem_forbidden
    "invalid" -> R.string.problem_invalid
    else -> R.string.problem_other
}

@Composable
fun Picture(@DrawableRes id: Int, description: String?, modifier: Modifier = Modifier) = Icon(painterResource(id), description, modifier.size(24.dp))

@Composable
fun PictureButton(@DrawableRes id: Int, description: String, enabled: Boolean = true, onClick: () -> Unit) =
    IconButton(onClick, enabled = enabled) { Picture(id, description) }

@Composable
fun Heading(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)

/** Says why the app is waiting, but only when the wait is long. */
@Composable
fun WakingHint(waiting: Boolean, modifier: Modifier = Modifier) {
    var long by remember { mutableStateOf(false) }
    LaunchedEffect(waiting) {
        long = false
        if (waiting) {
            delay(4_000)
            long = true
        }
    }
    if (long) Text(
        stringResource(R.string.waking), modifier.semantics { liveRegion = LiveRegionMode.Polite },
        color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
    )
}

/** Shows what was read from the site, or the waiting, or the problem with a button to try again. */
@Composable
fun <T> Reading(from: Loaded<T>, again: () -> Unit, modifier: Modifier = Modifier, show: @Composable (T) -> Unit) {
    val value = from.value
    if (value != null) return show(value)
    Column(modifier.fillMaxWidth().padding(32.dp), Arrangement.spacedBy(16.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
        if (from.problem == null) {
            CircularProgressIndicator()
            WakingHint(true)
        } else {
            Text(stringResource(words(from.problem)), textAlign = TextAlign.Center)
            QuietButton(stringResource(R.string.try_again), onClick = again)
        }
    }
}

/** The main button of a screen. While the change is on its way it shows a circle and cannot be tapped again. */
@Composable
fun MainButton(text: String, busy: Boolean, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) =
    Button(onClick, modifier.fillMaxWidth(), enabled = enabled && !busy, shape = MaterialTheme.shapes.medium, contentPadding = PaddingValues(14.dp)) {
        if (busy) CircularProgressIndicator(Modifier.size(20.dp), color = MaterialTheme.colorScheme.onSurface, strokeWidth = 2.dp) else Text(text)
    }

/** A button for something you can do here, next to the main one. */
@Composable
fun QuietButton(text: String, enabled: Boolean = true, onClick: () -> Unit) = OutlinedButton(
    onClick, enabled = enabled, shape = MaterialTheme.shapes.medium, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    colors = ButtonDefaults.outlinedButtonColors(MaterialTheme.colorScheme.surfaceContainerLowest, MaterialTheme.colorScheme.primary),
) { Text(text) }

/** The button for the next step of one thing in a list. */
@Composable
fun StepButton(text: String, enabled: Boolean, onClick: () -> Unit) =
    Button(onClick, Modifier.padding(top = 6.dp), enabled = enabled, shape = MaterialTheme.shapes.medium) { Text(text) }

/** One of several days or times. The chosen one is filled, so it shows at a glance. */
@Composable
fun Choice(chosen: Boolean, onClick: () -> Unit, enabled: Boolean = true, label: @Composable () -> Unit) = FilterChip(
    chosen, onClick, label, enabled = enabled,
    colors = FilterChipDefaults.filterChipColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest, labelColor = MaterialTheme.colorScheme.onSurface,
        selectedContainerColor = MaterialTheme.colorScheme.primary, selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
    ),
)

@Composable
fun fieldColors() = MaterialTheme.colorScheme.surfaceContainerLowest.let {
    OutlinedTextFieldDefaults.colors(focusedContainerColor = it, unfocusedContainerColor = it)
}

/** One thing in a list. Its time stands in a block of colour, like the blocks on the website's day board. */
@Composable
fun Entry(first: String, second: String?, shade: Shade, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val time = @Composable {
        Column(
            Modifier.widthIn(min = dimensionResource(R.dimen.time_width)).clip(MaterialTheme.shapes.small).background(shade.back).padding(8.dp, 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(first, color = shade.ink, style = MaterialTheme.typography.titleSmall)
            if (second != null) Text(second, color = shade.ink, style = MaterialTheme.typography.bodySmall)
        }
    }
    val body = @Composable {
        val space = Modifier.fillMaxWidth().padding(12.dp)
        // Large letters need the whole line
        if (LocalDensity.current.fontScale > 1.3f) Column(space, Arrangement.spacedBy(2.dp)) {
            time()
            Spacer(Modifier.height(6.dp))
            content()
        }
        else Row(space, Arrangement.spacedBy(12.dp)) {
            time()
            Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp), content = content)
        }
    }
    val border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    val modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
    if (onClick == null) Surface(modifier, MaterialTheme.shapes.large, MaterialTheme.colorScheme.surfaceContainerLowest, border = border, content = body)
    else Surface(onClick, modifier, shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLowest, border = border, content = body)
}

@Composable
fun Chip(@StringRes text: Int, mood: Mood) = Chip(stringResource(text), mood)

@Composable
fun Chip(text: String, mood: Mood) {
    val shade = mood.shade
    Text(
        text, Modifier.padding(top = 4.dp).clip(CircleShape).background(shade.back).padding(10.dp, 2.dp),
        color = shade.ink, style = MaterialTheme.typography.labelLarge,
    )
}

fun mood(status: Status, place: Place?): Mood = when {
    place == Place.INSIDE -> Mood.NOW
    place == Place.WAITING -> Mood.WAITING
    status == Status.BOOKED -> Mood.COMING
    status == Status.DONE -> Mood.GOOD
    status == Status.CANCELLED -> Mood.OFF
    else -> Mood.BAD
}

@Composable
fun StatusChip(status: Status, place: Place? = null) = Chip(
    when {
        place == Place.INSIDE -> R.string.inside
        place == Place.WAITING -> R.string.waiting
        status == Status.BOOKED -> R.string.status_booked
        status == Status.DONE -> R.string.status_done
        status == Status.CANCELLED -> R.string.status_cancelled
        else -> R.string.status_no_show
    },
    mood(status, place),
)

fun mood(stage: Stage): Mood = when (stage) {
    Stage.REQUESTED -> Mood.WAITING
    Stage.PLANNED -> Mood.COMING
    Stage.RUNNING -> Mood.NOW
    Stage.DONE -> Mood.GOOD
    Stage.CANCELLED -> Mood.OFF
}

@Composable
fun StageChip(stage: Stage) = Chip(
    when (stage) {
        Stage.REQUESTED -> R.string.stage_requested
        Stage.PLANNED -> R.string.stage_planned
        Stage.RUNNING -> R.string.stage_running
        Stage.DONE -> R.string.status_done
        Stage.CANCELLED -> R.string.status_cancelled
    },
    mood(stage),
)

@Composable
fun Medicines(all: List<Medicine>, end: @Composable (Medicine) -> Unit = {}) = all.forEach { medicine ->
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(whole(medicine.name), style = MaterialTheme.typography.titleSmall)
            Quiet(listOfNotNull(medicine.dose, medicine.howLong).joinToString(" · ", transform = ::whole))
        }
        end(medicine)
    }
}

@Composable
fun Quiet(text: String) = Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
