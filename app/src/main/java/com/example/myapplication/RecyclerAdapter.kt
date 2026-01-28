package com.example.myapplication

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.myapplication.databinding.ItemHeadlineBinding
import com.example.myapplication.databinding.ItemRedCellBinding

class RecyclerAdapter(
    private val items: MutableList<String>,
    private val onAnchorStateChanged: (View, Boolean, Int) -> Unit, // Added position parameter
    private val onAnchorClicked: (View, Int) -> Unit, // Click callback
    private val onItemRemoved: ((Int) -> Unit)? = null // Callback when item is removed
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
            holder.binding.btnCloseHeadline.setOnClickListener {
                val pos = holder.bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) {
                    items.removeAt(pos)
                    notifyItemRemoved(pos)
                    onItemRemoved?.invoke(pos)
                }
            }
        } else if (holder is RedCellViewHolder) {
            // Disable recycling for RED_CELL views to prevent View reference issues with PIP
            holder.setIsRecyclable(false)

            // Set click listener to make this cell PIP-eligible
            holder.itemView.setOnClickListener {
                onAnchorClicked(holder.itemView, holder.bindingAdapterPosition)
            }
        }
    }

    override fun getItemCount(): Int = items.size

    override fun onViewAttachedToWindow(holder: RecyclerView.ViewHolder) {
        super.onViewAttachedToWindow(holder)
        if (holder is RedCellViewHolder) {
            onAnchorStateChanged(holder.itemView, true, holder.bindingAdapterPosition)
        }
    }

    override fun onViewDetachedFromWindow(holder: RecyclerView.ViewHolder) {
        super.onViewDetachedFromWindow(holder)
        if (holder is RedCellViewHolder) {
            onAnchorStateChanged(holder.itemView, false, holder.bindingAdapterPosition)
        }
    }
}
