package com.mdtlabs.ncd.ui.medicalreview

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.mdtlabs.ncd.databinding.RowBulletPointsBinding

class BulletPointsAdapter(
    private val pointsList: List<String>
): RecyclerView.Adapter<BulletPointsAdapter.BulletPointViewHolder>() {

    class BulletPointViewHolder(val binding: RowBulletPointsBinding) :
        RecyclerView.ViewHolder(binding.root) {
        val context: Context = binding.root.context
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BulletPointViewHolder {
        return BulletPointViewHolder(
            RowBulletPointsBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
        )
    }

    override fun onBindViewHolder(holder: BulletPointViewHolder, position: Int) {
        val point = pointsList[position]
        holder.binding.tvTitle.text = point
    }

    override fun getItemCount(): Int {
        return pointsList.size
    }
}