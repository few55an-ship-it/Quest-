package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.IraqiExamAiRepository
import com.example.data.ExamPreferencesRepository
import com.example.data.TeacherProfileDefaults
import com.example.export.ExportStorageManager
import com.example.export.ExportedFileResult
import com.example.model.ExamBranch
import com.example.model.ExamConfig
import com.example.model.ExamPaper
import com.example.model.ExamQuestion
import com.example.model.IraqiCurriculumCatalog
import com.example.model.IraqiExamType
import com.example.model.LeavePolicy
import com.example.model.QuestionPattern
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

private const val TAG = "ExamBuilderViewModel"

enum class AppTab {
    BUILDER,
    PREVIEW,
    SAVED,
}

sealed interface ExamGenerationState {
    data object Idle : ExamGenerationState
    data class Loading(val receivedChars: Int = 0, val statusText: String = "جاري صياغة الأسئلة وفق المنهج العراقي...") : ExamGenerationState
    data class Ready(val paper: ExamPaper) : ExamGenerationState
    data class Error(val message: String) : ExamGenerationState
}

class ExamBuilderViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = ExamPreferencesRepository(application.applicationContext)
    private val aiRepo = IraqiExamAiRepository()

    private val _activeTab = MutableStateFlow(AppTab.BUILDER)
    val activeTab: StateFlow<AppTab> = _activeTab.asStateFlow()

    private val _config = MutableStateFlow(ExamConfig())
    val config: StateFlow<ExamConfig> = _config.asStateFlow()

    private val _generationState = MutableStateFlow<ExamGenerationState>(ExamGenerationState.Idle)
    val generationState: StateFlow<ExamGenerationState> = _generationState.asStateFlow()

    private val _currentPaper = MutableStateFlow<ExamPaper?>(null)
    val currentPaper: StateFlow<ExamPaper?> = _currentPaper.asStateFlow()

    private val _isModifying = MutableStateFlow(false)
    val isModifying: StateFlow<Boolean> = _isModifying.asStateFlow()

    private val _modifyError = MutableStateFlow<String?>(null)
    val modifyError: StateFlow<String?> = _modifyError.asStateFlow()

    private val _isExporting = MutableStateFlow(false)
    val isExporting: StateFlow<Boolean> = _isExporting.asStateFlow()

    private val _lastExportResult = MutableStateFlow<ExportedFileResult?>(null)
    val lastExportResult: StateFlow<ExportedFileResult?> = _lastExportResult.asStateFlow()

    private val _exportError = MutableStateFlow<String?>(null)
    val exportError: StateFlow<String?> = _exportError.asStateFlow()

    val savedExams: StateFlow<List<ExamPaper>> = prefsRepo.savedExams.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = emptyList(),
    )

    init {
        viewModelScope.launch {
            val defaults = prefsRepo.teacherDefaults.first()
            _config.update {
                it.copy(
                    directorate = defaults.directorate,
                    schoolName = defaults.schoolName,
                    teacherName = defaults.teacherName,
                    academicYear = defaults.academicYear,
                )
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _activeTab.value = tab
    }

    fun updateConfig(transform: (ExamConfig) -> ExamConfig) {
        _config.update(transform)
    }

    fun selectStage(stage: String) {
        val firstGrade = IraqiCurriculumCatalog.stagesAndGrades[stage]?.firstOrNull() ?: ""
        _config.update {
            it.copy(
                stageCategory = stage,
                gradeName = firstGrade,
            )
        }
    }

    fun togglePattern(pattern: QuestionPattern) {
        _config.update { current ->
            val next = current.selectedPatterns.toMutableSet()
            if (pattern in next) {
                if (next.size > 1) next.remove(pattern)
            } else {
                next.add(pattern)
            }
            current.copy(selectedPatterns = next)
        }
    }

    fun applyQuickPreset(
        examType: IraqiExamType,
        totalMarks: Int,
        questionCount: Int,
        leavePolicy: LeavePolicy,
        duration: String,
        subjectOverride: String? = null,
    ) {
        _config.update { current ->
            current.copy(
                examType = examType,
                totalMarks = totalMarks,
                questionCount = questionCount,
                leavePolicy = leavePolicy,
                duration = duration,
                subject = subjectOverride ?: current.subject,
            )
        }
    }

    fun generateExam() {
        val currentConfig = _config.value
        if (currentConfig.subject.isBlank() || currentConfig.topics.isBlank()) {
            _generationState.value = ExamGenerationState.Error("يرجى كتابة اسم المادة والفصول المطلوبة قبل التوليد.")
            return
        }

        viewModelScope.launch {
            _generationState.value = ExamGenerationState.Loading(
                receivedChars = 0,
                statusText = "جاري إعداد كليشة وأسئلة ${currentConfig.subject} (${currentConfig.gradeName})...",
            )
            _modifyError.value = null

            try {
                prefsRepo.saveTeacherDefaults(
                    TeacherProfileDefaults(
                        directorate = currentConfig.directorate,
                        schoolName = currentConfig.schoolName,
                        teacherName = currentConfig.teacherName,
                        academicYear = currentConfig.academicYear,
                    )
                )

                val generatedPaper = aiRepo.generateExam(currentConfig) { chars ->
                    _generationState.value = ExamGenerationState.Loading(
                        receivedChars = chars,
                        statusText = "جاري صياغة الأسئلة وتدقيق توزيع الدرجات ($chars حرفاً)...",
                    )
                }

                _currentPaper.value = generatedPaper
                _generationState.value = ExamGenerationState.Ready(generatedPaper)
                prefsRepo.saveOrUpdateExam(generatedPaper)
                _activeTab.value = AppTab.PREVIEW
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Exam generation timed out", e)
                _generationState.value = ExamGenerationState.Error("انتهت مهلة الاتصال بالخادم. يرجى المحاولة مرة أخرى.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Exam generation failed", e)
                _generationState.value = ExamGenerationState.Error(
                    e.localizedMessage ?: "تعذر توليد الأسئلة. تحقق من الاتصال وحاول مجدداً."
                )
            }
        }
    }

    fun modifyExamWithAi(requestText: String) {
        val paper = _currentPaper.value ?: return
        val trimmed = requestText.trim()
        if (trimmed.isBlank()) return

        viewModelScope.launch {
            _isModifying.value = true
            _modifyError.value = null
            try {
                val updated = aiRepo.modifyExam(paper, trimmed)
                _currentPaper.value = updated
                _generationState.value = ExamGenerationState.Ready(updated)
                prefsRepo.saveOrUpdateExam(updated)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Exam modification timed out", e)
                _modifyError.value = "انتهت مهلة التعديل. يرجى المحاولة مرة أخرى."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Exam modification failed", e)
                _modifyError.value = e.localizedMessage ?: "تعذر تطبيق التعديل المطلوب."
            } finally {
                _isModifying.value = false
            }
        }
    }

    fun clearModifyError() {
        _modifyError.value = null
    }

    fun updateCurrentPaper(transform: (ExamPaper) -> ExamPaper) {
        val current = _currentPaper.value ?: return
        val updated = transform(current)
        _currentPaper.value = updated
        _generationState.value = ExamGenerationState.Ready(updated)
        viewModelScope.launch {
            prefsRepo.saveOrUpdateExam(updated)
        }
    }

    fun updateQuestion(updatedQuestion: ExamQuestion) {
        updateCurrentPaper { paper ->
            paper.copy(
                questions = paper.questions.map { q ->
                    if (q.id == updatedQuestion.id) updatedQuestion else q
                }
            )
        }
    }

    fun deleteQuestion(questionId: String) {
        updateCurrentPaper { paper ->
            val filtered = paper.questions.filterNot { it.id == questionId }
            val renumbered = filtered.mapIndexed { index, q ->
                val label = if (paper.isEnglish) "Q${index + 1} /" else "س${index + 1} /"
                q.copy(numberLabel = label)
            }
            paper.copy(
                questions = renumbered,
                answerableQuestionCount = paper.answerableQuestionCount.coerceAtMost(renumbered.size.coerceAtLeast(1)),
            )
        }
    }

    fun addEmptyQuestion() {
        updateCurrentPaper { paper ->
            val nextIdx = paper.questions.size + 1
            val numberLabel = if (paper.isEnglish) "Q$nextIdx /" else "س$nextIdx /"
            val marksLabel = if (paper.isEnglish) "(10 Marks)" else "(10 درجات)"
            val branchLabel = if (paper.isEnglish) "A -" else "أ -"
            val branchInstruction = if (paper.isEnglish) "Answer the following:" else "أجب عما يأتي:"
            val newQuestion = ExamQuestion(
                id = UUID.randomUUID().toString(),
                numberLabel = numberLabel,
                marks = 10,
                marksLabel = marksLabel,
                stem = "",
                branches = listOf(
                    ExamBranch(
                        label = branchLabel,
                        instruction = branchInstruction,
                        marks = 10,
                        marksNote = marksLabel,
                        items = listOf(if (paper.isEnglish) "1. ..." else "1- ..."),
                    )
                ),
            )
            paper.copy(questions = paper.questions + newQuestion)
        }
    }

    fun rebalanceMarksEvenly() {
        updateCurrentPaper { paper ->
            if (paper.questions.isEmpty()) return@updateCurrentPaper paper
            val answerable = paper.answerableQuestionCount.coerceIn(1, paper.questions.size)
            val baseMark = paper.totalMarks / answerable
            val remainder = paper.totalMarks % answerable

            val updatedQuestions = paper.questions.mapIndexed { idx, q ->
                val qMark = if (idx < remainder) baseMark + 1 else baseMark
                val qLabel = if (paper.isEnglish) "($qMark Marks)" else "($qMark درجة)"

                val updatedBranches = if (q.branches.isNotEmpty()) {
                    val bCount = q.branches.size
                    val bBase = qMark / bCount
                    val bRem = qMark % bCount
                    q.branches.mapIndexed { bIdx, b ->
                        val bMark = if (bIdx < bRem) bBase + 1 else bBase
                        val bLabel = if (paper.isEnglish) "($bMark Marks)" else "($bMark درجات)"
                        b.copy(marks = bMark, marksNote = bLabel)
                    }
                } else {
                    q.branches
                }

                q.copy(
                    marks = qMark,
                    marksLabel = qLabel,
                    branches = updatedBranches,
                )
            }
            paper.copy(questions = updatedQuestions)
        }
    }

    fun openSavedExam(paper: ExamPaper) {
        _currentPaper.value = paper
        _generationState.value = ExamGenerationState.Ready(paper)
        _activeTab.value = AppTab.PREVIEW
    }

    fun deleteSavedExam(examId: String) {
        viewModelScope.launch {
            prefsRepo.deleteSavedExam(examId)
        }
    }

    fun exportWord(context: Context, paperOverride: ExamPaper? = null) {
        val paper = paperOverride ?: _currentPaper.value ?: return
        viewModelScope.launch {
            _isExporting.value = true
            _exportError.value = null
            try {
                val result = withContext(Dispatchers.IO) {
                    ExportStorageManager.exportWordDocx(context, paper)
                }
                _lastExportResult.value = result
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Word export failed", e)
                _exportError.value = "تعذر تصدير ملف Word: ${e.localizedMessage ?: "خطأ غير متوقع"}"
            } finally {
                _isExporting.value = false
            }
        }
    }

    fun exportPdf(context: Context, paperOverride: ExamPaper? = null) {
        val paper = paperOverride ?: _currentPaper.value ?: return
        viewModelScope.launch {
            _isExporting.value = true
            _exportError.value = null
            try {
                val result = withContext(Dispatchers.IO) {
                    ExportStorageManager.exportPdf(context, paper)
                }
                _lastExportResult.value = result
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "PDF export failed", e)
                _exportError.value = "تعذر تصدير ملف PDF: ${e.localizedMessage ?: "خطأ غير متوقع"}"
            } finally {
                _isExporting.value = false
            }
        }
    }

    fun dismissExportResult() {
        _lastExportResult.value = null
        _exportError.value = null
    }
}
