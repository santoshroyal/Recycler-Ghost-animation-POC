package com.example.myapplication

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.myapplication.databinding.ItemHeadlineBinding
import com.example.myapplication.databinding.ItemRedCellBinding

class RecyclerAdapter(
    private val items: List<String>,
    private val onAnchorStateChanged: (View, Boolean) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    companion object {
        const val VIEW_TYPE_HEADLINE = 0
        const val VIEW_TYPE_RED_CELL = 1
    }

    inner class HeadlineViewHolder(val binding: ItemHeadlineBinding) :
        RecyclerView.ViewHolder(binding.root)

    inner class RedCellViewHolder(val binding: ItemRedCellBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun getItemViewType(position: Int): Int {
        return if (items[position] == "RED_CELL") VIEW_TYPE_RED_CELL else VIEW_TYPE_HEADLINE
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return if (viewType == VIEW_TYPE_RED_CELL) {
            val binding = ItemRedCellBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
            RedCellViewHolder(binding)
        } else {
            val binding = ItemHeadlineBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
            HeadlineViewHolder(binding)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder is HeadlineViewHolder) {
            holder.binding.textViewHeadline.text = items[position]
        }
    }

    override fun getItemCount(): Int = items.size

    override fun onViewAttachedToWindow(holder: RecyclerView.ViewHolder) {
        super.onViewAttachedToWindow(holder)
        if (holder is RedCellViewHolder) {
            onAnchorStateChanged(holder.itemView, true)
        }
    }

    override fun onViewDetachedFromWindow(holder: RecyclerView.ViewHolder) {
        super.onViewDetachedFromWindow(holder)
        if (holder is RedCellViewHolder) {
            onAnchorStateChanged(holder.itemView, false)
        }
    }
}
