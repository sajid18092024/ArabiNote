package com.arabinote.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.arabinote.app.data.prefs.AppSettings
import com.arabinote.app.ui.theme.EmeraldPrimary
import com.arabinote.app.ui.theme.GoldContainer
import com.arabinote.app.ui.theme.MutedText
import com.arabinote.app.ui.viewmodel.MainViewModel

@Composable
fun SettingsScreen(viewModel: MainViewModel) {
    val context = LocalContext.current
    val savedSettings by viewModel.settings.collectAsState()

    var apiKey by remember { mutableStateOf(savedSettings.apiKey) }
    var modelName by remember { mutableStateOf(savedSettings.modelName) }
    var includeHarakat by remember { mutableStateOf(savedSettings.includeHarakat) }
    var includeTranslit by remember { mutableStateOf(savedSettings.includeTransliteration) }
    var teacherName by remember { mutableStateOf(savedSettings.teacherName) }
    var showKey by remember { mutableStateOf(false) }

    LaunchedEffect(savedSettings) {
        apiKey = savedSettings.apiKey
        modelName = savedSettings.modelName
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
                color = EmeraldPrimary
            )
            Text(
                text = "Google AI Studio ফ্রি Gemini API Key ও নোট সেটিংস",
                style = MaterialTheme.typography.bodyMedium,
                color = MutedText
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = GoldContainer)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        "ফ্রি API Key নেওয়ার নিয়ম:",
                        fontWeight = FontWeight.Bold,
                        color = EmeraldPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "১. নিচের বাটনে চাপ দিয়ে Google AI Studio ওপেন করুন।\n২. আপনার Gmail দিয়ে লগইন করে “Get API Key” → “Create API key” ক্লিক করুন।\n৩. Key টি কপি করে নিচে পেস্ট করে Save করুন।",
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
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Google AI Studio খুলুন")
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        "Gemini API Key",
                        style = MaterialTheme.typography.titleMedium,
                        color = EmeraldPrimary
                    )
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
                                    contentDescription = "দেখান/লুকান"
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
                        label = { Text("শিক্ষক / কোর্সের নাম (ঐচ্ছিক)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        "AI মডেল নির্বাচন করুন",
                        style = MaterialTheme.typography.titleMedium,
                        color = EmeraldPrimary
                    )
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
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        "নোট ফরম্যাট পছন্দ",
                        style = MaterialTheme.typography.titleMedium,
                        color = EmeraldPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("আরবিতে হরকত যুক্ত করুন", fontWeight = FontWeight.Medium)
                            Text("জবর, জের, পেশ, সুকুন ও তাশদীদসহ", style = MaterialTheme.typography.labelMedium, color = MutedText)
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
                            Text("বাংলা উচ্চারণ দিন", fontWeight = FontWeight.Medium)
                            Text("প্রতিটি আরবি শব্দের সহজ বাংলা উচ্চারণ", style = MaterialTheme.typography.labelMedium, color = MutedText)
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
                            includeHarakat = includeHarakat,
                            includeTransliteration = includeTranslit,
                            teacherName = teacherName
                        )
                    )
                    Toast.makeText(context, "সেটিংস সেভ করা হয়েছে!", Toast.LENGTH_SHORT).show()
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Save করুন", fontWeight = FontWeight.Bold)
            }
        }
    }
}
