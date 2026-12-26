package com.arabinote.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arabinote.app.data.model.NoteStatus
import com.arabinote.app.pdf.PdfExporter
import com.arabinote.app.ui.theme.MutedText
import com.arabinote.app.ui.theme.NavyDark
import com.arabinote.app.ui.theme.NavyMist
import com.arabinote.app.ui.theme.NavyPrimary
import com.arabinote.app.ui.theme.OrangeAccent
import com.arabinote.app.ui.theme.OrangeTint
import com.arabinote.app.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteDetailScreen(
    noteId: Long,
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val note by viewModel.observeNote(noteId).collectAsState(initial = null)
    val processing by viewModel.processingState.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) }

    val entity = note
    if (entity == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = NavyPrimary)
        }
        return
    }

    val content = remember(entity.noteContentJson, entity.rawMarkdown) {
        viewModel.decodeNoteContent(entity)
    }
    val tabs = listOf(
        "Overview",
        "Details",
        "Terms (${content.vocabulary.size})",
        "Concepts (${content.grammarRules.size})",
        "Examples & Slides"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            title = {
                Column {
                    Text(
                        text = content.title.ifBlank { entity.title },
                        maxLines = 1,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    if (content.topic.isNotBlank()) {
                        Text(
                            text = content.topic,
                            maxLines = 1,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFB6C6DC)
                        )
                    }
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
            },
            actions = {
                IconButton(onClick = { PdfExporter.shareNoteText(context, entity, content) }) {
                    Icon(Icons.Rounded.Share, contentDescription = "Share", tint = Color.White)
                }
                IconButton(
                    onClick = {
                        viewModel.regenerateNote(entity)
                        Toast.makeText(context, "Regenerating note...", Toast.LENGTH_SHORT).show()
                    },
                    enabled = !processing.isProcessing
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Regenerate", tint = Color.White)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = NavyDark)
        )

        // Sticky Export PDF Action Bar
        Surface(
            color = NavyMist,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (processing.isProcessing) processing.statusText
                    else "Export clean multi-language PDF",
                    style = MaterialTheme.typography.labelMedium,
                    color = NavyPrimary,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        PdfExporter.exportToPdf(context, entity, content) { err ->
                            Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OrangeAccent,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = Color.White)
                    Spacer(Modifier.width(6.dp))
                    Text("Save PDF", fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }

        if (entity.status == NoteStatus.FAILED && entity.errorMessage.isNotBlank()) {
            Surface(
                color = Color(0xFFFFEBEE),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Error: ${entity.errorMessage}",
                    color = Color(0xFFB71C1C),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = NavyPrimary,
            edgePadding = 8.dp
        ) {
            tabs.forEachIndexed { index, label ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = {
                        Text(
                            label,
                            color = if (selectedTab == index) OrangeAccent else MutedText,
                            fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    item {
                        SectionCard(title = "Summary") {
                            Text(
                                text = content.summary.ifBlank { "No summary available yet." },
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                    if (content.keyPoints.isNotEmpty()) {
                        item {
                            SectionCard(title = "Main Topics & Key Takeaways") {
                                content.keyPoints.forEach { point ->
                                    Text("• $point", modifier = Modifier.padding(vertical = 3.dp))
                                }
                            }
                        }
                    }
                    if (content.homework.isNotEmpty()) {
                        item {
                            SectionCard(title = "Action Items / Homework", containerColor = OrangeTint) {
                                content.homework.forEach { hw ->
                                    Text("• $hw", modifier = Modifier.padding(vertical = 3.dp))
                                }
                            }
                        }
                    }
                    if (content.quickReviewQuestions.isNotEmpty()) {
                        item {
                            SectionCard(title = "Review Questions") {
                                content.quickReviewQuestions.forEachIndexed { idx, q ->
                                    Text("${idx + 1}. $q", modifier = Modifier.padding(vertical = 3.dp))
                                }
                            }
                        }
                    }
                }

                1 -> {
                    if (content.sections.isEmpty()) {
                        item { EmptyTabText("No detailed sections available.") }
                    } else {
                        items(content.sections) { sec ->
                            SectionCard(title = sec.heading) {
                                Text(sec.explanationBn, style = MaterialTheme.typography.bodyLarge)
                                if (sec.arabicSnippet.isNotBlank()) {
                                    Spacer(Modifier.height(10.dp))
                                    SnippetBox(sec.arabicSnippet)
                                }
                            }
                        }
                    }
                }

                2 -> {
                    if (content.vocabulary.isEmpty()) {
                        item { EmptyTabText("No key terms extracted.") }
                    } else {
                        item {
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                            ) {
                                Column {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(NavyPrimary)
                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                    ) {
                                        Text(
                                            "Definition / Meaning",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1.2f)
                                        )
                                        Text(
                                            "Term",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.End,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    content.vocabulary.forEachIndexed { index, v ->
                                        val isRtlTerm = containsRtl(v.arabic)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(if (index % 2 == 0) Color.White else Color(0xFFF8FAFC))
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1.2f)) {
                                                Text(v.meaningBn, fontWeight = FontWeight.SemiBold)
                                                if (v.pronunciationBn.isNotBlank()) {
                                                    Text(
                                                        v.pronunciationBn,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = MutedText
                                                    )
                                                }
                                                val meta = listOfNotNull(
                                                    v.wordType.takeIf { it.isNotBlank() },
                                                    v.pluralOrRoot.takeIf { it.isNotBlank() }
                                                ).joinToString(" • ")
                                                if (meta.isNotBlank()) {
                                                    Text(
                                                        meta,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = OrangeAccent
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            CompositionLocalProvider(
                                                LocalLayoutDirection provides if (isRtlTerm) LayoutDirection.Rtl else LayoutDirection.Ltr
                                            ) {
                                                Text(
                                                    text = v.arabic,
                                                    fontSize = if (isRtlTerm) 20.sp else 15.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = NavyPrimary,
                                                    textAlign = TextAlign.End,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                        if (index < content.vocabulary.lastIndex) {
                                            HorizontalDivider(color = Color(0xFFE2E8F0))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> {
                    if (content.grammarRules.isEmpty()) {
                        item { EmptyTabText("No concepts or rules extracted.") }
                    } else {
                        items(content.grammarRules) { rule ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = OrangeTint
                                        ) {
                                            Text(
                                                "Concept",
                                                color = OrangeAccent,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            rule.ruleTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = NavyPrimary
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(rule.explanationBn, style = MaterialTheme.typography.bodyLarge)
                                    if (rule.patternArabic.isNotBlank()) {
                                        Spacer(Modifier.height(8.dp))
                                        SnippetBox(rule.patternArabic, borderAccent = OrangeAccent)
                                    }
                                    if (rule.exampleArabic.isNotBlank() || rule.exampleMeaningBn.isNotBlank()) {
                                        Spacer(Modifier.height(8.dp))
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = Color(0xFFF8FAFC),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                if (rule.exampleArabic.isNotBlank()) {
                                                    val isRtl = containsRtl(rule.exampleArabic)
                                                    CompositionLocalProvider(
                                                        LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                                                    ) {
                                                        Text(
                                                            rule.exampleArabic,
                                                            fontSize = if (isRtl) 19.sp else 14.5.sp,
                                                            color = NavyDark,
                                                            modifier = Modifier.fillMaxWidth()
                                                        )
                                                    }
                                                }
                                                if (rule.exampleMeaningBn.isNotBlank()) {
                                                    Spacer(Modifier.height(4.dp))
                                                    Text(
                                                        rule.exampleMeaningBn,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = MutedText
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                4 -> {
                    if (content.examples.isNotEmpty()) {
                        items(content.examples) { ex ->
                            SectionCard(title = "Example / Quote") {
                                SnippetBox(ex.arabic)
                                if (ex.pronunciationBn.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(ex.pronunciationBn, style = MaterialTheme.typography.labelMedium, color = MutedText)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(ex.meaningBn, fontWeight = FontWeight.SemiBold)
                                if (ex.noteBn.isNotBlank()) {
                                    Spacer(Modifier.height(3.dp))
                                    Text(ex.noteBn, style = MaterialTheme.typography.bodyMedium, color = MutedText)
                                }
                            }
                        }
                    }
                    if (content.boardNotes.isNotEmpty()) {
                        item {
                            SectionCard(title = "Slide / Board Notes", containerColor = NavyMist) {
                                content.boardNotes.forEach { b ->
                                    Text("• $b", modifier = Modifier.padding(vertical = 3.dp))
                                }
                            }
                        }
                    }
                    if (content.examples.isEmpty() && content.boardNotes.isEmpty()) {
                        item { EmptyTabText("No examples or slide notes available.") }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = NavyPrimary
            )
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun SnippetBox(text: String, borderAccent: Color = NavyPrimary) {
    val isRtl = containsRtl(text)
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFFF8FAFC),
        border = BorderStroke(1.dp, borderAccent.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        CompositionLocalProvider(
            LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
        ) {
            Text(
                text = text,
                fontSize = if (isRtl) 20.sp else 14.5.sp,
                lineHeight = if (isRtl) 32.sp else 21.sp,
                color = NavyDark,
                textAlign = if (isRtl) TextAlign.Right else TextAlign.Start,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
            )
        }
    }
}

private fun containsRtl(text: String): Boolean =
    text.any { it in '\u0600'..'\u06FF' || it in '\u0750'..'\u077F' || it in '\u0590'..'\u05FF' }

@Composable
private fun EmptyTabText(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = MutedText)
    }
}
