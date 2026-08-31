package com.gilgitlingo.app.ui.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gilgitlingo.app.ui.theme.*

data class LanguageCourseInfo(
    val id: String,
    val name: String,
    val regions: String,
    val emoji: String,
    val description: String,
    val isAvailable: Boolean,
    val statusBadge: String,
    val badgeColor: Color
)

val GilgitBaltistanLanguages = listOf(
    LanguageCourseInfo(
        id = "burushaski",
        name = "Burushaski",
        regions = "Hunza, Nagar & Yasin Valleys",
        emoji = "🏔️",
        description = "A fascinating language isolate with fully populated units, native audio recordings, and interactive lessons.",
        isAvailable = true,
        statusBadge = "Available • 100% Ready",
        badgeColor = Success
    ),
    LanguageCourseInfo(
        id = "shina",
        name = "Shina",
        regions = "Gilgit, Diamer, Astore & Ghizer",
        emoji = "🌲",
        description = "The major Dardic language of Gilgit-Baltistan. Audio collection and lesson curriculum are in active preparation.",
        isAvailable = false,
        statusBadge = "Coming Soon",
        badgeColor = PendingAmber
    ),
    LanguageCourseInfo(
        id = "balti",
        name = "Balti",
        regions = "Skardu, Ghanche, Shigar & Kharmang",
        emoji = "🏰",
        description = "Ancient Sino-Tibetan language with deep literary and poetic heritage spoken in the high Karakoram.",
        isAvailable = false,
        statusBadge = "Coming Soon",
        badgeColor = PendingAmber
    ),
    LanguageCourseInfo(
        id = "wakhi",
        name = "Wakhi",
        regions = "Gojal, Upper Hunza & Ishkoman",
        emoji = "🦅",
        description = "Eastern Iranian Pamir language spoken along the historic Silk Route and high mountain passes.",
        isAvailable = false,
        statusBadge = "Coming Soon",
        badgeColor = PendingAmber
    ),
    LanguageCourseInfo(
        id = "khowar",
        name = "Khowar",
        regions = "Ghizer Valley & Yasin border",
        emoji = "🌿",
        description = "Dardic language spoken across western Gilgit-Baltistan and the Hindu Kush valleys.",
        isAvailable = false,
        statusBadge = "Coming Soon",
        badgeColor = PendingAmber
    ),
    LanguageCourseInfo(
        id = "domaaki",
        name = "Domaaki",
        regions = "Hunza & Gilgit Communities",
        emoji = "🪕",
        description = "Endangered language of the historic artisan musicians and blacksmiths of northern Pakistan.",
        isAvailable = false,
        statusBadge = "Critically Endangered",
        badgeColor = Error
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageSelectionHubModal(
    selectedLanguage: String = "Burushaski",
    onSelectLanguage: (String) -> Unit,
    onNavigateToContribute: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var comingSoonLanguage by remember { mutableStateOf<LanguageCourseInfo?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Indigenous Languages of GB",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Select an active course or help preserve upcoming languages",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp)
            ) {
                items(GilgitBaltistanLanguages) { lang ->
                    val isCurrent = selectedLanguage.equals(lang.name, ignoreCase = true)

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (lang.isAvailable) {
                                    onSelectLanguage(lang.name)
                                    onDismiss()
                                } else {
                                    comingSoonLanguage = lang
                                }
                            },
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(
                            if (isCurrent) 2.dp else 1.dp,
                            if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(lang.emoji, fontSize = 28.sp)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = lang.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = lang.regions,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = lang.badgeColor.copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        text = lang.statusBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = lang.badgeColor,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = lang.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            if (lang.isAvailable) {
                                Button(
                                    onClick = {
                                        onSelectLanguage(lang.name)
                                        onDismiss()
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Open Burushaski Course", fontWeight = FontWeight.Bold)
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { comingSoonLanguage = lang },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Register for ${lang.name} Course", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Coming Soon & Contribution Popup
    comingSoonLanguage?.let { lang ->
        AlertDialog(
            onDismissRequest = { comingSoonLanguage = null },
            icon = { Text(lang.emoji, fontSize = 40.sp) },
            title = {
                Text(
                    text = "${lang.name} Course is Coming Soon!",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            },
            text = {
                Column {
                    Text(
                        text = "We are actively compiling vocabulary, grammatical structures, and native audio recordings for ${lang.name} (${lang.regions}).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "You can help accelerate this course by contributing words, phrases, and voice pronunciations!",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val languageToContribute = lang.name
                        comingSoonLanguage = null
                        onDismiss()
                        onNavigateToContribute(languageToContribute)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Contribute to ${lang.name}")
                }
            },
            dismissButton = {
                TextButton(onClick = { comingSoonLanguage = null }) {
                    Text("Close")
                }
            }
        )
    }
}
