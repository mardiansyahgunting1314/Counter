package com.arboy.counter

import android.os.Bundle
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.GridLayoutManager
import com.arboy.counter.databinding.FragmentListBinding
import com.arboy.counter.databinding.ItemMovementBinding
import com.google.android.material.chip.Chip
import com.google.android.material.snackbar.Snackbar

/** Seedlings that left, entered or died. */
class MovementsFragment : NurseryFragment(R.layout.fragment_list) {

    private companion object {
        const val KEY_FILTER = "filter"
    }

    private val formats by lazy { Formats.of(requireContext()) }
    private val adapter = ListAdapter<Row, ItemMovementBinding>(ItemMovementBinding::inflate) { bindMovement(this, it) }
    private var filter: MovementType? = null

    private data class Row(val movement: Movement, val areaName: String)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        filter = savedInstanceState?.getString(KEY_FILTER)?.let(MovementType::fromCode)
        with(FragmentListBinding.bind(view)) {
            list.layoutManager = GridLayoutManager(requireContext(), resources.getInteger(R.integer.list_columns))
            list.adapter = adapter
            fab.setText(R.string.record_movement)
            fab.setOnClickListener {
                if (store.areas().isEmpty()) {
                    Snackbar.make(view, R.string.movements_need_area, Snackbar.LENGTH_LONG).show()
                } else {
                    MovementDialog.show(childFragmentManager)
                }
            }
            tvEmpty.setText(R.string.movements_empty)
            filterScroll.isVisible = true
            addFilter(this, R.string.type_all, null)
            MovementType.values().forEach { addFilter(this, it.label, it) }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_FILTER, filter?.code)
    }

    private fun addFilter(binding: FragmentListBinding, label: Int, type: MovementType?) {
        val chip = layoutInflater.inflate(R.layout.item_filter, binding.filters, false) as Chip
        chip.id = View.generateViewId()
        chip.setText(label)
        binding.filters.addView(chip)
        if (type == filter) binding.filters.check(chip.id)
        chip.setOnClickListener {
            filter = type
            refresh()
        }
    }

    override fun show(report: NurseryReport) = with(FragmentListBinding.bind(requireView())) {
        val names = report.perArea.associate { it.area.id to it.area.name }
        val rows = report.movements
            .filter { filter == null || it.type == filter }
            .map { Row(it, names[it.areaId].orEmpty()) }
        adapter.submit(rows)
        tvEmpty.isVisible = rows.isEmpty()
        tvSummary.text = getString(
            R.string.movements_summary, formats.number(report.total.outgoing),
            formats.number(report.total.incoming), formats.number(report.total.dead)
        )
    }

    private fun bindMovement(binding: ItemMovementBinding, row: Row) = with(binding) {
        val movement = row.movement
        val incoming = movement.type == MovementType.IN
        tvType.text = getString(movement.type.label)
        tvQuantity.text = (if (incoming) "+" else "−") + formats.number(movement.quantity)
        tvQuantity.setTextColor(
            ContextCompat.getColor(root.context, if (movement.type == MovementType.DEAD) R.color.danger_text else R.color.green_800)
        )
        tvMeta.text = listOf(formats.date(movement.date), row.areaName).joinToString(" · ")
        tvNote.text = listOf(movement.party, movement.note).filter { it.isNotEmpty() }.joinToString("\n")
        tvNote.isVisible = tvNote.text.isNotEmpty()
        root.setOnClickListener { MovementDialog.show(childFragmentManager, movementId = movement.id) }
    }
}

val MovementType.label: Int
    get() = when (this) {
        MovementType.OUT -> R.string.type_out
        MovementType.IN -> R.string.type_in
        MovementType.DEAD -> R.string.type_dead
    }
