package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.ExamConfig
import com.example.model.IraqiCurriculumCatalog
import com.example.model.IraqiExamType
import com.example.model.LeavePolicy
import com.example.model.QuestionPattern
import com.example.viewmodel.ExamGenerationState

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun BuilderScreen(
    config: ExamConfig,
    generationState: ExamGenerationState,
    onUpdateConfig: ((ExamConfig) -> ExamConfig) -> Unit,
    onSelectStage: (String) -> Unit,
    onTogglePattern: (QuestionPattern) -> Unit,
    onApplyPreset: (IraqiExamType, Int, Int, LeavePolicy, String, String?) -> Unit,
    onGenerateClick: () -> Unit,
    onViewReadyPaper: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    val gradesForStage = IraqiCurriculumCatalog.stagesAndGrades[config.stageCategory].orEmpty()
    var gradeDropdownExpanded by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Hero Supervisor Banner
            SupervisorHeroBanner(
                hasReadyPaper = generationState is ExamGenerationState.Ready,
                onViewReadyPaper = onViewReadyPaper,
            )

            // Quick Templates
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "قوالب سريعة جاهزة",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    QuickPresetChip(
                        label = "نصف السنة (100 درجة)",
                        onClick = {
                            onApplyPreset(
                                IraqiExamType.MID_YEAR,
                                100,
                                6,
                                LeavePolicy.LEAVE_ONE_QUESTION,
                                "ساعتان",
                                null,
                            )
                        },
                    )
                    QuickPresetChip(
                        label = "امتحان شهري (20 درجة)",
                        onClick = {
                            onApplyPreset(
                                IraqiExamType.FIRST_MONTH,
                                20,
                                4,
                                LeavePolicy.ANSWER_ALL,
                                "ساعة واحدة",
                                null,
                            )
                        },
                    )
                    QuickPresetChip(
                        label = "اختبار يومي (15 درجة)",
                        onClick = {
                            onApplyPreset(
                                IraqiExamType.SECOND_MONTH,
                                15,
                                3,
                                LeavePolicy.ANSWER_ALL,
                                "45 دقيقة",
                                null,
                            )
                        },
                    )
                    QuickPresetChip(
                        label = "نموذج إنكليزي (100 درجة)",
                        onClick = {
                            onApplyPreset(
                                IraqiExamType.MID_YEAR,
                                100,
                                5,
                                LeavePolicy.BRANCH_CHOICE,
                                "ساعتان",
                                "اللغة الإنكليزية",
                            )
                        },
                    )
                }
            }

            // Section 1: Stage, Grade, Subject
            FormSectionCard(
                title = "1. المرحلة والصف والمادة",
                icon = Icons.Rounded.School,
            ) {
                Text(
                    text = "المرحلة الدراسية",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IraqiCurriculumCatalog.stagesAndGrades.keys.forEach { stage ->
                        val selected = config.stageCategory == stage
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectStage(stage) },
                            label = { Text(stage) },
                            leadingIcon = if (selected) {
                                { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                            modifier = Modifier.testTag("stage_chip_$stage"),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ExposedDropdownMenuBox(
                        expanded = gradeDropdownExpanded,
                        onExpandedChange = { gradeDropdownExpanded = !gradeDropdownExpanded },
                        modifier = Modifier.weight(1.7f),
                    ) {
                        OutlinedTextField(
                            value = config.gradeName,
                            onValueChange = { value -> onUpdateConfig { it.copy(gradeName = value) } },
                            label = { Text("الصف الدراسي") },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = gradeDropdownExpanded)
                            },
                            singleLine = true,
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryEditable)
                                .fillMaxWidth()
                                .testTag("grade_input"),
                        )
                        ExposedDropdownMenu(
                            expanded = gradeDropdownExpanded,
                            onDismissRequest = { gradeDropdownExpanded = false },
                        ) {
                            gradesForStage.forEach { grade ->
                                DropdownMenuItem(
                                    text = { Text(grade) },
                                    onClick = {
                                        onUpdateConfig { it.copy(gradeName = grade) }
                                        gradeDropdownExpanded = false
                                    },
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = config.section,
                        onValueChange = { value -> onUpdateConfig { it.copy(section = value) } },
                        label = { Text("الشعبة") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(0.8f)
                            .testTag("section_input"),
                    )
                }

                OutlinedTextField(
                    value = config.subject,
                    onValueChange = { value -> onUpdateConfig { it.copy(subject = value) } },
                    label = { Text("اسم المادة الدراسية") },
                    placeholder = { Text("مثلاً: الفيزياء، الرياضيات، اللغة العربية...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("subject_input"),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IraqiCurriculumCatalog.commonSubjects.forEach { subj ->
                        FilterChip(
                            selected = config.subject == subj,
                            onClick = { onUpdateConfig { it.copy(subject = subj) } },
                            label = { Text(subj, style = MaterialTheme.typography.labelMedium) },
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ترقيم ونمط لغة إنكليزية (Q1 / A, B, C)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = "يتفعل تلقائياً عند اختيار اللغة الإنكليزية",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = config.effectiveIsEnglish,
                        onCheckedChange = { checked ->
                            onUpdateConfig { it.copy(forceEnglishLayout = checked) }
                        },
                        modifier = Modifier.testTag("english_layout_switch"),
                    )
                }
            }

            // Section 2: Official Header & Exam Type
            FormSectionCard(
                title = "2. كليشة الأسئلة الرسمية",
                icon = Icons.Rounded.Description,
            ) {
                Text(
                    text = "نوع الامتحان",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IraqiExamType.entries.forEach { type ->
                        val selected = config.examType == type
                        FilterChip(
                            selected = selected,
                            onClick = { onUpdateConfig { it.copy(examType = type) } },
                            label = { Text(type.arabicLabel) },
                            leadingIcon = if (selected) {
                                { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null,
                        )
                    }
                }

                OutlinedTextField(
                    value = config.directorate,
                    onValueChange = { value -> onUpdateConfig { it.copy(directorate = value) } },
                    label = { Text("المديرية العامة للتربية") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("directorate_input"),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = config.schoolName,
                        onValueChange = { value -> onUpdateConfig { it.copy(schoolName = value) } },
                        label = { Text("إدارة المدرسة") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("school_input"),
                    )
                    OutlinedTextField(
                        value = config.teacherName,
                        onValueChange = { value -> onUpdateConfig { it.copy(teacherName = value) } },
                        label = { Text("مدرس المادة") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("teacher_input"),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = config.academicYear,
                        onValueChange = { value -> onUpdateConfig { it.copy(academicYear = value) } },
                        label = { Text("العام الدراسي") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = config.examDate,
                        onValueChange = { value -> onUpdateConfig { it.copy(examDate = value) } },
                        label = { Text("التاريخ") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = config.duration,
                        onValueChange = { value -> onUpdateConfig { it.copy(duration = value) } },
                        label = { Text("الوقت") },
                        singleLine = true,
                        modifier = Modifier.weight(0.9f),
                    )
                }
            }

            // Section 3: Topics, Question Count, Marks Control
            FormSectionCard(
                title = "3. الفصول وتوزيع الدرجات",
                icon = Icons.Rounded.MenuBook,
            ) {
                OutlinedTextField(
                    value = config.topics,
                    onValueChange = { value -> onUpdateConfig { it.copy(topics = value) } },
                    label = { Text("الفصول أو المواضيع المطلوبة في الامتحان") },
                    placeholder = { Text("مثلاً: الفصل الأول (المتسعات) والفصل الثاني (الحث الكهرومغناطيسي)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("topics_input"),
                )

                // Question count stepper + total marks
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.weight(1.1f),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = "عدد الأسئلة الكلي",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                IconButton(
                                    onClick = {
                                        onUpdateConfig {
                                            it.copy(questionCount = (it.questionCount - 1).coerceAtLeast(1))
                                        }
                                    },
                                    modifier = Modifier.testTag("dec_questions_btn"),
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "إنقاص عدد الأسئلة")
                                }
                                Text(
                                    text = "${config.questionCount}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                IconButton(
                                    onClick = {
                                        onUpdateConfig {
                                            it.copy(questionCount = (it.questionCount + 1).coerceAtMost(10))
                                        }
                                    },
                                    modifier = Modifier.testTag("inc_questions_btn"),
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "زيادة عدد الأسئلة")
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = config.totalMarks.toString(),
                        onValueChange = { raw ->
                            val parsed = raw.filter { it.isDigit() }.toIntOrNull() ?: 0
                            onUpdateConfig { it.copy(totalMarks = parsed.coerceIn(0, 200)) }
                        },
                        label = { Text("الدرجة الكلية") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(0.9f)
                            .testTag("total_marks_input"),
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IraqiCurriculumCatalog.commonTotalMarks.forEach { mark ->
                        FilterChip(
                            selected = config.totalMarks == mark,
                            onClick = { onUpdateConfig { it.copy(totalMarks = mark) } },
                            label = { Text("$mark درجة") },
                        )
                    }
                }

                Text(
                    text = "نظام الترك والتخيير",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    LeavePolicy.entries.forEach { policy ->
                        val selected = config.leavePolicy == policy
                        FilterChip(
                            selected = selected,
                            onClick = { onUpdateConfig { it.copy(leavePolicy = policy) } },
                            label = { Text(policy.arabicLabel) },
                            leadingIcon = if (selected) {
                                { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null,
                        )
                    }
                }

                OutlinedTextField(
                    value = config.customDistributionNote,
                    onValueChange = { value -> onUpdateConfig { it.copy(customDistributionNote = value) } },
                    label = { Text("توزيع مخصص للدرجات (اختياري)") },
                    placeholder = { Text("اتركه فارغاً للتوزيع الرياضي التلقائي المتساوي") },
                    singleLine = false,
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // Section 4: Iraqi Question Patterns
            FormSectionCard(
                title = "4. أنماط الأسئلة والمستوى",
                icon = Icons.Rounded.Tune,
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    QuestionPattern.entries.forEach { pattern ->
                        val selected = pattern in config.selectedPatterns
                        FilterChip(
                            selected = selected,
                            onClick = { onTogglePattern(pattern) },
                            label = { Text(pattern.arabicLabel, style = MaterialTheme.typography.labelMedium) },
                            leadingIcon = if (selected) {
                                { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null,
                        )
                    }
                }

                OutlinedTextField(
                    value = config.difficultyNote,
                    onValueChange = { value -> onUpdateConfig { it.copy(difficultyNote = value) } },
                    label = { Text("مستوى الأسئلة والفروق الفردية") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // Error display
            AnimatedVisibility(visible = generationState is ExamGenerationState.Error) {
                val errMsg = (generationState as? ExamGenerationState.Error)?.message.orEmpty()
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                    ),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = "خطأ",
                            tint = MaterialTheme.colorScheme.error,
                        )
                        Text(
                            text = errMsg,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Primary Generate CTA
            val isLoading = generationState is ExamGenerationState.Loading
            Button(
                onClick = onGenerateClick,
                enabled = !isLoading,
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(vertical = 16.dp, horizontal = 20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("generate_exam_button"),
            ) {
                if (isLoading) {
                    val loading = generationState as ExamGenerationState.Loading
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.4.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = loading.statusText,
                        style = MaterialTheme.typography.labelLarge,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "توليد نموذج الأسئلة الرسمي",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SupervisorHeroBanner(
    hasReadyPaper: Boolean,
    onViewReadyPaper: () -> Unit,
) {
    val gradient = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.tertiary,
        )
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(gradient)
            .padding(18.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.School,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "المشرف التربوي الذكي",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Text(
                        text = "المنهج العراقي الرسمي 2026 - 2027",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                    )
                }
            }
            Text(
                text = "انا جاهز، يرجى تزويدي بتفاصيل الامتحان لكتابة الأسئلة وتوزيع الدرجات بدقة وتجهيز ملفي Word و PDF للطباعة.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.94f),
            )
            if (hasReadyPaper) {
                OutlinedButton(
                    onClick = onViewReadyPaper,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier.testTag("open_current_preview_button"),
                ) {
                    Text("فتح الورقة الحالية للمعاينة والتصدير")
                }
            }
        }
    }
}

@Composable
private fun QuickPresetChip(
    label: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        )
    }
}

@Composable
private fun FormSectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit,
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            content()
        }
    }
}
