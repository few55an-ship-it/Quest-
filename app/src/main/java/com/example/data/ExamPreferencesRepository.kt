package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.ExamPaper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.examDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "iraqi_exam_prefs"
)

data class TeacherProfileDefaults(
    val directorate: String = "المديرية العامة للتربية في بغداد / الرصافة الأولى",
    val schoolName: String = "ثانوية المتميزين",
    val teacherName: String = "مدرس المادة",
    val academicYear: String = "2026 - 2027",
)

class ExamPreferencesRepository(private val context: Context) {
    private object Keys {
        val DIRECTORATE = stringPreferencesKey("directorate")
        val SCHOOL_NAME = stringPreferencesKey("school_name")
        val TEACHER_NAME = stringPreferencesKey("teacher_name")
        val ACADEMIC_YEAR = stringPreferencesKey("academic_year")
        val SAVED_EXAMS_JSON = stringPreferencesKey("saved_exams_json")
    }

    val teacherDefaults: Flow<TeacherProfileDefaults> = context.examDataStore.data.map { prefs ->
        TeacherProfileDefaults(
            directorate = prefs[Keys.DIRECTORATE]
                ?: "المديرية العامة للتربية في بغداد / الرصافة الأولى",
            schoolName = prefs[Keys.SCHOOL_NAME] ?: "ثانوية المتميزين",
            teacherName = prefs[Keys.TEACHER_NAME] ?: "مدرس المادة",
            academicYear = prefs[Keys.ACADEMIC_YEAR] ?: "2026 - 2027",
        )
    }

    val savedExams: Flow<List<ExamPaper>> = context.examDataStore.data.map { prefs ->
        val raw = prefs[Keys.SAVED_EXAMS_JSON] ?: return@map emptyList()
        runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { idx ->
                ExamPaper.fromJson(arr.getJSONObject(idx))
            }.sortedByDescending { it.createdAtMillis }
        }.getOrDefault(emptyList())
    }

    suspend fun saveTeacherDefaults(defaults: TeacherProfileDefaults) {
        context.examDataStore.edit { prefs ->
            prefs[Keys.DIRECTORATE] = defaults.directorate
            prefs[Keys.SCHOOL_NAME] = defaults.schoolName
            prefs[Keys.TEACHER_NAME] = defaults.teacherName
            prefs[Keys.ACADEMIC_YEAR] = defaults.academicYear
        }
    }

    suspend fun saveOrUpdateExam(paper: ExamPaper) {
        context.examDataStore.edit { prefs ->
            val currentList = runCatching {
                val raw = prefs[Keys.SAVED_EXAMS_JSON] ?: "[]"
                val arr = JSONArray(raw)
                (0 until arr.length()).map { ExamPaper.fromJson(arr.getJSONObject(it)) }
            }.getOrDefault(emptyList()).toMutableList()

            currentList.removeAll { it.id == paper.id }
            currentList.add(0, paper)
            val trimmed = currentList.take(25)
            val outArr = JSONArray().apply {
                trimmed.forEach { put(it.toJson()) }
            }
            prefs[Keys.SAVED_EXAMS_JSON] = outArr.toString()
        }
    }

    suspend fun deleteSavedExam(examId: String) {
        context.examDataStore.edit { prefs ->
            val raw = prefs[Keys.SAVED_EXAMS_JSON] ?: return@edit
            val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return@edit
            val outArr = JSONArray()
            for (i in 0 until arr.length()) {
                val obj: JSONObject = arr.getJSONObject(i)
                if (obj.optString("id") != examId) {
                    outArr.put(obj)
                }
            }
            prefs[Keys.SAVED_EXAMS_JSON] = outArr.toString()
        }
    }
}
