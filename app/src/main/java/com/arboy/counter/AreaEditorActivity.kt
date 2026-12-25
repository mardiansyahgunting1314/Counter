package com.arboy.counter

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.addCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import com.arboy.counter.databinding.ItemBedGroupBinding
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout

/** Adds or changes one area and its beds. */
class AreaEditorActivity : AppCompatActivity() {

    companion object {
        private const val EXTRA_ID = "area_id"
        private const val EXTRA_GROUPS = "groups"

        fun newArea(context: Context, groups: List<BedGroup> = emptyList()): Intent =
            Intent(context, AreaEditorActivity::class.java)
                .putExtra(EXTRA_GROUPS, groups.flatMap { listOf(it.rows, it.columns, it.beds) }.map(Int::toString).toTypedArray())

        fun editArea(context: Context, id: Long): Intent =
            Intent(context, AreaEditorActivity::class.java).putExtra(EXTRA_ID, id)
    }

    private val formats by lazy { Formats.of(this) }
    private val store by lazy { NurseryStore.get(this) }
    private val calculator = PolybagCalculator()
    private val groupViews = mutableListOf<ItemBedGroupBinding>()
    private var areaId = 0L

    /** The form as it was opened, to notice unsaved changes. */
    private var original = emptyList<String>()

    private lateinit var etName: TextInputEditText
    private lateinit var etSpecies: TextInputEditText
    private lateinit var etNote: TextInputEditText
    private lateinit var tilName: TextInputLayout
    private lateinit var groupsLayout: LinearLayout
    private lateinit var tvTotal: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_area_editor)
        etName = findViewById(R.id.etName)
        etSpecies = findViewById(R.id.etSpecies)
        etNote = findViewById(R.id.etNote)
        tilName = findViewById(R.id.tilName)
        groupsLayout = findViewById(R.id.groups)
        tvTotal = findViewById(R.id.tvTotal)
        areaId = intent.getLongExtra(EXTRA_ID, 0L)

        val area = store.areas().firstOrNull { it.id == areaId }
        if (areaId != 0L && area == null) {
            finish()
            return
        }
        var values = area?.groups?.flatMap { listOf(it.rows, it.columns, it.beds) }?.map(Int::toString)
            ?: intent.getStringArrayExtra(EXTRA_GROUPS)?.toList().orEmpty()
        if (savedInstanceState == null) {
            area?.let {
                etName.setText(it.name)
                etSpecies.setText(it.species)
                etNote.setText(it.note)
            }
        } else {
            values = savedInstanceState.getStringArray(EXTRA_GROUPS)?.toList().orEmpty()
        }
        values.chunked(3).forEach { (rows, columns, beds) -> addGroup(rows, columns, beds) }
        if (savedInstanceState == null && groupViews.isEmpty()) addGroup("", "", "1")
        original = savedInstanceState?.getStringArray("original")?.toList()
            ?: if (intent.hasExtra(EXTRA_GROUPS) && values.isNotEmpty()) emptyList() else formValues()

        etName.doAfterTextChanged { tilName.error = null }
        findViewById<View>(R.id.btnAddGroup).setOnClickListener {
            addGroup("", "", "1")
            groupViews.last().etGroupRows.requestFocus()
        }
        findViewById<View>(R.id.btnSave).setOnClickListener { save() }
        findViewById<MaterialToolbar>(R.id.toolbar).apply {
            setTitle(if (area == null) R.string.add_area else R.string.edit_area)
            setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }
            menu.findItem(R.id.action_delete).isVisible = area != null
            setOnMenuItemClickListener {
                confirmDelete()
                true
            }
        }
        onBackPressedDispatcher.addCallback(this) { closeOrConfirm() }
        updateTotals()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putStringArray(EXTRA_GROUPS, groupValues().toTypedArray())
        outState.putStringArray("original", original.toTypedArray())
    }

    private fun addGroup(rows: String, columns: String, beds: String) {
        val group = ItemBedGroupBinding.inflate(layoutInflater, groupsLayout, true)
        groupViews += group
        group.etGroupRows.setText(rows)
        group.etGroupColumns.setText(columns)
        group.etGroupBeds.setText(beds)
        listOf(group.etGroupRows, group.etGroupColumns, group.etGroupBeds).forEach { field ->
            field.doAfterTextChanged { updateTotals() }
        }
        group.btnRemoveGroup.setOnClickListener {
            groupViews -= group
            groupsLayout.removeView(group.root)
            updateTotals()
        }
        updateTotals()
    }

    private fun parse(group: ItemBedGroupBinding) = BedGroup(
        calculator.parsePositiveInt(group.etGroupRows.text?.toString()),
        calculator.parsePositiveInt(group.etGroupColumns.text?.toString()),
        calculator.parsePositiveInt(group.etGroupBeds.text?.toString())
    )

    private fun updateTotals() {
        groupViews.forEach { it.tvGroupTotal.text = polybags(parse(it).total) }
        tvTotal.text = polybags(groupViews.sumOf { parse(it).total })
    }

    private fun polybags(value: Long) = getString(R.string.bed_total_format, formats.number(value))

    private fun groupValues() = groupViews.flatMap { group ->
        listOf(group.etGroupRows, group.etGroupColumns, group.etGroupBeds).map { it.text?.toString().orEmpty() }
    }

    private fun formValues() =
        listOf(etName, etSpecies, etNote).map { it.text?.toString().orEmpty() } + groupValues()

    private fun save() {
        val name = etName.text.toString().trim()
        val groups = groupViews.map(::parse)
        if (name.isEmpty()) {
            tilName.error = getString(R.string.error_name_required)
            etName.requestFocus()
            return
        }
        if (groups.isEmpty() || groups.any { it.total == 0L }) {
            showError(R.string.error_beds_required)
            return
        }
        val area = Area(areaId, name, etSpecies.text.toString().trim(), etNote.text.toString().trim(), groups)
        when (store.save(area)) {
            NurseryStore.SaveResult.SAVED -> {
                Toast.makeText(this, R.string.area_saved, Toast.LENGTH_SHORT).show()
                finish()
            }
            NurseryStore.SaveResult.NAME_TAKEN -> {
                tilName.error = getString(R.string.error_name_taken)
                etName.requestFocus()
            }
            NurseryStore.SaveResult.NOT_ENOUGH_STOCK -> showError(R.string.error_area_stock)
        }
    }

    private fun showError(message: Int) =
        Snackbar.make(groupsLayout, message, Snackbar.LENGTH_LONG).show()

    private fun confirmDelete() {
        val area = store.areas().firstOrNull { it.id == areaId } ?: return
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.delete_area)
            .setMessage(getString(R.string.delete_area_message, area.name, store.movements().count { it.areaId == areaId }))
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.delete) { _, _ ->
                store.deleteArea(areaId)
                finish()
            }
            .show()
    }

    private fun closeOrConfirm() {
        if (formValues() == original) {
            finish()
            return
        }
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.discard_title)
            .setMessage(R.string.discard_message)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.discard) { _, _ -> finish() }
            .show()
    }
}
