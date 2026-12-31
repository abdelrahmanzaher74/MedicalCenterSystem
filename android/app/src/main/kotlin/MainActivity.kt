package io.github.abdelrahmanzaher74.medicalcenter

import android.app.Application
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.serialization.Serializable
import okhttp3.HttpUrl.Companion.toHttpUrl

class MedicalCenterApp : Application() {
    val container by lazy { Container(BuildConfig.SERVER.toHttpUrl(), PhoneSafe(this)) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = (application as MedicalCenterApp).container
        setContent { MedicalCenterTheme { App(app) } }
    }
}

@Serializable private data object SignInPage
@Serializable private data object SignUpPage
@Serializable private data object AppointmentsPage
@Serializable private data object PatientOperationsPage
@Serializable private data object BillsPage
@Serializable private data object DoctorsPage
@Serializable private data class TimesPage(val doctorId: Int, val doctor: String, val about: String, val price: String?, val days: List<Int>)
@Serializable private data object SchedulePage
@Serializable private data object DoctorOperationsPage
@Serializable private data class VisitPage(val visitId: Int, val patientId: Int, val name: String)
@Serializable private data class AskPage(val patientId: Int, val name: String)
@Serializable private data class FilePage(val patientId: Int, val name: String)
@Serializable private data object WebsitePage

private fun firstPage(signedIn: SignedIn?): Any = when (signedIn?.me?.role) {
    null -> SignInPage
    Role.PATIENT -> AppointmentsPage
    Role.DOCTOR -> SchedulePage
    Role.RECEPTION, Role.ADMIN -> WebsitePage
}

private class Tab(val page: Any, val icon: Int, val name: Int)
private val patientTabs = listOf(
    Tab(AppointmentsPage, R.drawable.calendar, R.string.visits), Tab(PatientOperationsPage, R.drawable.operations, R.string.operations), Tab(BillsPage, R.drawable.bill, R.string.bills),
)
private val doctorTabs = listOf(Tab(SchedulePage, R.drawable.calendar, R.string.my_schedule), Tab(DoctorOperationsPage, R.drawable.operations, R.string.operations))

