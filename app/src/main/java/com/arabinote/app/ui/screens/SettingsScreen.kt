package com.arabinote.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.arabinote.app.data.prefs.AppSettings
import com.arabinote.app.data.prefs.NoteLanguage
import com.arabinote.app.data.prefs.SessionMode
import com.arabinote.app.ui.theme.MutedText
import com.arabinote.app.ui.theme.NavyPrimary
import com.arabinote.app.ui.theme.OrangeAccent
import com.arabinote.app.ui.theme.OrangeTint
import com.arabinote.app.ui.viewmodel.MainViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(viewModel: MainViewModel) {
    val context = LocalContext.current
    val savedSettings by viewModel.settings.collectAsState()

    var apiKey by remember { mutableStateOf(savedSettings.apiKey) }
    var modelName by remember { mutableStateOf(savedSettings.modelName) }
    var outputLangCode by remember { mutableStateOf(savedSettings.outputLanguageCode) }
    var sessionModeId by remember { mutableStateOf(savedSettings.sessionModeId) }
    var includeHarakat by remember { mutableStateOf(savedSettings.includeHarakat) }
    var includeTranslit by remember { mutableStateOf(savedSettings.includeTransliteration) }
    var teacherName by remember { mutableStateOf(savedSettings.teacherName) }
    var showKey by remember { mutableStateOf(false) }

    LaunchedEffect(savedSettings) {
        apiKey = savedSettings.apiKey
        modelName = savedSettings.modelName
        outputLangCode = savedSettings.outputLanguageCode
        sessionModeId = savedSettings.sessionModeId
        includeHarakat = savedSettings.includeHarakat
        includeTranslit = savedSettings.includeTransliteration
        teacherName = savedSettings.teacherName
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineMedium,
                color = NavyPrimary
            )
            Text(
                text = "API Key, Language & Note Preferences",
                style = MaterialTheme.typography.labelMedium,
                color = MutedText
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = OrangeTint),
                border = BorderStroke(1.dp, OrangeAccent.copy(alpha = 0.28f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        "Get a free Gemini API Key",
                        fontWeight = FontWeight.Bold,
                        color = NavyPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Open Google AI Studio, sign in with Gmail, click Create API Key, and paste it below.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://aistudio.google.com/apikey")
                            )
                            context.startActivity(intent)
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, OrangeAccent)
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = OrangeAccent)
                        Spacer(Modifier.width(6.dp))
                        Text("Open Google AI Studio", color = NavyPrimary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Gemini API Key", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        label = { Text("API Key (AIza...)") },
                        singleLine = true,
                        visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showKey = !showKey }) {
                                Icon(
                                    if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = "Toggle visibility"
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = teacherName,
                        onValueChange = { teacherName = it },
                        label = { Text("Default Speaker / Instructor (optional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // 10 Languages Picker
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Default Note Language (10)", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        NoteLanguage.ALL.forEach { lang ->
                            val selected = outputLangCode == lang.code
                            FilterChip(
                                selected = selected,
                                onClick = { outputLangCode = lang.code },
                                label = { Text("${lang.nativeName} (${lang.englishName})") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = OrangeAccent,
                                    selectedLabelColor = Color.White,
                                    containerColor = Color(0xFFF8FAFC),
                                    labelColor = NavyPrimary
                                ),
                                shape = RoundedCornerShape(10.dp)
                            )
                        }
                    }
                }
            }
        }

        // Session Mode
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Default Session Mode", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SessionMode.entries.forEach { mode ->
                            val selected = sessionModeId == mode.id
                            FilterChip(
                                selected = selected,
                                onClick = { sessionModeId = mode.id },
                                label = { Text(mode.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NavyPrimary,
                                    selectedLabelColor = Color.White,
                                    containerColor = Color(0xFFF8FAFC),
                                    labelColor = NavyPrimary
                                ),
                                shape = RoundedCornerShape(10.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("AI Model", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                    Spacer(Modifier.height(6.dp))
                    AppSettings.AVAILABLE_MODELS.forEach { (id, label) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { modelName = id }
                                .padding(vertical = 4.dp)
                        ) {
                            RadioButton(
                                selected = modelName == id,
                                onClick = { modelName = id }
                            )
                            Spacer(Modifier.width(4.dp))
                            Column {
                                Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(id, style = MaterialTheme.typography.labelMedium, color = MutedText)
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Language Class Options", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Include Arabic diacritics (Harakat)", fontWeight = FontWeight.Medium)
                            Text("Useful for Arabic classes", style = MaterialTheme.typography.labelMedium, color = MutedText)
                        }
                        Switch(checked = includeHarakat, onCheckedChange = { includeHarakat = it })
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Include pronunciation guide", fontWeight = FontWeight.Medium)
                            Text("For foreign words & phrases", style = MaterialTheme.typography.labelMedium, color = MutedText)
                        }
                        Switch(checked = includeTranslit, onCheckedChange = { includeTranslit = it })
                    }
                }
            }
        }

        item {
            Button(
                onClick = {
                    viewModel.saveSettings(
                        AppSettings(
                            apiKey = apiKey,
                            modelName = modelName,
                            outputLanguageCode = outputLangCode,
                            sessionModeId = sessionModeId,
                            includeHarakat = includeHarakat,
                            includeTransliteration = includeTranslit,
                            teacherName = teacherName
                        )
                    )
                    Toast.makeText(context, "Settings saved!", Toast.LENGTH_SHORT).show()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = OrangeAccent,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, tint = Color.White)
                Spacer(Modifier.width(8.dp))
                Text("Save Settings", fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}
