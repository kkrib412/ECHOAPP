package com.example.ui.screens

import android.content.ContentValues
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.data.local.FamilyTreeRelative
import com.example.data.local.LifeEvent
import com.example.data.local.Story
import com.example.data.local.VaultMember
import java.io.OutputStream

object PdfExporter {

    fun compileKeepsakeBookPdf(
        context: Context,
        relative: FamilyTreeRelative,
        stories: List<Story>,
        lifeEvents: List<LifeEvent>,
        members: List<VaultMember>
    ): String? {
        val pdfDocument = PdfDocument()

        val pageWidth = 612
        val pageHeight = 792
        val margin = 54

        // 1. Gather all events chronologically
        val timelineEvents = mutableListOf<TimelineEventByYear>()
        
        relative.birthYear?.let {
            timelineEvents.add(TimelineEventByYear.Birth(relative))
        }
        
        lifeEvents.filter { it.relativeId == relative.id }.forEach {
            timelineEvents.add(TimelineEventByYear.CustomLifeEvent(it))
        }
        
        stories.filter { story ->
            story.title.contains(relative.firstName, ignoreCase = true) ||
            story.description.contains(relative.firstName, ignoreCase = true) ||
            story.transcriptText?.contains(relative.firstName, ignoreCase = true) == true ||
            story.peopleMentioned?.contains(relative.firstName, ignoreCase = true) == true
        }.forEach {
            timelineEvents.add(TimelineEventByYear.StoryMemory(it))
        }
        
        relative.deathYear?.let {
            timelineEvents.add(TimelineEventByYear.Death(relative))
        }
        
        timelineEvents.sortBy { it.year }

        // Setup custom paints
        val textPaint = TextPaint().apply {
            color = Color.parseColor("#2C1810") // NearBlackWarm
            textSize = 10.5f
            isAntiAlias = true
        }
        val italicPaint = TextPaint().apply {
            color = Color.parseColor("#7D6147") // MediumWarmBrown
            textSize = 9.5f
            isAntiAlias = true
            textSkewX = -0.15f
        }
        val timelineYPaint = Paint().apply {
            color = Color.parseColor("#8B5E3C") // WalnutBrown
            strokeWidth = 2.5f
            style = Paint.Style.STROKE
            isAntiAlias = true
        }
        val pillBgPaint = Paint().apply {
            color = Color.parseColor("#E8D5B0") // AgedParchment faded
            alpha = 30
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        val headerPaint = TextPaint().apply {
            color = Color.parseColor("#8B5E3C") // WalnutBrown
            textSize = 20f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val subheaderPaint = TextPaint().apply {
            color = Color.parseColor("#8B5E3C") // WalnutBrown
            textSize = 13f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val smallBoldPaint = TextPaint().apply {
            color = Color.parseColor("#2C1810") // NearBlackWarm
            textSize = 10f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val dividerPaint = Paint().apply {
            color = Color.parseColor("#D4C19B") // SoftParchment
            strokeWidth = 1f
            style = Paint.Style.STROKE
            isAntiAlias = true
        }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#E8D5B0") // AgedParchment
            strokeWidth = 2f
            style = Paint.Style.STROKE
            isAntiAlias = true
        }

        var pageNumber = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        var page = pdfDocument.startPage(pageInfo)
        var canvas = page.canvas
        var currentY = margin.toFloat()

        fun drawPageDecorations(c: Canvas, num: Int) {
            // Draw clean framing lines to give a beautiful parchment layout
            c.drawRect(
                margin.toFloat() - 10,
                margin.toFloat() - 10,
                pageWidth - margin.toFloat() + 10,
                pageHeight - margin.toFloat() + 10,
                dividerPaint
            )
            c.drawRect(
                margin.toFloat() - 14,
                margin.toFloat() - 14,
                pageWidth - margin.toFloat() + 14,
                pageHeight - margin.toFloat() + 14,
                borderPaint
            )

            // Header (pages 2+)
            if (num > 1) {
                c.drawText("A Family Archives Keepsake Book", margin.toFloat(), margin.toFloat() - 20, italicPaint)
                c.drawLine(
                    margin.toFloat(),
                    margin.toFloat() - 14,
                    pageWidth - margin.toFloat(),
                    margin.toFloat() - 14,
                    dividerPaint
                )
            }

            // Footer
            val footerL = "The Chronicle of ${relative.firstName} ${relative.lastName}"
            val footerR = "Page $num"
            c.drawText(footerL, margin.toFloat(), pageHeight - margin.toFloat() + 24, italicPaint)
            val rWidth = italicPaint.measureText(footerR)
            c.drawText(footerR, pageWidth - margin.toFloat() - rWidth, pageHeight - margin.toFloat() + 24, italicPaint)
            c.drawLine(
                margin.toFloat(),
                pageHeight - margin.toFloat() + 14,
                pageWidth - margin.toFloat(),
                pageHeight - margin.toFloat() + 14,
                dividerPaint
            )
        }

        fun checkPageOverflow(requiredHeight: Float): Canvas {
            if (currentY + requiredHeight > pageHeight - margin - 20) {
                pdfDocument.finishPage(page)
                pageNumber++
                pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                page = pdfDocument.startPage(pageInfo)
                canvas = page.canvas
                drawPageDecorations(canvas, pageNumber)
                currentY = margin.toFloat() + 12f
            }
            return canvas
        }

        fun drawLayout(c: Canvas, text: String, paint: TextPaint, width: Int, x: Float, y: Float): Float {
            val layout = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(0f, 1.15f)
                    .setIncludePad(false)
                    .build()
            } else {
                @Suppress("DEPRECATION")
                StaticLayout(text, paint, width, Layout.Alignment.ALIGN_NORMAL, 1.15f, 0f, false)
            }
            
            c.save()
            c.translate(x, y)
            layout.draw(c)
            c.restore()
            return layout.height.toFloat()
        }

        // Draw Cover Page decorations initially
        drawPageDecorations(canvas, pageNumber)

        // Title Block
        currentY += 24f
        canvas.drawText("FAMILY KEEP-SENSE CHRONICLE", margin.toFloat(), currentY, italicPaint)
        
        currentY += 30f
        canvas.drawText("${relative.firstName.uppercase()} ${relative.lastName.uppercase()}", margin.toFloat(), currentY, headerPaint)
        
        currentY += 16f
        canvas.drawText("RELATIONSHIP: ${relative.relationship.uppercase()} • VAULT ARCHIVE TRANSCRIPTS", margin.toFloat(), currentY, italicPaint)
        
        currentY += 12f
        canvas.drawLine(margin.toFloat(), currentY, pageWidth - margin.toFloat(), currentY, borderPaint)
        
        currentY += 24f

        // Lifespan display
        val bYear = relative.birthYear?.toString() ?: "N/A"
        val dYear = relative.deathYear?.toString() ?: "Living / Active"
        canvas.drawText("LIFESPAN: $bYear — $dYear", margin.toFloat(), currentY, subheaderPaint)
        
        currentY += 28f

        // Biography Text
        canvas = checkPageOverflow(26f)
        canvas.drawText("BIOGRAPHICAL SKETCH", margin.toFloat(), currentY, subheaderPaint)
        currentY += 6f
        canvas.drawLine(margin.toFloat(), currentY, margin.toFloat() + 130f, currentY, dividerPaint)
        currentY += 16f

        val bioText = relative.biography ?: "No custom biographical records have been curated yet. This family archive book compiles oral spoken transcriptions, timeline records, and contributed artifacts under secured lineage keys."
        val printableWidth = pageWidth - margin * 2
        val bioHeight = drawLayout(canvas, bioText, textPaint, printableWidth, margin.toFloat(), currentY)
        currentY += bioHeight + 32f

        // Lineage Detail Section
        val lineageHeight = 85f
        canvas = checkPageOverflow(lineageHeight)
        canvas.drawText("SECURED LINEAGE SUMMARY", margin.toFloat(), currentY, subheaderPaint)
        currentY += 6f
        canvas.drawLine(margin.toFloat(), currentY, margin.toFloat() + 150f, currentY, dividerPaint)
        currentY += 16f

        val bioDetails = listOf(
            "Full Legal Name: ${relative.firstName} ${relative.lastName}",
            "Ancestry Relationship: ${relative.relationship}",
            "Vault ID Reference: ${stories.firstOrNull()?.vaultId ?: "PRIVATE_HEIRLOOM_VAULT"}"
        )

        bioDetails.forEach { detail ->
            canvas.drawText("• $detail", margin.toFloat() + 12f, currentY, textPaint)
            currentY += 16f
        }

        currentY += 20f

        // Timeline Chronicles Title
        canvas = checkPageOverflow(40f)
        canvas.drawText("CHRONOLOGICAL JOURNEY & LIFE ARTIFACTS", margin.toFloat(), currentY, subheaderPaint)
        currentY += 6f
        canvas.drawLine(margin.toFloat(), currentY, pageWidth - margin.toFloat(), currentY, borderPaint)
        currentY += 22f

        // Chronological events loop
        if (timelineEvents.isEmpty()) {
            canvas.drawText("No chronological milestones recorded yet on the digital ledger.", margin.toFloat() + 10f, currentY, italicPaint)
        } else {
            timelineEvents.forEach { event ->
                // Calculate size needed for event
                var requiredSize = 25f
                val eventDetail: Triple<String, String, String?> = when (event) {
                    is TimelineEventByYear.Birth -> {
                        Triple("Birth Year", "Record of the physical birth of ${event.relative.firstName} ${event.relative.lastName} in $bYear.", null)
                    }
                    is TimelineEventByYear.Death -> {
                        Triple("Departure Year", "Record of the peaceful transition / departure in $dYear.", null)
                    }
                    is TimelineEventByYear.CustomLifeEvent -> {
                        val le = event.lifeEvent
                        val placeStr = if (!le.place.isNullOrEmpty()) " at ${le.place}" else ""
                        Triple(le.title, (le.description ?: "Family milestone record documented$placeStr."), le.photoUrl)
                    }
                    is TimelineEventByYear.StoryMemory -> {
                        val s = event.story
                        val durationSec = s.duration / 1000
                        val author = members.find { it.userId == s.storytellerId }?.displayName ?: "Spoken Voice Broadcaster"
                        val contentStr = s.transcriptText ?: s.description
                        Triple(s.title, "$contentStr (Narrated spoken memoir by: $author, duration: ${durationSec / 60}m ${durationSec % 60}s)", null)
                    }
                }

                // Measure content size
                val detailWidth = printableWidth - 54
                // Estimate height of detail text
                val tempLayout = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    StaticLayout.Builder.obtain(eventDetail.second, 0, eventDetail.second.length, textPaint, detailWidth)
                        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                        .build()
                } else {
                    @Suppress("DEPRECATION")
                    StaticLayout(eventDetail.second, textPaint, detailWidth, Layout.Alignment.ALIGN_NORMAL, 1.15f, 0f, false)
                }

                requiredSize += tempLayout.height.toFloat() + 14f
                if (eventDetail.third != null) {
                    requiredSize += 16f // Extra room for photo contribution badge
                }

                canvas = checkPageOverflow(requiredSize)

                // Draw Timeline Bullet Line
                canvas.drawLine(margin.toFloat() + 15, currentY - 10f, margin.toFloat() + 15, currentY + requiredSize - 10f, timelineYPaint)
                canvas.drawCircle(margin.toFloat() + 15, currentY + 6f, 4.5f, pillBgPaint)

                // Draw Year Indicator Pill
                canvas.drawRect(margin.toFloat() + 30f, currentY - 5f, margin.toFloat() + 75f, currentY + 12f, pillBgPaint)
                canvas.drawText(event.year.toString(), margin.toFloat() + 38f, currentY + 7f, smallBoldPaint)

                // Title
                canvas.drawText(eventDetail.first, margin.toFloat() + 85f, currentY + 8f, smallBoldPaint)
                currentY += 16f

                // Context & description Details text
                val textH = drawLayout(canvas, eventDetail.second, textPaint, detailWidth, margin.toFloat() + 85f, currentY)
                currentY += textH

                // If event had compiled photo attached
                if (eventDetail.third != null) {
                    currentY += 4f
                    canvas.drawText("📷 Attached Historic Heirloom Photo Documented in System archives", margin.toFloat() + 85f, currentY, italicPaint)
                    currentY += 12f
                }

                currentY += 14f
            }
        }

        // Finish the final page
        pdfDocument.finishPage(page)

        // Save PDF to Downloads using MediaStore
        try {
            val fileName = "Family_Keepsake_Book_${relative.firstName}_${relative.lastName}_${System.currentTimeMillis()}.pdf"
            val resolver = context.contentResolver
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/FamilyArchives")
                }
            }

            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
            if (uri != null) {
                val outputStream: OutputStream? = resolver.openOutputStream(uri)
                if (outputStream != null) {
                    pdfDocument.writeTo(outputStream)
                    outputStream.close()
                    pdfDocument.close()
                    return fileName
                }
            }
            
            pdfDocument.close()
            return null
        } catch (e: Exception) {
            e.printStackTrace()
            pdfDocument.close()
            return null
        }
    }
}
