package com.arboy.counter

import com.arboy.counter.Cell.Style

/** Turns a [NurseryReport] into the sheets of the Excel file. */
object NurseryExport {

    fun sheets(report: NurseryReport, exportedOn: String): List<Sheet> = listOf(
        summary(report, exportedOn), perArea(report), beds(report),
        movements(report), perSpecies(report), perMonth(report)
    )

    fun typeLabel(type: MovementType) = when (type) {
        MovementType.OUT -> "Keluar"
        MovementType.IN -> "Masuk"
        MovementType.DEAD -> "Mati/rusak"
    }

    private fun summary(report: NurseryReport, exportedOn: String): Sheet {
        val stock = report.total
        fun line(label: String, value: Long) = listOf(Cell.Text(label), Cell.Number(value))
        return Sheet(
            "Ringkasan", listOf(28, 18),
            listOf(
                listOf(Cell.Text("Laporan Bibit Nursery", Style.TITLE)),
                listOf(Cell.Text("Tanggal ekspor"), Cell.Date(exportedOn)),
                emptyList(),
                header("Keterangan", "Jumlah"),
                line("Jumlah area", report.perArea.size.toLong()),
                line("Jumlah bedengan", report.perArea.sumOf { it.area.bedCount }),
                line("Stok awal", stock.initial),
                line("Bibit masuk", stock.incoming),
                line("Bibit keluar", stock.outgoing),
                line("Bibit mati/rusak", stock.dead),
                listOf(Cell.Text("Sisa bibit", Style.TOTAL_TEXT), Cell.Number(stock.remaining, Style.TOTAL_NUMBER)),
                listOf(Cell.Text("Tingkat hidup"), rate(stock)),
                emptyList(),
                listOf(Cell.Text("Dibuat dengan Polybag Counter oleh Mardiansyah Gunting"))
            )
        )
    }

    private fun perArea(report: NurseryReport) = Sheet(
        "Per Area", listOf(24, 20, 12, 14, 12, 12, 12, 14, 14, 30),
        listOf(
            header(
                "Area", "Jenis bibit", "Bedengan", "Stok awal", "Masuk", "Keluar",
                "Mati/rusak", "Sisa bibit", "Tingkat hidup", "Catatan"
            )
        ) + report.perArea.map { (area, stock) ->
            listOf(Cell.Text(area.name), Cell.Text(area.species), Cell.Number(area.bedCount)) +
                stockCells(stock) + rate(stock) + Cell.Text(area.note)
        } + listOf(
            listOf(total("Total"), total(""), Cell.Number(report.perArea.sumOf { it.area.bedCount }, Style.TOTAL_NUMBER)) +
                stockCells(report.total, Style.TOTAL_NUMBER)
        ),
        headerRow = 0
    )

    private fun beds(report: NurseryReport) = Sheet(
        "Bedengan", listOf(24, 20, 14, 18, 18, 16, 14),
        listOf(
            header("Area", "Jenis bibit", "Jumlah baris", "Polybag per baris", "Total per bedengan", "Jumlah bedengan", "Total")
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

    private fun movements(report: NurseryReport): Sheet {
        val areas = report.perArea.associate { it.area.id to it.area }
        return Sheet(
            "Catatan Bibit", listOf(14, 14, 24, 20, 12, 28, 36),
            listOf(header("Tanggal", "Jenis catatan", "Area", "Jenis bibit", "Jumlah", "Tujuan/asal/penyebab", "Catatan")) +
                report.movements.map { movement ->
                    val area = areas[movement.areaId]
                    listOf(
                        Cell.Date(movement.date), Cell.Text(typeLabel(movement.type)),
                        Cell.Text(area?.name.orEmpty()), Cell.Text(area?.species.orEmpty()),
                        Cell.Number(movement.quantity), Cell.Text(movement.party), Cell.Text(movement.note)
                    )
                },
            headerRow = 0
        )
    }

    private fun perSpecies(report: NurseryReport) = Sheet(
        "Per Jenis", listOf(24, 14, 14, 12, 12, 12, 14, 14),
        listOf(
            header("Jenis bibit", "Jumlah area", "Stok awal", "Masuk", "Keluar", "Mati/rusak", "Sisa bibit", "Tingkat hidup")
        ) + report.perSpecies.map { item ->
            listOf(Cell.Text(item.species.ifEmpty { "Tanpa jenis" }), Cell.Number(item.areaCount)) +
                stockCells(item.stock) + rate(item.stock)
        },
        headerRow = 0
    )

    private fun perMonth(report: NurseryReport) = Sheet(
        "Per Bulan", listOf(14, 12, 12, 14),
        listOf(header("Bulan", "Masuk", "Keluar", "Mati/rusak")) + report.perMonth.map { (month, stock) ->
            listOf(
                Cell.Text(month), Cell.Number(stock.incoming), Cell.Number(stock.outgoing), Cell.Number(stock.dead)
            )
        },
        headerRow = 0
    )

    private fun header(vararg labels: String): List<Cell> = labels.map { Cell.Text(it, Style.HEADER) }

    private fun total(label: String): Cell = Cell.Text(label, Style.TOTAL_TEXT)

    private fun rate(stock: Stock): Cell =
        stock.survivalRate?.let { Cell.Number(it, Style.PERCENT) } ?: Cell.Empty

    private fun stockCells(stock: Stock, style: Style = Style.NUMBER): List<Cell> =
        listOf(stock.initial, stock.incoming, stock.outgoing, stock.dead, stock.remaining).map { Cell.Number(it, style) }
}
