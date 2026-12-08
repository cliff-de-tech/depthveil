package dev.cliffdetech.depthveil.feature.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.cliffdetech.depthveil.core.designsystem.*
import dev.cliffdetech.depthveil.core.model.AppTheme
import java.text.NumberFormat

@Composable
fun SettingsScreen(theme: AppTheme, busy: Boolean, setTheme: (AppTheme) -> Unit,
    storage: () -> Unit, onboarding: () -> Unit, compatibility: () -> Unit) {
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
            TextButton(onClick = compatibility) { Text("Internal wallpaper compatibility test") }
            Text("Depthveil · 0.0.3-internal")
        }
    }
}

@Composable
fun StorageScreen(bytes: Long?, count: Int?, refresh: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(StudioMargin), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        StudioCard {
            Text("Private image files", style = MaterialTheme.typography.titleMedium)
            Text(bytes?.let { NumberFormat.getIntegerInstance().format(it) + " bytes" } ?: "Measuring…",
                style = MaterialTheme.typography.headlineSmall)
            Text(count?.let { "$it saved projects" } ?: "Project count unavailable")
            Text("Shared source images are counted once. This excludes the database, app binaries and system-managed files.")
        }
        PrimaryAction("Refresh", refresh)
    }
}
