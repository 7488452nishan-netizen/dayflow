package com.example.data.backup

import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Lightweight, dependency-free OOXML (.xlsx) workbook writer compatible with
 * Microsoft Excel, Google Sheets, LibreOffice Calc, and Android API 24+.
 *
 * Uses inline strings (avoiding sharedStrings.xml) and emits strictly ordered
 * ECMA-376 XML with DrawingML native charts.
 */
object XlsxStyle {
    const val NORMAL = 0
    const val TITLE = 1
    const val SUBTITLE = 2
    const val SECTION = 3
    const val HEADER = 4
    const val TEXT_ALT = 5
    const val INT = 6
    const val INT_ALT = 7
    const val CURRENCY = 8
    const val CURRENCY_ALT = 9
    const val CURRENCY_GREEN = 10
    const val CURRENCY_RED = 11
    const val PERCENT = 12
    const val PERCENT_ALT = 13
    const val BADGE_GREEN = 14
    const val BADGE_RED = 15
    const val BADGE_PURPLE = 16
    const val TOTAL_LABEL = 17
    const val TOTAL_CURRENCY = 18
    const val TOTAL_INT = 19
    const val TOTAL_PERCENT = 20
    const val KPI_LABEL = 21
    const val KPI_VALUE = 22
    const val KPI_GREEN = 23
    const val KPI_RED = 24
    const val KPI_PURPLE = 25
}

enum class ChartKind {
    COLUMN_CLUSTERED,
    COLUMN_STACKED,
    BAR_HORIZONTAL,
    PIE
}

data class ChartSeriesSpec(
    val titleRef: String,
    val valuesRef: String,
    val colorHex: String
)

data class ChartSpec(
    val title: String,
    val categoriesRef: String,
    val kind: ChartKind,
    val series: List<ChartSeriesSpec>,
    val fromCol: Int,
    val fromRow: Int,
    val toCol: Int,
    val toRow: Int,
    val valueNumFmt: String = "General"
)

sealed class XlsxCellValue {
    data class Text(val value: String) : XlsxCellValue()
    data class Number(val value: Double) : XlsxCellValue()
    data class Formula(val expression: String, val cachedValue: Double) : XlsxCellValue()
    data class TextFormula(val expression: String, val cachedText: String) : XlsxCellValue()
}

data class XlsxCell(
    val colIndex: Int, // 0-based
    val value: XlsxCellValue,
    val style: Int = XlsxStyle.NORMAL
)

data class XlsxRow(
    val rowNumber: Int, // 1-based
    val cells: List<XlsxCell>,
    val heightPoints: Double? = null
)

data class XlsxMerge(
    val fromCol: Int,
    val fromRow: Int, // 1-based
    val toCol: Int,
    val toRow: Int // 1-based
)

data class XlsxSheet(
    val name: String,
    val colWidths: List<Double>,
    val rows: MutableList<XlsxRow> = mutableListOf(),
    val merges: MutableList<XlsxMerge> = mutableListOf(),
    val charts: MutableList<ChartSpec> = mutableListOf(),
    val freezeRows: Int = 0
) {
    fun addRow(rowNum: Int, height: Double? = null, cells: List<XlsxCell>) {
        val sorted = cells.sortedBy { it.colIndex }
        rows.add(XlsxRow(rowNum, sorted, height))
    }

    fun addMergedTitle(rowNum: Int, lastCol: Int, text: String, style: Int = XlsxStyle.TITLE, height: Double = 30.0) {
        addRow(rowNum, height, listOf(XlsxCell(0, XlsxCellValue.Text(text), style)))
        if (lastCol > 0) merges.add(XlsxMerge(0, rowNum, lastCol, rowNum))
    }

    fun addHeaderRow(rowNum: Int, headers: List<String>, startCol: Int = 0, height: Double = 24.0) {
        addRow(
            rowNum,
            height,
            headers.mapIndexed { i, h -> XlsxCell(startCol + i, XlsxCellValue.Text(h), XlsxStyle.HEADER) }
        )
    }

    fun addChart(spec: ChartSpec) {
        charts.add(spec)
    }
}

object XlsxWorkbookWriter {

    fun colLetter(indexZeroBased: Int): String {
        var n = indexZeroBased
        val sb = StringBuilder()
        while (n >= 0) {
            sb.insert(0, ('A'.code + (n % 26)).toChar())
            n = (n / 26) - 1
        }
        return sb.toString()
    }

