package com.example.abyte

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import kotlinx.coroutines.delay
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import java.time.LocalDate

@Composable
fun Splash(begin: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val dark = colors.background == Color(0xFF0E1F2F)
    Box(Modifier.fillMaxSize().background(Brush.radialGradient(
        if (dark) listOf(Color(0xFF27425D), colors.background) else listOf(Color(0xFFF0D8E6), colors.background)
    )), contentAlignment = Alignment.Center) {
        Column(Modifier.fillMaxSize().padding(25.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Column(Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.padding(top = 14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(24.dp)) {
                    Brand(true)
                    PixelTagline()
                }
                Box(Modifier.fillMaxWidth().height(205.dp), contentAlignment = Alignment.Center) {
                    Surface(Modifier.align(Alignment.CenterEnd).padding(end = 12.dp).size(168.dp, 112.dp).rotate(12f),
                        shape = RoundedCornerShape(15.dp),
                        color = Color(0xFF87A7D0), contentColor = Color(0xFF0E1B48),
                        border = BorderStroke(3.dp, Color(0xFF0E1B48)), shadowElevation = 6.dp) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.SpaceBetween) {
                            Text("MY HUNTS", fontSize = 10.sp, fontWeight = FontWeight.Black)
                            Text("✦ +20 XP", fontSize = 20.sp, fontWeight = FontWeight.Black)
                            Text("▣ ▣ ▣")
                        }
                    }
                    Mascot(Modifier.align(Alignment.CenterStart), 190, 180, 2f, waveOnEnter = true, waveCycles = 8)
                }
            }
            ByteButton(begin, Modifier.fillMaxWidth()) { Text("Let's begin →") }
        }
    }
}

@Composable
fun Onboarding(second: Boolean, next: () -> Unit, skip: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 25.dp, vertical = 15.dp)) {
        TextButton(skip, Modifier.align(Alignment.End)) { Text("Skip") }
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Mascot(Modifier, 190, 180, 2f)
            Spacer(Modifier.height(10.dp))
            Eyebrow(if (second) "STEP 2 OF 2" else "STEP 1 OF 2")
            Spacer(Modifier.height(7.dp))
            Text(if (second) "Hunt new opportunities" else "Track your applications",
                style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            Text(if (second) "Explore roles, training and upcoming deadlines."
                else "Keep every job and training application neatly in one place.",
                Modifier.padding(top = 10.dp, bottom = 15.dp), textAlign = TextAlign.Center)
            Surface(shape = RoundedCornerShape(23.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                Text(if (second) "⌕" else "▤", Modifier.padding(horizontal = 35.dp, vertical = 10.dp), fontSize = 32.sp)
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                for (active in listOf(!second, second)) {
                    Box(Modifier.size(if (active) 22.dp else 8.dp, 8.dp)
                        .background(Color(if (active) 0xFFC18DB4 else 0xFFD3BACA), RoundedCornerShape(20.dp)))
                }
            }
            ByteButton(next) { Text(if (second) "Get Started" else "Next →") }
        }
    }
}

@Composable
fun Welcome(name: String, changeName: (String) -> Unit, signup: () -> Unit, login: () -> Unit, guest: () -> Unit) {
    Column(Modifier.fillMaxSize().imePadding().padding(horizontal = 25.dp, vertical = 15.dp)) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.offset(y = (-10).dp)) { Brand(large = true) }
            PixelTagline()
            Mascot(Modifier, 140, 120, 1.5f)
            Spacer(Modifier.height(10.dp))
            Heading("Get Started")
            Text("What should we call you?", Modifier.padding(vertical = 8.dp))
            Field("Your name (optional)", name, changeName)
        }
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            ByteButton(signup, Modifier.fillMaxWidth()) { Text("Sign Up") }
            ByteButton(login, Modifier.fillMaxWidth(), variant = "blue") { Text("Log In") }
            TextButton(guest, Modifier.fillMaxWidth()) { Text("Continue as Guest") }
        }
    }
}

