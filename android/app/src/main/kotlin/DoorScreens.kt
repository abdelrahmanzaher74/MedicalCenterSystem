package io.github.abdelrahmanzaher74.medicalcenter

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp

/** The demo accounts are on the website's first page too. Their password is public on purpose, and they cannot delete anything. */
private const val DEMO_PASSWORD = "Demo123"

@Composable
fun SignInScreen(busy: Boolean, problem: String?, ended: Boolean, signIn: (String, String) -> Unit, openSignUp: () -> Unit) = Door {
    var username by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    val ready = username.isNotBlank() && password.isNotEmpty()

    Box(Modifier.size(64.dp).clip(MaterialTheme.shapes.large).background(colorResource(R.color.main)), Alignment.Center) {
        // The drawing has an empty edge, which the phone's home screen cuts off. Here the round corners do that
        Image(painterResource(R.drawable.mark), null, Modifier.requiredSize(104.dp))
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.app_name), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(R.string.door_intro), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (ended) Text(stringResource(R.string.ended), color = MaterialTheme.colorScheme.error)

    Heading(stringResource(R.string.try_as))
    Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(12.dp)) {
        DemoDoor(R.string.a_patient, R.string.a_patient_can, !busy, Modifier.weight(1f)) { signIn("demo-patient", DEMO_PASSWORD) }
        DemoDoor(R.string.a_doctor, R.string.a_doctor_can, !busy, Modifier.weight(1f)) { signIn("demo-doctor", DEMO_PASSWORD) }
    }

    Heading(stringResource(R.string.sign_in))
    Field(R.string.username, username, { username = it }, ContentType.Username)
    Field(R.string.password, password, { password = it }, ContentType.Password, secret = true, last = { if (ready) signIn(username, password) })
    Problem(problem)
    MainButton(stringResource(R.string.sign_in), busy, enabled = ready) { signIn(username, password) }
    WakingHint(busy, Modifier.fillMaxWidth())
    TextButton(openSignUp, Modifier.align(Alignment.CenterHorizontally)) { Text(stringResource(R.string.new_patient)) }
}

@Composable
fun SignUpScreen(busy: Boolean, problem: String?, back: () -> Unit, signUp: (name: String, username: String, password: String, phone: String) -> Unit) = Door {
    var name by rememberSaveable { mutableStateOf("") }
    var username by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    val ready = name.isNotBlank() && username.isNotBlank() && password.isNotEmpty()
    val send = { signUp(name, username, password, phone) }

    Row(verticalAlignment = Alignment.CenterVertically) {
        PictureButton(R.drawable.back, stringResource(R.string.back), onClick = back)
        Text(stringResource(R.string.create_account), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
    }
    Field(R.string.full_name, name, { name = it }, ContentType.PersonFullName, capital = true)
    Field(R.string.phone_optional, phone, { phone = it }, ContentType.PhoneNumber, KeyboardType.Phone)
    Field(R.string.username, username, { username = it }, ContentType.NewUsername)
    Field(R.string.password, password, { password = it }, ContentType.NewPassword, secret = true, hint = R.string.password_rule, last = { if (ready && !busy) send() })
    Problem(problem)
    MainButton(stringResource(R.string.create_account), busy, enabled = ready, onClick = send)
    WakingHint(busy, Modifier.fillMaxWidth())
}

@Composable
private fun Door(content: @Composable ColumnScope.() -> Unit) = Surface(color = MaterialTheme.colorScheme.background) {
    Column(Modifier.safeDrawingPadding().imePadding().verticalScroll(rememberScrollState())) {
        Surface(color = MaterialTheme.colorScheme.tertiaryContainer) {
            Text(stringResource(R.string.demo_notice), Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp), style = MaterialTheme.typography.bodyMedium)
        }
        Column(Modifier.align(Alignment.CenterHorizontally).widthIn(max = 480.dp).fillMaxWidth().padding(20.dp), Arrangement.spacedBy(16.dp), content = content)
    }
}

@Composable
private fun DemoDoor(title: Int, text: Int, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) =
    OutlinedCard(onClick, modifier.fillMaxHeight(), enabled = enabled, colors = CardDefaults.outlinedCardColors(MaterialTheme.colorScheme.surfaceContainerLowest)) {
        Column(Modifier.padding(14.dp)) {
            Text(stringResource(title), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
            Quiet(stringResource(text))
        }
    }

@Composable
private fun Problem(code: String?) {
    if (code != null) Text(stringResource(words(code)), Modifier.semantics { liveRegion = LiveRegionMode.Assertive }, color = MaterialTheme.colorScheme.error)
}

@Composable
private fun Field(
    label: Int, value: String, onChange: (String) -> Unit, content: ContentType, keyboard: KeyboardType = KeyboardType.Text,
    secret: Boolean = false, capital: Boolean = false, hint: Int? = null, last: (() -> Unit)? = null,
) = OutlinedTextField(
    value, onChange, Modifier.fillMaxWidth().semantics { contentType = content },
    label = { Text(stringResource(label)) }, supportingText = hint?.let { { Text(stringResource(it)) } }, singleLine = true, shape = MaterialTheme.shapes.medium, colors = fieldColors(),
    visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
    keyboardOptions = KeyboardOptions(
        capitalization = if (capital) KeyboardCapitalization.Words else KeyboardCapitalization.None, autoCorrectEnabled = false,
        keyboardType = if (secret) KeyboardType.Password else keyboard, imeAction = if (last == null) ImeAction.Next else ImeAction.Done,
    ),
    keyboardActions = KeyboardActions(onDone = { last?.invoke() }),
)
