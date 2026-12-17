package com.example

import com.example.export.WordDocxExporter
import com.example.model.ExamBranch
import com.example.model.ExamConfig
import com.example.model.ExamPaper
import com.example.model.ExamQuestion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream

@RunWith(RobolectricTestRunner::class)
class ExamExportUnitTest {

    private fun samplePaper(isEnglish: Boolean = false): ExamPaper = ExamPaper(
        directorateHeader = "المديرية العامة للتربية في بغداد",
        schoolHeader = "ثانوية المتميزين",
        examTitle = "أسئلة امتحان نصف السنة للعام الدراسي 2026 - 2027",
        subjectLabel = if (isEnglish) "Subject: English" else "المادة: الفيزياء",
        gradeAndSection = "الصف والشعبة: الثالث المتوسط (أ)",
        examDate = "2027/01/20",
        examTime = "ساعتان",
        generalNote = "ملاحظة: أجب عن خمسة أسئلة فقط، ولكل سؤال (20) درجة (الدرجة الكلية: 100)",
        totalMarks = 100,
        answerableQuestionCount = 5,
        isEnglish = isEnglish,
        questions = List(6) { idx ->
            ExamQuestion(
                numberLabel = if (isEnglish) "Q${idx + 1} /" else "س${idx + 1} /",
                marks = 20,
                marksLabel = if (isEnglish) "(20 Marks)" else "(20 درجة)",
                branches = listOf(
                    ExamBranch(
                        label = if (isEnglish) "A -" else "أ -",
                        instruction = if (isEnglish) "Answer the following:" else "عرّف ما يأتي:",
                        marks = 10,
                        marksNote = if (isEnglish) "(10 Marks)" else "(10 درجات)",
                        items = listOf("1- السعة الكهربائية", "2- العازل القطبي & غير القطبي"),
                    ),
                    ExamBranch(
                        label = if (isEnglish) "B -" else "ب -",
                        instruction = if (isEnglish) "Choose the correct answer:" else "علّل ما يأتي:",
                        marks = 10,
                        marksNote = if (isEnglish) "(10 Marks)" else "(10 درجات)",
                        choiceNote = if (isEnglish) "Answer one" else "أجب عن نقطة واحدة",
                        items = listOf("1- يزداد فرق الجهد..."),
                    ),
                ),
            )
        },
        closingPhrase = "تمنياتنا لكم بالنجاح والتوفيق",
        teacherSignature = "مدرس المادة",
    )

    @Test
    fun wordDocxExporterProducesValidRtlOoxmlArchive() {
        val paper = samplePaper(isEnglish = false)
        val bytes = WordDocxExporter.generateDocxBytes(paper)
        assertTrue(bytes.isNotEmpty())

        val entries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entries[entry.name] = zis.readBytes().toString(Charsets.UTF_8)
                entry = zis.nextEntry
            }
        }

        assertTrue(entries.containsKey("[Content_Types].xml"))
        assertTrue(entries.containsKey("_rels/.rels"))
        assertTrue(entries.containsKey("word/_rels/document.xml.rels"))
        assertTrue(entries.containsKey("word/styles.xml"))
        assertTrue(entries.containsKey("word/document.xml"))

        val docXml = entries.getValue("word/document.xml")
        assertTrue(docXml.contains("جمهورية العراق"))
        assertTrue(docXml.contains("<w:bidi/>"))
        assertTrue(docXml.contains("&amp;"))
        assertTrue(docXml.contains("تمنياتنا لكم بالنجاح والتوفيق"))
    }

    @Test
    fun englishSubjectConfigAutoDetectsEnglishExamLayout() {
        val arabicConfig = ExamConfig(subject = "الفيزياء")
        val englishConfig = ExamConfig(subject = "اللغة الإنكليزية")
        assertFalse(arabicConfig.effectiveIsEnglish)
        assertTrue(englishConfig.effectiveIsEnglish)
    }

    @Test
    fun examPaperJsonRoundTripAndMarksCalculation() {
        val original = samplePaper()
        val restored = ExamPaper.fromJson(original.toJson())

        assertEquals(original.examTitle, restored.examTitle)
        assertEquals(original.questions.size, restored.questions.size)
        assertEquals(100, restored.effectiveExpectedTotal())
        assertEquals(120, restored.sumAllQuestionsMarks())
    }
}
