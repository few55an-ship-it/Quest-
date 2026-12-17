package com.example.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.ExamPaper
import java.io.ByteArrayOutputStream

object PdfExamExporter {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val OUTER_MARGIN = 22f
    private const val INNER_MARGIN = 27f
    private const val CONTENT_LEFT = 38f
    private const val CONTENT_RIGHT = 557f
    private const val CONTENT_TOP = 38f
    private const val CONTENT_BOTTOM = 804f
    private const val CONTENT_WIDTH = (CONTENT_RIGHT - CONTENT_LEFT).toInt()

    fun generatePdfBytes(context: Context, paper: ExamPaper): ByteArray {
        val amiriBase = ResourcesCompat.getFont(context, R.font.amiri) ?: Typeface.DEFAULT
        val amiriBold = Typeface.create(amiriBase, Typeface.BOLD)
        val cairoBase = ResourcesCompat.getFont(context, R.font.cairo) ?: Typeface.DEFAULT
        val cairoBold = Typeface.create(cairoBase, Typeface.BOLD)

        val emerald = Color.parseColor("#143F2C")
        val gold = Color.parseColor("#8C661A")
        val ink = Color.parseColor("#151715")
        val muted = Color.parseColor("#444842")
        val teal = Color.parseColor("#295A60")
        val headerBg = Color.parseColor("#F4F1E8")

        val borderOuterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = emerald
            style = Paint.Style.STROKE
            strokeWidth = 2.0f
        }
        val borderInnerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = gold
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = emerald
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }
        val subtleDividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#C5C8BE")
            style = Paint.Style.STROKE
            strokeWidth = 0.7f
        }
        val fillNotePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = headerBg
            style = Paint.Style.FILL
        }

        val headerBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = amiriBold
            textSize = 10.5f
            color = emerald
        }
        val headerNormalPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = amiriBase
            textSize = 9.5f
            color = ink
        }
        val notePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = cairoBold
            textSize = 9.5f
            color = emerald
        }
        val questionTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = amiriBold
            textSize = 12f
            color = emerald
        }
        val branchTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = amiriBold
            textSize = 11f
            color = ink
        }
        val itemPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = amiriBase
            textSize = 10.8f
            color = ink
        }
        val marksInlinePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = cairoBold
            textSize = 9.5f
            color = gold
        }
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = amiriBold
            textSize = 11.5f
            color = emerald
        }
        val signaturePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = cairoBold
            textSize = 9.5f
            color = muted
        }
        val pageNumPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = cairoBase
            textSize = 8f
            color = muted
        }

        val pdf = PdfDocument()
        try {
            var pageNumber = 1
            var currentPage = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            var canvas = currentPage.canvas
            drawPageFrame(canvas, borderOuterPaint, borderInnerPaint, pageNumber, pageNumPaint)

            var y = CONTENT_TOP

            // 1. Official 3-Column Header (الكليشة الرسمية)
            val colWidth = CONTENT_WIDTH / 3
            val rightColText = listOf(
                paper.countryHeader,
                paper.ministryHeader,
                paper.directorateHeader,
                paper.schoolHeader,
            ).filter { it.isNotBlank() }.joinToString("\n")

            val centerColText = "${paper.examTitle}\n${paper.subjectLabel}"

            val leftColText = listOf(
                paper.gradeAndSection,
                "التاريخ: ${paper.examDate}",
                "الوقت: ${paper.examTime}",
            ).joinToString("\n")

            val rightLayout = buildLayout(rightColText, headerBoldPaint, colWidth - 10, Layout.Alignment.ALIGN_NORMAL, isRtl = true)
            val centerLayout = buildLayout(centerColText, headerBoldPaint, colWidth - 10, Layout.Alignment.ALIGN_CENTER, isRtl = true)
            val leftLayout = buildLayout(leftColText, headerNormalPaint, colWidth - 10, Layout.Alignment.ALIGN_OPPOSITE, isRtl = true)

            val headerHeight = maxOf(rightLayout.height, centerLayout.height, leftLayout.height) + 14f
            canvas.drawLine(CONTENT_LEFT, y, CONTENT_RIGHT, y, dividerPaint)

            val rightX = CONTENT_RIGHT - colWidth + 5f
            val centerX = CONTENT_LEFT + colWidth + 5f
            val leftX = CONTENT_LEFT + 5f

            drawLayoutAt(canvas, rightLayout, rightX, y + 6f)
            drawLayoutAt(canvas, centerLayout, centerX, y + 6f)
            drawLayoutAt(canvas, leftLayout, leftX, y + 6f)

            canvas.drawLine(CONTENT_LEFT + colWidth, y + 4f, CONTENT_LEFT + colWidth, y + headerHeight - 4f, subtleDividerPaint)
            canvas.drawLine(CONTENT_RIGHT - colWidth, y + 4f, CONTENT_RIGHT - colWidth, y + headerHeight - 4f, subtleDividerPaint)
            y += headerHeight
            canvas.drawLine(CONTENT_LEFT, y, CONTENT_RIGHT, y, dividerPaint)
            y += 8f

            // 2. General Note Box
            val noteLayout = buildLayout(paper.generalNote, notePaint, CONTENT_WIDTH - 16, Layout.Alignment.ALIGN_CENTER, isRtl = true)
            val noteBoxHeight = noteLayout.height + 12f
            canvas.drawRoundRect(
                RectF(CONTENT_LEFT, y, CONTENT_RIGHT, y + noteBoxHeight),
                4f,
                4f,
                fillNotePaint,
            )
            drawLayoutAt(canvas, noteLayout, CONTENT_LEFT + 8f, y + 6f)
            y += noteBoxHeight + 12f

            fun ensureSpace(neededHeight: Float) {
                if (y + neededHeight > CONTENT_BOTTOM - 22f) {
                    pdf.finishPage(currentPage)
                    pageNumber += 1
                    currentPage = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                    canvas = currentPage.canvas
                    drawPageFrame(canvas, borderOuterPaint, borderInnerPaint, pageNumber, pageNumPaint)
                    y = CONTENT_TOP + 4f
                }
            }

            // 3. Questions & Branches
            val examRtl = !paper.isEnglish
            val align = Layout.Alignment.ALIGN_NORMAL

            for (question in paper.questions) {
                val qLine = buildString {
                    append(question.numberLabel)
                    if (question.stem.isNotBlank()) {
                        append("  ")
                        append(question.stem)
                    }
                    append("   ")
                    append(question.marksLabel)
                }
                val qLayout = buildLayout(qLine, questionTitlePaint, CONTENT_WIDTH, align, isRtl = examRtl)

                val firstBranchEstimate = question.branches.firstOrNull()?.let { 28f } ?: 0f
                ensureSpace(qLayout.height + firstBranchEstimate + 10f)

                drawLayoutAt(canvas, qLayout, CONTENT_LEFT, y)
                y += qLayout.height + 5f

                val indentPx = 18f
                val itemIndentPx = 34f

                for (branch in question.branches) {
                    val bLine = buildString {
                        if (branch.label.isNotBlank()) {
                            append(branch.label)
                            append(" ")
                        }
                        append(branch.instruction)
                        if (branch.marksNote.isNotBlank()) {
                            append("  ")
                            append(branch.marksNote)
                        }
                        if (branch.choiceNote.isNotBlank()) {
                            append("  (")
                            append(branch.choiceNote)
                            append(")")
                        }
                    }
                    val bLayout = buildLayout(
                        bLine,
                        branchTitlePaint,
                        (CONTENT_WIDTH - indentPx).toInt(),
                        align,
                        isRtl = examRtl,
                    )
                    ensureSpace(bLayout.height + 18f)
                    val bX = if (examRtl) CONTENT_LEFT else CONTENT_LEFT + indentPx
                    drawLayoutAt(canvas, bLayout, bX, y)
                    y += bLayout.height + 4f

                    for (item in branch.items) {
                        val iLayout = buildLayout(
                            item,
                            itemPaint,
                            (CONTENT_WIDTH - itemIndentPx).toInt(),
                            align,
                            isRtl = examRtl,
                        )
                        ensureSpace(iLayout.height + 4f)
                        val iX = if (examRtl) CONTENT_LEFT else CONTENT_LEFT + itemIndentPx
                        drawLayoutAt(canvas, iLayout, iX, y)
                        y += iLayout.height + 3f
                    }
                    y += 4f
                }
                y += 7f
            }

            // 4. Closing Footer
            val closingLayout = buildLayout(
                "✦  ${paper.closingPhrase}  ✦",
                footerPaint,
                CONTENT_WIDTH,
                Layout.Alignment.ALIGN_CENTER,
                isRtl = !paper.isEnglish,
            )
            val sigLayout = buildLayout(
                paper.teacherSignature,
                signaturePaint,
                CONTENT_WIDTH,
                Layout.Alignment.ALIGN_CENTER,
                isRtl = !paper.isEnglish,
            )
            ensureSpace(closingLayout.height + sigLayout.height + 24f)
            y += 12f
            drawLayoutAt(canvas, closingLayout, CONTENT_LEFT, y)
            y += closingLayout.height + 3f
            drawLayoutAt(canvas, sigLayout, CONTENT_LEFT, y)

            pdf.finishPage(currentPage)

            val out = ByteArrayOutputStream()
            pdf.writeTo(out)
            return out.toByteArray()
        } finally {
            pdf.close()
        }
    }

    private fun drawPageFrame(
        canvas: Canvas,
        outerPaint: Paint,
        innerPaint: Paint,
        pageNumber: Int,
        pageNumPaint: TextPaint,
    ) {
        canvas.drawRect(
            OUTER_MARGIN,
            OUTER_MARGIN,
            PAGE_WIDTH - OUTER_MARGIN,
            PAGE_HEIGHT - OUTER_MARGIN,
            outerPaint,
        )
        canvas.drawRect(
            INNER_MARGIN,
            INNER_MARGIN,
            PAGE_WIDTH - INNER_MARGIN,
            PAGE_HEIGHT - INNER_MARGIN,
            innerPaint,
        )
        val label = "- $pageNumber -"
        val textWidth = pageNumPaint.measureText(label)
        canvas.drawText(label, (PAGE_WIDTH - textWidth) / 2f, PAGE_HEIGHT - 10f, pageNumPaint)
    }

    private fun buildLayout(
        text: String,
        paint: TextPaint,
        width: Int,
        alignment: Layout.Alignment,
        isRtl: Boolean,
    ): StaticLayout {
        val safeWidth = width.coerceAtLeast(40)
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, safeWidth)
            .setAlignment(alignment)
            .setTextDirection(if (isRtl) TextDirectionHeuristics.RTL else TextDirectionHeuristics.LTR)
            .setLineSpacing(2.5f, 1.08f)
            .setIncludePad(false)
            .build()
    }

    private fun drawLayoutAt(canvas: Canvas, layout: StaticLayout, x: Float, y: Float) {
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }
}