    fun quoteSheet(name: String): String = "'${name.replace("'", "''")}'"

    fun cellRef(sheetName: String, col: Int, row1Based: Int): String =
        "${quoteSheet(sheetName)}!\$${colLetter(col)}\$$row1Based"

    fun rangeRef(sheetName: String, col: Int, startRow1Based: Int, endRow1Based: Int): String =
        "${quoteSheet(sheetName)}!\$${colLetter(col)}\$$startRow1Based:\$${colLetter(col)}\$$endRow1Based"

    fun writeToStream(sheets: List<XlsxSheet>, outputStream: OutputStream) {
        require(sheets.isNotEmpty()) { "Workbook must contain at least one sheet" }

        // Assign sequential drawing/chart indices
        var nextChartId = 1
        val sheetDrawings = mutableMapOf<Int, Pair<Int, List<Pair<Int, ChartSpec>>>>()
        val allChartIds = mutableListOf<Int>()
        val allDrawingIds = mutableListOf<Int>()

        sheets.forEachIndexed { idx, sheet ->
            if (sheet.charts.isNotEmpty()) {
                val drawingId = idx + 1
                allDrawingIds.add(drawingId)
                val pairs = sheet.charts.map { spec ->
                    val cid = nextChartId++
                    allChartIds.add(cid)
                    cid to spec
                }
                sheetDrawings[idx] = drawingId to pairs
            }
        }

        ZipOutputStream(outputStream).use { zip ->
            putEntry(zip, "[Content_Types].xml", buildContentTypes(sheets.size, allDrawingIds, allChartIds))
            putEntry(zip, "_rels/.rels", buildRootRels())
            putEntry(zip, "xl/workbook.xml", buildWorkbookXml(sheets))
            putEntry(zip, "xl/_rels/workbook.xml.rels", buildWorkbookRels(sheets.size))
            putEntry(zip, "xl/styles.xml", buildStylesXml())

            sheets.forEachIndexed { idx, sheet ->
                val sheetNum = idx + 1
                val drawingInfo = sheetDrawings[idx]
                putEntry(zip, "xl/worksheets/sheet$sheetNum.xml", buildSheetXml(sheet, drawingInfo != null))
                if (drawingInfo != null) {
                    val (drawingId, chartPairs) = drawingInfo
                    putEntry(zip, "xl/worksheets/_rels/sheet$sheetNum.xml.rels", buildSheetRels(drawingId))
                    putEntry(zip, "xl/drawings/drawing$drawingId.xml", buildDrawingXml(chartPairs))
                    putEntry(zip, "xl/drawings/_rels/drawing$drawingId.xml.rels", buildDrawingRels(chartPairs))
                    chartPairs.forEach { (chartId, spec) ->
                        putEntry(zip, "xl/charts/chart$chartId.xml", buildChartXml(spec))
                    }
                }
            }
        }
    }

    private fun putEntry(zip: ZipOutputStream, path: String, xml: String) {
        zip.putNextEntry(ZipEntry(path))
        zip.write(xml.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun buildContentTypes(sheetCount: Int, drawingIds: List<Int>, chartIds: List<Int>): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
        sb.append("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
        sb.append("""<Default Extension="xml" ContentType="application/xml"/>""")
        sb.append("""<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""")
        sb.append("""<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>""")
        for (i in 1..sheetCount) {
            sb.append("""<Override PartName="/xl/worksheets/sheet$i.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""")
        }
        drawingIds.forEach { d ->
            sb.append("""<Override PartName="/xl/drawings/drawing$d.xml" ContentType="application/vnd.openxmlformats-officedocument.drawing+xml"/>""")
        }
        chartIds.forEach { c ->
            sb.append("""<Override PartName="/xl/charts/chart$c.xml" ContentType="application/vnd.openxmlformats-officedocument.drawingml.chart+xml"/>""")
        }
        sb.append("</Types>")
        return sb.toString()
    }

    private fun buildRootRels(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

    private fun buildWorkbookXml(sheets: List<XlsxSheet>): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">""")
        sb.append("<sheets>")
        sheets.forEachIndexed { idx, sheet ->
            val safeName = escapeXml(sanitizeSheetName(sheet.name))
            sb.append("""<sheet name="$safeName" sheetId="${idx + 1}" r:id="rId${idx + 1}"/>""")
        }
        sb.append("</sheets>")
        sb.append("""<calcPr fullCalcOnLoad="1"/>""")
        sb.append("</workbook>")
        return sb.toString()
    }

    private fun buildWorkbookRels(sheetCount: Int): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        for (i in 1..sheetCount) {
            sb.append("""<Relationship Id="rId$i" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet$i.xml"/>""")
        }
        sb.append("""<Relationship Id="rId${sheetCount + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""")
        sb.append("</Relationships>")
        return sb.toString()
    }

