package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.export.ExportedFileResult
import com.example.model.ExamPaper
import com.example.model.ExamQuestion
import com.example.ui.theme.AmiriFontFamily

@Composable
fun ExamPreviewScreen(
    paper: ExamPaper?,
    isModifying: Boolean,
    modifyError: String?,
    isExporting: Boolean,
    lastExportResult: ExportedFileResult?,
    exportError: String?,
    onModifyWithAi: (String) -> Unit,
    onDismissModifyError: () -> Unit,
    onUpdatePaper: ((ExamPaper) -> ExamPaper) -> Unit,
    onUpdateQuestion: (ExamQuestion) -> Unit,
    onDeleteQuestion: (String) -> Unit,
    onAddQuestion: () -> Unit,
    onRebalanceMarks: () -> Unit,
    onExportWord: () -> Unit,
    onExportPdf: () -> Unit,
    onOpenExportedFile: (ExportedFileResult) -> Unit,
    onShareExportedFile: (ExportedFileResult) -> Unit,
    onDismissExportResult: () -> Unit,
    onGoToBuilder: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (paper == null) {
        EmptyPreviewState(onGoToBuilder = onGoToBuilder, modifier = modifier)
        return
    }

    var showEditHeader by remember { mutableStateOf(false) }
    var editingQuestion by remember { mutableStateOf<ExamQuestion?>(null) }
    var aiEditInput by remember { mutableStateOf("") }

    val effectiveSum = paper.effectiveExpectedTotal()
    val marksBalanced = effectiveSum == paper.totalMarks

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 780.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 1. Export & Marks Audit Card
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Marks Status + Quick Toolbar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (marksBalanced) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = if (marksBalanced) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = if (marksBalanced) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.secondary
                                    },
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "المجموع الفعلي: $effectiveSum / ${paper.totalMarks} درجة",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (marksBalanced) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    },
                                )
                            }
                        }

                        if (!marksBalanced) {
                            TextButton(
                                onClick = onRebalanceMarks,
                                modifier = Modifier.testTag("rebalance_marks_button"),
                            ) {
                                Icon(Icons.Rounded.Balance, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("موازنة الدرجات")
                            }
                        }
                    }

                    // Word & PDF Export Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = onExportWord,
                            enabled = !isExporting,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                            ),
                            contentPadding = PaddingValues(vertical = 12.dp, horizontal = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_word_button"),
                        ) {
                            Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(19.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تنزيل Word (.docx)", style = MaterialTheme.typography.labelLarge)
                        }

                        Button(
                            onClick = onExportPdf,
                            enabled = !isExporting,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                            ),
                            contentPadding = PaddingValues(vertical = 12.dp, horizontal = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_pdf_button"),
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(19.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تنزيل PDF (A4)", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    // Edit Header & Add Question
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { showEditHeader = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("edit_header_button"),
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تعديل الكليشة")
                        }
                        OutlinedButton(
                            onClick = onAddQuestion,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("add_question_button"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("إضافة سؤال")
                        }
                    }
                }
            }

            // Export Result Banner
            AnimatedVisibility(visible = lastExportResult != null || exportError != null) {
                if (exportError != null) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = exportError,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = onDismissExportResult) {
                                Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                            }
                        }
                    }
                } else if (lastExportResult != null) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("export_success_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = "تم تجهيز الملف بنجاح",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                                IconButton(onClick = onDismissExportResult) {
                                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                                }
                            }
                            Text(
                                text = lastExportResult.savedLocationText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onOpenExportedFile(lastExportResult) },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("فتح الملف")
                                }
                                OutlinedButton(
                                    onClick = { onShareExportedFile(lastExportResult) },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("مشاركة / إرسال")
                                }
                            }
                        }
                    }
                }
            }

            // 2. AI Revision Prompt Bar
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "تعديل الأسئلة أو الدرجات بالذكاء الاصطناعي",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = aiEditInput,
                            onValueChange = { aiEditInput = it },
                            placeholder = {
                                Text("مثلاً: اجعل الدرجة من 50، أو بدّل السؤال الثاني...")
                            },
                            singleLine = true,
                            enabled = !isModifying,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ai_modify_input"),
                        )
                        IconButton(
                            onClick = {
                                val text = aiEditInput
                                aiEditInput = ""
                                onModifyWithAi(text)
                            },
                            enabled = !isModifying && aiEditInput.isNotBlank(),
                            modifier = Modifier.testTag("ai_modify_send_button"),
                        ) {
                            if (isModifying) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = "إرسال التعديل",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                    if (modifyError != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = modifyError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = onDismissModifyError) {
                                Text("إخفاء")
                            }
                        }
                    }
                }
            }

            // 3. Official Printable Iraqi Exam Sheet Preview
            OfficialExamPaperSheet(
                paper = paper,
                onEditQuestion = { editingQuestion = it },
                onDeleteQuestion = onDeleteQuestion,
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showEditHeader) {
        EditHeaderDialog(
            paper = paper,
            onDismiss = { showEditHeader = false },
            onSave = { updated ->
                onUpdatePaper { updated }
                showEditHeader = false
            },
        )
    }

    val qToEdit = editingQuestion
    if (qToEdit != null) {
        EditQuestionDialog(
            question = qToEdit,
            isEnglish = paper.isEnglish,
            onDismiss = { editingQuestion = null },
            onSave = { updatedQ ->
                onUpdateQuestion(updatedQ)
                editingQuestion = null
            },
        )
    }
}

