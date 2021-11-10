package com.mdtlabs.ncd.ui.home.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.mdtlabs.ncd.databinding.RowActivitiesBinding
import com.mdtlabs.ncd.ui.home.WorkFlowSelectionListener

class ActivitiesAdapter(private val roleBasedActivitiesList: ArrayList<String>,private val listener:WorkFlowSelectionListener) :
    RecyclerView.Adapter<ActivitiesAdapter.ActivitiesViewHolder>() {

    class ActivitiesViewHolder(val binding: RowActivitiesBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ActivitiesViewHolder {
        return ActivitiesViewHolder(
            RowActivitiesBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
        )
    }

    override fun onBindViewHolder(holder: ActivitiesViewHolder, position: Int) {
        val model = roleBasedActivitiesList[position]
        holder.binding.tvTitle.text = model
        holder.binding.tvTitle.setOnClickListener {
            listener.onWorkflowSelected(model)
        }
    }

    override fun getItemCount(): Int {
        return roleBasedActivitiesList.size
    }
}