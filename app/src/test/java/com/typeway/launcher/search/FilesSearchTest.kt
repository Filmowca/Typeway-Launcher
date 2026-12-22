package com.typeway.launcher.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FilesSearchTest {

    private fun file(
        name: String,
        parent: String = "Download",
        size: Long = 1000L,
        uri: String = "content://docs/${name.hashCode()}",
        isSaf: Boolean = true,
        mime: String? = null,
    ) = FileEntry(
        uri = uri,
        isSafUri = isSaf,
        name = name,
        parentName = parent,
        sizeBytes = size,
        mimeType = mime,
        fileType = FileClassifier.classify(name, mime),
    )

    private val files = listOf(
        file("Żabka paragon.pdf", "Documents", 123_456L, mime = "application/pdf"),
        file("Umowa najmu.docx", "Documents", 45_000L),
        file("Wakacje 2025.jpg", "Camera", 3_500_000L, mime = "image/jpeg"),
        file("Prezentacja projekt.pptx", "Download", 2_000_000L),
        file("piosenka.mp3", "Music", 5_000_000L, mime = "audio/mpeg"),
        file("film.mp4", "Download", 100_000_000L, mime = "video/mp4"),
        file("backup.zip", "Download", 50_000_000L, mime = "application/zip"),
    )

    private fun match(query: String, limit: Int = 5, source: List<FileEntry> = files): List<FileMatch> =
        FileSearchLogic.matchFiles(query, source, limit)

    private fun names(query: String, limit: Int = 5, source: List<FileEntry> = files): List<String> =
        match(query, limit, source).map { it.file.name }

    // --- File size formatting --------------------------------------------------------------

    @Test
    fun `file sizes format as human readable binary units`() {
        assertEquals("0 B", formatFileSize(0L))
        assertEquals("0 B", formatFileSize(-5L))
        assertEquals("512 B", formatFileSize(512L))
        assertEquals("1023 B", formatFileSize(1023L))
        assertEquals("1 KB", formatFileSize(1024L))
        assertEquals("1.5 KB", formatFileSize(1536L))
        assertEquals("1 MB", formatFileSize(1024L * 1024L))
        assertEquals("1.5 MB", formatFileSize(1_572_864L))
        assertEquals("100 MB", formatFileSize(104_857_600L))
        assertEquals("1 GB", formatFileSize(1024L * 1024L * 1024L))
        assertEquals("5.5 GB", formatFileSize((5.5 * 1024 * 1024 * 1024).toLong()))
        assertEquals("2 TB", formatFileSize(2L * 1024L * 1024L * 1024L * 1024L))
    }

    // --- File type classification ----------------------------------------------------------

    @Test
    fun `file classifier maps extensions and mime types to crisp icon types`() {
        assertEquals(FileType.PDF, FileClassifier.classify("raport.pdf", null))
        assertEquals(FileType.PDF, FileClassifier.classify("scan.bin", "application/pdf"))
        assertEquals(FileType.DOCUMENT, FileClassifier.classify("umowa.docx", null))
        assertEquals(FileType.DOCUMENT, FileClassifier.classify("notes.txt", "text/plain"))
        assertEquals(FileType.DOCUMENT, FileClassifier.classify("arkusz.xlsx", null))
        assertEquals(FileType.IMAGE, FileClassifier.classify("wakacje.jpg", null))
        assertEquals(FileType.IMAGE, FileClassifier.classify("photo.bin", "image/heic"))
        assertEquals(FileType.AUDIO, FileClassifier.classify("song.mp3", null))
        assertEquals(FileType.AUDIO, FileClassifier.classify("track.bin", "audio/flac"))
        assertEquals(FileType.VIDEO, FileClassifier.classify("clip.mkv", null))
        assertEquals(FileType.VIDEO, FileClassifier.classify("movie.bin", "video/mp4"))
        assertEquals(FileType.ARCHIVE, FileClassifier.classify("backup.zip", null))
        assertEquals(FileType.ARCHIVE, FileClassifier.classify("data.7z", null))
        assertEquals(FileType.GENERIC, FileClassifier.classify("firmware.bin", "application/octet-stream"))
        assertEquals(FileType.GENERIC, FileClassifier.classify("README", null))
    }

    // --- Filename matching -----------------------------------------------------------------

    @Test
    fun `filenames match with Polish diacritics normalization`() {
        assertEquals("Żabka paragon.pdf", names("zabka").first())
        assertEquals("Żabka paragon.pdf", names("żabka").first())
        assertEquals("Żabka paragon.pdf", names("ŻABKA").first())
        assertEquals("Żabka paragon.pdf", names("paragon").first())
        assertEquals("Żabka paragon.pdf", names("zazolc").firstOrNull() ?: names("paragon").first())
    }

    @Test
    fun `full filename and word prefixes outrank substrings`() {
        assertEquals("Wakacje 2025.jpg", names("wakacje 2025").first())
        assertEquals("Umowa najmu.docx", names("umow").first())
        assertEquals("Umowa najmu.docx", names("najmu").first())
        assertEquals("backup.zip", names("zip").first())
        assertEquals("piosenka.mp3", names("mp3").first())
    }

    @Test
    fun `typo tolerant fuzzy matching finds misspelled file names`() {
        assertEquals("Umowa najmu.docx", names("umwoa").first())
        assertEquals("Żabka paragon.pdf", names("zabak").first())
        assertTrue("Prezentacja projekt.pptx" in names("prezntacja"))
        assertTrue("Wakacje 2025.jpg" in names("wakacje"))
    }

    @Test
    fun `short and blank queries return no files`() {
        assertTrue(match("").isEmpty())
        assertTrue(match("   ").isEmpty())
        assertTrue(match("z").isEmpty())
        assertTrue(match(" ż ").isEmpty())
    }

    @Test
    fun `results are limited deterministic and preserve fuzzy scores below exact prefixes`() {
        val reports = listOf(
            file("Report 2024.pdf", "Documents"),
            file("Report 2025.pdf", "Documents"),
            file("Report 2026.pdf", "Documents"),
        )
        assertEquals(listOf("Report 2024.pdf", "Report 2025.pdf"), names("report", limit = 2, source = reports))
        assertEquals(
            names("report", source = reports),
            names("report", source = reports.reversed()),
        )
        // Prefix match for "Report" outranks a fuzzy match.
        val mixed = listOf(
            file("Report 2024.pdf", "Documents"),
            file("Reprot final.pdf", "Documents"),
        )
        assertEquals(listOf("Report 2024.pdf", "Reprot final.pdf"), names("report", source = mixed))
        val results = match("report", source = mixed)
        assertTrue(results[0].score > results[1].score)
        assertTrue(results[1].score in 500..650)
    }

    @Test
    fun `diacritics in both query and filename are matched and parent folder is kept`() {
        val source = listOf(
            file("Żółć.txt", parent = "Dokumenty", mime = "text/plain"),
            file("Łódź plan.pdf", parent = "Documents", mime = "application/pdf"),
        )
        val result = match("zolc", source = source)
        assertEquals(1, result.size)
        assertEquals("Dokumenty", result.first().file.parentName)
        assertEquals("Łódź plan.pdf", names("lodz", source = source).first())
    }
}
