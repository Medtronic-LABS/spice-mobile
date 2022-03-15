package com.mdtlabs.ncd.ui.medicalreview

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.paging.PagingDataAdapter
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.mdtlabs.ncd.data.model.SearchResponse
import com.mdtlabs.ncd.databinding.ListItemPatientsBinding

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
            holder.binding.root.setOnClickListener {
                listener.onSelectedPatient(searchItem)
            }
        }
    }

    inner class PatientsListViewHolder(val binding: ListItemPatientsBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(item: SearchResponse) = with(binding) {
            tvCardPatientName.text = item.first_name + " " + item.last_name
            tvCardNationalID.text = item.national_id
            tvCardPatientID.text = item._id
            tvCardCvdRisk.text = ""
            tvCardDiagnosis.text = "HTN, DMT2 (Provisional)"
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