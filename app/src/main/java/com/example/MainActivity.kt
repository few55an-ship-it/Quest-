package com.example

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.export.ExportStorageManager
import com.example.ui.screens.BuilderScreen
import com.example.ui.screens.ExamPreviewScreen
import com.example.ui.screens.SavedExamsScreen
import com.example.ui.theme.IraqiExamTheme
import com.example.viewmodel.AppTab
import com.example.viewmodel.ExamBuilderViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before any UI or ViewModel creation
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            IraqiExamTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    IraqiExamApp()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IraqiExamApp(
    viewModel: ExamBuilderViewModel = viewModel(),
) {
    val context = LocalContext.current
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val config by viewModel.config.collectAsStateWithLifecycle()
    val generationState by viewModel.generationState.collectAsStateWithLifecycle()
    val currentPaper by viewModel.currentPaper.collectAsStateWithLifecycle()
    val isModifying by viewModel.isModifying.collectAsStateWithLifecycle()
    val modifyError by viewModel.modifyError.collectAsStateWithLifecycle()
    val isExporting by viewModel.isExporting.collectAsStateWithLifecycle()
    val lastExportResult by viewModel.lastExportResult.collectAsStateWithLifecycle()
    val exportError by viewModel.exportError.collectAsStateWithLifecycle()
    val savedExams by viewModel.savedExams.collectAsStateWithLifecycle()

    if (activeTab != AppTab.BUILDER) {
        BackHandler {
            viewModel.selectTab(AppTab.BUILDER)
        }
    }

    val openExported: (com.example.export.ExportedFileResult) -> Unit = { result ->
        try {
            val intent = ExportStorageManager.createOpenIntent(result)
            context.startActivity(Intent.createChooser(intent, "فتح الملف بواسطة"))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "لا يوجد تطبيق مثبت لفتح هذا النوع من الملفات.", Toast.LENGTH_SHORT).show()
        }
    }

    val shareExported: (com.example.export.ExportedFileResult) -> Unit = { result ->
        val shareIntent = ExportStorageManager.createShareIntent(result, result.fileName)
        context.startActivity(Intent.createChooser(shareIntent, "مشاركة ملف الأسئلة"))
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 840.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "منشئ الأسئلة العراقية",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = when (activeTab) {
                                    AppTab.BUILDER -> "إعداد الكليشة وتوزيع الدرجات"
                                    AppTab.PREVIEW -> "معاينة الورقة الرسمية والتصدير"
                                    AppTab.SAVED -> "أرشيف النماذج (${savedExams.size})"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.primary,
                    ),
                )
            },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        NavigationBarItem(
                            selected = activeTab == AppTab.BUILDER,
                            onClick = { viewModel.selectTab(AppTab.BUILDER) },
                            icon = {
                                Icon(
                                    imageVector = if (activeTab == AppTab.BUILDER) Icons.Rounded.EditNote else Icons.Outlined.EditNote,
                                    contentDescription = "إعداد الامتحان",
                                )
                            },
                            label = { Text("إعداد الامتحان") },
                            modifier = Modifier.testTag("nav_builder"),
                        )
                        NavigationBarItem(
                            selected = activeTab == AppTab.PREVIEW,
                            onClick = { viewModel.selectTab(AppTab.PREVIEW) },
                            icon = {
                                Icon(
                                    imageVector = if (activeTab == AppTab.PREVIEW) Icons.Rounded.Description else Icons.Outlined.Description,
                                    contentDescription = "الورقة الرسمية",
                                )
                            },
                            label = { Text("الورقة الرسمية") },
                            modifier = Modifier.testTag("nav_preview"),
                        )
                        NavigationBarItem(
                            selected = activeTab == AppTab.SAVED,
                            onClick = { viewModel.selectTab(AppTab.SAVED) },
                            icon = {
                                Icon(
                                    imageVector = if (activeTab == AppTab.SAVED) Icons.Rounded.FolderCopy else Icons.Outlined.FolderCopy,
                                    contentDescription = "المحفوظات",
                                )
                            },
                            label = { Text("المحفوظات") },
                            modifier = Modifier.testTag("nav_saved"),
                        )
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        NavigationRailItem(
                            selected = activeTab == AppTab.BUILDER,
                            onClick = { viewModel.selectTab(AppTab.BUILDER) },
                            icon = {
                                Icon(
                                    imageVector = if (activeTab == AppTab.BUILDER) Icons.Rounded.EditNote else Icons.Outlined.EditNote,
                                    contentDescription = "إعداد الامتحان",
                                )
                            },
                            label = { Text("إعداد") },
                        )
                        NavigationRailItem(
                            selected = activeTab == AppTab.PREVIEW,
                            onClick = { viewModel.selectTab(AppTab.PREVIEW) },
                            icon = {
                                Icon(
                                    imageVector = if (activeTab == AppTab.PREVIEW) Icons.Rounded.Description else Icons.Outlined.Description,
                                    contentDescription = "الورقة الرسمية",
                                )
                            },
                            label = { Text("الورقة") },
                        )
                        NavigationRailItem(
                            selected = activeTab == AppTab.SAVED,
                            onClick = { viewModel.selectTab(AppTab.SAVED) },
                            icon = {
                                Icon(
                                    imageVector = if (activeTab == AppTab.SAVED) Icons.Rounded.FolderCopy else Icons.Outlined.FolderCopy,
                                    contentDescription = "المحفوظات",
                                )
                            },
                            label = { Text("المحفوظة") },
                        )
                    }
                }

                when (activeTab) {
                    AppTab.BUILDER -> BuilderScreen(
                        config = config,
                        generationState = generationState,
                        onUpdateConfig = viewModel::updateConfig,
                        onSelectStage = viewModel::selectStage,
                        onTogglePattern = viewModel::togglePattern,
                        onApplyPreset = viewModel::applyQuickPreset,
                        onGenerateClick = viewModel::generateExam,
                        onViewReadyPaper = { viewModel.selectTab(AppTab.PREVIEW) },
                    )

                    AppTab.PREVIEW -> ExamPreviewScreen(
                        paper = currentPaper,
                        isModifying = isModifying,
                        modifyError = modifyError,
                        isExporting = isExporting,
                        lastExportResult = lastExportResult,
                        exportError = exportError,
                        onModifyWithAi = viewModel::modifyExamWithAi,
                        onDismissModifyError = viewModel::clearModifyError,
                        onUpdatePaper = viewModel::updateCurrentPaper,
                        onUpdateQuestion = viewModel::updateQuestion,
                        onDeleteQuestion = viewModel::deleteQuestion,
                        onAddQuestion = viewModel::addEmptyQuestion,
                        onRebalanceMarks = viewModel::rebalanceMarksEvenly,
                        onExportWord = { viewModel.exportWord(context) },
                        onExportPdf = { viewModel.exportPdf(context) },
                        onOpenExportedFile = openExported,
                        onShareExportedFile = shareExported,
                        onDismissExportResult = viewModel::dismissExportResult,
                        onGoToBuilder = { viewModel.selectTab(AppTab.BUILDER) },
                    )

                    AppTab.SAVED -> SavedExamsScreen(
                        savedExams = savedExams,
                        onOpenExam = viewModel::openSavedExam,
                        onExportWord = { paper ->
                            viewModel.openSavedExam(paper)
                            viewModel.exportWord(context, paper)
                        },
                        onExportPdf = { paper ->
                            viewModel.openSavedExam(paper)
                            viewModel.exportPdf(context, paper)
                        },
                        onDeleteExam = viewModel::deleteSavedExam,
                        onGoToBuilder = { viewModel.selectTab(AppTab.BUILDER) },
                    )
                }
            }
        }
    }
}