@Composable
fun AuthForm(signup: Boolean, busy: Boolean, name: String, changeName: (String) -> Unit,
             switch: () -> Unit, guest: () -> Unit, submit: (String, String) -> Unit) = Page {
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    BytePanel(kind = "hero") {
        if (signup) {
            Brand()
            Heading("Create your account")
            Text("Hunt opportunities")
        } else {
            Heading("Welcome back")
        }
    }
    Field("Your name", name, changeName)
    OutlinedTextField(email, { email = it }, Modifier.fillMaxWidth(), label = { Text("Email") },
        shape = RoundedCornerShape(13.dp), placeholder = { Text("you@example.com") },
        singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
    OutlinedTextField(password, { password = it }, Modifier.fillMaxWidth(), label = { Text("Password") },
        shape = RoundedCornerShape(13.dp), singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        visualTransformation = PasswordVisualTransformation())
    ByteButton({ submit(email, password) }, Modifier.fillMaxWidth(), enabled = !busy) {
        Text(if (signup) "Create Account" else "Log In")
    }
    TextButton(switch, Modifier.fillMaxWidth(), enabled = !busy) {
        Text(if (signup) "Already have an account? Log in" else "New here? Sign up")
    }
    TextButton(guest, Modifier.fillMaxWidth(), enabled = !busy) { Text("Explore as Guest") }
}

@Composable
fun Home(state: ByteState, entryName: String, tracking: () -> Unit,
         open: (String) -> Unit, trackAnchor: Modifier = Modifier) = Page {
    val name = state.profile.name.ifBlank { if (state.user == null) entryName.ifBlank { "Friend" } else "Friend" }
    val today = LocalDate.now()
    val saved = if (state.user != null) state.entries.filter { it.status == "Saved" } else emptyList()
    val upcoming = saved.filter {
        val deadline = date(it.deadline)
        deadline != null && deadline >= today && deadline < today.plusDays(8) && it.status == "Saved"
    }.minByOrNull { it.deadline }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Hi, $name!", Modifier.weight(1f, fill = false), style = MaterialTheme.typography.headlineMedium)
                Art(R.drawable.byte_heart, Modifier.size(30.dp, 26.dp))
            }
        }
        Mascot(Modifier, 82, 90, 0.75f)
    }
    BytePanel(kind = "points") {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            Eyebrow("YOUR HUNT POINTS")
            Box(Modifier.size(39.dp), contentAlignment = Alignment.Center) {
                Art(R.drawable.byte_coins, Modifier.size(31.dp, 33.dp))
            }
        }
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(state.profile.xp.toString(), fontSize = 43.sp, lineHeight = 48.sp,
                letterSpacing = (-2).sp, fontWeight = FontWeight.ExtraBold)
            Text("XP", Modifier.padding(bottom = 5.dp), fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
        val xp = state.profile.xp.coerceAtLeast(0L)
        val level = xp / 100L + 1L
        val levelProgress = xp % 100L
        val milestone = xp > 0L && levelProgress == 0L
        val progress = if (milestone) 1f else levelProgress / 100f
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            Pill("Level $level")
            SupportingText(if (milestone) "Level up! ✦" else "$levelProgress / 100 XP")
        }
        Box(Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(15.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f))) {
            Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(Color(0xFFC18DB4), RoundedCornerShape(15.dp)))
        }
        SupportingText(if (milestone) "You reached Level $level. Earn 100 XP to reach the next level."
            else "+20 XP for tracking an application · +10 XP for an eligible status update")
        ByteButton(tracking, Modifier.fillMaxWidth().then(trackAnchor)) { Text("Track more") }
    }
    BytePanel(kind = "deadline", onClick = upcoming?.let { { open(it.id) } }) {
        Feature("LAST CHANCE", R.drawable.byte_alert)
        when {
            upcoming != null -> {
                SectionTitle(upcoming.positionTitle)
                SupportingText("${upcoming.companyName} · Due ${upcoming.deadline}")
            }
            saved.isNotEmpty() -> SectionTitle("No upcoming deadline in this week")
            else -> {
                SectionTitle("Nothing saved yet")
                SupportingText("Save an opportunity to see its upcoming deadline here.")
            }
        }
    }
}

