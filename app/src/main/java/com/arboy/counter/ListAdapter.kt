package com.arboy.counter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import androidx.viewbinding.ViewBinding

/** Shows short lists of [T] with one view binding type. */
class ListAdapter<T, B : ViewBinding>(
    private val inflate: (LayoutInflater, ViewGroup, Boolean) -> B,
    private val bind: B.(T) -> Unit
) : RecyclerView.Adapter<ListAdapter.Holder<B>>() {

    class Holder<B : ViewBinding>(val binding: B) : RecyclerView.ViewHolder(binding.root)

    private var items: List<T> = emptyList()

    fun submit(newItems: List<T>) {
        if (newItems == items) return
        items = newItems
        notifyDataSetChanged()
    }

    override fun getItemCount() = items.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Holder(inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder<B>, position: Int) = holder.binding.bind(items[position])
}
