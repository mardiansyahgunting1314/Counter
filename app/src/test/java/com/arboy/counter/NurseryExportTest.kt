package com.arboy.counter

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Locale
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NurseryExportTest {

    private val report = NurseryReport(
        listOf(Area(1, "Blok <A> & \"B\"", "Sengon", "=1+1", listOf(BedGroup(10, 20, 3)))),
        listOf(Movement(1, 1, MovementType.OUT, 200, "2026-12-25", "Petani 🌱", "baris 1\nbaris 2\u0001"))
    )

    @Test
    fun writesWellFormedXmlForEverySheet() {
        val bytes = ByteArrayOutputStream().also {
            XlsxWriter.write(NurseryExport.sheets(report, "2026-12-25") { "text $it" }, it)
        }.toByteArray()
        File("build/test-export.xlsx").apply { parentFile?.mkdirs() }.writeBytes(bytes)

        val names = mutableListOf<String>()
        val parser = DocumentBuilderFactory.newInstance()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            generateSequence { zip.nextEntry }.forEach { entry ->
                names += entry.name
                parser.newDocumentBuilder().parse(ByteArrayInputStream(zip.readBytes()))
            }
        }
        assertEquals(6, names.count { it.startsWith("xl/worksheets/") })
        assertTrue("[Content_Types].xml" in names)
    }

    @Test
    fun formatsNumbersAndDatesPerLanguage() {
        val indonesian = Formats(Locale.forLanguageTag("id"))
        val english = Formats(Locale.forLanguageTag("en"))
        assertEquals("4.295", indonesian.number(4295))
        assertEquals("4,295", english.number(4295))
        assertEquals("99,2%", indonesian.percent(0.992))
        assertEquals("99.2%", english.percent(0.992))
        assertEquals("25 Dec 2026", english.date("2026-12-25"))
    }

    @Test
    fun convertsDatesAndColumnNames() {
        assertEquals(25569L, XlsxWriter.excelDate("1970-01-01"))
        assertEquals(46381L, XlsxWriter.excelDate("2026-12-25"))
        assertEquals(listOf("A", "Z", "AA", "AZ", "BA"), listOf(0, 25, 26, 51, 52).map(XlsxWriter::columnName))
    }

    @Test
    fun escapesTextAndDropsControlCharacters() {
        assertEquals("a &amp; &lt;b&gt;\n", XlsxWriter.escape("a & <b>\n\u0001"))
    }
}