@Composable
private fun Feature(label: String, art: Int) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Art(art, if (art == R.drawable.byte_alert) Modifier.size(24.dp) else Modifier.size(28.dp, 22.dp))
        Text(label, fontSize = 10.sp, letterSpacing = 1.sp, fontWeight = FontWeight.Black,
            color = if (MaterialTheme.colorScheme.background == Color(0xFF0E1F2F)) Color(0xFFF0D3E8) else Color(0xFF814F7C))
    }
}

@Composable
fun Explore(state: ByteState, retry: () -> Unit, open: (String) -> Unit) {
    if (state.opportunities.isEmpty() && state.opportunitiesLoading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    if (state.opportunities.isEmpty() && state.opportunitiesError != null) {
        Page {
            Heading("Hunt opportunities")
            Text(state.opportunitiesError)
            ByteButton(retry) { Text("Try again") }
        }
        return
    }
    if (state.opportunities.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)) {
                Text("No opportunity yet", style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center)
                ReactiveCat(Modifier.size(156.dp, 176.dp), sad = true)
            }
        }
        return
    }
    Page {
        var query by rememberSaveable { mutableStateOf("") }
        var type by rememberSaveable { mutableStateOf("All") }
        Eyebrow("FIND YOUR NEXT CHANCE")
        Heading("Hunt opportunities ⌕")
        SearchField("Search company or role", query, { query = it })
        Choice("Type", type, listOf("All") + types) { type = it }
        state.opportunitiesError?.let {
            SupportingText(it)
            ByteButton(retry) { Text("Try again") }
        }
        val results = state.opportunities.filter {
            (type == "All" || it.type == type) && "${it.company} ${it.title}".contains(query.trim(), true)
        }
        if (results.isEmpty()) Text("No opportunities match your search.")
        for (item in results) Tile({ open(item.id) }) {
            if (item.featured) Feature("GEM", R.drawable.byte_gem)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    SectionTitle(item.company)
                    Text(item.title)
                }
                Text("›", fontSize = 24.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Pill(item.type)
                if (item.deadline.isNotBlank()) Pill("Deadline ${item.deadline}")
            }
        }
    }
}

@Composable
fun OpportunityDetails(item: Opportunity, tracked: Boolean, busy: Boolean, track: () -> Unit) = Page {
    val uriHandler = LocalUriHandler.current
    var linkFailed by remember { mutableStateOf(false) }
    BytePanel(kind = "hero") {
        if (item.featured) Feature("GEM", R.drawable.byte_gem)
        Heading(item.company)
        SectionTitle(item.title)
        Pill(item.type)
    }
    Tile {
        Eyebrow("OPPORTUNITY")
        item.registrationStart?.let { Text("Registration start in $it") }
        if (item.deadline.isNotBlank()) Text("Registration end in ${item.deadline}")
        if (item.description.isNotBlank()) {
            Text(item.description, style = MaterialTheme.typography.bodySmall)
        }
        if (item.url.isNotBlank()) TextButton({
            linkFailed = runCatching { uriHandler.openUri(item.url) }.isFailure
        }) {
            val linkColor = if (MaterialTheme.colorScheme.background == Color(0xFF0E1F2F)) {
                Color(0xFF7DD3FC)
            } else {
                Color(0xFF036D9A)
            }
            Text(
                "for registration and further information",
                color = linkColor,
                textDecoration = TextDecoration.Underline,
            )
        }
        if (linkFailed) SupportingText("No app could open this link.")
    }
    ByteButton(track, Modifier.fillMaxWidth(), enabled = !busy && !tracked) {
        Text(if (tracked) "Already tracking" else "Track opportunity")
    }
}

