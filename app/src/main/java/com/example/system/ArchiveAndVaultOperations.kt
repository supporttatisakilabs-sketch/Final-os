package com.example.system

import com.example.model.VaultEntry
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

object ArchiveAndVaultOperations {

    fun hashPinSha256(pin: String): String {
        val clean = pin.trim()
        if (clean.isEmpty()) return ""
        val digest = MessageDigest.getInstance("SHA-256").digest("DeskDroidVault::$clean".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun compressToZip(sourceFile: File, outputZipFile: File): Result<File> = runCatching {
        require(sourceFile.exists()) { "Source does not exist: ${sourceFile.name}" }
        outputZipFile.parentFile?.mkdirs()
        val finalZip = if (outputZipFile.exists()) {
            val base = outputZipFile.nameWithoutExtension
            File(outputZipFile.parentFile, "${base}_${System.currentTimeMillis() % 10000}.zip")
        } else {
            outputZipFile
        }

        ZipOutputStream(BufferedOutputStream(FileOutputStream(finalZip))).use { zos ->
            if (sourceFile.isDirectory) {
                val basePrefix = sourceFile.name
                val children = sourceFile.walkTopDown().toList()
                if (children.size == 1) {
                    zos.putNextEntry(ZipEntry("$basePrefix/"))
                    zos.closeEntry()
                } else {
                    for (node in children) {
                        val rel = node.relativeTo(sourceFile).invariantSeparatorsPath
                        val entryName = if (rel.isEmpty()) "$basePrefix/" else "$basePrefix/$rel" + if (node.isDirectory) "/" else ""
                        if (node.isDirectory) {
                            zos.putNextEntry(ZipEntry(entryName))
                            zos.closeEntry()
                        } else {
                            zos.putNextEntry(ZipEntry(entryName))
                            BufferedInputStream(FileInputStream(node)).use { bis ->
                                bis.copyTo(zos, 8192)
                            }
                            zos.closeEntry()
                        }
                    }
                }
            } else {
                zos.putNextEntry(ZipEntry(sourceFile.name))
                BufferedInputStream(FileInputStream(sourceFile)).use { bis ->
                    bis.copyTo(zos, 8192)
                }
                zos.closeEntry()
            }
        }
        finalZip
    }

    fun compressMultipleToZip(sourceFiles: List<File>, outputZipFile: File): Result<File> = runCatching {
        val validSources = sourceFiles.filter { it.exists() }
        require(validSources.isNotEmpty()) { "No valid source files selected for compression" }
        outputZipFile.parentFile?.mkdirs()
        val finalZip = if (outputZipFile.exists()) {
            val base = outputZipFile.nameWithoutExtension
            File(outputZipFile.parentFile, "${base}_${System.currentTimeMillis() % 10000}.zip")
        } else {
            outputZipFile
        }
        val addedEntries = HashSet<String>()
        ZipOutputStream(BufferedOutputStream(FileOutputStream(finalZip))).use { zos ->
            for (src in validSources) {
                if (src.isDirectory) {
                    val basePrefix = src.name
                    val children = src.walkTopDown().toList()
                    if (children.size <= 1) {
                        val entryName = "$basePrefix/"
                        if (addedEntries.add(entryName)) {
                            zos.putNextEntry(ZipEntry(entryName))
                            zos.closeEntry()
                        }
                    } else {
                        for (node in children) {
                            val rel = node.relativeTo(src).invariantSeparatorsPath
                            val entryName = if (rel.isEmpty()) "$basePrefix/" else "$basePrefix/$rel" + if (node.isDirectory) "/" else ""
                            if (!addedEntries.add(entryName)) continue
                            zos.putNextEntry(ZipEntry(entryName))
                            if (!node.isDirectory) {
                                BufferedInputStream(FileInputStream(node)).use { bis ->
                                    bis.copyTo(zos, 8192)
                                }
                            }
                            zos.closeEntry()
                        }
                    }
                } else {
                    var entryName = src.name
                    if (!addedEntries.add(entryName)) {
                        entryName = "${src.nameWithoutExtension}_${addedEntries.size}.${src.extension}"
                        addedEntries.add(entryName)
                    }
                    zos.putNextEntry(ZipEntry(entryName))
                    BufferedInputStream(FileInputStream(src)).use { bis ->
                        bis.copyTo(zos, 8192)
                    }
                    zos.closeEntry()
                }
            }
        }
        finalZip
    }

    fun extractZipArchive(zipFile: File, destDir: File): Result<File> = runCatching {
        require(zipFile.exists() && zipFile.isFile) { "ZIP archive not found" }
        val targetFolder = File(destDir, zipFile.nameWithoutExtension.ifBlank { "Extracted" })
        val finalDir = if (targetFolder.exists()) {
            File(destDir, "${targetFolder.name}_${System.currentTimeMillis() % 10000}")
        } else {
            targetFolder
        }
        finalDir.mkdirs()
        val canonicalRoot = finalDir.canonicalPath + File.separator

        ZipInputStream(BufferedInputStream(FileInputStream(zipFile))).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val outFile = File(finalDir, entry.name)
                val outCanonical = outFile.canonicalPath
                if (outCanonical != finalDir.canonicalPath && !outCanonical.startsWith(canonicalRoot)) {
                    throw SecurityException("Blocked unsafe ZIP path traversal: ${entry.name}")
                }
                if (entry.isDirectory) {
                    outFile.mkdirs()
                } else {
                    outFile.parentFile?.mkdirs()
                    BufferedOutputStream(FileOutputStream(outFile)).use { bos ->
                        zis.copyTo(bos, 8192)
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        finalDir
    }

    private fun deriveAesKey(pin: String, salt: ByteArray): SecretKeySpec {
        val effectivePin = pin.ifBlank { "DESKDROID_DEFAULT_KEY" }
        val spec = PBEKeySpec(effectivePin.toCharArray(), salt, 12_000, 256)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val keyBytes = factory.generateSecret(spec).encoded
        return SecretKeySpec(keyBytes, "AES")
    }

    fun lockFileToVault(sourceFile: File, vaultDir: File, pin: String): Result<VaultEntry> = runCatching {
        require(sourceFile.exists() && sourceFile.isFile) { "Only existing files can be BitLocker encrypted" }
        vaultDir.mkdirs()
        val id = UUID.randomUUID().toString()
        val blobFile = File(vaultDir, "${id}.ddvault")
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val key = deriveAesKey(pin, salt)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val plainBytes = sourceFile.readBytes()
        val cipherBytes = cipher.doFinal(plainBytes)

        FileOutputStream(blobFile).use { fos ->
            fos.write(salt)
            fos.write(iv)
            fos.write(cipherBytes)
        }

        val entry = VaultEntry(
            id = id,
            originalName = sourceFile.name,
            originalPath = sourceFile.absolutePath,
            encryptedBlobPath = blobFile.absolutePath,
            sizeBytes = plainBytes.size.toLong(),
            lockedAt = System.currentTimeMillis()
        )
        appendVaultIndex(vaultDir, entry)
        sourceFile.delete()
        entry
    }

    fun unlockFileFromVault(entry: VaultEntry, vaultDir: File, pin: String, fallbackDir: File): Result<File> = runCatching {
        val blobFile = File(entry.encryptedBlobPath)
        require(blobFile.exists()) { "Encrypted vault blob missing" }
        val all = blobFile.readBytes()
        require(all.size > 28) { "Corrupted BitLocker blob" }

        val salt = all.copyOfRange(0, 16)
        val iv = all.copyOfRange(16, 28)
        val cipherBytes = all.copyOfRange(28, all.size)

        val key = deriveAesKey(pin, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        val plainBytes = cipher.doFinal(cipherBytes)

        val preferredTarget = File(entry.originalPath)
        val targetDir = preferredTarget.parentFile?.takeIf { it.exists() || it.mkdirs() } ?: fallbackDir.also { it.mkdirs() }
        val dest = File(targetDir, entry.originalName).let { candidate ->
            if (candidate.exists()) File(targetDir, "unlocked_${entry.originalName}") else candidate
        }
        dest.writeBytes(plainBytes)
        blobFile.delete()
        removeVaultIndexEntry(vaultDir, entry.id)
        dest
    }

    fun listVaultEntries(vaultDir: File): List<VaultEntry> {
        val idx = File(vaultDir, ".vault_index")
        if (!idx.exists()) return emptyList()
        return idx.readLines().mapNotNull { line ->
            val p = line.split("||")
            if (p.size == 6 && File(p[3]).exists()) {
                VaultEntry(
                    id = p[0],
                    originalName = p[1],
                    originalPath = p[2],
                    encryptedBlobPath = p[3],
                    sizeBytes = p[4].toLongOrNull() ?: 0L,
                    lockedAt = p[5].toLongOrNull() ?: 0L
                )
            } else null
        }.sortedByDescending { it.lockedAt }
    }

    fun deleteVaultEntry(entry: VaultEntry, vaultDir: File): Boolean {
        val blob = File(entry.encryptedBlobPath)
        if (blob.exists()) blob.delete()
        removeVaultIndexEntry(vaultDir, entry.id)
        return true
    }

    private fun appendVaultIndex(vaultDir: File, entry: VaultEntry) {
        val idx = File(vaultDir, ".vault_index")
        val row = listOf(
            entry.id,
            entry.originalName.replace("||", "_"),
            entry.originalPath.replace("||", "_"),
            entry.encryptedBlobPath,
            entry.sizeBytes.toString(),
            entry.lockedAt.toString()
        ).joinToString("||")
        idx.appendText(row + "\n")
    }

    private fun removeVaultIndexEntry(vaultDir: File, entryId: String) {
        val idx = File(vaultDir, ".vault_index")
        if (!idx.exists()) return
        val remaining = idx.readLines().filterNot { it.startsWith("$entryId||") }
        idx.writeText(if (remaining.isEmpty()) "" else remaining.joinToString("\n") + "\n")
    }
}
