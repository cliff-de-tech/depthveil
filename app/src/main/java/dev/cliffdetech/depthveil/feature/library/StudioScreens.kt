package dev.cliffdetech.depthveil.feature.library

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import dev.cliffdetech.depthveil.core.designsystem.*
import dev.cliffdetech.depthveil.core.model.Project
import dev.cliffdetech.depthveil.core.model.normalizedProjectName
import kotlinx.coroutines.CancellationException

@Composable
fun ProjectPreview(project: Project, vm: StudioViewModel, edge: Int, modifier: Modifier = Modifier) {
    var failed by remember(project.assetId, edge) { mutableStateOf(false) }
    val bitmap by produceState<Bitmap?>(null, project.assetId, edge) {
        value = null
        failed = false
        try { value = vm.preview(project.assetId, edge) }
        catch (e: CancellationException) { throw e }
        catch (_: Exception) { failed = true }
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        val image = bitmap
        when {
            image != null -> Image(image.asImageBitmap(), contentDescription = "Preview of ${project.name}",
                modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            failed -> Text("Image unavailable")
            else -> CircularProgressIndicator(Modifier.size(24.dp))
        }
    }
}

@Composable
fun LibraryScreen(projects: List<Project>?, busy: Boolean, vm: StudioViewModel, onImport: () -> Unit, onOpen: (String) -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(StudioMargin), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { SectionHeading("Your studio", "Create something beyond flat.") }
        item { PrimaryAction("Import image", onImport, !busy) }
        item { Text("Your creations", style = MaterialTheme.typography.titleLarge) }
        if (projects == null) item { Text("Loading local projects…") }
        else if (projects.isEmpty()) item { StudioCard { Text("No projects yet. Your saved designs will appear here.") } }
        else items(projects, key = { it.id }) { project ->
            ProjectCard(project, vm, busy) { onOpen(project.id) }
        }
    }
}

@Composable
private fun ProjectCard(project: Project, vm: StudioViewModel, busy: Boolean, open: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    var rename by remember { mutableStateOf(false) }
    var delete by remember { mutableStateOf(false) }
    StudioCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProjectPreview(project, vm, 256, Modifier.size(88.dp, 120.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(project.name, style = MaterialTheme.typography.titleMedium)
                Text("Draft · ${project.width} × ${project.height}", style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = open, enabled = !busy) { Text("Open") }
            }
            Box {
                IconButton(onClick = { menu = true }, enabled = !busy, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.MoreVert, contentDescription = "Options for ${project.name}")
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("Rename") }, onClick = { menu = false; rename = true })
                    DropdownMenuItem(text = { Text("Duplicate") }, onClick = { menu = false; vm.duplicate(project.id) })
                    DropdownMenuItem(text = { Text("Delete") }, onClick = { menu = false; delete = true })
                }
            }
        }
    }
    if (rename) {
        var name by remember { mutableStateOf(project.name) }
        val valid = runCatching { normalizedProjectName(name) }.isSuccess
        AlertDialog(onDismissRequest = { rename = false }, title = { Text("Rename project") },
            text = { OutlinedTextField(name, { name = it }, label = { Text("Project name") }, singleLine = true) },
            confirmButton = { TextButton(enabled = valid, onClick = { rename = false; vm.rename(project.id, name) }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { rename = false }) { Text("Cancel") } })
    }
    if (delete) AlertDialog(onDismissRequest = { delete = false }, title = { Text("Delete project?") },
        text = { Text("Delete this draft from your library. Your original gallery image is not changed.") },
        confirmButton = { TextButton(onClick = { delete = false; vm.delete(project.id) }) { Text("Delete") } },
        dismissButton = { TextButton(onClick = { delete = false }) { Text("Cancel") } })
}