@Composable
private fun Tabs(pages: NavHostController, tabs: List<Tab>, here: Any) = Tabs(tabs.map { it.icon to it.name }, tabs.indexOfFirst { it.page == here }) {
    pages.navigate(tabs[it].page) {
        popUpTo(tabs[0].page) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
fun Tabs(tabs: List<Pair<Int, Int>>, here: Int, open: (Int) -> Unit) = NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
    tabs.forEachIndexed { index, (icon, name) ->
        NavigationBarItem(index == here, { if (index != here) open(index) }, { Picture(icon, null) }, label = { Text(stringResource(name)) })
    }
}

@Composable
private inline fun <reified M : ViewModel> model(crossinline make: () -> M): M = viewModel { make() }

@Composable
fun App(app: Container) {
    val signedIn by app.session.signedIn.collectAsStateWithLifecycle()
    val pages = rememberNavController()
    val start = remember { firstPage(signedIn) }
    var shownFor by remember { mutableStateOf(signedIn?.token) }
    LaunchedEffect(signedIn?.token) {
        // Someone signed in or out: start again, and keep nothing of the other person's pages
        if (signedIn?.token != shownFor) {
            shownFor = signedIn?.token
            pages.navigate(firstPage(signedIn)) { popUpTo(pages.graph.id) { inclusive = true } }
        }
    }

    val messages = remember { SnackbarHostState() }
    val resources = LocalResources.current
    LaunchedEffect(resources) {
        app.messages.receiveAsFlow().collectLatest {
            messages.showSnackbar(
                resources.getString(
                    when (it) {
                        Message.Done.BOOKED -> R.string.message_booked
                        Message.Done.CANCELLED -> R.string.message_cancelled
                        Message.Done.SAVED -> R.string.message_saved
                        Message.Done.ASKED -> R.string.message_asked
                        Message.Done.TAKEN_BACK -> R.string.message_taken_back
                        is Message.Problem -> words(it.code)
                    },
                ),
            )
        }
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box {
            Pages(app, pages, start) { AccountMenu(signedIn?.me, model { AccountModel(app) }::signOut) }
            SnackbarHost(messages, Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(bottom = 88.dp))
        }
    }
}

@Composable
private fun Pages(app: Container, pages: NavHostController, start: Any, account: @Composable () -> Unit) = NavHost(pages, start) {
    composable<SignInPage> {
        val model = model { DoorModel(app) }
        SignInScreen(model.busy, model.problem, model.ended, model::signIn) { pages.navigate(SignUpPage) }
    }
    composable<SignUpPage> {
        val model = model { DoorModel(app) }
        SignUpScreen(model.busy, model.problem, pages::navigateUp, model::signUp)
    }
    composable<AppointmentsPage> {
        val model = model { AppointmentsModel(app) }
        WhenShown(model.inLine, model::load)
        AppointmentsScreen(
            model.visits, model.busy, Clinic.now(), account, { Tabs(pages, patientTabs, AppointmentsPage) }, model::load, { pages.navigate(DoctorsPage) }, model::cancel,
        )
    }
    composable<PatientOperationsPage> {
        val model = model { ListModel(app) { myOperations() } }
        WhenShown { model.load() }
        PatientOperationsScreen(model.all, account, { Tabs(pages, patientTabs, PatientOperationsPage) }, model::load)
    }
    composable<BillsPage> {
        val model = model { ListModel(app) { bills() } }
        WhenShown { model.load() }
        BillsScreen(model.all, account, { Tabs(pages, patientTabs, BillsPage) }, model::load)
    }
    composable<DoctorsPage> {
        val model = model { DoctorsModel(app) }
        DoctorsScreen(model.doctors, model::load, pages::navigateUp) {
            pages.navigate(TimesPage(it.id, it.name, it.specialization ?: it.department, it.price?.toString(), it.days))
        }
    }
    composable<TimesPage> { entry ->
        val page = entry.toRoute<TimesPage>()
        val model = model { TimesModel(app, page.doctorId, page.days) }
        LaunchedEffect(model.booked) { if (model.booked) pages.popBackStack(AppointmentsPage, inclusive = false) }
        TimesScreen(
            page.doctor, page.about, page.price?.toDouble(), model.days, model.day, model.times, model.chosen, model.busy,
            pages::navigateUp, model::load, model::choose, { model.chosen = it }, model::book,
        )
    }
    composable<SchedulePage> {
        val model = model { ScheduleModel(app) }
        val open = { visit: DoctorVisit -> pages.navigate(VisitPage(visit.id, visit.patientId, visit.patient)) }
        // Reception says who arrived, and the doctor sees it without a tap
        WhenShown(model.day == Clinic.today(), model::load)
        ScheduleScreen(
            model.day, Clinic.today(), model.plan, model.busy, account, { Tabs(pages, doctorTabs, SchedulePage) }, model::open, model::load, open,
        ) { visit -> model.callIn(visit) { open(visit) } }
    }
    composable<DoctorOperationsPage> {
        val model = model { DoctorOperationsModel(app) }
        WhenShown { model.load() }
        DoctorOperationsScreen(
            model.all, Clinic.today(), model.busy, account, { Tabs(pages, doctorTabs, DoctorOperationsPage) }, model::load,
            { pages.navigate(FilePage(it.patientId, it.patient)) }, model::takeBack, model::start, model::finish,
        )
    }
    composable<VisitPage> { entry ->
        val page = entry.toRoute<VisitPage>()
        val model = model { VisitModel(app, page.visitId, page.patientId) }
        WhenShown { model.load() }
        LaunchedEffect(model.finished) { if (model.finished) pages.popBackStack(SchedulePage, inclusive = false) }
        VisitScreen(
            page.name, page.visitId, model.file, Clinic.today(), model.added, model.busy, pages::navigateUp, model::load,
            { pages.navigate(FilePage(page.patientId, page.name)) }, { pages.navigate(AskPage(page.patientId, page.name)) }, model::add, model::remove, model::save,
        )
    }
    composable<AskPage> { entry ->
        val page = entry.toRoute<AskPage>()
        val model = model { AskModel(app, page.patientId) }
        LaunchedEffect(model.sent) { if (model.sent) pages.navigateUp() }
        AskScreen(page.name, model.busy, pages::navigateUp, model::ask)
    }
    composable<FilePage> { entry ->
        val page = entry.toRoute<FilePage>()
        val model = model { FileModel(app, page.patientId) }
        WhenShown { model.load() }
        FileScreen(
            page.name, model.file, model.diseases.value.orEmpty(), model.busy, pages::navigateUp, model::load,
            { pages.navigate(AskPage(page.patientId, page.name)) }, model::setDisease,
        )
    }
    composable<WebsitePage> {
        val context = LocalContext.current
        WebsiteScreen(account) { context.startActivity(Intent(Intent.ACTION_VIEW, BuildConfig.SERVER.toUri())) }
    }
}

/**
 * Reads again each time the page comes back to the screen, because someone else may have changed something.
 * While [often] is true it also reads quietly every 15 seconds, as long as the page is on the screen.
 */
@Composable
private fun WhenShown(often: Boolean = false, load: (quiet: Boolean) -> Unit) {
    LifecycleResumeEffect(Unit) {
        load(false)
        onPauseOrDispose { }
    }
    val here = LocalLifecycleOwner.current
    if (often) LaunchedEffect(here) {
        here.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                delay(15_000)
                load(true)
            }
        }
    }
}

@Composable
fun AccountMenu(me: Me?, signOut: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        PictureButton(R.drawable.person, stringResource(R.string.account)) { open = true }
        DropdownMenu(open, { open = false }) {
            if (me != null) Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                Text(me.name, style = MaterialTheme.typography.titleSmall)
                if (me.name != me.username) Quiet(me.username)
            }
            DropdownMenuItem({ Text(stringResource(R.string.sign_out)) }, { open = false; signOut() })
        }
    }
}

/** Reception and the admin work on the website. */
@Composable
fun WebsiteScreen(account: @Composable () -> Unit, open: () -> Unit) = Box(Modifier.fillMaxSize().safeDrawingPadding()) {
    Box(Modifier.align(Alignment.TopEnd)) { account() }
    Column(Modifier.align(Alignment.Center).padding(32.dp), Arrangement.spacedBy(14.dp)) {
        Text(stringResource(R.string.use_website), style = MaterialTheme.typography.titleLarge)
        Text(stringResource(R.string.use_website_why), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Button(open, shape = MaterialTheme.shapes.medium) { Text(stringResource(R.string.open_website)) }
    }
}
