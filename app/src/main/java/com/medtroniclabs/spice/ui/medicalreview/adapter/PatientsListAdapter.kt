package com.medtroniclabs.spice.ui.medicalreview.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.paging.PagingDataAdapter
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.appextensions.safeClickListener
import com.medtroniclabs.spice.common.StringConverter
import com.medtroniclabs.spice.data.model.SearchResponse
import com.medtroniclabs.spice.databinding.ListItemPatientsBinding
import com.medtroniclabs.spice.formgeneration.formsupport.CommonUtils
import com.medtroniclabs.spice.ui.medicalreview.PatientSelectionListener

class PatientsListAdapter(
    val listener: PatientSelectionListener
) :
    PagingDataAdapter<SearchResponse, PatientsListAdapter.PatientsListViewHolder>(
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
        fun bind(item: SearchResponse) = with(binding) {
            item.first_name?.let { fName ->
                val text = StringConverter.appendTexts(firstText = fName, item.last_name)
                tvCardPatientName.text = StringConverter.appendTexts(
                    firstText = text,
                    "${item.age?.toInt()}",
                    CommonUtils.getGenderConstant(item.gender),
                    separator = "-"
                )
            }
            tvCardNationalID.text = item.national_id
            tvCardPatientID.text = item.program_id ?: "-"
            clPatientRoot.background = if (item.is_red_risk_patient) ContextCompat.getDrawable(
                clPatientRoot.context,
                R.drawable.bg_red_risk
            ) else null
        }
    }

    object PatientListComparator : DiffUtil.ItemCallback<SearchResponse>() {
        override fun areItemsTheSame(
            oldItem: SearchResponse,
            newItem: SearchResponse
        ): Boolean {
            return oldItem._id == newItem._id
        }

        override fun areContentsTheSame(
            oldItem: SearchResponse,
            newItem: SearchResponse
        ): Boolean {
            return oldItem == newItem
        }
    }
}