@Composable
fun ProfileScreen(state: ByteState, theme: String, changeTheme: (String) -> Unit,
                  edit: () -> Unit, login: () -> Unit, logout: () -> Unit, privacy: () -> Unit) = Page {
    Heading("Profile & Settings")
    Tile {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Avatar(state.profile.avatar)
            Column(Modifier.weight(1f)) {
                SectionTitle(state.profile.name.ifBlank { if (state.user == null) "Guest explorer" else "Your profile" })
                SupportingText(state.user?.email ?: "Sign in to save your own applications.")
            }
        }
        if (state.user == null) ByteButton(login) { Text("Log in / Sign up") }
        else ByteButton(edit, enabled = !state.busy, variant = "blue") { Text("Edit Profile") }
    }
    Tile {
        SectionTitle("Preferences")
        Choice("Theme", theme, listOf("System", "Light", "Dark"), changeTheme)
        TextButton(privacy) { Text("Privacy Policy") }
    }
    if (state.user != null) Tile {
        SectionTitle("Account")
        ByteButton(logout, enabled = !state.busy, variant = "blue") { Text("Log Out") }
    }
}

@Composable
fun EditProfile(profile: Profile, busy: Boolean, save: (String, String) -> Unit) = Page {
    var name by rememberSaveable { mutableStateOf(profile.name) }
    var avatar by rememberSaveable { mutableStateOf(profile.avatar) }
    Heading("Edit Profile")
    Field("Your name", name, { name = it })
    SectionTitle("Choose an avatar")
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((id, label) in avatarOptions) {
            FilterChip(selected = avatar == id, onClick = { avatar = id },
                label = { Text(label, maxLines = 1) })
        }
    }
    Avatar(avatar)
    if (name.trim().length > 100) Text("Keep your name under 100 characters.", color = MaterialTheme.colorScheme.error)
    ByteButton({ save(name.trim(), avatar) }, enabled = !busy && name.isNotBlank() && name.trim().length <= 100) {
        Text("Save Profile")
    }
}

@Composable
private fun Avatar(avatar: String) {
    Surface(Modifier.size(48.dp), shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.primaryContainer) {
        Box(contentAlignment = Alignment.Center) {
            when (avatar) {
                "cat" -> Art(R.drawable.byte_cat, Modifier.size(28.dp))
                "heart" -> Art(R.drawable.byte_heart, Modifier.size(30.dp))
                "gem" -> Art(R.drawable.byte_gem, Modifier.size(30.dp))
                else -> PersonIcon(MaterialTheme.colorScheme.onPrimaryContainer, Modifier.size(32.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Applications(state: ByteState, home: () -> Unit, add: () -> Unit, open: (String) -> Unit, retry: () -> Unit,
                 addAnchor: Modifier = Modifier, searchAnchor: Modifier = Modifier,
                 filterAnchor: Modifier = Modifier) = Page {
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("All") }
    var type by rememberSaveable { mutableStateOf("All") }
    var sort by rememberSaveable { mutableStateOf("Newest") }
    var favorites by rememberSaveable { mutableStateOf(false) }
    var showFilters by rememberSaveable { mutableStateOf(false) }
    var showStats by rememberSaveable { mutableStateOf(false) }
    val results = state.entries.filter {
        "${it.companyName} ${it.positionTitle}".contains(query.trim(), true) &&
            (filter == "All" || it.status == filter) && (type == "All" || it.applicationType == type) &&
            (!favorites || it.isFavorite)
    }.let {
        when (sort) {
            "Oldest" -> it.sortedBy { item -> item.applicationDate }
            "Nearest Deadline" -> it.sortedBy { item -> date(item.deadline) ?: LocalDate.MAX }
            "Favorites First" -> it.sortedByDescending { item -> item.isFavorite }
            else -> it.sortedByDescending { item -> item.applicationDate }
        }
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Column(Modifier.weight(1f)) {
            TextButton(home, contentPadding = PaddingValues(0.dp)) { Text("← Home") }
            Heading("My Applications")
        }
        ByteButton(add, addAnchor) { Text("+ Add") }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SearchField("Search company or position", query, { query = it }, Modifier.weight(1f).then(searchAnchor))
        ByteButton({ showFilters = true }, filterAnchor, variant = "blue") { Text("⚙ Filter & Sort", fontSize = 12.sp) }
    }
    ByteButton({ showStats = !showStats }, Modifier.fillMaxWidth(), variant = "blue") {
        Text(if (showStats) "⌃ Hide statistics" else "⌄ Show statistics")
    }
    if (showStats) ApplicationStatistics(state.entries)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        SectionTitle("Your applications")
        SupportingText("${results.size} results")
    }
    if (state.loading) CircularProgressIndicator()
    state.readError?.let {
        Text(it, color = MaterialTheme.colorScheme.error)
        ByteButton(retry, variant = "blue") { Text("Retry") }
    }
    if (results.isEmpty() && !state.loading && state.readError == null) {
        Column(Modifier.fillMaxWidth().padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Mascot(Modifier, 120, 115, 1f, sad = state.entries.isEmpty())
            SectionTitle(if (state.entries.isEmpty()) "No applications yet" else "No matching applications")
            if (state.entries.isEmpty()) {
                Text("Let's track your first opportunity.", Modifier.padding(vertical = 8.dp))
                ByteButton(add) { Text("+ Add Application") }
            }
        }
    }
    for (item in results) Tile({ open(item.id) }) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            SectionTitle(item.companyName)
            Pill(item.status, applicationStatusColor(item.status))
        }
        SupportingText(item.positionTitle)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Pill(item.applicationType)
            if (item.isFavorite) Text("♥")
        }
    }
    if (showFilters) ModalBottomSheet(onDismissRequest = { showFilters = false }) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Heading("Filter & Sort")
            Choice("Status", filter, listOf("All") + statuses) { filter = it }
            Choice("Type", type, listOf("All") + types) { type = it }
            Choice("Sort", sort, listOf("Newest", "Oldest", "Nearest Deadline", "Favorites First")) { sort = it }
            FilterChip(favorites, { favorites = !favorites }, label = { Text("♡ Favorites") })
            ByteButton({ showFilters = false }, Modifier.fillMaxWidth()) { Text("Apply") }
        }
    }
}

