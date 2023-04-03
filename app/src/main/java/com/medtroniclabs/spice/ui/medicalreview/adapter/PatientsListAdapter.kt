package com.medtroniclabs.spice.ui.medicalreview.adapter

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.content.ContextCompat
import androidx.paging.PagingDataAdapter
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.appextensions.safeClickListener
import com.medtroniclabs.spice.common.StringConverter
import com.medtroniclabs.spice.data.model.PatientListRespModel
import com.medtroniclabs.spice.databinding.ListItemPatientsBinding
import com.medtroniclabs.spice.formgeneration.formsupport.CommonUtils
import com.medtroniclabs.spice.ui.medicalreview.PatientSelectionListener

class PatientsListAdapter(
    val listener: PatientSelectionListener
) :
    PagingDataAdapter<PatientListRespModel, PatientsListAdapter.PatientsListViewHolder>(
        PatientListComparator
    ) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PatientsListViewHolder {
        return PatientsListViewHolder(
            ListItemPatientsBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        )
    }

    override fun onBindViewHolder(holder: PatientsListViewHolder, position: Int) {
        getItem(position)?.let { searchItem ->
            holder.bind(searchItem)
            holder.binding.cardPatient.safeClickListener {
                listener.onSelectedPatient(searchItem)
            }
        }
    }

    inner class PatientsListViewHolder(val binding: ListItemPatientsBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(item: PatientListRespModel) = with(binding) {
            item.firstName?.let { fName ->
                val text = StringConverter.appendTexts(firstText = fName, item.lastName)
                tvCardPatientName.text = CommonUtils.capitalize(StringConverter.appendTexts(
                    firstText = text,
                    "${item.age?.toInt()}",
                    CommonUtils.getGenderConstant(item.gender),
                    separator = "-"
                ))
            }
            tvCardNationalID.text = item.nationalId
            tvCardPatientID.text = if (item.programId == null) "-" else item.programId.toString()
            getDrawable(clPatientRoot, item.riskColorCode ?: "#FFFFFFFF")
        }
    }

    object PatientListComparator : DiffUtil.ItemCallback<PatientListRespModel>() {
        override fun areItemsTheSame(
            oldItem: PatientListRespModel,
            newItem: PatientListRespModel
        ): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(
            oldItem: PatientListRespModel,
            newItem: PatientListRespModel
        ): Boolean {
            return oldItem == newItem
        }
    }

    fun getDrawable(view: ConstraintLayout, colorCode: String) {
        if (view.background != null) {
            val drawable = view.background as GradientDrawable
            drawable.mutate()
            drawable.setStroke(3, Color.parseColor(colorCode))
        }
    }
}