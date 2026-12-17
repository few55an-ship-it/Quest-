package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.ExamBranch
import com.example.model.ExamPaper
import com.example.model.ExamQuestion

@Composable
fun EditHeaderDialog(
    paper: ExamPaper,
    onDismiss: () -> Unit,
    onSave: (ExamPaper) -> Unit,
) {
    var directorate by remember(paper) { mutableStateOf(paper.directorateHeader) }
    var school by remember(paper) { mutableStateOf(paper.schoolHeader) }
    var examTitle by remember(paper) { mutableStateOf(paper.examTitle) }
    var subjectLabel by remember(paper) { mutableStateOf(paper.subjectLabel) }
    var gradeSection by remember(paper) { mutableStateOf(paper.gradeAndSection) }
    var examDate by remember(paper) { mutableStateOf(paper.examDate) }
    var examTime by remember(paper) { mutableStateOf(paper.examTime) }
    var generalNote by remember(paper) { mutableStateOf(paper.generalNote) }
    var totalMarks by remember(paper) { mutableStateOf(paper.totalMarks.toString()) }
    var answerableCount by remember(paper) { mutableStateOf(paper.answerableQuestionCount.toString()) }
    var closingPhrase by remember(paper) { mutableStateOf(paper.closingPhrase) }
    var teacherSig by remember(paper) { mutableStateOf(paper.teacherSignature) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "تعديل الكليشة والدرجة الكلية",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = directorate,
                    onValueChange = { directorate = it },
                    label = { Text("المديرية العامة للتربية") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = school,
                    onValueChange = { school = it },
                    label = { Text("إدارة المدرسة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = examTitle,
                    onValueChange = { examTitle = it },
                    label = { Text("عنوان الامتحان") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = subjectLabel,
                    onValueChange = { subjectLabel = it },
                    label = { Text("المادة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = gradeSection,
                    onValueChange = { gradeSection = it },
                    label = { Text("الصف والشعبة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = examDate,
                        onValueChange = { examDate = it },
                        label = { Text("التاريخ") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = examTime,
                        onValueChange = { examTime = it },
                        label = { Text("الوقت") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = totalMarks,
                        onValueChange = { totalMarks = it.filter { c -> c.isDigit() } },
                        label = { Text("الدرجة الكلية") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = answerableCount,
                        onValueChange = { answerableCount = it.filter { c -> c.isDigit() } },
                        label = { Text("عدد الأسئلة المطلوب") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = generalNote,
                    onValueChange = { generalNote = it },
                    label = { Text("الملاحظة العامة") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = closingPhrase,
                    onValueChange = { closingPhrase = it },
                    label = { Text("عبارة الختام") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = teacherSig,
                    onValueChange = { teacherSig = it },
                    label = { Text("توقيع المدرس") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedTotal = totalMarks.toIntOrNull()?.coerceAtLeast(1) ?: paper.totalMarks
                    val parsedCount = answerableCount.toIntOrNull()
                        ?.coerceIn(1, paper.questions.size.coerceAtLeast(1))
                        ?: paper.answerableQuestionCount
                    onSave(
                        paper.copy(
                            directorateHeader = directorate,
                            schoolHeader = school,
                            examTitle = examTitle,
                            subjectLabel = subjectLabel,
                            gradeAndSection = gradeSection,
                            examDate = examDate,
                            examTime = examTime,
                            generalNote = generalNote,
                            totalMarks = parsedTotal,
                            answerableQuestionCount = parsedCount,
                            closingPhrase = closingPhrase,
                            teacherSignature = teacherSig,
                        )
                    )
                }
            ) {
                Text("حفظ التعديلات")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        },
    )
}

@Composable
fun EditQuestionDialog(
    question: ExamQuestion,
    isEnglish: Boolean,
    onDismiss: () -> Unit,
    onSave: (ExamQuestion) -> Unit,
) {
    var numberLabel by remember(question) { mutableStateOf(question.numberLabel) }
    var marksText by remember(question) { mutableStateOf(question.marks.toString()) }
    var marksLabel by remember(question) { mutableStateOf(question.marksLabel) }
    var stem by remember(question) { mutableStateOf(question.stem) }
    val branches = remember(question) {
        mutableStateListOf<ExamBranch>().apply { addAll(question.branches) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "تعديل ${question.numberLabel}",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = numberLabel,
                        onValueChange = { numberLabel = it },
                        label = { Text("الترقيم") },
                        singleLine = true,
                        modifier = Modifier.weight(0.9f),
                    )
                    OutlinedTextField(
                        value = marksText,
                        onValueChange = { raw ->
                            val clean = raw.filter { it.isDigit() }
                            marksText = clean
                            val num = clean.toIntOrNull()
                            if (num != null) {
                                marksLabel = if (isEnglish) "($num Marks)" else "($num درجة)"
                            }
                        },
                        label = { Text("الدرجة") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.8f),
                    )
                    OutlinedTextField(
                        value = marksLabel,
                        onValueChange = { marksLabel = it },
                        label = { Text("نص الدرجة") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f),
                    )
                }

                OutlinedTextField(
                    value = stem,
                    onValueChange = { stem = it },
                    label = { Text("مقدمة السؤال (اختياري)") },
                    modifier = Modifier.fillMaxWidth(),
                )

                Text(
                    text = "الأفرع والفقرات",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )

                branches.forEachIndexed { idx, branch ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "فرع ${idx + 1}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                                if (branches.size > 1) {
                                    IconButton(onClick = { branches.removeAt(idx) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "حذف الفرع",
                                            tint = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = branch.label,
                                    onValueChange = { v -> branches[idx] = branch.copy(label = v) },
                                    label = { Text("الحرف") },
                                    singleLine = true,
                                    modifier = Modifier.weight(0.7f),
                                )
                                OutlinedTextField(
                                    value = branch.marksNote,
                                    onValueChange = { v -> branches[idx] = branch.copy(marksNote = v) },
                                    label = { Text("درجة الفرع") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1.3f),
                                )
                            }
                            OutlinedTextField(
                                value = branch.instruction,
                                onValueChange = { v -> branches[idx] = branch.copy(instruction = v) },
                                label = { Text("صيغة الفرع") },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = branch.choiceNote,
                                onValueChange = { v -> branches[idx] = branch.copy(choiceNote = v) },
                                label = { Text("ملاحظة التخيير (اختياري)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = branch.items.joinToString("\n"),
                                onValueChange = { raw ->
                                    val lines = raw.lines().filter { it.isNotBlank() }
                                    branches[idx] = branch.copy(items = lines)
                                },
                                label = { Text("النقاط / الفقرات (كل فقرة في سطر)") },
                                minLines = 3,
                                maxLines = 8,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        val nextChar = if (isEnglish) {
                            "${('A' + branches.size)} -"
                        } else {
                            when (branches.size) {
                                0 -> "أ -"
                                1 -> "ب -"
                                2 -> "جـ -"
                                else -> "د -"
                            }
                        }
                        branches.add(
                            ExamBranch(
                                label = nextChar,
                                instruction = if (isEnglish) "Answer the following:" else "أجب عما يأتي:",
                                marks = 5,
                                marksNote = if (isEnglish) "(5 Marks)" else "(5 درجات)",
                                items = listOf(if (isEnglish) "1. ..." else "1- ..."),
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Text(" إضافة فرع جديد")
                }
                Spacer(modifier = Modifier.height(4.dp))
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedMarks = marksText.toIntOrNull() ?: question.marks
                    onSave(
                        question.copy(
                            numberLabel = numberLabel,
                            marks = parsedMarks,
                            marksLabel = marksLabel,
                            stem = stem,
                            branches = branches.toList(),
                        )
                    )
                }
            ) {
                Text("حفظ السؤال")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        },
    )
}