@Composable
fun ApplicationForm(original: Application, busy: Boolean, save: (Application) -> Unit) = Page {
    var company by rememberSaveable { mutableStateOf(original.companyName) }
    var position by rememberSaveable { mutableStateOf(original.positionTitle) }
    var type by rememberSaveable { mutableStateOf(original.applicationType) }
    var status by rememberSaveable { mutableStateOf(original.status) }
    var applied by rememberSaveable { mutableStateOf(original.applicationDate) }
    var deadline by rememberSaveable { mutableStateOf(original.deadline) }
    var notes by rememberSaveable { mutableStateOf(original.notes) }
    var url by rememberSaveable { mutableStateOf(original.opportunityUrl) }
    Heading(if (original.id.isEmpty()) "Add Application" else "Edit Application")
    Text("Just the essentials. You can always update it later.")
    Field("Company Name *", company, { company = it })
    Field("Position Title *", position, { position = it })
    Choice("Type", type, types) { type = it }
    Choice("Status", status, statuses) { status = it }
    DateField("Application date", applied, { applied = it })
    DateField("Deadline (optional)", deadline, { deadline = it }, optional = true)
    Field("Notes (optional)", notes, { notes = it }, singleLine = false)
    Field("Opportunity URL (optional)", url, { url = it })
    ByteButton(onClick = {
        save(original.copy(companyName = company.trim(), positionTitle = position.trim(),
            applicationType = type, status = status, applicationDate = applied.trim(),
            deadline = deadline.trim(), notes = notes.trim(), opportunityUrl = url.trim()))
    }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Save Application") }
}

@Composable
fun ApplicationDetails(item: Application, busy: Boolean, edit: () -> Unit, favorite: () -> Unit,
                       changeStatus: (String) -> Unit, delete: () -> Unit) = Page {
    var confirm by rememberSaveable { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current
    var linkError by remember { mutableStateOf(false) }
    Heading(item.companyName)
    SupportingText(item.positionTitle)
    Tile {
        Text("${item.applicationType} · ${item.status}")
        Text("Application date  ${item.applicationDate}")
        if (item.deadline.isNotBlank()) Text("Deadline  ${item.deadline}")
        if (item.notes.isNotBlank()) Text(item.notes)
    }
    if (validUrl(item.opportunityUrl) && item.opportunityUrl.isNotBlank()) {
        OutlinedButton({ linkError = runCatching { uriHandler.openUri(item.opportunityUrl) }.isFailure }) { Text("Open opportunity link") }
        if (linkError) Text("No app could open this link.")
    }
    if (!busy) Choice("Status", item.status, statuses, changeStatus)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(edit, enabled = !busy) { Text("Edit") }
        OutlinedButton(favorite, enabled = !busy) { Text(if (item.isFavorite) "♥ Favorited" else "♡ Favorite") }
    }
    TextButton({ confirm = true }, enabled = !busy) { Text("Delete", color = MaterialTheme.colorScheme.error) }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text("Delete application?") },
        text = { Text("Remove ${item.positionTitle} at ${item.companyName} from your tracker?") },
        confirmButton = { TextButton({ confirm = false; delete() }, enabled = !busy) { Text("Delete") } },
        dismissButton = { TextButton({ confirm = false }) { Text("Cancel") } },
    )
}