    private fun buildSheetRels(drawingId: Int): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/drawing" Target="../drawings/drawing$drawingId.xml"/>
</Relationships>"""

    private fun buildSheetXml(sheet: XlsxSheet, hasDrawing: Boolean): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">""")

        // sheetViews
        sb.append("<sheetViews><sheetView workbookViewId=\"0\">")
        if (sheet.freezeRows > 0) {
            sb.append("""<pane ySplit="${sheet.freezeRows}" topLeftCell="A${sheet.freezeRows + 1}" activePane="bottomLeft" state="frozen"/>""")
        }
        sb.append("</sheetView></sheetViews>")

        // cols
        if (sheet.colWidths.isNotEmpty()) {
            sb.append("<cols>")
            sheet.colWidths.forEachIndexed { idx, w ->
                sb.append("""<col min="${idx + 1}" max="${idx + 1}" width="$w" customWidth="1"/>""")
            }
            sb.append("</cols>")
        }

        // sheetData
        sb.append("<sheetData>")
        sheet.rows.sortedBy { it.rowNumber }.forEach { row ->
            val htAttr = row.heightPoints?.let { """ ht="$it" customHeight="1"""" } ?: ""
            sb.append("""<row r="${row.rowNumber}"$htAttr>""")
            row.cells.forEach { cell ->
                val ref = "${colLetter(cell.colIndex)}${row.rowNumber}"
                val s = cell.style
                when (val v = cell.value) {
                    is XlsxCellValue.Text -> {
                        sb.append("""<c r="$ref" s="$s" t="inlineStr"><is><t xml:space="preserve">${escapeXml(v.value)}</t></is></c>""")
                    }
                    is XlsxCellValue.Number -> {
                        val numStr = if (v.value.isFinite()) formatNum(v.value) else "0"
                        sb.append("""<c r="$ref" s="$s"><v>$numStr</v></c>""")
                    }
                    is XlsxCellValue.Formula -> {
                        val numStr = if (v.cachedValue.isFinite()) formatNum(v.cachedValue) else "0"
                        sb.append("""<c r="$ref" s="$s"><f>${escapeXml(v.expression)}</f><v>$numStr</v></c>""")
                    }
                    is XlsxCellValue.TextFormula -> {
                        sb.append("""<c r="$ref" s="$s" t="str"><f>${escapeXml(v.expression)}</f><v>${escapeXml(v.cachedText)}</v></c>""")
                    }
                }
            }
            sb.append("</row>")
        }
        sb.append("</sheetData>")

        // mergeCells
        if (sheet.merges.isNotEmpty()) {
            sb.append("""<mergeCells count="${sheet.merges.size}">""")
            sheet.merges.forEach { m ->
                sb.append("""<mergeCell ref="${colLetter(m.fromCol)}${m.fromRow}:${colLetter(m.toCol)}${m.toRow}"/>""")
            }
            sb.append("</mergeCells>")
        }

        sb.append("""<pageMargins left="0.5" right="0.5" top="0.6" bottom="0.6" header="0.3" footer="0.3"/>""")

        if (hasDrawing) {
            sb.append("""<drawing r:id="rId1"/>""")
        }

        sb.append("</worksheet>")
        return sb.toString()
    }

    private fun buildDrawingXml(chartPairs: List<Pair<Int, ChartSpec>>): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<xdr:wsDr xmlns:xdr="http://schemas.openxmlformats.org/drawingml/2006/spreadsheetDrawing" xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:c="http://schemas.openxmlformats.org/drawingml/2006/chart" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">""")
        chartPairs.forEachIndexed { idx, (_, spec) ->
            val rId = "rId${idx + 1}"
            val objId = idx + 2
            sb.append(
                """<xdr:twoCellAnchor>
  <xdr:from><xdr:col>${spec.fromCol}</xdr:col><xdr:colOff>0</xdr:colOff><xdr:row>${spec.fromRow}</xdr:row><xdr:rowOff>0</xdr:rowOff></xdr:from>
  <xdr:to><xdr:col>${spec.toCol}</xdr:col><xdr:colOff>0</xdr:colOff><xdr:row>${spec.toRow}</xdr:row><xdr:rowOff>0</xdr:rowOff></xdr:to>
  <xdr:graphicFrame macro="">
    <xdr:nvGraphicFramePr>
      <xdr:cNvPr id="$objId" name="${escapeXml(spec.title)}"/>
      <xdr:cNvGraphicFramePr/>
    </xdr:nvGraphicFramePr>
    <xdr:xfrm><a:off x="0" y="0"/><a:ext cx="0" cy="0"/></xdr:xfrm>
    <a:graphic>
      <a:graphicData uri="http://schemas.openxmlformats.org/drawingml/2006/chart">
        <c:chart r:id="$rId"/>
      </a:graphicData>
    </a:graphic>
  </xdr:graphicFrame>
  <xdr:clientData/>
</xdr:twoCellAnchor>"""
            )
        }
        sb.append("</xdr:wsDr>")
        return sb.toString()
    }

    private fun buildDrawingRels(chartPairs: List<Pair<Int, ChartSpec>>): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        chartPairs.forEachIndexed { idx, (chartId, _) ->
            sb.append("""<Relationship Id="rId${idx + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/chart" Target="../charts/chart$chartId.xml"/>""")
        }
        sb.append("</Relationships>")
        return sb.toString()
    }

    private fun buildChartXml(spec: ChartSpec): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<c:chartSpace xmlns:c="http://schemas.openxmlformats.org/drawingml/2006/chart" xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">""")
        sb.append("""<c:roundedCorners val="1"/>""")
        sb.append("<c:chart>")
        sb.append(
            """<c:title><c:tx><c:rich><a:bodyPr/><a:lstStyle/><a:p><a:pPr><a:defRPr sz="1200" b="1"><a:solidFill><a:srgbClr val="1E1B4B"/></a:solidFill></a:defRPr></a:pPr><a:r><a:rPr lang="en-US" sz="1200" b="1"><a:solidFill><a:srgbClr val="1E1B4B"/></a:solidFill></a:rPr><a:t>${escapeXml(spec.title)}</a:t></a:r></a:p></c:rich></c:tx><c:overlay val="0"/></c:title>"""
        )
        sb.append("""<c:autoTitleDeleted val="0"/>""")
        sb.append("<c:plotArea><c:layout/>")

        when (spec.kind) {
            ChartKind.PIE -> {
                sb.append("<c:pieChart><c:varyColors val=\"1\"/>")
                spec.series.forEachIndexed { sIdx, ser ->
                    sb.append(
                        """<c:ser><c:idx val="$sIdx"/><c:order val="$sIdx"/><c:tx><c:strRef><c:f>${escapeXml(ser.titleRef)}</c:f></c:strRef></c:tx><c:dLbls><c:showLegendKey val="0"/><c:showVal val="1"/><c:showCatName val="0"/><c:showSerName val="0"/><c:showPercent val="1"/></c:dLbls><c:cat><c:strRef><c:f>${escapeXml(spec.categoriesRef)}</c:f></c:strRef></c:cat><c:val><c:numRef><c:f>${escapeXml(ser.valuesRef)}</c:f></c:numRef></c:val></c:ser>"""
                    )
                }
                sb.append("</c:pieChart>")
            }
            ChartKind.COLUMN_CLUSTERED, ChartKind.COLUMN_STACKED, ChartKind.BAR_HORIZONTAL -> {
                val barDir = if (spec.kind == ChartKind.BAR_HORIZONTAL) "bar" else "col"
                val grouping = if (spec.kind == ChartKind.COLUMN_STACKED) "stacked" else "clustered"
                val overlap = if (spec.kind == ChartKind.COLUMN_STACKED) "100" else "0"
                sb.append("""<c:barChart><c:barDir val="$barDir"/><c:grouping val="$grouping"/><c:varyColors val="0"/>""")
                spec.series.forEachIndexed { sIdx, ser ->
                    sb.append(
                        """<c:ser><c:idx val="$sIdx"/><c:order val="$sIdx"/><c:tx><c:strRef><c:f>${escapeXml(ser.titleRef)}</c:f></c:strRef></c:tx><c:spPr><a:solidFill><a:srgbClr val="${ser.colorHex}"/></a:solidFill><a:ln><a:noFill/></a:ln></c:spPr><c:invertIfNegative val="0"/><c:cat><c:strRef><c:f>${escapeXml(spec.categoriesRef)}</c:f></c:strRef></c:cat><c:val><c:numRef><c:f>${escapeXml(ser.valuesRef)}</c:f></c:numRef></c:val></c:ser>"""
                    )
                }
                sb.append("""<c:gapWidth val="80"/><c:overlap val="$overlap"/><c:axId val="100"/><c:axId val="200"/></c:barChart>""")

                val catAxPos = if (spec.kind == ChartKind.BAR_HORIZONTAL) "l" else "b"
                val valAxPos = if (spec.kind == ChartKind.BAR_HORIZONTAL) "b" else "l"
                sb.append(
                    """<c:catAx><c:axId val="100"/><c:scaling><c:orientation val="minMax"/></c:scaling><c:delete val="0"/><c:axPos val="$catAxPos"/><c:majorTickMark val="none"/><c:minorTickMark val="none"/><c:tickLblPos val="nextTo"/><c:crossAx val="200"/><c:crosses val="autoZero"/><c:auto val="1"/><c:lblAlgn val="ctr"/><c:lblOffset val="100"/></c:catAx>"""
                )
                sb.append(
                    """<c:valAx><c:axId val="200"/><c:scaling><c:orientation val="minMax"/></c:scaling><c:delete val="0"/><c:axPos val="$valAxPos"/><c:majorGridlines><c:spPr><a:ln w="6350"><a:solidFill><a:srgbClr val="E2E8F0"/></a:solidFill></a:ln></c:spPr></c:majorGridlines><c:numFmt formatCode="${escapeXml(spec.valueNumFmt)}" sourceLinked="0"/><c:majorTickMark val="none"/><c:minorTickMark val="none"/><c:tickLblPos val="nextTo"/><c:crossAx val="100"/><c:crosses val="autoZero"/><c:crossBetween val="between"/></c:valAx>"""
                )
            }
        }

        sb.append("""<c:spPr><a:solidFill><a:srgbClr val="FFFFFF"/></a:solidFill><a:ln><a:solidFill><a:srgbClr val="CBD5E1"/></a:solidFill></a:ln></c:spPr>""")
        sb.append("</c:plotArea>")
        sb.append("""<c:legend><c:legendPos val="b"/><c:overlay val="0"/></c:legend>""")
        sb.append("""<c:plotVisOnly val="1"/>""")
        sb.append("</c:chart>")
        sb.append("""<c:spPr><a:solidFill><a:srgbClr val="FFFFFF"/></a:solidFill><a:ln w="9525"><a:solidFill><a:srgbClr val="CBD5E1"/></a:solidFill></a:ln></c:spPr>""")
        sb.append("</c:chartSpace>")
        return sb.toString()
    }

    private fun buildStylesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <numFmts count="2">
    <numFmt numFmtId="164" formatCode="#,##0.00"/>
    <numFmt numFmtId="165" formatCode="0.0%"/>
  </numFmts>
  <fonts count="8">
    <font><sz val="10"/><color rgb="FF1E293B"/><name val="Calibri"/></font>
    <font><b/><sz val="16"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
    <font><i/><sz val="10"/><color rgb="FFEDE9FE"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FF4C1D95"/><name val="Calibri"/></font>
    <font><b/><sz val="10"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
    <font><b/><sz val="10"/><color rgb="FF047857"/><name val="Calibri"/></font>
    <font><b/><sz val="10"/><color rgb="FFBE123C"/><name val="Calibri"/></font>
    <font><b/><sz val="14"/><color rgb="FF1E1B4B"/><name val="Calibri"/></font>
  </fonts>
  <fills count="10">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF1E1B4B"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF4C1D95"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFEDE9FE"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF6D28D9"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFF8FAFC"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFD1FAE5"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFFFE4E6"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFE2E8F0"/></patternFill></fill>
  </fills>
  <borders count="2">
    <border><left/><right/><top/><bottom/><diagonal/></border>
    <border>
      <left style="thin"><color rgb="FFCBD5E1"/></left>
      <right style="thin"><color rgb="FFCBD5E1"/></right>
      <top style="thin"><color rgb="FFCBD5E1"/></top>
      <bottom style="thin"><color rgb="FFCBD5E1"/></bottom>
      <diagonal/>
    </border>
  </borders>
  <cellStyleXfs count="1">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
  </cellStyleXfs>
  <cellXfs count="26">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" applyBorder="1" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="0" applyFont="1" applyFill="1" applyAlignment="1"><alignment horizontal="left" vertical="center" indent="1"/></xf>
    <xf numFmtId="0" fontId="2" fillId="3" borderId="0" applyFont="1" applyFill="1" applyAlignment="1"><alignment horizontal="left" vertical="center" indent="1"/></xf>
    <xf numFmtId="0" fontId="3" fillId="4" borderId="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="left" vertical="center" indent="1"/></xf>
    <xf numFmtId="0" fontId="4" fillId="5" borderId="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center" wrapText="1"/></xf>
    <xf numFmtId="0" fontId="0" fillId="6" borderId="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf>
    <xf numFmtId="1" fontId="0" fillId="0" borderId="1" applyNumberFormat="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
    <xf numFmtId="1" fontId="0" fillId="6" borderId="1" applyNumberFormat="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
    <xf numFmtId="164" fontId="0" fillId="0" borderId="1" applyNumberFormat="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
    <xf numFmtId="164" fontId="0" fillId="6" borderId="1" applyNumberFormat="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
    <xf numFmtId="164" fontId="5" fillId="7" borderId="1" applyFont="1" applyNumberFormat="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
    <xf numFmtId="164" fontId="6" fillId="8" borderId="1" applyFont="1" applyNumberFormat="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
    <xf numFmtId="165" fontId="0" fillId="0" borderId="1" applyNumberFormat="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
    <xf numFmtId="165" fontId="0" fillId="6" borderId="1" applyNumberFormat="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
    <xf numFmtId="0" fontId="5" fillId="7" borderId="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
    <xf numFmtId="0" fontId="6" fillId="8" borderId="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
    <xf numFmtId="0" fontId="3" fillId="4" borderId="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
    <xf numFmtId="0" fontId="3" fillId="9" borderId="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="left" vertical="center"/></xf>
    <xf numFmtId="164" fontId="3" fillId="9" borderId="1" applyFont="1" applyNumberFormat="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
    <xf numFmtId="1" fontId="3" fillId="9" borderId="1" applyFont="1" applyNumberFormat="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
    <xf numFmtId="165" fontId="3" fillId="9" borderId="1" applyFont="1" applyNumberFormat="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
    <xf numFmtId="0" fontId="3" fillId="4" borderId="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="left" vertical="center" indent="1"/></xf>
    <xf numFmtId="164" fontId="7" fillId="6" borderId="1" applyFont="1" applyNumberFormat="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
    <xf numFmtId="164" fontId="5" fillId="7" borderId="1" applyFont="1" applyNumberFormat="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
    <xf numFmtId="164" fontId="6" fillId="8" borderId="1" applyFont="1" applyNumberFormat="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
    <xf numFmtId="165" fontId="7" fillId="4" borderId="1" applyFont="1" applyNumberFormat="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
  </cellXfs>
  <cellStyles count="1">
    <cellStyle name="Normal" xfId="0" builtinId="0"/>
  </cellStyles>
</styleSheet>"""

    private fun sanitizeSheetName(raw: String): String {
        val cleaned = raw.replace(Regex("[\\\\/*?:\\[\\]]"), " ").trim()
        return if (cleaned.length > 31) cleaned.substring(0, 31) else cleaned.ifEmpty { "Sheet" }
    }

    private fun formatNum(value: Double): String {
        return if (value == value.toLong().toDouble() && kotlin.math.abs(value) < 1e14) {
            value.toLong().toString()
        } else {
            String.format(java.util.Locale.US, "%.6f", value).trimEnd('0').trimEnd('.')
        }
    }

    private fun escapeXml(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&apos;")
                '\t', '\n', '\r' -> sb.append(ch)
                else -> if (ch.code >= 0x20) sb.append(ch)
            }
        }
        return sb.toString()
    }
}
