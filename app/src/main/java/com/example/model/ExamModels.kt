package com.example.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class IraqiExamType(val arabicLabel: String, val englishLabel: String) {
    FIRST_MONTH("الشهر الأول", "First Monthly Exam"),
    SECOND_MONTH("الشهر الثاني", "Second Monthly Exam"),
    MID_YEAR("نصف السنة", "Mid-Year Exam"),
    FINAL_YEAR("نهاية السنة", "Final Exam"),
}

enum class LeavePolicy(val arabicLabel: String, val instructionHint: String) {
    ANSWER_ALL("الإجابة عن جميع الأسئلة", "أجب عن جميع الأسئلة بدون ترك سؤال كامل"),
    LEAVE_ONE_QUESTION("ترك سؤال واحد", "اسمح بترك سؤال واحد كامل مع توزيع الدرجة الكلية على الأسئلة المطلوب الإجابة عنها فقط"),
    BRANCH_CHOICE("تخيير ضمن الأفرع", "اجعل التخيير والترك ضمن الأفرع داخل الأسئلة (مثل: أجب عن فرعين أو اختر خمساً)"),
}

enum class QuestionPattern(val arabicLabel: String) {
    DEFINITIONS("عاريف / عرّف ما يأتي"),
    REASONING("تعاليل / علّل ما يأتي"),
    FILL_BLANKS("املأ الفراغات"),
    MCQ("اختر من بين الأقواس"),
    TRUE_FALSE("صح أم خطأ"),
    PROBLEMS("مسائل وتطبيقات"),
    ESSAY_EXPLAIN("شرح واستنتاج"),
    GRAMMAR_COMPOSITION("قواعد / إنشاء / ترجمة"),
}

data class ExamConfig(
    val stageCategory: String = "المتوسطة",
    val gradeName: String = "الثالث المتوسط",
    val section: String = "أ",
    val subject: String = "الفيزياء",
    val examType: IraqiExamType = IraqiExamType.MID_YEAR,
    val academicYear: String = "2026 - 2027",
    val directorate: String = "المديرية العامة للتربية في بغداد / الرصافة الأولى",
    val schoolName: String = "ثانوية المتميزين",
    val teacherName: String = "مدرس المادة",
    val examDate: String = "2027/01/20",
    val duration: String = "ساعتان",
    val topics: String = "الفصل الأول والفصل الثاني والفصل الثالث",
    val questionCount: Int = 5,
    val totalMarks: Int = 100,
    val leavePolicy: LeavePolicy = LeavePolicy.LEAVE_ONE_QUESTION,
    val customDistributionNote: String = "",
    val selectedPatterns: Set<QuestionPattern> = setOf(
        QuestionPattern.DEFINITIONS,
        QuestionPattern.REASONING,
        QuestionPattern.FILL_BLANKS,
        QuestionPattern.PROBLEMS,
        QuestionPattern.ESSAY_EXPLAIN,
    ),
    val difficultyNote: String = "متوازن يراعي الفروق الفردية (مباشر + فهم واستنتاج)",
    val forceEnglishLayout: Boolean = false,
) {
    val effectiveIsEnglish: Boolean
        get() = forceEnglishLayout ||
            subject.contains("إنكليز", ignoreCase = true) ||
            subject.contains("انكليز", ignoreCase = true) ||
            subject.contains("إنجليز", ignoreCase = true) ||
            subject.contains("English", ignoreCase = true)
}

data class ExamBranch(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val instruction: String,
    val marks: Int,
    val marksNote: String,
    val choiceNote: String = "",
    val items: List<String> = emptyList(),
)

data class ExamQuestion(
    val id: String = UUID.randomUUID().toString(),
    val numberLabel: String,
    val marks: Int,
    val marksLabel: String,
    val stem: String = "",
    val branches: List<ExamBranch> = emptyList(),
)