@Composable
fun AboutByte() = Page {
    Heading("About & Contact")
    BytePanel(kind = "hero") {
        Brand()
        SectionTitle("stay on track, byte at a time ")
        Text("byte helps you track  your job and training applications and back you with opportunities to hunt more ")
    }
    Tile {
        SectionTitle("Contact & Support ✉")
        Text("IT342.byte@gmail.com")
    }
    Tile {
        SectionTitle("Our Story")
        Text("Byte began as a course project then grew to become a solution for us, an app that would make the next journey easier , we built it based on our observations and actual need . It’s not flawless but it’s a good start,and we thank dr.norah for always mentoring and encouraging us.")
    }
}

@Composable
private fun Mascot(modifier: Modifier, width: Int, height: Int, scale: Float,
                   sad: Boolean = false, waveOnEnter: Boolean = false, waveCycles: Int = 3) {
    // The reference draws a 48px sprite cell at 3×. Its opaque content is 14×16px.
    Box(modifier.size(width.dp, height.dp), contentAlignment = Alignment.Center) {
        ReactiveCat(Modifier.size((42 * scale).dp, (48 * scale).dp), sad, waveOnEnter, waveCycles)
    }
}
@Composable
fun Favorites(state: ByteState, open: (String) -> Unit) = Page {
    Heading("Favorites ♡")
    val favorites = state.entries.filter { it.isFavorite }
    if (favorites.isEmpty()) {
        Text("No favorites yet")
    }
    for (item in favorites) Tile({ open(item.id) }) {
        SectionTitle(item.companyName)
        SupportingText(item.positionTitle)
        Pill(item.status, applicationStatusColor(item.status))
    }
}
@Composable
private fun DateField(label: String, value: String, change: (String) -> Unit, optional: Boolean = false) {
    val context = androidx.compose.ui.platform.LocalContext.current
    Text(label, fontWeight = FontWeight.Bold)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedButton(onClick = {
            val selected = date(value) ?: LocalDate.now()
            android.app.DatePickerDialog(context, { _, year, month, day ->
                change(LocalDate.of(year, month + 1, day).toString())
            }, selected.year, selected.monthValue - 1, selected.dayOfMonth).show()
        }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(8.dp)) {
            Text(value.ifBlank { "Choose date" }, Modifier.weight(1f))
            Text("▦")
        }
        if (optional && value.isNotBlank()) TextButton({ change("") }) { Text("Clear") }
    }
}
@Composable
private fun ReactiveCat(modifier: Modifier, sad: Boolean = false, waveOnEnter: Boolean = false, waveCycles: Int = 3) {
    val waveAngle = remember { Animatable(0f) }
    var waving by remember { mutableStateOf(false) }
    LaunchedEffect(waveOnEnter, waveCycles) {
        if (waveOnEnter) {
            waving = true
            repeat(waveCycles) {
                waveAngle.animateTo(-32f, tween(180))
                waveAngle.animateTo(18f, tween(180))
            }
            waving = false
        }
    }
    var greeted by remember { mutableStateOf(false) }
    LaunchedEffect(greeted) {
        if (greeted) {
            delay(1_600)
            greeted = false
        }
    }
    Box(modifier.clickable(onClickLabel = "Pet the cat") { greeted = true },
        contentAlignment = Alignment.Center) {
        Art(R.drawable.byte_cat, Modifier.fillMaxSize())
        if (sad || greeted || waving) Canvas(Modifier.matchParentSize()) {
            val unit = minOf(size.width / 14, size.height / 16)
            val origin = Offset((size.width - unit * 14) / 2, (size.height - unit * 16) / 2)
            val purple = Color(0xFF594D87)
            fun pixel(x: Int, y: Int, color: Color) {
                drawRect(color, origin + Offset(unit * x, unit * y), Size(unit, unit))
            }
            if (waving) {
                val tip = origin + Offset(unit * 11, unit * 8)
                rotate(waveAngle.value, tip) {
                    drawRect(purple, tip + Offset(0f, -unit * 3), Size(unit * 3, unit * 4))
                    drawRect(Color(0xFFF8EBC3), tip + Offset(unit, -unit * 2), Size(unit, unit * 2))
                }
            }
            if (greeted || waving) {
                pixel(5, 7, purple)
                pixel(6, 8, purple)
                pixel(7, 8, purple)
                pixel(8, 7, purple)
            } else {
                pixel(5, 8, purple)
                pixel(6, 7, purple)
                pixel(7, 7, purple)
                pixel(8, 8, purple)
                pixel(10, 8, Color(0xFF87A7D0))
            }
        }
    }
}

