package io.github.abdelrahmanzaher74.medicalcenter

import android.text.BidiFormatter
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Shapes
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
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
private val Teal = Color(0xFF0B5D57)
private val Sun = Color(0xFFF3C969)
private val Ink = Color(0xFF17302E)

private val Light = lightColorScheme(
    primary = Teal, onPrimary = Color.White, primaryContainer = Color(0xFFE2EFEC), onPrimaryContainer = Color(0xFF084741),
    secondaryContainer = Color(0xFFE2EFEC), onSecondaryContainer = Color(0xFF084741), tertiaryContainer = Sun, onTertiaryContainer = Color(0xFF3A2C05),
    background = Color(0xFFF4F7F5), onBackground = Ink, surface = Color(0xFFF4F7F5), onSurface = Ink, onSurfaceVariant = Color(0xFF52686A),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color.White, surfaceContainer = Color.White, surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color(0xFFE9EFED), outline = Color(0xFF7D908D), outlineVariant = Color(0xFFD5DEDB), error = Color(0xFFA3271C),
)
private val Dark = darkColorScheme(
    primary = Color(0xFF7FCFC5), onPrimary = Color(0xFF00201D), primaryContainer = Color(0xFF14403C), onPrimaryContainer = Color(0xFFC9EBE6),
    secondaryContainer = Color(0xFF14403C), onSecondaryContainer = Color(0xFFC9EBE6), tertiaryContainer = Color(0xFF4F3F12), onTertiaryContainer = Color(0xFFFBE6B0),
    background = Color(0xFF0E1716), onBackground = Color(0xFFE2EAE8), surface = Color(0xFF0E1716), onSurface = Color(0xFFE2EAE8), onSurfaceVariant = Color(0xFFA3B5B2),
    surfaceContainerLowest = Color(0xFF182423), surfaceContainerLow = Color(0xFF182423), surfaceContainer = Color(0xFF182423), surfaceContainerHigh = Color(0xFF1E2C2A),
    surfaceContainerHighest = Color(0xFF253532), outline = Color(0xFF7D908D), outlineVariant = Color(0xFF2C3C39), error = Color(0xFFFFB4A8),
)

@Composable
fun MedicalCenterTheme(content: @Composable () -> Unit) = MaterialTheme(
    colorScheme = if (isSystemInDarkTheme()) Dark else Light,
    shapes = Shapes(small = RoundedCornerShape(8.dp), medium = RoundedCornerShape(10.dp), large = RoundedCornerShape(12.dp)),
    typography = Typography().run {
        copy(
            headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 36.sp),
            titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 30.sp),
            titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 25.sp),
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
            OutlinedButton(again) { Text(stringResource(R.string.try_again)) }
        }
    }
}

/** The main button of a screen. While the change is on its way it shows a circle and cannot be tapped again. */
@Composable
fun MainButton(text: String, busy: Boolean, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) =
    Button(onClick, modifier.fillMaxWidth(), enabled = enabled && !busy, shape = MaterialTheme.shapes.medium, contentPadding = PaddingValues(14.dp)) {
        if (busy) CircularProgressIndicator(Modifier.size(20.dp), color = MaterialTheme.colorScheme.onSurface, strokeWidth = 2.dp) else Text(text)
    }

/** One visit in a list. The line at its side is dark while the visit is still ahead, like on the website. */
@Composable
fun VisitRow(status: Status, first: String, second: String?, content: @Composable () -> Unit) {
    val line = when (status) {
        Status.BOOKED -> MaterialTheme.colorScheme.primary
        Status.DONE -> MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Box(Modifier.width(4.dp).fillMaxHeight().background(line))
        Column(Modifier.weight(1f)) {
            Row(Modifier.padding(start = 14.dp, top = 12.dp, bottom = 12.dp), Arrangement.spacedBy(12.dp)) {
                Column(Modifier.width(112.dp)) {
                    Text(first, style = MaterialTheme.typography.titleSmall)
                    if (second != null) Text(second, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                }
                Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) { content() }
            }
            HorizontalDivider()
        }
    }
}

@Composable
fun StatusWord(status: Status) = Text(
    stringResource(
        when (status) {
            Status.BOOKED -> R.string.status_booked
            Status.DONE -> R.string.status_done
            Status.CANCELLED -> R.string.status_cancelled
            Status.NO_SHOW -> R.string.status_no_show
        },
    ),
    color = when (status) {
        Status.BOOKED, Status.DONE -> MaterialTheme.colorScheme.primary
        Status.CANCELLED -> MaterialTheme.colorScheme.onSurfaceVariant
        Status.NO_SHOW -> MaterialTheme.colorScheme.error
    },
    style = MaterialTheme.typography.labelLarge,
)

@Composable
fun Quiet(text: String) = Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
