package com.arabinote.app.pdf

import android.content.Context
import android.content.Intent
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import com.arabinote.app.data.model.ClassNoteContent
import com.arabinote.app.data.model.ClassNoteEntity

object PdfExporter {

    /**
     * Opens Android's native Print / Save as PDF preview rendered through Chromium WebView.
     * This guarantees accurate Arabic RTL ligatures/harakat and Bengali conjunct shaping.
     */
    fun exportToPdf(
        context: Context,
        entity: ClassNoteEntity,
        content: ClassNoteContent,
        onError: (String) -> Unit = {}
    ) {
        try {
            val html = PdfHtmlGenerator.generateHtml(entity, content)
            val safeName = content.title
                .ifBlank { entity.title }
                .replace(Regex("[\\\\/:*?\"<>|]"), "_")
                .take(40)
                .ifBlank { "ArabiNote_${entity.id}" }

            val webView = WebView(context).apply {
                settings.javaScriptEnabled = false
                settings.loadsImagesAutomatically = true
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                        if (printManager == null) {
                            onError("PrintManager পাওয়া যায়নি।")
                            return
                        }
                        val adapter = createPrintDocumentAdapter(safeName)
                        val attributes = PrintAttributes.Builder()
                            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                            .setResolution(PrintAttributes.Resolution("pdf", "PDF", 300, 300))
                            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                            .build()
                        printManager.print(safeName, adapter, attributes)
                    }
                }
            }
            webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
        } catch (e: Exception) {
            onError("PDF তৈরি করতে সমস্যা হয়েছে: ${e.localizedMessage}")
        }
    }

    fun shareNoteText(context: Context, entity: ClassNoteEntity, content: ClassNoteContent) {
        val text = PdfHtmlGenerator.generatePlainText(entity, content)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, content.title.ifBlank { entity.title })
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "নোট শেয়ার করুন"))
    }
}