@Composable
fun PrivacyPolicy() = Page {
    Heading("Privacy Policy")
    val uriHandler = LocalUriHandler.current
    var emailUnavailable by remember { mutableStateOf(false) }
    val email = "IT342.byte@gmail.com"
    Tile {
        Text("We are committed to protecting your privacy and keeping your application records confidential. We only use your information to manage your account and help you track your applications. You can update your profile or delete individual records at any time. If you have questions, contact us at")
        TextButton(
            onClick = { emailUnavailable = runCatching { uriHandler.openUri("mailto:$email") }.isFailure },
            contentPadding = PaddingValues(0.dp),
        ) { Text(email) }
        if (emailUnavailable) SupportingText("No email app is available on this device.")
    }
}

@Composable
fun TourCat() {
    Mascot(Modifier, 58, 62, 1f, waveOnEnter = true)
}

private fun applicationStatusColor(status: String): Color = when (status) {
    "Saved" -> Color(0xFFC18DB4)
    "Accepted" -> Color(0xFF75B79B)
    "Rejected" -> Color(0xFFE49A9F)
    else -> Color(0xFF87A7D0)
}

@Composable
private fun ApplicationStatistics(entries: List<Application>) = Tile {
    val total = entries.size
    val byStatus = entries.groupingBy { it.status }.eachCount()
    val groups = listOf(
        Triple("Saved", byStatus["Saved"] ?: 0, applicationStatusColor("Saved")),
        Triple("Active", (byStatus["Applied"] ?: 0) + (byStatus["Interview"] ?: 0), applicationStatusColor("Active")),
        Triple("Accepted", byStatus["Accepted"] ?: 0, applicationStatusColor("Accepted")),
        Triple("Rejected", byStatus["Rejected"] ?: 0, applicationStatusColor("Rejected")),
    )
    val emptyColor = MaterialTheme.colorScheme.surfaceVariant
    SectionTitle("Application statistics")
    SupportingText("Status breakdown by percentage")
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(110.dp)) {
            if (total == 0) drawCircle(emptyColor)
            else {
                var start = -90f
                for ((_, count, color) in groups) {
                    val sweep = count * 360f / total
                    if (count > 0) drawArc(color, start, sweep, useCenter = true)
                    start += sweep
                }
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            for ((label, count, color) in groups) {
                val percent = if (total == 0) 0 else kotlin.math.round(count * 100.0 / total).toInt()
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(9.dp).background(color, RoundedCornerShape(50)))
                    SupportingText("$label: $percent% ($count)")
                }
            }
        }
    }
    SectionTitle("$total total applications")
}