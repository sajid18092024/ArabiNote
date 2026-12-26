package com.arabinote.app.pdf

import com.arabinote.app.data.model.ClassNoteContent
import com.arabinote.app.data.model.ClassNoteEntity
import com.arabinote.app.service.AudioRecorderService
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfHtmlGenerator {

    fun generateHtml(entity: ClassNoteEntity, content: ClassNoteContent): String {
        val dateStr = SimpleDateFormat("dd MMMM yyyy, hh:mm a", Locale.getDefault())
            .format(Date(entity.createdAt))
        val durationStr = if (entity.durationSeconds > 0) {
            AudioRecorderService.formatDuration(entity.durationSeconds)
        } else {
            "N/A"
        }

        val isDocRtl = containsRtl(content.summary) || containsRtl(content.title)
        val docDir = if (isDocRtl) "rtl" else "ltr"

        val keyPointsHtml = if (content.keyPoints.isNotEmpty()) {
            """
            <div class="card">
              <h2>Main Topics & Key Takeaways</h2>
              <ul class="clean-list">
                ${content.keyPoints.joinToString("\n") { "<li>${escapeHtml(it)}</li>" }}
              </ul>
            </div>
            """.trimIndent()
        } else ""

        val sectionsHtml = if (content.sections.isNotEmpty()) {
            """
            <div class="section-block">
              <h2>Detailed Notes</h2>
              ${
                content.sections.joinToString("\n") { sec ->
                    val snipRtl = if (containsRtl(sec.arabicSnippet)) "rtl" else "ltr"
                    """
                    <div class="discussion-card">
                      <h3>${escapeHtml(sec.heading)}</h3>
                      <p>${escapeHtml(sec.explanationBn).replace("\n", "<br/>")}</p>
                      ${
                        if (sec.arabicSnippet.isNotBlank()) {
                            """<div class="snippet-box" dir="$snipRtl">${escapeHtml(sec.arabicSnippet)}</div>"""
                        } else ""
                    }
                    </div>
                    """.trimIndent()
                }
            }
            </div>
            """.trimIndent()
        } else ""

        val vocabHtml = if (content.vocabulary.isNotEmpty()) {
            val rows = content.vocabulary.joinToString("\n") { v ->
                val termDir = if (containsRtl(v.arabic)) "rtl" else "ltr"
                """
                <tr>
                  <td class="term-cell" dir="$termDir">${escapeHtml(v.arabic)}</td>
                  <td>${escapeHtml(v.pronunciationBn)}</td>
                  <td>${escapeHtml(v.meaningBn)}</td>
                  <td>${escapeHtml(v.wordType)}</td>
                  <td>${escapeHtml(v.pluralOrRoot)}</td>
                </tr>
                """.trimIndent()
            }
            """
            <div class="section-block">
              <h2>Key Terms & Vocabulary</h2>
              <table class="vocab-table">
                <thead>
                  <tr>
                    <th>Term</th>
                    <th>Tag / Pronunciation</th>
                    <th>Meaning / Definition</th>
                    <th>Category</th>
                    <th>Related</th>
                  </tr>
                </thead>
                <tbody>
                  $rows
                </tbody>
              </table>
            </div>
            """.trimIndent()
        } else ""

        val grammarHtml = if (content.grammarRules.isNotEmpty()) {
            """
            <div class="section-block">
              <h2>Core Concepts & Rules</h2>
              ${
                content.grammarRules.joinToString("\n") { rule ->
                    val patDir = if (containsRtl(rule.patternArabic)) "rtl" else "ltr"
                    val exDir = if (containsRtl(rule.exampleArabic)) "rtl" else "ltr"
                    """
                    <div class="grammar-card">
                      <h3>${escapeHtml(rule.ruleTitle)}</h3>
                      <p>${escapeHtml(rule.explanationBn).replace("\n", "<br/>")}</p>
                      ${
                        if (rule.patternArabic.isNotBlank()) {
                            """<div class="pattern-box" dir="$patDir">${escapeHtml(rule.patternArabic)}</div>"""
                        } else ""
                    }
                      ${
                        if (rule.exampleArabic.isNotBlank() || rule.exampleMeaningBn.isNotBlank()) {
                            """
                            <div class="example-inline">
                              ${if (rule.exampleArabic.isNotBlank()) """<div class="example-quote" dir="$exDir">${escapeHtml(rule.exampleArabic)}</div>""" else ""}
                              ${if (rule.exampleMeaningBn.isNotBlank()) """<div class="meaning-inline">${escapeHtml(rule.exampleMeaningBn)}</div>""" else ""}
                            </div>
                            """.trimIndent()
                        } else ""
                    }
                    </div>
                    """.trimIndent()
                }
            }
            </div>
            """.trimIndent()
        } else ""

        val examplesHtml = if (content.examples.isNotEmpty()) {
            """
            <div class="section-block">
              <h2>Examples & Quotes</h2>
              ${
                content.examples.joinToString("\n") { ex ->
                    val exDir = if (containsRtl(ex.arabic)) "rtl" else "ltr"
                    """
                    <div class="example-card">
                      <div class="snippet-box" dir="$exDir">${escapeHtml(ex.arabic)}</div>
                      ${if (ex.pronunciationBn.isNotBlank()) """<div class="meta-line"><strong>Note/Pronunciation:</strong> ${escapeHtml(ex.pronunciationBn)}</div>""" else ""}
                      <div class="meta-line"><strong>Meaning:</strong> ${escapeHtml(ex.meaningBn)}</div>
                      ${if (ex.noteBn.isNotBlank()) """<div class="note-line">${escapeHtml(ex.noteBn)}</div>""" else ""}
                    </div>
                    """.trimIndent()
                }
            }
            </div>
            """.trimIndent()
        } else ""

        val boardNotesHtml = if (content.boardNotes.isNotEmpty()) {
            """
            <div class="card board-card">
              <h2>Slide / Board Notes</h2>
              <ul class="clean-list">
                ${content.boardNotes.joinToString("\n") { "<li>${escapeHtml(it)}</li>" }}
              </ul>
            </div>
            """.trimIndent()
        } else ""

        val homeworkHtml = if (content.homework.isNotEmpty()) {
            """
            <div class="card hw-card">
              <h2>Action Items / Homework</h2>
              <ul class="clean-list">
                ${content.homework.joinToString("\n") { "<li>${escapeHtml(it)}</li>" }}
              </ul>
            </div>
            """.trimIndent()
        } else ""

        val reviewHtml = if (content.quickReviewQuestions.isNotEmpty()) {
            """
            <div class="card">
              <h2>Review Questions</h2>
              <ol class="clean-list">
                ${content.quickReviewQuestions.joinToString("\n") { "<li>${escapeHtml(it)}</li>" }}
              </ol>
            </div>
            """.trimIndent()
        } else ""

        val title = content.title.ifBlank { entity.title }

        return """
        <!DOCTYPE html>
        <html dir="$docDir">
        <head>
          <meta charset="UTF-8" />
          <meta name="viewport" content="width=device-width, initial-scale=1.0" />
          <title>${escapeHtml(title)}</title>
          <link rel="preconnect" href="https://fonts.googleapis.com" />
          <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin />
          <link href="https://fonts.googleapis.com/css2?family=Amiri:wght@400;700&family=Inter:wght@400;600;700&family=Noto+Sans+Arabic:wght@400;600;700&family=Noto+Sans+Bengali:wght@400;600;700&family=Noto+Sans+Devanagari:wght@400;600;700&family=Noto+Sans+JP:wght@400;600;700&family=Noto+Sans+SC:wght@400;600;700&display=swap" rel="stylesheet" />
          <style>
            @page {
              size: A4;
              margin: 14mm;
            }
            * { box-sizing: border-box; }
            body {
              font-family: 'Inter', 'Noto Sans Bengali', 'Noto Sans Arabic', 'Noto Sans Devanagari', 'Noto Sans SC', 'Noto Sans JP', sans-serif;
              color: #0F172A;
              background: #FFFFFF;
              margin: 0;
              padding: 0;
              line-height: 1.62;
              font-size: 13px;
            }
            .header {
              background: linear-gradient(135deg, #091526 0%, #1C3A63 100%);
              color: #FFFFFF;
              padding: 20px 24px;
              border-radius: 12px;
              margin-bottom: 18px;
              border-bottom: 4px solid #F97316;
            }
            .brand {
              font-size: 11px;
              letter-spacing: 1.2px;
              text-transform: uppercase;
              color: #FDBA74;
              margin-bottom: 6px;
              font-weight: 700;
            }
            .header h1 {
              margin: 0 0 6px 0;
              font-size: 22px;
              line-height: 1.3;
            }
            .topic {
              font-size: 13px;
              color: #DCE6F2;
              margin-bottom: 10px;
            }
            .meta {
              font-size: 11px;
              color: #C2D1E5;
              display: flex;
              gap: 16px;
              flex-wrap: wrap;
            }
            h2 {
              color: #0F223D;
              font-size: 15.5px;
              border-left: 4px solid #F97316;
              padding-left: 10px;
              margin: 18px 0 10px 0;
            }
            h3 {
              color: #0F223D;
              font-size: 13.8px;
              margin: 0 0 6px 0;
            }
            .card, .discussion-card, .grammar-card, .example-card {
              background: #F8FAFC;
              border: 1px solid #E2E8F0;
              border-radius: 10px;
              padding: 12px 14px;
              margin-bottom: 12px;
              page-break-inside: avoid;
            }
            .summary-card {
              background: #EEF3F9;
              border-color: #CBD5E1;
            }
            .board-card {
              background: #F1F5F9;
              border-color: #CBD5E1;
            }
            .hw-card {
              background: #FFF7ED;
              border-color: #FED7AA;
            }
            .snippet-box {
              font-family: 'Amiri', 'Noto Sans Arabic', 'Inter', 'Noto Sans Bengali', sans-serif;
              font-size: 16px;
              line-height: 1.75;
              background: #FFFFFF;
              border: 1px solid #E2E8F0;
              border-left: 3px solid #F97316;
              border-radius: 8px;
              padding: 8px 12px;
              margin-top: 8px;
              color: #0F223D;
            }
            .snippet-box[dir="rtl"] {
              font-size: 20px;
              text-align: right;
              border-left: 1px solid #E2E8F0;
              border-right: 3px solid #F97316;
            }
            .pattern-box {
              font-family: 'Amiri', 'Noto Sans Arabic', 'Inter', monospace;
              font-size: 15px;
              background: #FFFFFF;
              border: 1px dashed #F97316;
              border-radius: 6px;
              padding: 6px 10px;
              margin: 8px 0;
              text-align: center;
              color: #0F223D;
            }
            .example-inline {
              background: #FFFFFF;
              border-radius: 8px;
              padding: 8px 10px;
              margin-top: 8px;
              border: 1px solid #E2E8F0;
            }
            .example-quote {
              font-family: 'Amiri', 'Noto Sans Arabic', 'Inter', sans-serif;
              font-size: 16px;
              color: #0F223D;
            }
            .meaning-inline, .meta-line {
              font-size: 12.5px;
              margin-top: 4px;
            }
            .note-line {
              font-size: 11.5px;
              color: #475569;
              margin-top: 4px;
            }
            .vocab-table {
              width: 100%;
              border-collapse: collapse;
              margin-top: 6px;
              page-break-inside: auto;
            }
            .vocab-table thead {
              display: table-header-group;
            }
            .vocab-table tr {
              page-break-inside: avoid;
            }
            .vocab-table th {
              background: #0F223D;
              color: #FFFFFF;
              padding: 8px 9px;
              font-size: 11.5px;
              text-align: left;
              border: 1px solid #0F223D;
            }
            .vocab-table td {
              padding: 7px 9px;
              border: 1px solid #E2E8F0;
              vertical-align: middle;
              font-size: 12px;
            }
            .vocab-table tbody tr:nth-child(even) {
              background: #F8FAFC;
            }
            .term-cell {
              font-family: 'Amiri', 'Noto Sans Arabic', 'Inter', 'Noto Sans Bengali', sans-serif;
              font-size: 14px;
              color: #0F223D;
              font-weight: 700;
            }
            .term-cell[dir="rtl"] {
              font-size: 19px;
              text-align: right;
            }
            .clean-list {
              margin: 6px 0 0 0;
              padding-left: 20px;
            }
            .clean-list li {
              margin-bottom: 5px;
            }
            .footer {
              margin-top: 22px;
              padding-top: 10px;
              border-top: 1px solid #E2E8F0;
              text-align: center;
              font-size: 10.5px;
              color: #64748B;
            }
          </style>
        </head>
        <body>
          <div class="header">
            <div class="brand">NoteForge • Smart Class &amp; Conference Notes</div>
            <h1>${escapeHtml(title)}</h1>
            ${if (content.topic.isNotBlank()) """<div class="topic">${escapeHtml(content.topic)}</div>""" else ""}
            <div class="meta">
              <span>Date: ${escapeHtml(dateStr)}</span>
              <span>Duration: ${escapeHtml(durationStr)}</span>
              <span>Terms: ${content.vocabulary.size}</span>
              <span>Concepts: ${content.grammarRules.size}</span>
            </div>
          </div>

          ${
            if (content.summary.isNotBlank()) {
                """
                <div class="card summary-card">
                  <h2>Summary</h2>
                  <p style="margin:0;">${escapeHtml(content.summary).replace("\n", "<br/>")}</p>
                </div>
                """.trimIndent()
            } else ""
        }

          $keyPointsHtml
          $sectionsHtml
          $vocabHtml
          $grammarHtml
          $examplesHtml
          $boardNotesHtml
          $homeworkHtml
          $reviewHtml

          <div class="footer">
            Generated with NoteForge • Multi-Language Class &amp; Conference PDF
          </div>
        </body>
        </html>
        """.trimIndent()
    }

    fun generatePlainText(entity: ClassNoteEntity, content: ClassNoteContent): String = buildString {
        appendLine("📘 ${content.title.ifBlank { entity.title }}")
        if (content.topic.isNotBlank()) appendLine(content.topic)
        appendLine()
        if (content.summary.isNotBlank()) {
            appendLine("Summary:")
            appendLine(content.summary)
            appendLine()
        }
        if (content.keyPoints.isNotEmpty()) {
            appendLine("Key Takeaways:")
            content.keyPoints.forEach { appendLine("• $it") }
            appendLine()
        }
        if (content.vocabulary.isNotEmpty()) {
            appendLine("Key Terms:")
            content.vocabulary.forEach {
                append("• ${it.arabic}")
                if (it.pronunciationBn.isNotBlank()) append(" (${it.pronunciationBn})")
                appendLine(" — ${it.meaningBn}")
            }
            appendLine()
        }
        if (content.grammarRules.isNotEmpty()) {
            appendLine("Core Concepts:")
            content.grammarRules.forEach {
                appendLine("▸ ${it.ruleTitle}: ${it.explanationBn}")
                if (it.exampleArabic.isNotBlank()) appendLine("   ${it.exampleArabic} — ${it.exampleMeaningBn}")
            }
            appendLine()
        }
        if (content.homework.isNotEmpty()) {
            appendLine("Action Items / Homework:")
            content.homework.forEach { appendLine("• $it") }
        }
    }

    private fun containsRtl(text: String): Boolean =
        text.any { it in '\u0600'..'\u06FF' || it in '\u0750'..'\u077F' || it in '\u0590'..'\u05FF' }

    private fun escapeHtml(input: String): String = input
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&#39;")
}
