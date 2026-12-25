package com.arboy.counter

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.TableLayout
import android.widget.TableRow
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.google.android.material.snackbar.Snackbar
import java.io.File
import java.io.IOException
import java.io.OutputStream
import kotlin.concurrent.thread

/** Totals of the whole nursery and the Excel export. */
class ReportFragment : NurseryFragment(R.layout.fragment_report) {

    private companion object {
        const val XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    }

    private val formats by lazy { Formats.of(requireContext()) }

    private val createDocument =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            result.data?.data?.let(::saveTo)
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        view.findViewById<View>(R.id.btnExport).setOnClickListener { ifNotEmpty { chooseLocation() } }
        view.findViewById<View>(R.id.btnShare).setOnClickListener { ifNotEmpty { share() } }
    }

    override fun show(report: NurseryReport) {
        val stock = report.total
        val view = requireView()
        view.findViewById<TextView>(R.id.tvRemaining).text = formats.number(stock.remaining)
        view.findViewById<TextView>(R.id.tvBreakdown).text = getString(
            R.string.report_breakdown, formats.number(stock.initial), formats.number(stock.incoming),
            formats.number(stock.outgoing), formats.number(stock.dead), formats.percent(stock.survivalRate)
        )
        val columns = listOf(R.string.column_remaining, R.string.column_initial, R.string.type_in, R.string.type_out, R.string.type_dead)
        fill(R.id.tableAreas, listOf(R.string.label_area) + columns, report.perArea.map { listOf(it.area.name) + cells(it.stock) })
        fill(R.id.tableSpecies, listOf(R.string.label_species) + columns, report.perSpecies.map {
            listOf(it.species.ifEmpty { getString(R.string.species_unknown) }) + cells(it.stock)
        })
        fill(
            R.id.tableMonths,
            listOf(R.string.column_month, R.string.type_in, R.string.type_out, R.string.type_dead),
            report.perMonth.map { listOf(it.month) + cells(it.stock).takeLast(3) }
        )
    }

    /** The remaining stock comes first, so it is visible without scrolling on a phone. */
    private fun cells(stock: Stock) =
        listOf(stock.remaining, stock.initial, stock.incoming, stock.outgoing, stock.dead).map(formats::number)

    private fun fill(tableId: Int, header: List<Int>, rows: List<List<String>>) {
        val table = requireView().findViewById<TableLayout>(tableId)
        table.removeAllViews()
        if (rows.isEmpty()) {
            table.addView(row(listOf(getString(R.string.report_no_data)), R.color.text_secondary))
            return
        }
        table.addView(row(header.map(::getString), R.color.text_secondary))
        rows.forEach { table.addView(row(it, R.color.text_primary)) }
    }

    private fun row(values: List<String>, color: Int) = TableRow(requireContext()).apply {
        val padding = (8 * resources.displayMetrics.density).toInt()
        values.forEachIndexed { index, value ->
            addView(TextView(context).apply {
                text = value
                textSize = 14f
                setTextColor(ContextCompat.getColor(context, color))
                gravity = if (index == 0) Gravity.START else Gravity.END
                maxWidth = padding * 20
                setPadding(if (index == 0) 0 else padding, padding, 0, padding)
            })
        }
    }

    private fun ifNotEmpty(action: () -> Unit) =
        if (store.areas().isEmpty()) message(R.string.export_empty) else action()

    private fun fileName() = getString(R.string.export_file_name, Formats.today())

    private fun chooseLocation() {
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE)
            .setType(XLSX)
            .putExtra(Intent.EXTRA_TITLE, fileName())
        try {
            createDocument.launch(intent)
        } catch (e: ActivityNotFoundException) {
            share() // Some devices have no file picker.
        }
    }

    private fun saveTo(uri: Uri) {
        val resolver = requireContext().applicationContext.contentResolver
        export({ resolver.openOutputStream(uri, "wt") ?: throw IOException("No stream for $uri") }) {
            message(R.string.export_done)
        }
    }

    private fun share() {
        val context = requireContext()
        val file = File(File(context.cacheDir, "exports").apply { mkdirs() }, fileName())
        export({ file.outputStream() }) {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
            val send = Intent(Intent.ACTION_SEND)
                .setType(XLSX)
                .putExtra(Intent.EXTRA_STREAM, uri)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            send.clipData = ClipData.newRawUri(null, uri)
            startActivity(Intent.createChooser(send, getString(R.string.export_share)))
        }
    }

    /** Writes off the main thread, because the target can be a slow cloud folder. */
    private fun export(open: () -> OutputStream, onDone: () -> Unit) {
        val sheets = NurseryExport.sheets(store.report(), Formats.today(), ::getString)
        val activity = requireActivity()
        thread {
            val saved = try {
                open().use { XlsxWriter.write(sheets, it) }
                true
            } catch (e: IOException) {
                false
            } catch (e: SecurityException) {
                false
            }
            activity.runOnUiThread {
                if (isAdded && view != null) if (saved) onDone() else message(R.string.export_failed)
            }
        }
    }

    private fun message(text: Int) = Snackbar.make(requireView(), text, Snackbar.LENGTH_LONG).show()
}
