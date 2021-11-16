package com.mdtlabs.ncd.ui.home.adapter

import android.content.Context
import android.graphics.drawable.Drawable
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.databinding.RowActivitiesBinding
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams
import com.mdtlabs.ncd.ui.home.WorkFlowSelectionListener
import java.util.*

class ActivitiesAdapter(
    private val roleBasedActivitiesList: ArrayList<String>,
    private val listener: WorkFlowSelectionListener
) :
    RecyclerView.Adapter<ActivitiesAdapter.ActivitiesViewHolder>() {

    class ActivitiesViewHolder(val binding: RowActivitiesBinding) :
        RecyclerView.ViewHolder(binding.root) {
        val context: Context = binding.root.context
    }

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
        holder.binding.tvTitle.text = model.replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(
                Locale.getDefault()
            ) else it.toString()
        }
        holder.binding.tvTitle.setTextColor(getResourceActivityTextColor(model, holder.context))
        holder.binding.ivActivity.setImageDrawable(getResourceActivityId(model, holder.context))
        holder.binding.root.background = getBackground(model, holder.context)
        holder.binding.tvTitle.setOnClickListener {
            listener.onWorkflowSelected(model)
        }
    }

    private fun getResourceActivityTextColor(model: String, context: Context): Int {
        return when (model) {
            DefinedParams.Screening -> ContextCompat.getColor(
                context,
                R.color.screening_stroke_bg
            )
            else -> ContextCompat.getColor(context, R.color.navy_blue)
        }
    }

    private fun getResourceActivityId(model: String, context: Context): Drawable? {
        return when (model) {
            DefinedParams.Screening -> return ContextCompat.getDrawable(
                context,
                R.drawable.ic_screening_home
            )
            else -> null
        }
    }

    private fun getBackground(model: String, context: Context): Drawable? {
        return when (model) {
            DefinedParams.Screening -> ContextCompat.getDrawable(
                context,
                R.drawable.ic_screening_bg
            )
            else -> ContextCompat.getDrawable(context, R.drawable.button_background_navy_blue)
        }
    }

    override fun getItemCount(): Int {
        return roleBasedActivitiesList.size
    }
}