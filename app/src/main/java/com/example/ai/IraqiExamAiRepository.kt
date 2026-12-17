package com.example.ai

import android.util.Log
import com.example.model.ExamConfig
import com.example.model.ExamPaper
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "IraqiExamAiRepo"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class IraqiExamAiRepository {

    private val branchSchema = Schema.obj(
        properties = mapOf(
            "label" to Schema.string(description = "Branch label like 'أ -' or 'ب -' or 'A -' or 'B -'"),
            "instruction" to Schema.string(description = "Branch instruction header such as 'عرّف ما يأتي:' or 'علّل اثنين مما يأتي:' or 'Answer the following:'"),
            "marks" to Schema.integer(description = "Numeric mark allocated to this branch"),
            "marksNote" to Schema.string(description = "Clear mark text e.g. '(10 درجات)' or '(لكل نقطة درجتان)' or '(10 Marks)'"),
            "choiceNote" to Schema.string(description = "Optional choice instruction such as 'أجب عن فرعين فقط' or 'اختر خمساً فقط' or empty string"),
            "items" to Schema.array(
                items = Schema.string(),
                description = "Numbered or bulleted sub-items / sub-questions inside this branch (e.g. '1- ...', '2- ...')"
            ),
        ),
        optionalProperties = listOf("choiceNote"),
    )

    private val questionSchema = Schema.obj(
        properties = mapOf(
            "numberLabel" to Schema.string(description = "Question number in Iraqi format: 'س1 /', 'س2 /' for Arabic or 'Q1 /', 'Q2 /' for English"),
            "marks" to Schema.integer(description = "Numeric total mark of this main question"),
            "marksLabel" to Schema.string(description = "Formatted mark beside the question e.g. '(20 درجة)' or '(20 Marks)'"),
            "stem" to Schema.string(description = "Optional main stem if the question has a general prompt before branches, else empty string"),
            "branches" to Schema.array(
                items = branchSchema,
                description = "Branches inside the main question (أ - , ب - , جـ - or A - , B -)"
            ),
        ),
        optionalProperties = listOf("stem"),
    )

    private val examSchema = Schema.obj(
        properties = mapOf(
            "countryHeader" to Schema.string(description = "جمهورية العراق"),
            "ministryHeader" to Schema.string(description = "وزارة التربية"),
            "directorateHeader" to Schema.string(description = "General Directorate name"),
            "schoolHeader" to Schema.string(description = "School administration name"),
            "examTitle" to Schema.string(description = "e.g. أسئلة امتحان نصف السنة للعام الدراسي 2026 - 2027"),
            "subjectLabel" to Schema.string(description = "e.g. المادة: الفيزياء"),
            "gradeAndSection" to Schema.string(description = "e.g. الصف والشعبة: الثالث المتوسط (أ)"),
            "examDate" to Schema.string(description = "Exam date"),
            "examTime" to Schema.string(description = "Duration e.g. الوقت: ساعتان"),
            "generalNote" to Schema.string(description = "General note below header explaining total marks and leave policy"),
            "totalMarks" to Schema.integer(description = "Total marks of the exam paper"),
            "answerableQuestionCount" to Schema.integer(description = "Number of main questions the student must answer (e.g. 5 out of 6 if leave 1, or equals total questions if answer all)"),
            "isEnglish" to Schema.boolean(description = "True if the exam is an English language exam"),
            "questions" to Schema.array(
                items = questionSchema,
                description = "Ordered list of main exam questions"
            ),
            "closingPhrase" to Schema.string(description = "تمنياتنا لكم بالنجاح والتوفيق or Good Luck"),
            "teacherSignature" to Schema.string(description = "مدرس المادة / Teacher signature"),
        ),
    )

    private val supervisorSystemInstruction = content {
        text(
            """
            أنت معلم عراقي خبير ومشرف تربوي مختص بوضع الأسئلة المدرسية والوزارية وفق المنهج العراقي الرسمي الحديث للعام الدراسي 2026 - 2027.
            التزم بدقة تامة بالقواعد التالية:
            1. الكليشة الرسمية:
               - اليمين: جمهورية العراق / وزارة التربية / المديرية العامة للتربية / إدارة المدرسة.
               - الوسط: عنوان الامتحان (الشهر الأول / الشهر الثاني / نصف السنة / نهاية السنة) للعام الدراسي 2026 - 2027 واسم المادة.
               - اليسار: الصف والشعبة / التاريخ / الوقت.
               - الملاحظة العامة: توضح الدرجة الكلية وعدد الأسئلة المطلوب الإجابة عنها أو ترك سؤال واحد بدقة.
            2. الترقيم والأفرع النمط العراقي:
               - للمواد العربية: س1 / ، س2 / ، س3 / ... والأفرع ( أ - ، ب - ، جـ - ).
               - لمادة اللغة الإنكليزية: Q1 / ، Q2 / ، Q3 / ... والأفرع ( A - ، B - ، C - ) وتكون الأسئلة والنماذج باللغة الإنكليزية مطابقة لمنهج العراق (Iraq Opportunities / English for Iraq).
            3. الدقة الرياضية في الدرجات:
               - يجب أن يتساوى مجموع درجات الأفرع داخل كل سؤال رئيسي مع درجة السؤال الرئيسية (أو مع الدرجة الصافية بعد احتساب ترك فرع).
               - يجب أن يطابق حاصل جمع درجات الأسئلة المطلوب الإجابة عنها (answerableQuestionCount) الدرجة الكلية المطلوبة تماماً بدون زيادة أو نقصان.
               - اكتب الدرجة بوضوح بجانب كل سؤال رئيسي مثل (20 درجة) وبجانب كل فرع مثل (10 درجات) أو (لكل نقطة درجتان).
            4. المنهج العراقي وجودة الأسئلة:
               - الأسئلة حصراً من المنهج العراقي الرسمي المعتمد للصف المحدد والفصول المطلوبة.
               - راعِ الفروق الفردية: اجمع بين الأسئلة المباشرة الواضحة وأسئلة الفهم والاستنتاج والتطبيق.
               - استخدم الأنماط العراقية المألوفة حسب المادة (عرّف، علّل، املأ الفراغات، اختر الإجابة الصحيحة، صح أم خطأ، مسائل رياضية/علمية، شرح واستنتاج، قواعد، إنشاء، قطع).
            5. اختم دائماً بعبارة: تمنياتنا لكم بالنجاح والتوفيق / مدرس المادة.
            """.trimIndent()
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = examSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = supervisorSystemInstruction,
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = supervisorSystemInstruction,
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun generateExam(
        config: ExamConfig,
        onPartialProgress: (Int) -> Unit = {},
    ): ExamPaper {
        val isEnglish = config.effectiveIsEnglish
        val patternsText = if (config.selectedPatterns.isEmpty()) {
            "تنوع شامل حسب طبيعة المادة"
        } else {
            config.selectedPatterns.joinToString("، ") { it.arabicLabel }
        }
        val answerableCount = when (config.leavePolicy) {
            com.example.model.LeavePolicy.LEAVE_ONE_QUESTION -> (config.questionCount - 1).coerceAtLeast(1)
            else -> config.questionCount
        }
        val prompt = buildString {
            appendLine("أنشئ نموذج أسئلة امتحان عراقي رسمي كامل وجاهز للطباعة بالمواصفات التالية:")
            appendLine("- المرحلة والصف والشعبة: ${config.stageCategory} - ${config.gradeName} (شعبة ${config.section})")
            appendLine("- المادة الدراسية: ${config.subject}")
            appendLine("- نوع الامتحان: ${config.examType.arabicLabel} للعام الدراسي ${config.academicYear}")
            appendLine("- المديرية العامة للتربية: ${config.directorate}")
            appendLine("- إدارة المدرسة: ${config.schoolName}")
            appendLine("- مدرس المادة: ${config.teacherName}")
            appendLine("- التاريخ: ${config.examDate} | الوقت: ${config.duration}")
            appendLine("- الفصول والمواضيع المطلوبة: ${config.topics}")
            appendLine("- عدد الأسئلة الكلي في الورقة: ${config.questionCount} أسئلة")
            appendLine("- الدرجة الكلية للامتحان: ${config.totalMarks} درجة")
            appendLine("- سياسة الترك والتخيير: ${config.leavePolicy.arabicLabel} (${config.leavePolicy.instructionHint})")
            appendLine("- عدد الأسئلة المطلوب الإجابة عنها لحساب الدرجة الكلية (answerableQuestionCount): $answerableCount")
            if (config.customDistributionNote.isNotBlank()) {
                appendLine("- ملاحظات توزيع الدرجات المحددة من المعلم: ${config.customDistributionNote}")
            } else {
                appendLine("- وزّع الدرجات تلقائياً بشكل رياضي دقيق ومتساوٍ على الأسئلة الـ $answerableCount المطلوبة بحيث يكون مجموعها يساوي ${config.totalMarks} بالضبط.")
            }
            appendLine("- أنماط الأسئلة المطلوبة: $patternsText")
            appendLine("- مستوى الأسئلة: ${config.difficultyNote}")
            if (isEnglish) {
                appendLine("- تنبيه مهم: هذه المادة هي اللغة الإنكليزية، لذا اكتب جميع الأسئلة والأفرع والفقرات والدرجات باللغة الإنكليزية (Q1 /, Q2 /, A -, B -, Marks) مع إبقاء الترويسة الإدارية العليا متسقة وبسيطة.")
                appendLine("- اجعل isEnglish = true.")
            } else {
                appendLine("- اجعل isEnglish = false واكتب الأسئلة باللغة العربية الفصحى وفق المنهج العراقي المعتمد.")
            }
            appendLine("- املأ كل فرع بفقرات علمية وأدبية دقيقة ومفصلة ومكتملة الصياغة (ليست عناوين عامة) جاهزة مباشرة للامتحان والطباعة.")
        }

        val jsonText = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartialProgress(buffer.length)
                }
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("لم يُرجع النموذج استجابة صالحة. يرجى المحاولة مرة أخرى.")
        }

        val json = JSONObject(jsonText)
        return ExamPaper.fromJson(json)
    }

    suspend fun modifyExam(
        currentPaper: ExamPaper,
        modificationRequest: String,
        onPartialProgress: (Int) -> Unit = {},
    ): ExamPaper {
        val prompt = buildString {
            appendLine("لديك نموذج الأسئلة العراقي التالي بصيغة JSON:")
            appendLine(currentPaper.toJson().toString())
            appendLine()
            appendLine("يرجى تطبيق التعديل التالي المطلوب من المعلم بدقة مع الحفاظ على التوازن الرياضي للدرجات وتنسيق المنهج العراقي:")
            appendLine("طلب التعديل: $modificationRequest")
            appendLine()
            appendLine("أرجع نموذج الأسئلة المحدث كاملاً بنفس البنية القياسية.")
        }

        val jsonText = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartialProgress(buffer.length)
                }
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("لم يُرجع النموذج التعديل المطلوب. يرجى المحاولة مجدداً.")
        }

        val json = JSONObject(jsonText)
        return ExamPaper.fromJson(json).copy(id = currentPaper.id)
    }
}
