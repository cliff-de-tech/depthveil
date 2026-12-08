package dev.cliffdetech.depthveil.feature.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import dev.cliffdetech.depthveil.core.model.StorageBreakdown
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.cliffdetech.depthveil.core.designsystem.*
import dev.cliffdetech.depthveil.core.model.AppTheme
import java.text.NumberFormat

@Composable
fun SettingsScreen(theme: AppTheme, busy: Boolean, setTheme: (AppTheme) -> Unit,
    storage: () -> Unit, onboarding: () -> Unit, compatibility: () -> Unit) {
    var showFontLicenses by remember{mutableStateOf(false)}
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(StudioMargin),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SectionHeading("Settings", "Make the studio work for you.")
        Text("Appearance", style = MaterialTheme.typography.titleMedium)
        StudioCard {
            AppTheme.entries.forEach { option ->
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    .selectable(selected = theme == option, enabled = !busy, role = Role.RadioButton, onClick = { setTheme(option) }),
                    verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = theme == option, onClick = null)
                    Spacer(Modifier.width(12.dp))
                    Text(when(option) { AppTheme.SYSTEM -> "System"; AppTheme.MIDNIGHT -> "Midnight"; AppTheme.FROST -> "Frost" })
                }
            }
        }
        Text("Privacy & storage", style = MaterialTheme.typography.titleMedium)
        StudioCard {
            Text("Selected images are copied into private app storage. No account or image uploads.")
            TextButton(onClick = storage) { Text("Local storage") }
            Text("AI model setup and readiness are available inside the wallpaper editor.",
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text("Support", style = MaterialTheme.typography.titleMedium)
        StudioCard {
            TextButton(onClick = onboarding) { Text("Privacy & welcome guide") }
            TextButton(onClick = compatibility) { Text("Wallpaper recovery & compatibility") }
            Text("Depthveil · 0.0.8-internal")
            Text("Compatibility",style=MaterialTheme.typography.titleMedium)
            Text("Android controls its native clock, notifications and authentication. Depthveil draws only the wallpaper clock. If clocks overlap, use Clock Studio to hide or reposition the app clock, or disable depth. Check your device’s supported lock-screen settings; there is no universal native-clock suppression.")
            Text("Privacy",style=MaterialTheme.typography.titleMedium)
            Text("No Depthveil account, backend, ads or analytics. Selected images, masks, presets and drafts remain in app-private storage. Google Play services may need connectivity to install the subject model. Deleting a project does not delete the original gallery photo or a separately committed wallpaper.")
            Text("Libraries and licensing",style=MaterialTheme.typography.titleMedium)
            Text("Built with AndroidX, Kotlin, Hilt and Google ML Kit. Outfit, Inter and JetBrains Mono are bundled under the SIL Open Font License 1.1. System families are also available. Full dependency notices remain a release gate.")
            TextButton(onClick={showFontLicenses=true}){Text("View font licenses")}
        }
    }
    if(showFontLicenses)FontLicensesDialog{showFontLicenses=false}
}

@Composable
private fun FontLicensesDialog(close:()->Unit){
    val assets=LocalContext.current.assets
    val notices by produceState<String?>(null,assets){
        value=withContext(Dispatchers.IO){
            try{listOf("outfit","inter","jetbrainsmono").joinToString("\\n\\n"){name->
                assets.open("licenses/$name-OFL.txt").bufferedReader().use{it.readText()}
            }}catch(_:java.io.IOException){"Font notices unavailable."}
        }
    }
    AlertDialog(onDismissRequest=close,title={Text("Bundled font licenses")},
        text={Column(Modifier.heightIn(max=420.dp).verticalScroll(rememberScrollState())){Text(notices ?: "Loading notices…",style=MaterialTheme.typography.bodySmall)}},
        confirmButton={TextButton(onClick=close){Text("Close")}})
}

@Composable
fun StorageScreen(bytes:StorageBreakdown?,count:Int?,refresh:()->Unit,busy:Boolean,cleanup:()->Unit){
    var confirm by remember{mutableStateOf(false)}
    fun format(n:Long)=NumberFormat.getIntegerInstance().format(n)+" bytes"
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(StudioMargin),
        verticalArrangement=Arrangement.spacedBy(16.dp)){
        StudioCard{
            Text("Private creative assets",style=MaterialTheme.typography.titleMedium)
            Text(bytes?.let{format(it.sources+it.drafts+it.presets+it.wallpapers)} ?: "Measuring…",style=MaterialTheme.typography.headlineSmall)
            Text(count?.let{"$it saved projects"} ?: "Project count unavailable")
            bytes?.let{
                Text("Source images · "+format(it.sources))
                Text("Editor drafts · "+format(it.drafts))
                Text("Clock presets · "+format(it.presets))
                Text("Wallpaper snapshots · "+format(it.wallpapers))
            }
            Text("Excludes database, app binaries and system-managed files. Shared source images are counted once.")
        }
        PrimaryAction("Refresh",refresh,!busy)
        OutlinedButton(enabled=!busy,onClick={confirm=true}){Text("Clean unreferenced files")}
        Text("Saved projects, presets and active or staged wallpaper snapshots are protected.")
    }
    if(confirm)AlertDialog(onDismissRequest={confirm=false},title={Text("Clean unused files?")},
        text={Text("Remove only recognized unreferenced project files and abandoned snapshot directories. Your gallery and saved designs are not removed.")},
        confirmButton={TextButton(onClick={confirm=false;cleanup()}){Text("Clean")}},
        dismissButton={TextButton(onClick={confirm=false}){Text("Cancel")}})
}