@Composable
private fun OfficialExamPaperSheet(
    paper: ExamPaper,
    onEditQuestion: (ExamQuestion) -> Unit,
    onDeleteQuestion: (String) -> Unit,
) {
    val paperSurfaceColor = Color(0xFFFFFEFA)
    val inkColor = Color(0xFF151815)
    val emeraldFrame = Color(0xFF143F2C)
    val goldAccent = Color(0xFF8C661A)

    Surface(
        shape = RoundedCornerShape(6.dp),
        color = paperSurfaceColor,
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(2.dp, emeraldFrame, RoundedCornerShape(6.dp))
            .padding(4.dp)
            .border(0.8.dp, goldAccent, RoundedCornerShape(3.dp)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Official 3-Column Iraqi Header Table (always RTL)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .border(1.dp, emeraldFrame)
                        .padding(vertical = 8.dp, horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Right column
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.Start,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = paper.countryHeader,
                            fontFamily = AmiriFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = emeraldFrame,
                        )
                        Text(
                            text = paper.ministryHeader,
                            fontFamily = AmiriFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = emeraldFrame,
                        )
                        Text(
                            text = paper.directorateHeader,
                            fontFamily = AmiriFontFamily,
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            color = inkColor,
                        )
                        Text(
                            text = paper.schoolHeader,
                            fontFamily = AmiriFontFamily,
                            fontSize = 11.sp,
                            color = inkColor,
                        )
                    }

                    VerticalDivider(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(horizontal = 6.dp),
                        color = emeraldFrame.copy(alpha = 0.35f),
                    )

                    // Center column
                    Column(
                        modifier = Modifier.weight(1.1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = paper.examTitle,
                            fontFamily = AmiriFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            textAlign = TextAlign.Center,
                            color = emeraldFrame,
                        )
                        Text(
                            text = paper.subjectLabel,
                            fontFamily = AmiriFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            color = goldAccent,
                        )
                    }

                    VerticalDivider(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(horizontal = 6.dp),
                        color = emeraldFrame.copy(alpha = 0.35f),
                    )

                    // Left column
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = paper.gradeAndSection,
                            fontFamily = AmiriFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            textAlign = TextAlign.End,
                            color = emeraldFrame,
                        )
                        Text(
                            text = "التاريخ: ${paper.examDate}",
                            fontFamily = AmiriFontFamily,
                            fontSize = 11.sp,
                            textAlign = TextAlign.End,
                            color = inkColor,
                        )
                        Text(
                            text = "الوقت: ${paper.examTime}",
                            fontFamily = AmiriFontFamily,
                            fontSize = 11.sp,
                            textAlign = TextAlign.End,
                            color = inkColor,
                        )
                    }
                }

                // General Note Bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFF3EFE4), RoundedCornerShape(4.dp))
                        .border(0.7.dp, goldAccent.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = paper.generalNote,
                        fontFamily = AmiriFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        color = emeraldFrame,
                    )
                }
            }

            HorizontalDivider(color = emeraldFrame.copy(alpha = 0.3f))

            // Questions Section (RTL for Arabic, LTR for English)
            val contentDirection = if (paper.isEnglish) LayoutDirection.Ltr else LayoutDirection.Rtl
            CompositionLocalProvider(LocalLayoutDirection provides contentDirection) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    paper.questions.forEach { question ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFFAF9F5), RoundedCornerShape(6.dp))
                                .border(0.6.dp, Color(0xFFE0DDD2), RoundedCornerShape(6.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = question.numberLabel,
                                        fontFamily = AmiriFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 17.sp,
                                        color = emeraldFrame,
                                    )
                                    if (question.stem.isNotBlank()) {
                                        Text(
                                            text = question.stem,
                                            fontFamily = AmiriFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = inkColor,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                    }
                                    Text(
                                        text = question.marksLabel,
                                        fontFamily = AmiriFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = goldAccent,
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onEditQuestion(question) },
                                        modifier = Modifier.testTag("edit_question_${question.id}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = "تعديل السؤال",
                                            tint = emeraldFrame,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    if (paper.questions.size > 1) {
                                        IconButton(
                                            onClick = { onDeleteQuestion(question.id) },
                                            modifier = Modifier.testTag("delete_question_${question.id}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "حذف السؤال",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }

                            question.branches.forEach { branch ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    val branchLine = buildString {
                                        if (branch.label.isNotBlank()) {
                                            append(branch.label)
                                            append(" ")
                                        }
                                        append(branch.instruction)
                                        if (branch.marksNote.isNotBlank()) {
                                            append("  ")
                                            append(branch.marksNote)
                                        }
                                    }
                                    Text(
                                        text = branchLine,
                                        fontFamily = AmiriFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        lineHeight = 22.sp,
                                        color = inkColor,
                                    )
                                    if (branch.choiceNote.isNotBlank()) {
                                        Text(
                                            text = "(${branch.choiceNote})",
                                            fontFamily = AmiriFontFamily,
                                            fontStyle = FontStyle.Italic,
                                            fontSize = 13.sp,
                                            color = Color(0xFF295A60),
                                        )
                                    }
                                    branch.items.forEach { item ->
                                        Text(
                                            text = item,
                                            fontFamily = AmiriFontFamily,
                                            fontSize = 14.5.sp,
                                            lineHeight = 22.sp,
                                            color = inkColor,
                                            modifier = Modifier.padding(start = 12.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = goldAccent.copy(alpha = 0.45f))

            // Closing Phrase
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "✦  ${paper.closingPhrase}  ✦",
                    fontFamily = AmiriFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = emeraldFrame,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = paper.teacherSignature,
                    fontFamily = AmiriFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = Color(0xFF444842),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun EmptyPreviewState(
    onGoToBuilder: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
            modifier = Modifier.size(72.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Print,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(36.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "لا توجد ورقة أسئلة جاهزة للمعاينة",
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "قم بإدخال الصف والمادة والفصول المطلوبة في تبويب إعداد الامتحان لتوليد الورقة الرسمية وتنزيلها بصيغتي Word و PDF.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(20.dp))
        Button(onClick = onGoToBuilder) {
            Text("الانتقال إلى إعداد الامتحان")
        }
    }
}
