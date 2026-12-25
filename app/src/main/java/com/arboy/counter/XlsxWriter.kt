package com.arboy.counter

import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** One Excel cell. */
sealed class Cell {
    data class Text(val value: String, val style: Style = Style.NORMAL) : Cell()
    data class Number(val value: kotlin.Number, val style: Style = Style.NUMBER) : Cell()

    /** [isoDate] is `yyyy-MM-dd`. */
    data class Date(val isoDate: String) : Cell()
    object Empty : Cell()

    /** The order matches `cellXfs` in [XlsxWriter]. */
    enum class Style { NORMAL, TITLE, HEADER, NUMBER, DATE, TOTAL_TEXT, TOTAL_NUMBER, PERCENT }
}

/** [headerRow] is the zero-based row that is frozen and filterable, or null. */
data class Sheet(
    val name: String,
    val columnWidths: List<Int>,
    val rows: List<List<Cell>>,
    val headerRow: Int? = null
)

/** Writes a small .xlsx file without any third-party library. */
object XlsxWriter {

    private const val XML = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
    private const val MAIN_NS = "http://schemas.openxmlformats.org/spreadsheetml/2006/main"
    private const val REL_NS = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"
    private const val PACKAGE_REL_NS = "http://schemas.openxmlformats.org/package/2006/relationships"
    private const val SHEET_TYPE = "application/vnd.openxmlformats-officedocument.spreadsheetml"
    private const val DAY_MS = 86_400_000L

    /** Days between Excel's day 0 (1899-12-30) and 1970-01-01. */
    private const val EXCEL_EPOCH_OFFSET = 25_569L

    fun write(sheets: List<Sheet>, output: OutputStream) {
        val zip = ZipOutputStream(output)
        zip.entry("[Content_Types].xml", contentTypes(sheets.size))
        zip.entry("_rels/.rels", rootRelationships())
        zip.entry("xl/workbook.xml", workbook(sheets))
        zip.entry("xl/_rels/workbook.xml.rels", workbookRelationships(sheets.size))
        zip.entry("xl/styles.xml", styles())
        sheets.forEachIndexed { index, sheet ->
            zip.entry("xl/worksheets/sheet${index + 1}.xml", worksheet(sheet))
        }
        zip.finish()
        zip.flush()
    }

    private fun ZipOutputStream.entry(name: String, content: String) {
        putNextEntry(ZipEntry(name))
        write(content.toByteArray(Charsets.UTF_8))
        closeEntry()
    }

