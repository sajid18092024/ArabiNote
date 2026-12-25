package com.arabinote.app.pdf

import com.arabinote.app.data.model.ClassNoteContent
import com.arabinote.app.data.model.ClassNoteEntity
import com.arabinote.app.service.AudioRecorderService
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfHtmlGenerator {

    fun generateHtml(entity: ClassNoteEntity, content: ClassNoteContent): String {
        val dateStr = SimpleDateFormat("dd MMMM yyyy, hh:mm a", Locale("bn", "BD"))
            .format(Date(entity.createdAt))
        val durationStr = if (entity.durationSeconds > 0) {
            AudioRecorderService.formatDuration(entity.durationSeconds)
        } else {
            "N/A"
        }

        val keyPointsHtml = if (content.keyPoints.isNotEmpty()) {
            """
            <div class="card">
              <h2>মূল পয়েন্টসমূহ</h2>
              <ul class="clean-list">
                ${content.keyPoints.joinToString("\n") { "<li>${escapeHtml(it)}</li>" }}
              </ul>
            </div>
            """.trimIndent()
        } else ""

        val sectionsHtml = if (content.sections.isNotEmpty()) {
            """
            <div class="section-block">
              <h2>বিস্তারিত ক্লাস আলোচনা</h2>
              ${
                content.sections.joinToString("\n") { sec ->
                    """
                    <div class="discussion-card">
                      <h3>${escapeHtml(sec.heading)}</h3>
                      <p>${escapeHtml(sec.explanationBn).replace("\n", "<br/>")}</p>
                      ${
                        if (sec.arabicSnippet.isNotBlank()) {
                            """<div class="arabic-box" dir="rtl" lang="ar">${escapeHtml(sec.arabicSnippet)}</div>"""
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
                """
                <tr>
                  <td class="arabic-cell" dir="rtl" lang="ar">${escapeHtml(v.arabic)}</td>
                  <td>${escapeHtml(v.pronunciationBn)}</td>
                  <td>${escapeHtml(v.meaningBn)}</td>
                  <td>${escapeHtml(v.wordType)}</td>
                  <td>${escapeHtml(v.pluralOrRoot)}</td>
                </tr>
                """.trimIndent()
            }
            """
            <div class="section-block">
              <h2>ভোকাবুলারি (শব্দার্থ তালিকা)</h2>
              <table class="vocab-table">
                <thead>
                  <tr>
                    <th style="text-align:right;">আরবি শব্দ</th>
                    <th>উচ্চারণ</th>
                    <th>বাংলা অর্থ</th>
                    <th>ধরন</th>
                    <th>বহুবচন / মূল ধাতু</th>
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
              <h2>গ্রামার রুলস (নাহু-সরফ)</h2>
              ${
                content.grammarRules.joinToString("\n") { rule ->
                    """
                    <div class="grammar-card">
                      <h3>${escapeHtml(rule.ruleTitle)}</h3>
                      <p>${escapeHtml(rule.explanationBn).replace("\n", "<br/>")}</p>
                      ${
                        if (rule.patternArabic.isNotBlank()) {
                            """<div class="pattern-box" dir="rtl" lang="ar">${escapeHtml(rule.patternArabic)}</div>"""
                        } else ""
                    }
                      ${
                        if (rule.exampleArabic.isNotBlank() || rule.exampleMeaningBn.isNotBlank()) {
                            """
                            <div class="example-inline">
                              ${if (rule.exampleArabic.isNotBlank()) """<div class="arabic-inline" dir="rtl" lang="ar">${escapeHtml(rule.exampleArabic)}</div>""" else ""}
                              ${if (rule.exampleMeaningBn.isNotBlank()) """<div class="meaning-inline">অর্থ: ${escapeHtml(rule.exampleMeaningBn)}</div>""" else ""}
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
              <h2>উদাহরণ বাক্যসমূহ</h2>
              ${
                content.examples.joinToString("\n") { ex ->
                    """
                    <div class="example-card">
                      <div class="arabic-box" dir="rtl" lang="ar">${escapeHtml(ex.arabic)}</div>
                      ${if (ex.pronunciationBn.isNotBlank()) """<div class="meta-line"><strong>উচ্চারণ:</strong> ${escapeHtml(ex.pronunciationBn)}</div>""" else ""}
                      <div class="meta-line"><strong>অর্থ:</strong> ${escapeHtml(ex.meaningBn)}</div>
                      ${if (ex.noteBn.isNotBlank()) """<div class="note-line">নোট: ${escapeHtml(ex.noteBn)}</div>""" else ""}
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
              <h2>ডিজিটাল বোর্ডের নোটসমূহ</h2>
              <ul class="clean-list">
                ${content.boardNotes.joinToString("\n") { "<li>${escapeHtml(it)}</li>" }}
              </ul>
            </div>
            """.trimIndent()
        } else ""

        val homeworkHtml = if (content.homework.isNotEmpty()) {
            """
            <div class="card hw-card">
              <h2>বাড়ির কাজ / প্র্যাকটিস</h2>
              <ul class="clean-list">
                ${content.homework.joinToString("\n") { "<li>${escapeHtml(it)}</li>" }}
              </ul>
            </div>
            """.trimIndent()
        } else ""

        val reviewHtml = if (content.quickReviewQuestions.isNotEmpty()) {
            """
            <div class="card">
              <h2>রিভিশন প্রশ্নাবলি</h2>
              <ol class="clean-list">
                ${content.quickReviewQuestions.joinToString("\n") { "<li>${escapeHtml(it)}</li>" }}
              </ol>
            </div>
            """.trimIndent()
        } else ""

        val title = content.title.ifBlank { entity.title }

        return """
        <!DOCTYPE html>
        <html lang="bn">
        <head>
          <meta charset="UTF-8" />
          <meta name="viewport" content="width=device-width, initial-scale=1.0" />
          <title>${escapeHtml(title)}</title>
          <link rel="preconnect" href="https://fonts.googleapis.com" />
          <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin />
          <link href="https://fonts.googleapis.com/css2?family=Amiri:wght@400;700&family=Noto+Sans+Arabic:wght@400;600;700&family=Noto+Sans+Bengali:wght@400;600;700&display=swap" rel="stylesheet" />
          <style>
            @page {
              size: A4;
              margin: 14mm;
            }
            * { box-sizing: border-box; }
            body {
              font-family: 'Noto Sans Bengali', 'Noto Sans', sans-serif;
              color: #1A2422;
              background: #FFFFFF;
              margin: 0;
              padding: 0;
              line-height: 1.65;
              font-size: 13px;
            }
            .header {
              background: linear-gradient(135deg, #0F4C45 0%, #196B61 100%);
              color: #FAF6EE;
              padding: 20px 24px;
              border-radius: 12px;
              margin-bottom: 18px;
              border-bottom: 4px solid #C9973E;
            }
            .brand {
              font-size: 11px;
              letter-spacing: 1px;
              text-transform: uppercase;
              color: #E8CF99;
              margin-bottom: 6px;
            }
            .header h1 {
              margin: 0 0 6px 0;
              font-size: 22px;
              line-height: 1.3;
            }
            .topic {
              font-size: 13px;
              color: #E6F2EF;
              margin-bottom: 10px;
            }
            .meta {
              font-size: 11px;
              color: #D7E8E4;
              display: flex;
              gap: 16px;
              flex-wrap: wrap;
            }
            h2 {
              color: #0F4C45;
              font-size: 16px;
              border-left: 4px solid #C9973E;
              padding-left: 10px;
              margin: 18px 0 10px 0;
            }
            h3 {
              color: #144A43;
              font-size: 14px;
              margin: 0 0 6px 0;
            }
            .card, .discussion-card, .grammar-card, .example-card {
              background: #FAF8F3;
              border: 1px solid #E3DCCB;
              border-radius: 10px;
              padding: 12px 14px;
              margin-bottom: 12px;
              page-break-inside: avoid;
            }
            .summary-card {
              background: #EEF5F3;
              border-color: #BBD4CE;
            }
            .board-card {
              background: #F4F7FA;
              border-color: #CFDCE8;
            }
            .hw-card {
              background: #FDF6E9;
              border-color: #E8CFA0;
            }
            .arabic-box {
              font-family: 'Amiri', 'Noto Sans Arabic', serif;
              font-size: 20px;
              line-height: 1.9;
              background: #FFFFFF;
              border: 1px solid #DFD7C5;
              border-right: 4px solid #0F4C45;
              border-radius: 8px;
              padding: 8px 12px;
              margin-top: 8px;
              text-align: right;
              color: #0B332E;
            }
            .pattern-box {
              font-family: 'Amiri', 'Noto Sans Arabic', serif;
              font-size: 18px;
              background: #FFFFFF;
              border: 1px dashed #C9973E;
              border-radius: 6px;
              padding: 6px 10px;
              margin: 8px 0;
              text-align: center;
              color: #0F4C45;
            }
            .example-inline {
              background: #FFFFFF;
              border-radius: 8px;
              padding: 8px 10px;
              margin-top: 8px;
              border: 1px solid #E5DFD3;
            }
            .arabic-inline {
              font-family: 'Amiri', 'Noto Sans Arabic', serif;
              font-size: 19px;
              text-align: right;
              color: #0F4C45;
            }
            .meaning-inline, .meta-line {
              font-size: 12.5px;
              margin-top: 4px;
            }
            .note-line {
              font-size: 11.5px;
              color: #4E615E;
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
              background: #0F4C45;
              color: #FAF6EE;
              padding: 8px 9px;
              font-size: 12px;
              text-align: left;
              border: 1px solid #0F4C45;
            }
            .vocab-table td {
              padding: 7px 9px;
              border: 1px solid #D9D2C3;
              vertical-align: middle;
              font-size: 12px;
            }
            .vocab-table tbody tr:nth-child(even) {
              background: #FAF8F3;
            }
            .arabic-cell {
              font-family: 'Amiri', 'Noto Sans Arabic', serif;
              font-size: 19px;
              text-align: right;
              color: #0B332E;
              font-weight: 700;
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
              border-top: 1px solid #E0D8C8;
              text-align: center;
              font-size: 10.5px;
              color: #6B7B78;
            }
          </style>
        </head>
        <body>
          <div class="header">
            <div class="brand">ArabiNote • আরবি ক্লাস নোট</div>
            <h1>${escapeHtml(title)}</h1>
            ${if (content.topic.isNotBlank()) """<div class="topic">বিষয়: ${escapeHtml(content.topic)}</div>""" else ""}
            <div class="meta">
              <span>তারিখ: ${escapeHtml(dateStr)}</span>
              <span>অডিও সময়: ${escapeHtml(durationStr)}</span>
              <span>শব্দ: ${content.vocabulary.size} টি</span>
              <span>গ্রামার: ${content.grammarRules.size} টি</span>
            </div>
          </div>

          ${
            if (content.summary.isNotBlank()) {
                """
                <div class="card summary-card">
                  <h2>ক্লাসের সারসংক্ষেপ</h2>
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
            ArabiNote অ্যাপ দিয়ে তৈরি • সঠিক আরবি (RTL) ও বাংলা ফন্ট ফরম্যাট
          </div>
        </body>
        </html>
        """.trimIndent()
    }

    fun generatePlainText(entity: ClassNoteEntity, content: ClassNoteContent): String = buildString {
        appendLine("📘 ${content.title.ifBlank { entity.title }}")
        if (content.topic.isNotBlank()) appendLine("বিষয়: ${content.topic}")
        appendLine()
        if (content.summary.isNotBlank()) {
            appendLine("📝 সারসংক্ষেপ:")
            appendLine(content.summary)
            appendLine()
        }
        if (content.keyPoints.isNotEmpty()) {
            appendLine("🔑 মূল পয়েন্ট:")
            content.keyPoints.forEach { appendLine("• $it") }
            appendLine()
        }
        if (content.vocabulary.isNotEmpty()) {
            appendLine("📚 ভোকাবুলারি:")
            content.vocabulary.forEach {
                append("• ${it.arabic}")
                if (it.pronunciationBn.isNotBlank()) append(" (${it.pronunciationBn})")
                appendLine(" — ${it.meaningBn}")
            }
            appendLine()
        }
        if (content.grammarRules.isNotEmpty()) {
            appendLine("📐 গ্রামার রুলস:")
            content.grammarRules.forEach {
                appendLine("▸ ${it.ruleTitle}: ${it.explanationBn}")
                if (it.exampleArabic.isNotBlank()) appendLine("   উদাহরণ: ${it.exampleArabic} — ${it.exampleMeaningBn}")
            }
            appendLine()
        }
        if (content.examples.isNotEmpty()) {
            appendLine("💬 উদাহরণ বাক্য:")
            content.examples.forEach {
                appendLine("• ${it.arabic}")
                appendLine("  অর্থ: ${it.meaningBn}")
            }
            appendLine()
        }
        if (content.homework.isNotEmpty()) {
            appendLine("✏️ বাড়ির কাজ:")
            content.homework.forEach { appendLine("• $it") }
        }
    }

    private fun escapeHtml(input: String): String = input
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&#39;")
}
