package com.arboy.counter

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.recyclerview.widget.GridLayoutManager
import com.arboy.counter.databinding.FragmentListBinding
import com.arboy.counter.databinding.ItemAreaBinding

/** All areas with their remaining stock. */
class AreasFragment : NurseryFragment(R.layout.fragment_list) {

    private val adapter = ListAdapter<AreaStock, ItemAreaBinding>(ItemAreaBinding::inflate) { bindArea(this, it) }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        with(FragmentListBinding.bind(view)) {
            list.layoutManager = GridLayoutManager(requireContext(), resources.getInteger(R.integer.list_columns))
            list.adapter = adapter
            fab.setText(R.string.add_area)
            fab.setOnClickListener { startActivity(AreaEditorActivity.newArea(requireContext())) }
            tvEmpty.setText(R.string.areas_empty)
        }
    }

    override fun show(report: NurseryReport) = with(FragmentListBinding.bind(requireView())) {
        adapter.submit(report.perArea)
        tvEmpty.isVisible = report.perArea.isEmpty()
        tvSummary.text = getString(
            R.string.areas_summary,
            Formats.number(report.perArea.size.toLong()), Formats.number(report.total.remaining)
        )
    }

    private fun bindArea(binding: ItemAreaBinding, item: AreaStock) = with(binding) {
        val (area, stock) = item
        tvName.text = area.name
        tvSpecies.text = getString(
            R.string.area_beds,
            area.species.ifEmpty { getString(R.string.species_unknown) }, Formats.number(area.bedCount)
        )
        tvRemaining.text = getString(R.string.area_remaining, Formats.number(stock.remaining))
        tvDetail.text = getString(
            R.string.area_detail,
            Formats.number(stock.initial), Formats.number(stock.incoming),
            Formats.number(stock.outgoing), Formats.number(stock.dead)
        )
        root.setOnClickListener { startActivity(AreaEditorActivity.editArea(requireContext(), area.id)) }
        btnRecord.setOnClickListener { MovementDialog.show(childFragmentManager, areaId = area.id) }
    }
}
