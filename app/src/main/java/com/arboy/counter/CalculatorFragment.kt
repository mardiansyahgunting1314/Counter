package com.arboy.counter

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.card.MaterialCardView
import com.google.android.material.snackbar.Snackbar

/** Quick calculator; its result can be saved as an area. */
class CalculatorFragment : Fragment(R.layout.fragment_calculator) {

    private companion object {
        const val KEY_CUSTOM_MODE = "custom_mode"
        const val KEY_ROWS = "rows"
        const val KEY_COLS = "cols"
        const val KEY_BEDS = "beds"
        const val KEY_CUSTOM_ROWS = "custom_rows"
        const val KEY_CUSTOM_COLS = "custom_cols"
    }

    private data class BedInputs(
        val root: View,
        val rowsInput: EditText,
        val columnsInput: EditText,
        val totalView: TextView,
        val nameView: TextView,
        val watcher: TextWatcher
    )

    private val formats by lazy { Formats.of(requireContext()) }
    private val calculator = PolybagCalculator()
    private val customBeds = mutableListOf<BedInputs>()

    private lateinit var etRows: EditText
    private lateinit var etColumns: EditText
    private lateinit var etBeds: EditText
    private lateinit var tvPerBedTotal: TextView
    private lateinit var tvPerBedFormula: TextView
    private lateinit var tvGrandTotal: TextView
    private lateinit var tvResultHint: TextView
    private lateinit var tvPerBedLabel: TextView
    private lateinit var tvModeDescription: TextView
    private lateinit var tvCustomBedsSummary: TextView
    private lateinit var customBedsContainer: LinearLayout
    private lateinit var tvEmptyBeds: TextView
    private lateinit var btnAddBed: MaterialButton
    private lateinit var btnReset: MaterialButton
    private lateinit var btnSaveArea: MaterialButton
    private lateinit var toggleMode: MaterialButtonToggleGroup
    private lateinit var cardSameInputs: MaterialCardView
    private lateinit var cardCustomBeds: MaterialCardView

    private var isCustomMode: Boolean = false

