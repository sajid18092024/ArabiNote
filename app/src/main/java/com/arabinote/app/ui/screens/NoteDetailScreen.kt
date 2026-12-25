package com.arabinote.app.ui.screens

import android.widget.Toast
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
import com.arabinote.app.ui.theme.EmeraldContainer
import com.arabinote.app.ui.theme.EmeraldDark
import com.arabinote.app.ui.theme.EmeraldPrimary
import com.arabinote.app.ui.theme.GoldAccent
import com.arabinote.app.ui.theme.GoldContainer
import com.arabinote.app.ui.theme.MutedText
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
            CircularProgressIndicator(color = EmeraldPrimary)
        }
        return
    }

    val content = remember(entity.noteContentJson, entity.rawMarkdown) {
        viewModel.decodeNoteContent(entity)
    }
    val tabs = listOf(
        "সারসংক্ষেপ",
        "বিস্তারিত",
        "ভোকাবুলারি (${content.vocabulary.size})",
        "গ্রামার (${content.grammarRules.size})",
        "উদাহরণ ও বোর্ড"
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
                            color = Color(0xFFD7EBE7)
                        )
                    }
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "ফিরে যান",
                        tint = Color.White
                    )
                }
            },
            actions = {
                IconButton(onClick = { PdfExporter.shareNoteText(context, entity, content) }) {
                    Icon(Icons.Rounded.Share, contentDescription = "শেয়ার", tint = Color.White)
                }
                IconButton(
                    onClick = {
                        viewModel.regenerateNote(entity)
                        Toast.makeText(context, "আবার নোট তৈরি শুরু হয়েছে...", Toast.LENGTH_SHORT).show()
                    },
                    enabled = !processing.isProcessing
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "আবার তৈরি", tint = Color.White)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = EmeraldPrimary)
        )

        // Sticky Export PDF Action Bar
        Surface(
            color = EmeraldContainer,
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
                    else "আরবি RTL ও বাংলা ফন্টসহ PDF সেভ করুন",
                    style = MaterialTheme.typography.labelMedium,
                    color = EmeraldDark,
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
                        containerColor = EmeraldPrimary,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = Color.White)
                    Spacer(Modifier.width(6.dp))
                    Text("PDF সেভ", fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }

        if (entity.status == NoteStatus.FAILED && entity.errorMessage.isNotBlank()) {
            Surface(
                color = Color(0xFFFFEBEE),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "ত্রুটি: ${entity.errorMessage}",
                    color = Color(0xFFB71C1C),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = EmeraldPrimary,
            edgePadding = 8.dp
        ) {
            tabs.forEachIndexed { index, label ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = {
                        Text(
                            label,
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
                        SectionCard(title = "ক্লাসের সারসংক্ষেপ") {
                            Text(
                                text = content.summary.ifBlank { "কোনো সারসংক্ষেপ পাওয়া যায়নি।" },
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                    if (content.keyPoints.isNotEmpty()) {
                        item {
                            SectionCard(title = "মূল পয়েন্টসমূহ") {
                                content.keyPoints.forEach { point ->
                                    Text("• $point", modifier = Modifier.padding(vertical = 3.dp))
                                }
                            }
                        }
                    }
                    if (content.homework.isNotEmpty()) {
                        item {
                            SectionCard(title = "বাড়ির কাজ / প্র্যাকটিস", containerColor = GoldContainer) {
                                content.homework.forEach { hw ->
                                    Text("• $hw", modifier = Modifier.padding(vertical = 3.dp))
                                }
                            }
                        }
                    }
                    if (content.quickReviewQuestions.isNotEmpty()) {
                        item {
                            SectionCard(title = "নিজেকে যাচাই করার প্রশ্ন") {
                                content.quickReviewQuestions.forEachIndexed { idx, q ->
                                    Text("${idx + 1}. $q", modifier = Modifier.padding(vertical = 3.dp))
                                }
                            }
                        }
                    }
                }

                1 -> {
                    if (content.sections.isEmpty()) {
                        item { EmptyTabText("বিস্তারিত সেকশন পাওয়া যায়নি।") }
                    } else {
                        items(content.sections) { sec ->
                            SectionCard(title = sec.heading) {
                                Text(sec.explanationBn, style = MaterialTheme.typography.bodyLarge)
                                if (sec.arabicSnippet.isNotBlank()) {
                                    Spacer(Modifier.height(10.dp))
                                    ArabicBox(sec.arabicSnippet)
                                }
                            }
                        }
                    }
                }

                2 -> {
                    if (content.vocabulary.isEmpty()) {
                        item { EmptyTabText("ভোকাবুলারি তালিকা খালি।") }
                    } else {
                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(EmeraldPrimary)
                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                    ) {
                                        Text(
                                            "বাংলা অর্থ ও তথ্য",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1.2f)
                                        )
                                        Text(
                                            "আরবি শব্দ",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.End,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    content.vocabulary.forEachIndexed { index, v ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(
                                                    if (index % 2 == 0) Color.White else Color(0xFFFAF8F3)
                                                )
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1.2f)) {
                                                Text(v.meaningBn, fontWeight = FontWeight.SemiBold)
                                                if (v.pronunciationBn.isNotBlank()) {
                                                    Text(
                                                        "উচ্চারণ: ${v.pronunciationBn}",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = MutedText
                                                    )
                                                }
                                                val meta = listOfNotNull(
                                                    v.wordType.takeIf { it.isNotBlank() },
                                                    v.pluralOrRoot.takeIf { it.isNotBlank() }?.let { "বহুবচন/ধাতু: $it" }
                                                ).joinToString(" • ")
                                                if (meta.isNotBlank()) {
                                                    Text(
                                                        meta,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = EmeraldPrimary
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                                Text(
                                                    text = v.arabic,
                                                    fontSize = 22.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = EmeraldDark,
                                                    textAlign = TextAlign.Right,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                        if (index < content.vocabulary.lastIndex) {
                                            HorizontalDivider(color = Color(0xFFE7DFD0))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> {
                    if (content.grammarRules.isEmpty()) {
                        item { EmptyTabText("গ্রামার রুলস পাওয়া যায়নি।") }
                    } else {
                        items(content.grammarRules) { rule ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = GoldContainer
                                        ) {
                                            Text(
                                                "গ্রামার",
                                                color = Color(0xFF6B4C12),
                                                style = MaterialTheme.typography.labelMedium,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            rule.ruleTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = EmeraldPrimary
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(rule.explanationBn, style = MaterialTheme.typography.bodyLarge)
                                    if (rule.patternArabic.isNotBlank()) {
                                        Spacer(Modifier.height(8.dp))
                                        ArabicBox(rule.patternArabic, borderAccent = GoldAccent)
                                    }
                                    if (rule.exampleArabic.isNotBlank() || rule.exampleMeaningBn.isNotBlank()) {
                                        Spacer(Modifier.height(8.dp))
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = Color(0xFFF6F2E9),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                if (rule.exampleArabic.isNotBlank()) {
                                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                                        Text(
                                                            rule.exampleArabic,
                                                            fontSize = 20.sp,
                                                            color = EmeraldDark,
                                                            modifier = Modifier.fillMaxWidth()
                                                        )
                                                    }
                                                }
                                                if (rule.exampleMeaningBn.isNotBlank()) {
                                                    Spacer(Modifier.height(4.dp))
                                                    Text(
                                                        "অর্থ: ${rule.exampleMeaningBn}",
                                                        style = MaterialTheme.typography.bodyMedium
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
                            SectionCard(title = "উদাহরণ বাক্য") {
                                ArabicBox(ex.arabic)
                                if (ex.pronunciationBn.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        "উচ্চারণ: ${ex.pronunciationBn}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MutedText
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text("অর্থ: ${ex.meaningBn}", fontWeight = FontWeight.SemiBold)
                                if (ex.noteBn.isNotBlank()) {
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        "নোট: ${ex.noteBn}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MutedText
                                    )
                                }
                            }
                        }
                    }
                    if (content.boardNotes.isNotEmpty()) {
                        item {
                            SectionCard(title = "ডিজিটাল বোর্ডের নোট", containerColor = Color(0xFFF2F6FA)) {
                                content.boardNotes.forEach { b ->
                                    Text("• $b", modifier = Modifier.padding(vertical = 3.dp))
                                }
                            }
                        }
                    }
                    if (content.examples.isEmpty() && content.boardNotes.isEmpty()) {
                        item { EmptyTabText("কোনো উদাহরণ বা বোর্ডের নোট পাওয়া যায়নি।") }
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
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = EmeraldPrimary
            )
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun ArabicBox(text: String, borderAccent: Color = EmeraldPrimary) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFFFAF8F3),
        border = androidx.compose.foundation.BorderStroke(1.dp, borderAccent.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Text(
                text = text,
                fontSize = 21.sp,
                lineHeight = 34.sp,
                color = EmeraldDark,
                textAlign = TextAlign.Right,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
            )
        }
    }
}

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
