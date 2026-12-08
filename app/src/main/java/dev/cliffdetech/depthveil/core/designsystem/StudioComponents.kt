package dev.cliffdetech.depthveil.core.designsystem

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val StudioMargin = 16.dp
val StudioGap = 8.dp

@Composable
fun PrimaryAction(label: String, onClick: () -> Unit, enabled: Boolean = true) {
    Button(onClick = onClick, enabled = enabled,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color(0xff6d28d9), contentColor = Color.White)) {
        Text(label)
    }
}

@Composable
fun StudioCard(content: @Composable ColumnScope.() -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(StudioMargin), verticalArrangement = Arrangement.spacedBy(StudioGap), content = content)
    }
}

@Composable
fun SectionHeading(title: String, description: String) {
    Text(title, style = MaterialTheme.typography.headlineMedium)
    Text(description, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
