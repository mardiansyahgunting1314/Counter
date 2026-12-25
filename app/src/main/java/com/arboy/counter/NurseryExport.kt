package com.arboy.counter

import com.arboy.counter.Cell.Style

/** Turns a [NurseryReport] into the sheets of the Excel file. [text] looks up a string resource. */
class NurseryExport private constructor(private val report: NurseryReport, private val text: (Int) -> String) {

    companion object {
        fun sheets(report: NurseryReport, exportedOn: String, text: (Int) -> String): List<Sheet> =
            with(NurseryExport(report, text)) {
                listOf(summary(exportedOn), perArea(), beds(), movements(), perSpecies(), perMonth())
            }
    }

    private fun summary(exportedOn: String): Sheet {
        val stock = report.total
        fun line(label: Int, value: Long) = listOf(Cell.Text(text(label)), Cell.Number(value))
        return Sheet(
            text(R.string.sheet_summary), listOf(28, 18),
            listOf(
                listOf(Cell.Text(text(R.string.excel_title), Style.TITLE)),
                listOf(Cell.Text(text(R.string.excel_date)), Cell.Date(exportedOn)),
                emptyList(),
                header(R.string.excel_item, R.string.excel_quantity),
                line(R.string.excel_area_count, report.perArea.size.toLong()),
                line(R.string.label_beds, report.perArea.sumOf { it.area.bedCount }),
                line(R.string.excel_initial, stock.initial),
                line(R.string.excel_in, stock.incoming),
                line(R.string.excel_out, stock.outgoing),
                line(R.string.excel_dead, stock.dead),
                listOf(Cell.Text(text(R.string.excel_remaining), Style.TOTAL_TEXT), Cell.Number(stock.remaining, Style.TOTAL_NUMBER)),
                listOf(Cell.Text(text(R.string.excel_survival)), rate(stock)),
                emptyList(),
                listOf(Cell.Text(text(R.string.excel_footer)))
            )
        )
    }

    private fun perArea() = Sheet(
        text(R.string.sheet_areas), listOf(24, 20, 12, 16, 14, 14, 18, 16, 14, 30),
        listOf(
            header(
                R.string.label_area, R.string.label_species, R.string.sheet_beds, R.string.excel_initial,
                R.string.excel_in, R.string.excel_out, R.string.excel_dead, R.string.excel_remaining, R.string.excel_survival, R.string.excel_note
            )
        ) + report.perArea.map { (area, stock) ->
            listOf(Cell.Text(area.name), Cell.Text(area.species), Cell.Number(area.bedCount)) +
                stockCells(stock) + rate(stock) + Cell.Text(area.note)
        } + listOf(
            listOf(total(text(R.string.excel_total)), total(""), Cell.Number(report.perArea.sumOf { it.area.bedCount }, Style.TOTAL_NUMBER)) +
                stockCells(report.total, Style.TOTAL_NUMBER)
        ),
        headerRow = 0
    )

    private fun beds() = Sheet(
        text(R.string.sheet_beds), listOf(24, 20, 14, 18, 18, 16, 14),
        listOf(
            header(
                R.string.label_area, R.string.label_species, R.string.label_rows, R.string.label_columns,
                R.string.excel_bed_total, R.string.label_beds, R.string.excel_total
            )
        ) + report.perArea.flatMap { (area, _) ->
            area.groups.map { group ->
                listOf(
                    Cell.Text(area.name), Cell.Text(area.species), Cell.Number(group.rows), Cell.Number(group.columns),
                    Cell.Number(group.rows.toLong() * group.columns), Cell.Number(group.beds), Cell.Number(group.total)
                )
            }
        },
        headerRow = 0
    )

    private fun movements(): Sheet {
        val areas = report.perArea.associate { it.area.id to it.area }
        return Sheet(
            text(R.string.sheet_movements), listOf(14, 14, 24, 20, 12, 28, 36),
            listOf(
                header(
                    R.string.label_date, R.string.excel_type, R.string.label_area, R.string.label_species,
                    R.string.excel_quantity, R.string.excel_party, R.string.excel_note
                )
            ) +
                report.movements.map { movement ->
                    val area = areas[movement.areaId]
                    listOf(
                        Cell.Date(movement.date), Cell.Text(text(movement.type.label)),
                        Cell.Text(area?.name.orEmpty()), Cell.Text(area?.species.orEmpty()),
                        Cell.Number(movement.quantity), Cell.Text(movement.party), Cell.Text(movement.note)
                    )
                },
            headerRow = 0
        )
    }

    private fun perSpecies() = Sheet(
        text(R.string.sheet_species), listOf(24, 16, 14, 14, 14, 18, 16, 14),
        listOf(
            header(
                R.string.label_species, R.string.excel_area_count, R.string.excel_initial, R.string.excel_in,
                R.string.excel_out, R.string.excel_dead, R.string.excel_remaining, R.string.excel_survival
            )
        ) + report.perSpecies.map { item ->
            listOf(Cell.Text(item.species.ifEmpty { text(R.string.species_unknown) }), Cell.Number(item.areaCount)) +
                stockCells(item.stock) + rate(item.stock)
        },
        headerRow = 0
    )

    private fun perMonth() = Sheet(
        text(R.string.sheet_months), listOf(14, 16, 16, 18),
        listOf(header(R.string.column_month, R.string.excel_in, R.string.excel_out, R.string.excel_dead)) + report.perMonth.map { (month, stock) ->
            listOf(
                Cell.Text(month), Cell.Number(stock.incoming), Cell.Number(stock.outgoing), Cell.Number(stock.dead)
            )
        },
        headerRow = 0
    )

    private fun header(vararg labels: Int): List<Cell> = labels.map { Cell.Text(text(it), Style.HEADER) }

    private fun total(label: String): Cell = Cell.Text(label, Style.TOTAL_TEXT)

    private fun rate(stock: Stock): Cell =
        stock.survivalRate?.let { Cell.Number(it, Style.PERCENT) } ?: Cell.Empty

    private fun stockCells(stock: Stock, style: Style = Style.NUMBER): List<Cell> =
        listOf(stock.initial, stock.incoming, stock.outgoing, stock.dead, stock.remaining).map { Cell.Number(it, style) }
}