data class ExamPaper(
    val id: String = UUID.randomUUID().toString(),
    val createdAtMillis: Long = System.currentTimeMillis(),
    val countryHeader: String = "جمهورية العراق",
    val ministryHeader: String = "وزارة التربية",
    val directorateHeader: String,
    val schoolHeader: String,
    val examTitle: String,
    val subjectLabel: String,
    val gradeAndSection: String,
    val examDate: String,
    val examTime: String,
    val generalNote: String,
    val totalMarks: Int,
    val answerableQuestionCount: Int,
    val isEnglish: Boolean = false,
    val questions: List<ExamQuestion> = emptyList(),
    val closingPhrase: String = "تمنياتنا لكم بالنجاح والتوفيق",
    val teacherSignature: String = "مدرس المادة",
) {
    fun sumAllQuestionsMarks(): Int = questions.sumOf { it.marks }

    fun effectiveExpectedTotal(): Int {
        if (questions.isEmpty()) return 0
        val count = answerableQuestionCount.coerceIn(1, questions.size)
        return questions.take(count).sumOf { it.marks }
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("createdAtMillis", createdAtMillis)
        put("countryHeader", countryHeader)
        put("ministryHeader", ministryHeader)
        put("directorateHeader", directorateHeader)
        put("schoolHeader", schoolHeader)
        put("examTitle", examTitle)
        put("subjectLabel", subjectLabel)
        put("gradeAndSection", gradeAndSection)
        put("examDate", examDate)
        put("examTime", examTime)
        put("generalNote", generalNote)
        put("totalMarks", totalMarks)
        put("answerableQuestionCount", answerableQuestionCount)
        put("isEnglish", isEnglish)
        put("closingPhrase", closingPhrase)
        put("teacherSignature", teacherSignature)
        put("questions", JSONArray().apply {
            questions.forEach { q ->
                put(JSONObject().apply {
                    put("id", q.id)
                    put("numberLabel", q.numberLabel)
                    put("marks", q.marks)
                    put("marksLabel", q.marksLabel)
                    put("stem", q.stem)
                    put("branches", JSONArray().apply {
                        q.branches.forEach { b ->
                            put(JSONObject().apply {
                                put("id", b.id)
                                put("label", b.label)
                                put("instruction", b.instruction)
                                put("marks", b.marks)
                                put("marksNote", b.marksNote)
                                put("choiceNote", b.choiceNote)
                                put("items", JSONArray().apply {
                                    b.items.forEach { put(it) }
                                })
                            })
                        }
                    })
                })
            }
        })
    }

    companion object {
        fun fromJson(json: JSONObject): ExamPaper {
            val questionsArr = json.optJSONArray("questions") ?: JSONArray()
            val questions = (0 until questionsArr.length()).map { i ->
                val qObj = questionsArr.getJSONObject(i)
                val branchesArr = qObj.optJSONArray("branches") ?: JSONArray()
                val branches = (0 until branchesArr.length()).map { j ->
                    val bObj = branchesArr.getJSONObject(j)
                    val itemsArr = bObj.optJSONArray("items") ?: JSONArray()
                    val items = (0 until itemsArr.length()).map { k -> itemsArr.optString(k) }
                        .filter { it.isNotBlank() }
                    ExamBranch(
                        id = bObj.optString("id").ifBlank { UUID.randomUUID().toString() },
                        label = bObj.optString("label"),
                        instruction = bObj.optString("instruction"),
                        marks = bObj.optInt("marks", 0),
                        marksNote = bObj.optString("marksNote"),
                        choiceNote = bObj.optString("choiceNote"),
                        items = items,
                    )
                }
                ExamQuestion(
                    id = qObj.optString("id").ifBlank { UUID.randomUUID().toString() },
                    numberLabel = qObj.optString("numberLabel"),
                    marks = qObj.optInt("marks", 0),
                    marksLabel = qObj.optString("marksLabel"),
                    stem = qObj.optString("stem"),
                    branches = branches,
                )
            }
            return ExamPaper(
                id = json.optString("id").ifBlank { UUID.randomUUID().toString() },
                createdAtMillis = json.optLong("createdAtMillis", System.currentTimeMillis()),
                countryHeader = json.optString("countryHeader", "جمهورية العراق"),
                ministryHeader = json.optString("ministryHeader", "وزارة التربية"),
                directorateHeader = json.optString("directorateHeader", "المديرية العامة للتربية"),
                schoolHeader = json.optString("schoolHeader", "إدارة المدرسة"),
                examTitle = json.optString("examTitle"),
                subjectLabel = json.optString("subjectLabel"),
                gradeAndSection = json.optString("gradeAndSection"),
                examDate = json.optString("examDate"),
                examTime = json.optString("examTime"),
                generalNote = json.optString("generalNote"),
                totalMarks = json.optInt("totalMarks", 100),
                answerableQuestionCount = json.optInt("answerableQuestionCount", questions.size.coerceAtLeast(1)),
                isEnglish = json.optBoolean("isEnglish", false),
                questions = questions,
                closingPhrase = json.optString("closingPhrase", "تمنياتنا لكم بالنجاح والتوفيق"),
                teacherSignature = json.optString("teacherSignature", "مدرس المادة"),
            )
        }
    }
}

object IraqiCurriculumCatalog {
    val stagesAndGrades: Map<String, List<String>> = linkedMapOf(
        "الابتدائية" to listOf(
            "الرابع الابتدائي",
            "الخامس الابتدائي",
            "السادس الابتدائي",
        ),
        "المتوسطة" to listOf(
            "الأول المتوسط",
            "الثاني المتوسط",
            "الثالث المتوسط",
        ),
        "الإعدادية (العلمي)" to listOf(
            "الرابع العلمي",
            "الخامس العلمي",
            "السادس العلمي",
        ),
        "الإعدادية (الأدبي)" to listOf(
            "الرابع الأدبي",
            "الخامس الأدبي",
            "السادس الأدبي",
        ),
    )

    val commonSubjects: List<String> = listOf(
        "التربية الإسلامية",
        "اللغة العربية",
        "اللغة الإنكليزية",
        "الرياضيات",
        "العلوم",
        "الفيزياء",
        "الكيمياء",
        "الأحياء",
        "الاجتماعيات",
        "التاريخ",
        "الجغرافية",
        "الاقتصاد",
        "الحاسوب",
    )

    val commonTotalMarks: List<Int> = listOf(100, 50, 20, 15, 10)
}
