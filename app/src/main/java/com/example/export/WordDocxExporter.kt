package com.example.export

import com.example.model.ExamPaper
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object WordDocxExporter {

    fun generateDocxBytes(paper: ExamPaper): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zip ->
            addEntry(zip, "[Content_Types].xml", contentTypesXml())
            addEntry(zip, "_rels/.rels", rootRelsXml())
            addEntry(zip, "word/_rels/document.xml.rels", documentRelsXml())
            addEntry(zip, "word/styles.xml", stylesXml())
            addEntry(zip, "word/document.xml", documentXml(paper))
        }
        return baos.toByteArray()
    }

    private fun addEntry(zip: ZipOutputStream, path: String, content: String) {
        zip.putNextEntry(ZipEntry(path))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun escapeXml(raw: String): String {
        val sb = StringBuilder(raw.length + 16)
        for (ch in raw) {
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&apos;")
                '\t' -> sb.append("    ")
                else -> if (ch.code >= 0x20 || ch == '\n' || ch == '\r') sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun contentTypesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
  <Override PartName="/word/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml"/>
</Types>"""

    private fun rootRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>"""

    private fun documentRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

    private fun stylesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:styles xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:docDefaults>
    <w:rPrDefault>
      <w:rPr>
        <w:rFonts w:ascii="Arial" w:hAnsi="Arial" w:cs="Traditional Arabic"/>
        <w:sz w:val="26"/>
        <w:szCs w:val="30"/>
        <w:lang w:val="en-US" w:bidi="ar-IQ"/>
      </w:rPr>
    </w:rPrDefault>
  </w:docDefaults>
  <w:style w:type="paragraph" w:default="1" w:styleId="Normal">
    <w:name w:val="Normal"/>
    <w:pPr>
      <w:spacing w:after="80" w:line="276" w:lineRule="auto"/>
    </w:pPr>
  </w:style>
</w:styles>"""

    private fun runXml(
        text: String,
        bold: Boolean = false,
        italic: Boolean = false,
        sizeHalfPt: Int = 28,
        colorHex: String = "111111",
        isRtl: Boolean = true,
    ): String {
        val rtlTag = if (isRtl) "<w:rtl/>" else ""
        val boldTag = if (bold) "<w:b/><w:bCs/>" else ""
        val italicTag = if (italic) "<w:i/><w:iCs/>" else ""
        return """
        <w:r>
          <w:rPr>
            <w:rFonts w:ascii="Arial" w:hAnsi="Arial" w:cs="Traditional Arabic"/>
            $boldTag
            $italicTag
            $rtlTag
            <w:color w:val="$colorHex"/>
            <w:sz w:val="$sizeHalfPt"/>
            <w:szCs w:val="$sizeHalfPt"/>
          </w:rPr>
          <w:t xml:space="preserve">${escapeXml(text)}</w:t>
        </w:r>
        """.trimIndent()
    }

    private fun paragraphXml(
        runs: String,
        isRtl: Boolean = true,
        jc: String = "both",
        spaceBefore: Int = 40,
        spaceAfter: Int = 80,
        indentStart: Int = 0,
        shadingHex: String? = null,
        bottomBorderHex: String? = null,
    ): String {
        val bidiTag = if (isRtl) "<w:bidi/>" else ""
        val indTag = if (indentStart > 0) "<w:ind w:start=\"$indentStart\"/>" else ""
        val shdTag = if (shadingHex != null) "<w:shd w:val=\"clear\" w:color=\"auto\" w:fill=\"$shadingHex\"/>" else ""
        val pBdrTag = if (bottomBorderHex != null) {
            "<w:pBdr><w:bottom w:val=\"single\" w:sz=\"8\" w:space=\"4\" w:color=\"$bottomBorderHex\"/></w:pBdr>"
        } else ""
        return """
        <w:p>
          <w:pPr>
            $bidiTag
            <w:jc w:val="$jc"/>
            <w:spacing w:before="$spaceBefore" w:after="$spaceAfter" w:line="280" w:lineRule="auto"/>
            $indTag
            $shdTag
            $pBdrTag
          </w:pPr>
          $runs
        </w:p>
        """.trimIndent()
    }

    private fun headerCellXml(lines: List<Pair<String, Boolean>>, jc: String, widthDxa: Int): String {
        val paragraphs = lines.joinToString("\n") { (line, bold) ->
            paragraphXml(
                runs = runXml(line, bold = bold, sizeHalfPt = 24, colorHex = "143F2C", isRtl = true),
                isRtl = true,
                jc = jc,
                spaceBefore = 20,
                spaceAfter = 30,
            )
        }
        return """
        <w:tc>
          <w:tcPr>
            <w:tcW w:w="$widthDxa" w:type="dxa"/>
            <w:vAlign w:val="center"/>
          </w:tcPr>
          $paragraphs
        </w:tc>
        """.trimIndent()
    }

    private fun documentXml(paper: ExamPaper): String {
        val body = StringBuilder()

        // 1. Official 3-Column Header Table (الكليشة الرسمية)
        val rightCol = listOf(
            paper.countryHeader to true,
            paper.ministryHeader to true,
            paper.directorateHeader to false,
            paper.schoolHeader to false,
        )
        val centerCol = listOf(
            paper.examTitle to true,
            paper.subjectLabel to true,
        )
        val leftCol = listOf(
            paper.gradeAndSection to true,
            "التاريخ: ${paper.examDate}" to false,
            "الوقت: ${paper.examTime}" to false,
        )

        body.append(
            """
            <w:tbl>
              <w:tblPr>
                <w:tblW w:w="10466" w:type="dxa"/>
                <w:bidiVisual/>
                <w:tblBorders>
                  <w:top w:val="single" w:sz="10" w:space="0" w:color="143F2C"/>
                  <w:bottom w:val="double" w:sz="8" w:space="0" w:color="143F2C"/>
                  <w:left w:val="none"/>
                  <w:right w:val="none"/>
                  <w:insideH w:val="none"/>
                  <w:insideV w:val="single" w:sz="4" w:space="0" w:color="C5C8BE"/>
                </w:tblBorders>
                <w:tblCellMar>
                  <w:top w:w="80" w:type="dxa"/>
                  <w:bottom w:w="80" w:type="dxa"/>
                  <w:left w:w="100" w:type="dxa"/>
                  <w:right w:w="100" w:type="dxa"/>
                </w:tblCellMar>
              </w:tblPr>
              <w:tblGrid>
                <w:gridCol w:w="3488"/>
                <w:gridCol w:w="3490"/>
                <w:gridCol w:w="3488"/>
              </w:tblGrid>
              <w:tr>
                ${headerCellXml(rightCol, "right", 3488)}
                ${headerCellXml(centerCol, "center", 3490)}
                ${headerCellXml(leftCol, "left", 3488)}
              </w:tr>
            </w:tbl>
            """.trimIndent()
        )

        // 2. General Note Bar
        body.append(
            paragraphXml(
                runs = runXml(
                    paper.generalNote,
                    bold = true,
                    sizeHalfPt = 25,
                    colorHex = "143F2C",
                    isRtl = true,
                ),
                isRtl = true,
                jc = "center",
                spaceBefore = 100,
                spaceAfter = 140,
                shadingHex = "F3EFE4",
                bottomBorderHex = "8C661A",
            )
        )

        // 3. Questions & Branches
        val examRtl = !paper.isEnglish
        val align = if (examRtl) "right" else "left"

        for (question in paper.questions) {
            val qHeaderRuns = buildString {
                append(runXml("${question.numberLabel} ", bold = true, sizeHalfPt = 30, colorHex = "143F2C", isRtl = examRtl))
                if (question.stem.isNotBlank()) {
                    append(runXml("${question.stem} ", bold = true, sizeHalfPt = 28, colorHex = "111111", isRtl = examRtl))
                }
                append(runXml(" ${question.marksLabel}", bold = true, sizeHalfPt = 26, colorHex = "8C661A", isRtl = examRtl))
            }
            body.append(
                paragraphXml(
                    runs = qHeaderRuns,
                    isRtl = examRtl,
                    jc = align,
                    spaceBefore = 140,
                    spaceAfter = 60,
                )
            )

            for (branch in question.branches) {
                val branchRuns = buildString {
                    if (branch.label.isNotBlank()) {
                        append(runXml("${branch.label} ", bold = true, sizeHalfPt = 27, colorHex = "143F2C", isRtl = examRtl))
                    }
                    append(runXml(branch.instruction, bold = true, sizeHalfPt = 27, colorHex = "111111", isRtl = examRtl))
                    if (branch.marksNote.isNotBlank()) {
                        append(runXml("  ${branch.marksNote}", bold = true, sizeHalfPt = 24, colorHex = "8C661A", isRtl = examRtl))
                    }
                    if (branch.choiceNote.isNotBlank()) {
                        append(runXml("  (${branch.choiceNote})", bold = false, italic = true, sizeHalfPt = 24, colorHex = "295A60", isRtl = examRtl))
                    }
                }
                body.append(
                    paragraphXml(
                        runs = branchRuns,
                        isRtl = examRtl,
                        jc = align,
                        spaceBefore = 50,
                        spaceAfter = 40,
                        indentStart = 280,
                    )
                )

                for (item in branch.items) {
                    body.append(
                        paragraphXml(
                            runs = runXml(item, bold = false, sizeHalfPt = 26, colorHex = "1A1C19", isRtl = examRtl),
                            isRtl = examRtl,
                            jc = align,
                            spaceBefore = 20,
                            spaceAfter = 35,
                            indentStart = 560,
                        )
                    )
                }
            }
        }

        // 4. Closing Footer
        body.append(
            paragraphXml(
                runs = runXml(
                    "✦  ${paper.closingPhrase}  ✦",
                    bold = true,
                    sizeHalfPt = 28,
                    colorHex = "143F2C",
                    isRtl = !paper.isEnglish,
                ),
                isRtl = !paper.isEnglish,
                jc = "center",
                spaceBefore = 240,
                spaceAfter = 40,
            )
        )
        body.append(
            paragraphXml(
                runs = runXml(
                    paper.teacherSignature,
                    bold = true,
                    sizeHalfPt = 24,
                    colorHex = "444842",
                    isRtl = !paper.isEnglish,
                ),
                isRtl = !paper.isEnglish,
                jc = "center",
                spaceBefore = 20,
                spaceAfter = 80,
            )
        )

        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:body>
    $body
    <w:sectPr>
      <w:pgSz w:w="11906" w:h="16838"/>
      <w:pgMar w:top="720" w:right="720" w:bottom="720" w:left="720" w:header="400" w:footer="400" w:gutter="0"/>
      <w:pgBorders w:offsetFrom="page">
        <w:top w:val="double" w:sz="12" w:space="18" w:color="143F2C"/>
        <w:left w:val="double" w:sz="12" w:space="18" w:color="143F2C"/>
        <w:bottom w:val="double" w:sz="12" w:space="18" w:color="143F2C"/>
        <w:right w:val="double" w:sz="12" w:space="18" w:color="143F2C"/>
      </w:pgBorders>
      <w:bidi/>
    </w:sectPr>
  </w:body>
</w:document>"""
    }
}
