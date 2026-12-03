package kz.kush

import android.system.Os
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class AndroidTrainingDataFile(private val file: File) {
    fun read(): String? = file.takeIf(File::exists)?.readText(Charsets.UTF_8)

    fun replace(value: String) {
        val staging = File(file.parentFile, "${file.name}.new")
        try {
            FileOutputStream(staging).use {
                it.write(value.encodeToByteArray())
                it.fd.sync()
            }
            Os.rename(staging.absolutePath, file.absolutePath)
        } finally {
            staging.delete()
        }
    }
}

@Composable
internal fun rememberAndroidBackupPicker(onResult: (BackupFileResult) -> Unit): BackupFileActions {
    val callback by rememberUpdatedState(onResult)
    val resolver = LocalContext.current.contentResolver
    val scope = rememberCoroutineScope()
    var pending by remember { mutableStateOf<String?>(null) }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) callback(BackupFileResult.Cancelled)
        else scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val stream = requireNotNull(resolver.openInputStream(uri))
                    BackupFileResult.Opened(stream.use { it.readBackup() })
                }.getOrElse { BackupFileResult.ReadFailed }
            }
            callback(result)
        }
    }
    val create = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val content = pending
        pending = null
        if (uri == null) callback(BackupFileResult.Cancelled)
        else if (content == null) callback(BackupFileResult.WriteFailed)
        else scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val stream = requireNotNull(resolver.openOutputStream(uri, "wt"))
                    stream.use { it.write(content.encodeToByteArray()) }
                    BackupFileResult.Saved
                }.getOrElse { BackupFileResult.WriteFailed }
            }
            callback(result)
        }
    }
    return BackupFileActions(
        open = {
            try { open.launch(arrayOf("*/*")) }
            catch (_: Exception) { callback(BackupFileResult.ReadFailed) }
        },
        save = { filename, content ->
            pending = content
            try { create.launch(filename) }
            catch (_: Exception) { pending = null; callback(BackupFileResult.WriteFailed) }
        },
    )
}

private fun InputStream.readBackup(): String {
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    while (true) {
        val count = read(buffer)
        if (count == -1) break
        require(output.size() + count <= MaxBackupBytes)
        output.write(buffer, 0, count)
    }
    return output.toByteArray().decodeToString(throwOnInvalidSequence = true)
}