    private val mainWatcher = object : TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
            recalculate()
        }
        override fun afterTextChanged(s: Editable?) {}
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        customBeds.clear()
        bindViews(view)
        setupListeners()
        restoreState(savedInstanceState)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (view == null) return
        outState.putBoolean(KEY_CUSTOM_MODE, isCustomMode)
        outState.putString(KEY_ROWS, etRows.text?.toString().orEmpty())
        outState.putString(KEY_COLS, etColumns.text?.toString().orEmpty())
        outState.putString(KEY_BEDS, etBeds.text?.toString().orEmpty())

        val rows = ArrayList<String>(customBeds.size)
        val cols = ArrayList<String>(customBeds.size)
        customBeds.forEach { bed ->
            rows.add(bed.rowsInput.text?.toString().orEmpty())
            cols.add(bed.columnsInput.text?.toString().orEmpty())
        }
        outState.putStringArrayList(KEY_CUSTOM_ROWS, rows)
        outState.putStringArrayList(KEY_CUSTOM_COLS, cols)
    }

    private fun restoreState(savedInstanceState: Bundle?) {
        if (savedInstanceState == null) {
            setMode(custom = false, triggerRecalc = false)
            recalculate()
            return
        }

        val customMode = savedInstanceState.getBoolean(KEY_CUSTOM_MODE, false)
        val rows = savedInstanceState.getString(KEY_ROWS, "")
        val cols = savedInstanceState.getString(KEY_COLS, "")
        val beds = savedInstanceState.getString(KEY_BEDS, "1")
        val customRows = savedInstanceState.getStringArrayList(KEY_CUSTOM_ROWS) ?: arrayListOf()
        val customCols = savedInstanceState.getStringArrayList(KEY_CUSTOM_COLS) ?: arrayListOf()

        etRows.setText(rows)
        etColumns.setText(cols)
        etBeds.setText(beds)

        // Rebuild custom beds without triggering extra mode side effects.
        clearCustomBedsSilently()
        val count = maxOf(customRows.size, customCols.size)
        for (i in 0 until count) {
            addCustomBed(
                prefillFromMain = false,
                presetRows = customRows.getOrNull(i),
                presetColumns = customCols.getOrNull(i)
            )
        }

        setMode(custom = customMode, triggerRecalc = false)
        recalculate()
    }

    private fun clearCustomBedsSilently() {
        val bedsToRemove = customBeds.toList()
        bedsToRemove.forEach { bed ->
            bed.rowsInput.removeTextChangedListener(bed.watcher)
            bed.columnsInput.removeTextChangedListener(bed.watcher)
            customBedsContainer.removeView(bed.root)
        }
        customBeds.clear()
        refreshBedLabels()
    }

    private fun bindViews(view: View) {
        etRows = view.findViewById(R.id.etRows)
        etColumns = view.findViewById(R.id.etColumns)
        etBeds = view.findViewById(R.id.etBeds)
        tvPerBedTotal = view.findViewById(R.id.tvPerBedTotal)
        tvPerBedFormula = view.findViewById(R.id.tvPerBedFormula)
        tvGrandTotal = view.findViewById(R.id.tvGrandTotal)
        tvResultHint = view.findViewById(R.id.tvResultHint)
        tvPerBedLabel = view.findViewById(R.id.tvPerBedLabel)
        tvModeDescription = view.findViewById(R.id.tvModeDescription)
        tvCustomBedsSummary = view.findViewById(R.id.tvCustomBedsSummary)
        customBedsContainer = view.findViewById(R.id.customBedsContainer)
        tvEmptyBeds = view.findViewById(R.id.tvEmptyBeds)
        btnAddBed = view.findViewById(R.id.btnAddBed)
        btnSaveArea = view.findViewById(R.id.btnSaveArea)
        btnReset = view.findViewById(R.id.btnReset)
        toggleMode = view.findViewById(R.id.toggleMode)
        cardSameInputs = view.findViewById(R.id.cardSameInputs)
        cardCustomBeds = view.findViewById(R.id.cardCustomBeds)
    }

    private fun setupListeners() {
        etRows.addTextChangedListener(mainWatcher)
        etColumns.addTextChangedListener(mainWatcher)
        etBeds.addTextChangedListener(mainWatcher)

        btnAddBed.setOnClickListener { addCustomBed(prefillFromMain = customBeds.isEmpty()) }
        btnReset.setOnClickListener { resetAll() }
        btnSaveArea.setOnClickListener { saveAsArea() }

        toggleMode.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            val custom = checkedId == R.id.btnModeCustom
            if (custom != isCustomMode) {
                setMode(custom = custom, triggerRecalc = true)
            }
        }
    }

    private fun setMode(custom: Boolean, triggerRecalc: Boolean) {
        isCustomMode = custom
        if (toggleMode.checkedButtonId != (if (custom) R.id.btnModeCustom else R.id.btnModeSame)) {
            toggleMode.check(if (custom) R.id.btnModeCustom else R.id.btnModeSame)
        }

        cardSameInputs.visibility = if (custom) View.GONE else View.VISIBLE
        cardCustomBeds.visibility = if (custom) View.VISIBLE else View.GONE

        tvModeDescription.text = if (custom) {
            getString(R.string.custom_mode_note)
        } else {
            getString(R.string.same_mode_note)
        }

        if (custom && customBeds.isEmpty()) {
            addCustomBed(prefillFromMain = true)
            return // addCustomBed triggers recalculate
        }

        if (triggerRecalc) recalculate()
    }

    private fun addCustomBed(
        prefillFromMain: Boolean = false,
        presetRows: String? = null,
        presetColumns: String? = null
    ) {
        val itemView = LayoutInflater.from(requireContext()).inflate(R.layout.item_bed, customBedsContainer, false)
        val rowsInput = itemView.findViewById<EditText>(R.id.etBedRows)
        val columnsInput = itemView.findViewById<EditText>(R.id.etBedColumns)
        val totalView = itemView.findViewById<TextView>(R.id.tvBedTotal)
        val nameView = itemView.findViewById<TextView>(R.id.tvBedName)
        val removeButton = itemView.findViewById<ImageButton>(R.id.btnRemoveBed)

        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                recalculate()
            }
            override fun afterTextChanged(s: Editable?) {}
        }

        rowsInput.addTextChangedListener(watcher)
        columnsInput.addTextChangedListener(watcher)

        when {
            presetRows != null || presetColumns != null -> {
                if (!presetRows.isNullOrEmpty()) rowsInput.setText(presetRows)
                if (!presetColumns.isNullOrEmpty()) columnsInput.setText(presetColumns)
            }
            prefillFromMain -> {
                val rows = calculator.parsePositiveInt(etRows.text?.toString())
                val cols = calculator.parsePositiveInt(etColumns.text?.toString())
                if (rows > 0) rowsInput.setText(rows.toString())
                if (cols > 0) columnsInput.setText(cols.toString())
            }
        }

        val bed = BedInputs(itemView, rowsInput, columnsInput, totalView, nameView, watcher)
        customBeds.add(bed)
        customBedsContainer.addView(itemView)

        removeButton.setOnClickListener { removeCustomBed(bed) }

        refreshBedLabels()
        recalculate()

        // Focus first empty field for quick entry when user adds manually.
        if (presetRows == null && presetColumns == null) {
            when {
                rowsInput.text.isNullOrBlank() -> rowsInput.requestFocus()
                columnsInput.text.isNullOrBlank() -> columnsInput.requestFocus()
            }
        }
    }

    private fun removeCustomBed(bed: BedInputs) {
        bed.rowsInput.removeTextChangedListener(bed.watcher)
        bed.columnsInput.removeTextChangedListener(bed.watcher)
        customBedsContainer.removeView(bed.root)
        customBeds.remove(bed)
        refreshBedLabels()
        recalculate()
    }

    private fun refreshBedLabels() {
        customBeds.forEachIndexed { index, bed ->
            bed.nameView.text = getString(R.string.bed_name, index + 1)
        }
        tvEmptyBeds.visibility = if (customBeds.isEmpty()) View.VISIBLE else View.GONE
        tvCustomBedsSummary.text = if (customBeds.isEmpty()) {
            getString(R.string.custom_beds_desc)
        } else {
            getString(R.string.total_custom_beds, customBeds.size)
        }
    }

    private fun recalculate() {
        val custom = calculator.calculateCustom(
            customBeds.map { bed ->
                calculator.parseBed(bed.rowsInput.text?.toString(), bed.columnsInput.text?.toString())
            }
        )
        customBeds.zip(custom.bedTotals).forEach { (bed, total) ->
            bed.totalView.text = getString(R.string.bed_total_format, formatNumber(total))
        }

        if (isCustomMode) showCustomResult(custom) else showSameSizeResult(calculateSameSize())
    }

    private fun calculateSameSize(): SameSizeResult = calculator.calculateSameSize(
        calculator.parseBed(etRows.text?.toString(), etColumns.text?.toString()),
        calculator.parseBedCount(etBeds.text?.toString())
    )

    private fun showCustomResult(result: CustomBedsResult) {
        tvGrandTotal.text = formatNumber(result.grandTotal)
        tvPerBedLabel.text = getString(R.string.custom_total_label)
        tvPerBedTotal.text = formatNumber(result.filledBeds.toLong())
        tvPerBedFormula.text = getString(R.string.filled_beds_count, result.filledBeds, customBeds.size)
        tvResultHint.text = when {
            customBeds.isEmpty() -> getString(R.string.result_hint_custom_empty)
            result.filledBeds == 0 -> getString(R.string.result_hint_custom_unfilled)
            else -> getString(R.string.result_hint_custom)
        }
    }

    private fun showSameSizeResult(result: SameSizeResult) {
        tvGrandTotal.text = formatNumber(result.grandTotal)
        tvPerBedLabel.text = getString(R.string.total_per_bed)
        tvPerBedTotal.text = formatNumber(result.bed.total)
        tvPerBedFormula.text = getString(
            R.string.summary_format,
            formatNumber(result.bed.rows.toLong()),
            formatNumber(result.bed.columns.toLong())
        )
        tvResultHint.text = if (result.bedCount > 0) {
            getString(R.string.result_hint_same_detail, formatNumber(result.bedCount.toLong()))
        } else {
            getString(R.string.result_hint_same)
        }
    }

    private fun resetAll() {
        // Clear custom beds first to avoid noisy recalculations.
        val bedsToRemove = customBeds.toList()
        bedsToRemove.forEach { bed ->
            bed.rowsInput.removeTextChangedListener(bed.watcher)
            bed.columnsInput.removeTextChangedListener(bed.watcher)
            customBedsContainer.removeView(bed.root)
        }
        customBeds.clear()
        refreshBedLabels()

        etRows.setText("")
        etColumns.setText("")
        etBeds.setText("1")

        setMode(custom = false, triggerRecalc = false)
        etRows.requestFocus()
        recalculate()
    }

    private fun saveAsArea() {
        val groups = if (isCustomMode) {
            customBeds
                .map { calculator.parseBed(it.rowsInput.text?.toString(), it.columnsInput.text?.toString()) }
                .filter { it.isFilled }
                .map { BedGroup(it.rows, it.columns, 1) }
        } else {
            val same = calculateSameSize()
            listOf(BedGroup(same.bed.rows, same.bed.columns, same.bedCount)).filter { it.total > 0 }
        }
        if (groups.isEmpty()) {
            Snackbar.make(requireView(), R.string.calculator_empty, Snackbar.LENGTH_LONG).show()
        } else {
            startActivity(AreaEditorActivity.newArea(requireContext(), groups))
        }
    }

    private fun formatNumber(value: Long): String = formats.number(value)
}
