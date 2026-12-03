package kz.kush

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.readBytes
import kotlinx.cinterop.usePinned
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask
import platform.Foundation.create

@OptIn(ExperimentalForeignApi::class)
internal class IosTextStore(private val filename: String) {
    private val fileManager = NSFileManager.defaultManager
    private val directory = checkNotNull(
        NSSearchPathForDirectoriesInDomains(NSApplicationSupportDirectory, NSUserDomainMask, true)
            .firstOrNull() as? String,
    ) + "/Kush"
    private val path = "$directory/$filename"

    fun load(): String? {
        if (!fileManager.fileExistsAtPath(path)) return null
        val data = checkNotNull(fileManager.contentsAtPath(path)) { "Kush could not read $filename" }
        if (data.length == 0uL) return ""
        return checkNotNull(data.bytes).readBytes(data.length.toInt()).decodeToString(throwOnInvalidSequence = true)
    }

    fun save(value: String) {
        check(fileManager.createDirectoryAtPath(directory, withIntermediateDirectories = true,
            attributes = null, error = null)) { "Kush could not create local storage" }
        val bytes = value.encodeToByteArray()
        val data = if (bytes.isEmpty()) NSData() else bytes.usePinned {
            NSData.create(bytes = it.addressOf(0), length = bytes.size.convert())
        }
        check(data.writeToFile(path, atomically = true)) { "Kush could not save $filename" }
    }
}
