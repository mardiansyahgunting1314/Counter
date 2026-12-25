package com.arboy.counter

import android.app.DatePickerDialog
import android.app.Dialog
import android.os.Bundle
import android.widget.ArrayAdapter
import androidx.appcompat.app.AlertDialog
import androidx.core.os.bundleOf
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import com.arboy.counter.databinding.DialogMovementBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.util.Calendar

/** Adds, changes or deletes one movement. */
class MovementDialog : DialogFragment() {

    companion object {
        const val RESULT = "movement_changed"
        private const val ARG_AREA = "area"
        private const val ARG_MOVEMENT = "movement"
        private const val KEY_DATE = "date"

        fun show(manager: FragmentManager, areaId: Long = 0, movementId: Long = 0) {
            if (manager.isStateSaved || manager.findFragmentByTag(RESULT) != null) return
            MovementDialog().apply { arguments = bundleOf(ARG_AREA to areaId, ARG_MOVEMENT to movementId) }
                .show(manager, RESULT)
        }
    }

    private val formats by lazy { Formats.of(requireContext()) }
    private val store by lazy { NurseryStore.get(requireContext()) }
    private lateinit var binding: DialogMovementBinding
    private lateinit var areas: List<Area>
    private var editing: Movement? = null
    private var areaId = 0L
    private var date = ""

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        binding = DialogMovementBinding.inflate(layoutInflater)
        areas = store.areas()
        editing = requireArguments().getLong(ARG_MOVEMENT).let { id -> store.movements().firstOrNull { it.id == id } }
        areaId = savedInstanceState?.getLong(ARG_AREA)
            ?: editing?.areaId
            ?: requireArguments().getLong(ARG_AREA).takeIf { it != 0L }
            ?: areas.singleOrNull()?.id
            ?: 0L
        date = savedInstanceState?.getString(KEY_DATE) ?: editing?.date ?: Formats.today()

        if (savedInstanceState == null) editing?.let(::fill)
        setupForm()

        val builder = MaterialAlertDialogBuilder(requireContext())
            .setTitle(if (editing == null) R.string.record_movement else R.string.edit_movement)
            .setView(binding.root)
            .setPositiveButton(R.string.save, null)
            .setNegativeButton(R.string.cancel, null)
        if (editing != null) builder.setNeutralButton(R.string.delete, null)
        return builder.create().also { dialog ->
            // Set here so that a failed check keeps the dialog open.
            dialog.setOnShowListener {
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener { save() }
                dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener { confirmDelete() }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong(ARG_AREA, areaId)
        outState.putString(KEY_DATE, date)
    }

    override fun onStart() {
        super.onStart()
        // The dialog has restored its fields by now.
        updateTypeAndStock()
    }

    private fun fill(movement: Movement) = with(binding) {
        toggleType.check(
            when (movement.type) {
                MovementType.OUT -> R.id.btnOut
                MovementType.IN -> R.id.btnIn
                MovementType.DEAD -> R.id.btnDead
            }
        )
        etQuantity.setText(movement.quantity.toString())
        etParty.setText(movement.party)
        etNote.setText(movement.note)
    }

    private fun setupForm() = with(binding) {
        etArea.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, areas.map { it.name }))
        etArea.setText(areas.firstOrNull { it.id == areaId }?.name.orEmpty(), false)
        etArea.setOnItemClickListener { _, _, position, _ ->
            areaId = areas[position].id
            updateTypeAndStock()
        }
        etDate.setText(formats.date(date))
        etDate.setOnClickListener { pickDate() }
        etQuantity.doAfterTextChanged { tilQuantity.error = null }
        toggleType.addOnButtonCheckedListener { _, _, checked -> if (checked) updateTypeAndStock() }
    }

    private fun updateTypeAndStock() = with(binding) {
        tilParty.hint = getString(
            when (type()) {
                MovementType.OUT -> R.string.label_party_out
                MovementType.IN -> R.string.label_party_in
                MovementType.DEAD -> R.string.label_party_dead
            }
        )
        tilArea.error = null
        tilQuantity.error = null
        tilQuantity.helperText = if (areaId == 0L) null else getString(R.string.stock_available, formats.number(available()))
    }

    /** Stock of the area as if the movement being edited did not exist. */
    private fun available(): Long =
        NurseryReport(areas, store.movements().filter { it.id != editing?.id }).stockOf(areaId).remaining

    private fun type() = when (binding.toggleType.checkedButtonId) {
        R.id.btnIn -> MovementType.IN
        R.id.btnDead -> MovementType.DEAD
        else -> MovementType.OUT
    }

    private fun pickDate() {
        val current = Formats.calendar(date)
        DatePickerDialog(
            requireContext(),
            { _, year, month, day ->
                date = Formats.isoDate(year, month, day)
                binding.etDate.setText(formats.date(date))
            },
            current.get(Calendar.YEAR), current.get(Calendar.MONTH), current.get(Calendar.DAY_OF_MONTH)
        ).apply { datePicker.maxDate = System.currentTimeMillis() }.show()
    }

    private fun save() = with(binding) {
        val quantity = etQuantity.text.toString().toLongOrNull() ?: 0L
        when {
            areaId == 0L -> tilArea.error = getString(R.string.error_area_required)
            quantity <= 0 -> tilQuantity.error = getString(R.string.error_quantity)
            else -> {
                val movement = Movement(
                    editing?.id ?: 0L, areaId, type(), quantity, date,
                    etParty.text.toString().trim(), etNote.text.toString().trim()
                )
                if (store.save(movement) == NurseryStore.SaveResult.SAVED) {
                    finishWithResult()
                } else {
                    tilQuantity.error = getString(R.string.error_not_enough)
                }
            }
        }
    }

    private fun confirmDelete() {
        val id = editing?.id ?: return
        MaterialAlertDialogBuilder(requireContext())
            .setMessage(R.string.delete_movement_message)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.delete) { _, _ ->
                if (store.deleteMovement(id) == NurseryStore.SaveResult.SAVED) {
                    finishWithResult()
                } else {
                    binding.tilQuantity.error = getString(R.string.error_delete_incoming)
                }
            }
            .show()
    }

    private fun finishWithResult() {
        parentFragmentManager.setFragmentResult(RESULT, Bundle.EMPTY)
        dismiss()
    }
}
