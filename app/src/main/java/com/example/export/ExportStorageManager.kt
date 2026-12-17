package com.example.export

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.model.ExamPaper
import java.io.File

data class ExportedFileResult(
    val fileName: String,
    val mimeType: String,
    val shareUri: Uri,
    val savedLocationText: String,
)

object ExportStorageManager {

    const val MIME_DOCX = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    const val MIME_PDF = "application/pdf"

    fun exportWordDocx(context: Context, paper: ExamPaper): ExportedFileResult {
        val bytes = WordDocxExporter.generateDocxBytes(paper)
        val fileName = buildSafeFileName(paper, "docx")
        return persistAndShareUri(context, fileName, MIME_DOCX, bytes)
    }

    fun exportPdf(context: Context, paper: ExamPaper): ExportedFileResult {
        val bytes = PdfExamExporter.generatePdfBytes(context, paper)
        val fileName = buildSafeFileName(paper, "pdf")
        return persistAndShareUri(context, fileName, MIME_PDF, bytes)
    }

    fun createOpenIntent(result: ExportedFileResult): Intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(result.shareUri, result.mimeType)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    fun createShareIntent(result: ExportedFileResult, title: String): Intent = Intent(Intent.ACTION_SEND).apply {
        type = result.mimeType
        putExtra(Intent.EXTRA_STREAM, result.shareUri)
        putExtra(Intent.EXTRA_SUBJECT, title)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    private fun buildSafeFileName(paper: ExamPaper, ext: String): String {
        val subjectClean = paper.subjectLabel
            .replace("المادة:", "")
            .replace(Regex("[^\\p{L}\\p{N}_-]+"), "_")
            .trim('_')
            .ifBlank { "Exam" }
        val gradeClean = paper.gradeAndSection
            .replace("الصف والشعبة:", "")
            .replace(Regex("[^\\p{L}\\p{N}_-]+"), "_")
            .trim('_')
            .ifBlank { "Iraqi" }
        val timestamp = (paper.createdAtMillis / 1000L) % 100000L
        return "اسئلة_${subjectClean}_${gradeClean}_$timestamp.$ext"
    }

    private fun persistAndShareUri(
        context: Context,
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
    ): ExportedFileResult {
        val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }
        val internalFile = File(exportsDir, fileName)
        internalFile.writeBytes(bytes)

        val authority = "${context.packageName}.fileprovider"
        val shareUri = FileProvider.getUriForFile(context, authority, internalFile)

        val locationLabel = saveToDownloadsIfSupported(context, fileName, mimeType, bytes)
            ?: "تم الحفظ في مجلد التطبيق وجاهز للمشاركة"

        return ExportedFileResult(
            fileName = fileName,
            mimeType = mimeType,
            shareUri = shareUri,
            savedLocationText = locationLabel,
        )
    }

    private fun saveToDownloadsIfSupported(
        context: Context,
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
    ): String? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, mimeType)
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/IraqiExams")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: return@runCatching null
                resolver.openOutputStream(uri)?.use { out ->
                    out.write(bytes)
                }
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                "تم التنزيل إلى: Downloads/IraqiExams/$fileName"
            } else {
                val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                if (downloadsDir != null && (downloadsDir.exists() || downloadsDir.mkdirs())) {
                    val outFile = File(downloadsDir, fileName)
                    outFile.writeBytes(bytes)
                    "تم التنزيل إلى: Downloads/$fileName"
                } else {
                    null
                }
            }
        }.getOrNull()
    }
}
