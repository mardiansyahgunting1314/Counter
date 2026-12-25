package com.arboy.counter

import android.os.Bundle
import android.view.View
import androidx.annotation.LayoutRes
import androidx.fragment.app.Fragment

/** A screen that reloads the nursery data every time it becomes visible. */
abstract class NurseryFragment(@LayoutRes layout: Int) : Fragment(layout) {

    protected val store: NurseryStore by lazy { NurseryStore.get(requireContext()) }

    protected abstract fun show(report: NurseryReport)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        childFragmentManager.setFragmentResultListener(MovementDialog.RESULT, viewLifecycleOwner) { _, _ -> refresh() }
    }

    override fun onResume() {
        super.onResume()
        if (!isHidden) refresh()
    }

    override fun onHiddenChanged(hidden: Boolean) {
        if (!hidden && view != null) refresh()
    }

    protected fun refresh() = show(store.report())
}
