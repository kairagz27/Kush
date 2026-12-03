package kz.kush

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState

fun interface IosBackupDocumentResult {
    fun complete(value: String?, error: String?)
}

interface IosBackupDocuments {
    fun open(completion: IosBackupDocumentResult)
    fun save(filename: String, contents: String, completion: IosBackupDocumentResult)
}

@Composable
internal fun rememberIosBackupPicker(documents: IosBackupDocuments, onResult: (BackupFileResult) -> Unit): BackupFileActions {
    val callback by rememberUpdatedState(onResult)
    return BackupFileActions(
        open = {
            documents.open { content, error ->
                callback(when {
                    error != null -> BackupFileResult.ReadFailed
                    content != null -> BackupFileResult.Opened(content)
                    else -> BackupFileResult.Cancelled
                })
            }
        },
        save = { filename, content ->
            documents.save(filename, content) { saved, error ->
                callback(when {
                    error != null -> BackupFileResult.WriteFailed
                    saved != null -> BackupFileResult.Saved
                    else -> BackupFileResult.Cancelled
                })
            }
        },
    )
}
