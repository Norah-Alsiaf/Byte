package com.example.abyte

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.compose.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        splashScreen.setOnExitAnimationListener { it.remove() }
        enableEdgeToEdge()
        val auth = FirebaseAuth.getInstance()
        val firestore = FirebaseFirestore.getInstance()
        val factory = viewModelFactory {
            initializer { ByteViewModel(ByteRepository(auth, firestore), getSharedPreferences("profile_avatars", MODE_PRIVATE)) }
        }
        val model = ViewModelProvider(this, factory)[ByteViewModel::class.java]
        setContent { ByteApp(model) }
    }
}

private data class Tab(val route: String, val label: String, val icon: String)
private val tabs = listOf(Tab("home", "Home", "⌂"), Tab("explore", "Explore", "⌕"),
    Tab("applications", "My Applications", "▤"), Tab("profile", "Profile", "♙"))

@Composable
fun ByteApp(model: ByteViewModel) {
    val state by model.state.collectAsStateWithLifecycle()
    var splash by rememberSaveable { mutableStateOf(true) }
    var entry by rememberSaveable { mutableStateOf("intro1") }
    var entryName by rememberSaveable { mutableStateOf("") }
    var guest by rememberSaveable { mutableStateOf(false) }
    var guestTheme by rememberSaveable { mutableStateOf("System") }
    val context = LocalContext.current
    val tourPrefs = remember(context) { context.getSharedPreferences("byte_tour", android.content.Context.MODE_PRIVATE) }
    var newSignup by rememberSaveable { mutableStateOf<String?>(null) }
    val tourKey = state.user?.uid?.let { "account:$it" } ?: if (guest) "guest" else null
    val shouldTour = tourKey != null && if (tourKey == "guest") {
        true
    } else {
        !tourPrefs.getBoolean(tourKey, false) &&
                (state.user?.uid == newSignup || tourPrefs.getBoolean("pending:$tourKey", false))
    }
    val theme = if (state.user != null) state.profile.theme else guestTheme
    val signedIn = state.user != null
    LaunchedEffect(splash) {
        if (splash) {
            delay(6_000)
            splash = false
        }
    }
    LaunchedEffect(signedIn) {
        if (signedIn) {
            guest = false
            entry = "welcome"
        }
    }
    ByteTheme(darkTheme = when (theme) {
        "Dark" -> true
        "Light" -> false
        else -> isSystemInDarkTheme()
    }) {
        val snack = remember { SnackbarHostState() }
        LaunchedEffect(state.error) {
            state.error?.let {
                snack.showSnackbar(it)
                model.clearError()
            }
        }
        if (splash || !state.ready) {
            Scaffold { padding -> Box(Modifier.padding(padding)) { Splash { splash = false } } }
        } else if (signedIn || guest) {
            key(state.user?.uid) {
                MainNavigation(state, model, theme, entryName, { guestTheme = it }, snack,
                    if (shouldTour) tourKey else null, {
                        tourKey?.takeUnless { it == "guest" }?.let { key ->
                            tourPrefs.edit().putBoolean(key, true).remove("pending:$key").apply()
                        }
                        newSignup = null
                    }) {
                    guest = false
                    entry = "welcome"
                }
            }
        } else {
            BackHandler(entry in listOf("intro2", "login", "signup") && !state.busy) {
                entry = if (entry == "intro2") "intro1" else "welcome"
                model.clearError()
            }
            Scaffold(snackbarHost = { SnackbarHost(snack) }) { padding ->
                Box(Modifier.fillMaxSize().padding(padding).then(if (usesTabletLayout()) Modifier.consumeWindowInsets(padding) else Modifier), contentAlignment = Alignment.TopCenter) {
                    Column(Modifier.then(if (usesTabletLayout()) Modifier.widthIn(max = 1000.dp) else Modifier).fillMaxSize()) {
                        if (entry in listOf("login", "signup")) TextButton({
                            entry = "welcome"
                            model.clearError()
                        }, enabled = !state.busy) { Text("‹ Back") }
                        if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                        when (entry) {
                            "intro1" -> Onboarding(false, { entry = "intro2" }, { entry = "welcome" })
                            "intro2" -> Onboarding(true, { entry = "welcome" }, { entry = "welcome" })
                            "signup", "login" -> AuthForm(entry == "signup", state.busy, entryName, { entryName = it },
                                { entry = if (entry == "signup") "login" else "signup" }, { guest = true }) { email, password ->
                                model.authenticate(email, password, entry == "signup", entryName) { uid ->
                                    tourPrefs.edit().putBoolean("pending:account:$uid", true).apply()
                                    newSignup = uid
                                }
                            }
                            else -> Welcome(entryName, { entryName = it }, { entry = "signup" }, { entry = "login" }, { guest = true })
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainNavigation(state: ByteState, model: ByteViewModel, theme: String, entryName: String,
                           guestTheme: (String) -> Unit, snack: SnackbarHostState, tourKey: String?, finishTour: () -> Unit, enter: () -> Unit) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    fun tab(target: String) {
        nav.navigate(target) {
            popUpTo("home")
            launchSingleTop = true
        }
    }
    fun open(id: String) { nav.navigate("details/$id") }
    fun add() { if (state.user == null) enter() else nav.navigate("add") }

    var tourIndex by rememberSaveable(tourKey) { mutableIntStateOf(0) }
    var tourFinished by rememberSaveable(tourKey) { mutableStateOf(false) }
    val step = if (tourKey != null && !tourFinished) tourSteps.getOrNull(tourIndex) else null
    val anchors = remember { mutableStateMapOf<String, Rect>() }
    var rootOrigin by remember { mutableStateOf(Offset.Zero) }
    fun anchor(id: String) = Modifier.onGloballyPositioned { anchors[id] = it.boundsInRoot() }
    fun endTour() {
        tourFinished = true
        finishTour()
    }
    LaunchedEffect(step?.route, route) {
        val destination = step?.route
        if (destination != null && route != null && route != destination) tab(destination)
    }
    BackHandler(step != null) { endTour() }

    ModalNavigationDrawer(drawerState = drawer, drawerContent = {
        ModalDrawerSheet(Modifier.widthIn(max = 290.dp), drawerContainerColor = MaterialTheme.colorScheme.surface) {
            Column(Modifier.fillMaxWidth().padding(22.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Brand()
                Text("Find your way ✳")
                if (state.user == null) ByteButton({ scope.launch { drawer.close(); enter() } }) { Text("✳ Sign Up") }
                TextButton({
                    scope.launch {
                        drawer.close()
                        if (state.user == null) enter() else nav.navigate("favorites")
                    }
                }) { Text("♡ Favorites") }
                TextButton({ scope.launch { drawer.close(); nav.navigate("about") } }) { Text("About & Contact") }
            }
        }
    }) {
        Box(Modifier.fillMaxSize().onGloballyPositioned { rootOrigin = it.positionInRoot() }) {
            Scaffold(
                topBar = {
                    Surface(color = MaterialTheme.colorScheme.background) {
                        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            HeaderButton("☰", "Open side menu") { scope.launch { drawer.open() } }
                            Brand()
                            Spacer(Modifier.size(46.dp))
                        }
                    }
                },
                bottomBar = {
                    val tablet = usesTabletLayout()
                    val dark = MaterialTheme.colorScheme.background == Color(0xFF0E1F2F)
                    Surface(color = Color(if (dark) 0xFF172C43 else 0xFFFFF7FC)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            HorizontalDivider(color = Color(if (dark) 0xFF4A6077 else 0xFFDECDDD))
                            Row(Modifier.navigationBarsPadding().then(if (tablet) Modifier.widthIn(max = 980.dp) else Modifier).fillMaxWidth().heightIn(min = if (tablet) 78.dp else 62.dp).padding(horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                for (destination in tabs) {
                                    val selected = route == destination.route
                                    val color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                    val background = if (selected) Color(if (dark) 0xFF3A5277 else 0xFF27425D) else Color.Transparent
                                    Column(Modifier.weight(1f).padding(horizontal = 3.dp).clip(RoundedCornerShape(12.dp))
                                        .background(background).selectable(selected, role = Role.Tab, onClick = { tab(destination.route) })
                                        .padding(vertical = 5.dp).then(anchor(destination.route)), horizontalAlignment = Alignment.CenterHorizontally) {
                                        if (destination.route == "profile") PersonIcon(color, Modifier.size(if (tablet) 26.dp else 22.dp))
                                        else Text(destination.icon, fontSize = if (tablet) 26.sp else 21.sp, color = color)
                                        Text(destination.label, style = MaterialTheme.typography.labelSmall, color = color, maxLines = 2,
                                            textAlign = TextAlign.Center, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                                    }
                                }
                            }
                        }
                    }
                },
                snackbarHost = { SnackbarHost(snack) },
            ) { padding ->
                Column(Modifier.fillMaxSize().padding(padding).then(if (usesTabletLayout()) Modifier.consumeWindowInsets(padding) else Modifier)) {
                    if (route != null && tabs.none { it.route == route }) TextButton({ nav.popBackStack() }, enabled = !state.busy, modifier = Modifier.padding(start = 14.dp)) { Text("← Back") }
                    if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                    NavHost(nav, startDestination = "home", modifier = Modifier.weight(1f)) {
                        composable("home") {
                            Home(state, entryName, { tab("applications") }, ::open, anchor("track"))
                        }
                        composable("explore") { Explore(state, model::retryOpportunities) { nav.navigate("opportunity/${android.net.Uri.encode(it)}") } }
                        composable("applications") {
                            Applications(
                                state = state,
                                home = { tab("home") },
                                add = ::add,
                                open = ::open,
                                retry = model::retry,
                                edit = { nav.navigate("edit/${it.id}") },
                                favorite = model::favorite,
                                changeStatus = { item, status ->
                                    if (status != item.status) model.changeStatus(item, status)
                                },
                                delete = { item, done -> model.delete(item.id, done) },
                                addAnchor = anchor("add"),
                                searchAnchor = anchor("search"),
                                filterAnchor = anchor("filters"),
                            )
                        }
                        composable("about") { AboutByte() }
                        composable("privacy") { PrivacyPolicy() }
                        composable("favorites") {
                            Favorites(state, ::open)
                        }
                        composable("profile") {
                            ProfileScreen(state, theme, {
                                if (state.user == null) guestTheme(it) else model.theme(it)
                            }, { nav.navigate("edit-profile") }, enter, model::signOut, { nav.navigate("privacy") })
                        }
                        composable("edit-profile") {
                            EditProfile(state.profile, state.busy) { name, avatar ->
                                model.profileIdentity(name, avatar) { nav.popBackStack() }
                            }
                        }
                        composable("add") {
                            ApplicationForm(Application(), state.busy) {
                                model.save(it, false) { nav.popBackStack() }
                            }
                        }
                        composable("details/{id}") { entry ->
                            val id = entry.arguments?.getString("id")
                            val item = state.entries.firstOrNull { it.id == id }
                            if (item == null) MissingRecord(state)
                            else ApplicationDetails(item, state.busy, { nav.navigate("edit/${item.id}") },
                                { model.favorite(item) },
                                { status -> if (status != item.status) model.changeStatus(item, status) },
                                { model.delete(item.id) { nav.popBackStack() } })
                        }
                        composable("edit/{id}") { entry ->
                            val item = state.entries.firstOrNull { it.id == entry.arguments?.getString("id") }
                            if (item == null) MissingRecord(state)
                            else ApplicationForm(item, state.busy) { model.save(it, true) { nav.popBackStack() } }
                        }
                        composable("opportunity/{id}") { entry ->
                            val opportunity = state.opportunities.firstOrNull { it.id == entry.arguments?.getString("id") }
                            if (opportunity == null) Page { Text("Opportunity unavailable.") }
                            else OpportunityDetails(opportunity, state.entries.any { it.id == opportunity.application().id }, state.busy) {
                                if (state.user == null) enter()
                                else model.save(opportunity.application(), false) { tab("applications") }
                            }
                        }
                    }
                }
            }
            if (step != null) {
                val target = anchors[step.anchor]?.takeIf { route == step.route }?.translate(-rootOrigin)
                TourOverlay(step, tourIndex, target, state.user == null, ::endTour) {
                    if (tourIndex == tourSteps.lastIndex) endTour() else tourIndex++
                }
            }
        }
    }
}

@Composable
private fun MissingRecord(state: ByteState) = Page {
    if (state.loading) CircularProgressIndicator(Modifier.padding(8.dp))
    else Text(state.readError ?: "This application is no longer available.")
}


private data class TourStep(val route: String, val anchor: String, val title: String, val text: String)

private val tourSteps = listOf(
    TourStep("home", "track", "Here’s your tracker", "Track more will take you to the “My Applications” tab. This is where you’ll keep your job and training applications."),
    TourStep("applications", "add", "Add an application", "Tap + Add to enter the company, role, status, and dates."),
    TourStep("applications", "search", "Find a saved application", "Type a company or position in Search to look through your applications."),
    TourStep("applications", "filters", "Filter and sort", "Use Filter & Sort to narrow the list by status or type and find favourites."),
    TourStep("explore", "explore", "Look for opportunities", "Explore is where available job and training opportunities will appear."),
    TourStep("profile", "profile", "Make Byte yours", "In Profile, you can change your display name, avatar, and theme."),
)

@Composable
private fun TourOverlay(step: TourStep, index: Int, target: Rect?, guest: Boolean,
                        skip: () -> Unit, next: () -> Unit) {
    val interactions = remember { MutableInteractionSource() }
    val bottomTarget = step.anchor == "explore" || step.anchor == "profile"
    val accent = Color(0xFFF0D8E6)
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.matchParentSize().clickable(indication = null, interactionSource = interactions) {}) {
            val cutout = target?.inflate(5.dp.toPx())
            val radius = CornerRadius(12.dp.toPx())
            val shade = Path().apply {
                fillType = PathFillType.EvenOdd
                addRect(Rect(0f, 0f, size.width, size.height))
                cutout?.let { addRoundRect(RoundRect(it, radius)) }
            }
            drawPath(shade, Color(0xBB0E1F2F))
            if (cutout != null) {
                drawRoundRect(accent, cutout.topLeft, cutout.size, radius, style = Stroke(3.dp.toPx()))
                val x = cutout.center.x
                val y = if (bottomTarget) cutout.top - 5.dp.toPx() else cutout.bottom + 5.dp.toPx()
                val direction = if (bottomTarget) -1 else 1
                val stem = y + direction * 28.dp.toPx()
                val wing = y + direction * 9.dp.toPx()
                drawLine(accent, Offset(x, stem), Offset(x, y), 3.dp.toPx())
                drawLine(accent, Offset(x - 7.dp.toPx(), wing), Offset(x, y), 3.dp.toPx())
                drawLine(accent, Offset(x + 7.dp.toPx(), wing), Offset(x, y), 3.dp.toPx())
            }
        }
        Surface(
            modifier = Modifier.align(if (bottomTarget) Alignment.TopCenter else Alignment.BottomCenter)
                .statusBarsPadding().navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 60.dp).widthIn(max = 440.dp).fillMaxWidth(),
            shape = RoundedCornerShape(20.dp), tonalElevation = 4.dp,
        ) {
            Column(Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TourCat()
                    Column(Modifier.weight(1f)) {
                        Text("BYTE TOUR · ${index + 1}/${tourSteps.size}", style = MaterialTheme.typography.labelMedium)
                        SectionTitle(step.title)
                    }
                }
                Text(if (guest && step.anchor == "add") step.text + " Sign in first to save a record." else step.text)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(skip) { Text("Skip tour") }
                    ByteButton(next) { Text(if (index == tourSteps.lastIndex) "Done" else "Next") }
                }
            }
        }
    }