    private fun contentTypes(count: Int) = buildString {
        append(XML)
        append("<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">")
        append("<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>")
        append("<Default Extension=\"xml\" ContentType=\"application/xml\"/>")
        append("<Override PartName=\"/xl/workbook.xml\" ContentType=\"$SHEET_TYPE.sheet.main+xml\"/>")
        append("<Override PartName=\"/xl/styles.xml\" ContentType=\"$SHEET_TYPE.styles+xml\"/>")
        for (i in 1..count) {
            append("<Override PartName=\"/xl/worksheets/sheet$i.xml\" ContentType=\"$SHEET_TYPE.worksheet+xml\"/>")
        }
        append("</Types>")
    }

    private fun rootRelationships() =
        "$XML<Relationships xmlns=\"$PACKAGE_REL_NS\">" +
            "<Relationship Id=\"rId1\" Type=\"$REL_NS/officeDocument\" Target=\"xl/workbook.xml\"/></Relationships>"

    private fun workbook(sheets: List<Sheet>) = buildString {
        append(XML)
        append("<workbook xmlns=\"$MAIN_NS\" xmlns:r=\"$REL_NS\"><sheets>")
        sheets.forEachIndexed { index, sheet ->
            append("<sheet name=\"${escape(sheet.name)}\" sheetId=\"${index + 1}\" r:id=\"rId${index + 1}\"/>")
        }
        append("</sheets></workbook>")
    }

    private fun workbookRelationships(count: Int) = buildString {
        append(XML)
        append("<Relationships xmlns=\"$PACKAGE_REL_NS\">")
        for (i in 1..count) {
            append("<Relationship Id=\"rId$i\" Type=\"$REL_NS/worksheet\" Target=\"worksheets/sheet$i.xml\"/>")
        }
        append("<Relationship Id=\"rId${count + 1}\" Type=\"$REL_NS/styles\" Target=\"styles.xml\"/>")
        append("</Relationships>")
    }

    private fun styles() = XML + """
        <styleSheet xmlns="$MAIN_NS">
        <numFmts count="1"><numFmt numFmtId="164" formatCode="dd/mm/yyyy"/></numFmts>
        <fonts count="4">
        <font><sz val="11"/><name val="Calibri"/></font>
        <font><b/><sz val="14"/><color rgb="FF1B5E20"/><name val="Calibri"/></font>
        <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
        <font><b/><sz val="11"/><name val="Calibri"/></font>
        </fonts>
        <fills count="4">
        <fill><patternFill patternType="none"/></fill>
        <fill><patternFill patternType="gray125"/></fill>
        <fill><patternFill patternType="solid"><fgColor rgb="FF2E7D32"/></patternFill></fill>
        <fill><patternFill patternType="solid"><fgColor rgb="FFEAF5EC"/></patternFill></fill>
        </fills>
        <borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>
        <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
        <cellXfs count="8">
        <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
        <xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0" applyFont="1"/>
        <xf numFmtId="0" fontId="2" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1"/>
        <xf numFmtId="3" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/>
        <xf numFmtId="164" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/>
        <xf numFmtId="0" fontId="3" fillId="3" borderId="0" xfId="0" applyFont="1" applyFill="1"/>
        <xf numFmtId="3" fontId="3" fillId="3" borderId="0" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1"/>
        <xf numFmtId="10" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/>
        </cellXfs>
        <cellStyles count="1"><cellStyle name="Normal" xfId="0" builtinId="0"/></cellStyles>
        </styleSheet>
    """.trimIndent()

    private fun worksheet(sheet: Sheet) = buildString {
        append(XML)
        append("<worksheet xmlns=\"$MAIN_NS\">")
        sheet.headerRow?.let { header ->
            append("<sheetViews><sheetView workbookViewId=\"0\"><pane ySplit=\"${header + 1}\" ")
            append("topLeftCell=\"A${header + 2}\" activePane=\"bottomLeft\" state=\"frozen\"/></sheetView></sheetViews>")
        }
        append("<cols>")
        sheet.columnWidths.forEachIndexed { index, width ->
            append("<col min=\"${index + 1}\" max=\"${index + 1}\" width=\"$width\" customWidth=\"1\"/>")
        }
        append("</cols><sheetData>")
        sheet.rows.forEachIndexed { rowIndex, row ->
            append("<row r=\"${rowIndex + 1}\">")
            row.forEachIndexed { column, cell -> appendCell("${columnName(column)}${rowIndex + 1}", cell) }
            append("</row>")
        }
        append("</sheetData></worksheet>")
    }

    private fun StringBuilder.appendCell(ref: String, cell: Cell) {
        when (cell) {
            is Cell.Text -> append("<c r=\"$ref\" s=\"${cell.style.ordinal}\" t=\"inlineStr\"><is><t xml:space=\"preserve\">")
                .append(escape(cell.value)).append("</t></is></c>")
            is Cell.Number -> append("<c r=\"$ref\" s=\"${cell.style.ordinal}\"><v>${cell.value}</v></c>")
            is Cell.Date -> append("<c r=\"$ref\" s=\"${Cell.Style.DATE.ordinal}\"><v>${excelDate(cell.isoDate)}</v></c>")
            Cell.Empty -> Unit
        }
    }

    internal fun excelDate(isoDate: String): Long {
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        return format.parse(isoDate)!!.time / DAY_MS + EXCEL_EPOCH_OFFSET
    }

    internal fun columnName(index: Int): String {
        var rest = index
        var name = ""
        while (rest >= 0) {
            name = "${'A' + rest % 26}${name}"
            rest = rest / 26 - 1
        }
        return name
    }

    /** Escapes XML and drops characters that XML 1.0 does not allow. */
    internal fun escape(value: String) = buildString {
        for (c in value) when {
            c == '&' -> append("&amp;")
            c == '<' -> append("&lt;")
            c == '>' -> append("&gt;")
            c == '"' -> append("&quot;")
            c < ' ' && c != '\n' && c != '\t' -> Unit
            c == '\uFFFE' || c == '\uFFFF' -> Unit
            else -> append(c)
        }
    }
}
