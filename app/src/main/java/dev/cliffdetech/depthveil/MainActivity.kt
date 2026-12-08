package dev.cliffdetech.depthveil

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import dagger.hilt.android.AndroidEntryPoint
import dev.cliffdetech.depthveil.core.designsystem.*
import dev.cliffdetech.depthveil.core.model.AppTheme
import dev.cliffdetech.depthveil.feature.library.*
import dev.cliffdetech.depthveil.feature.settings.*
import dev.cliffdetech.depthveil.feature.editor.EditorScreen
import dev.cliffdetech.depthveil.feature.editor.WallpaperApply

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val vm: StudioViewModel by viewModels()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val prefs by vm.preferences.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val dark = when (prefs?.theme) {
                AppTheme.MIDNIGHT -> true
                AppTheme.FROST -> false
                else -> systemDark
            }
            DepthveilTheme(dark) {
                Surface(Modifier.fillMaxSize()) {
                    val current = prefs
                    if (current == null) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    } else if (!current.onboarded) {
                        val operation by vm.operation.collectAsStateWithLifecycle()
                        Scaffold(snackbarHost = {
                            val host = remember { SnackbarHostState() }
                            LaunchedEffect(operation.message) {
                                operation.message?.let { host.showSnackbar(it); vm.dismissMessage() }
                            }
                            SnackbarHost(host)
                        }) { padding ->
                            Box(Modifier.padding(padding)) { WelcomeScreen(false, operation.busy, vm::finishOnboarding) }
                        }
                    } else StudioApp(vm, current.theme)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StudioApp(vm: StudioViewModel, theme: AppTheme) {
    val projects by vm.projects.collectAsStateWithLifecycle()
    val operation by vm.operation.collectAsStateWithLifecycle()
    val storageBytes by vm.storedBytes.collectAsStateWithLifecycle()
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val top = listOf("home", "create", "settings")
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.import(uri)
    }
    val importImage = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(operation.message) {
        operation.message?.let { snackbar.showSnackbar(it); vm.dismissMessage() }
    }
    LaunchedEffect(operation.openedProject) {
        operation.openedProject?.let { nav.navigate("project/$it"); vm.consumeOpened() }
    }
    Scaffold(snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            if (route in listOf("storage", "compatibility", "project/{id}", "guide", "editor/{id}")) {
                TopAppBar(title = { Text(when(route) {
                    "storage" -> "Local storage"
                    "compatibility" -> "Compatibility experiment"
                    "guide" -> "Privacy & welcome"
                    "editor/{id}" -> "Wallpaper editor"
                    else -> "Project details"
                }) }, navigationIcon = {
                    IconButton(onClick = { nav.popBackStack() }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                })
            }
        },
        bottomBar = {
            if (route in top) NavigationBar {
                val icons = listOf(Icons.Default.Home, Icons.Default.Add, Icons.Default.Settings)
                top.forEachIndexed { index, destination ->
                    NavigationBarItem(selected = route == destination, onClick = {
                        nav.navigate(destination) {
                            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }, icon = { Icon(icons[index], contentDescription = null) },
                        label = { Text(listOf("Home", "Create", "Settings")[index]) })
                }
            }
        }
    ) { padding ->
        NavHost(nav, startDestination = "home",
            modifier = Modifier.padding(padding).fillMaxSize()) {
            composable("guide") { WelcomeScreen(true, false) { nav.popBackStack() } }
            composable("home") { LibraryScreen(projects, operation.busy, vm, importImage) { nav.navigate("project/$it") } }
            composable("create") {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(StudioMargin),
                    verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    SectionHeading("Create a wallpaper", "Start with an image from your gallery.")
                    StudioCard {
                        Text("Choose a static JPEG, PNG or WebP.")
                        Text("Your selected image is saved privately. No broad storage permission or image upload.")
                    }
                    PrimaryAction("Import image", importImage, !operation.busy)
                    if (operation.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                }
            }
            composable("settings") {
                SettingsScreen(theme, operation.busy, vm::setTheme,
                    storage = { nav.navigate("storage") }, onboarding = { nav.navigate("guide") },
                    compatibility = { nav.navigate("compatibility") })
            }
            composable("storage") {
                LaunchedEffect(Unit) { vm.refreshStorage() }
                StorageScreen(storageBytes, projects?.size, vm::refreshStorage,operation.busy,vm::cleanupStorage)
            }
            composable("compatibility") {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(StudioMargin)) {
                    Text("Personal wallpaper recovery",style=MaterialTheme.typography.titleLarge)
                    WallpaperApply(null)
                    Text("The isolated compatibility experiment remains available below.")
                    Box(Modifier.fillMaxWidth().height(650.dp)) { CompatibilityScreen() }
                }
            }
            composable("editor/{id}") { backStack ->
                val project = projects?.firstOrNull { it.id == backStack.arguments?.getString("id") }
                if (project == null) Text("Project unavailable or loading.") else EditorScreen(project, vm)
            }
            composable("project/{id}") { backStack ->
                val project = projects?.firstOrNull { it.id == backStack.arguments?.getString("id") }
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(StudioMargin),
                    verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    if (project == null) Text(if (projects == null) "Loading project…" else "Project unavailable.")
                    else {
                        Text(project.name, style = MaterialTheme.typography.headlineMedium)
                        ProjectPreview(project, vm, 1024, Modifier.fillMaxWidth().height(360.dp))
                        Text("${project.width} × ${project.height} · ${project.sizeBytes} bytes")
                        PrimaryAction("Edit wallpaper", { nav.navigate("editor/${project.id}") })
                        Text("Source saved. Editor changes autosave locally; an applied design remains separate.")
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeScreen(revisit: Boolean, busy: Boolean, finish: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(StudioMargin),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SectionHeading("Your wallpaper. Beyond flat.", "Welcome to Depthveil.")
        StudioCard {
            Text("Your images stay yours.", style = MaterialTheme.typography.titleLarge)
            Text("Choose only the photos you want. The app keeps a private copy and does not upload it.")
        }
        StudioCard {
            Text("Local AI", style = MaterialTheme.typography.titleMedium)
            Text("The optional subject model needs an initial Google Play services download. Manual masking remains available without AI.")
        }
        StudioCard {
            Text("Android compatibility", style = MaterialTheme.typography.titleMedium)
            Text("Android manages the native clock, notifications and authentication. Depthveil cannot guarantee that the native clock is hidden.")
        }
        PrimaryAction(if (revisit) "Close guide" else "Get started", finish, !busy)
    }
}
