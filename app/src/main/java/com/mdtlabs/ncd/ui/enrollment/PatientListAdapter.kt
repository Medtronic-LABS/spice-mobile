package com.mdtlabs.ncd.ui.enrollment

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.mdtlabs.ncd.databinding.PatientItemBinding
import com.mdtlabs.ncd.ui.enrollment.model.PatientModel

class PatientListAdapter(private var patientList: ArrayList<PatientModel>?) :
    RecyclerView.Adapter<PatientListAdapter.PatientListViewHolder>() {

    lateinit var binding: PatientItemBinding

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PatientListViewHolder {
        binding = PatientItemBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )

        return PatientListViewHolder(binding)
    }

    override fun onBindViewHolder(holder: PatientListViewHolder, position: Int) {
        patientList?.let {
            binding.tvPatientName.text = it[position].patientName
            binding.tvPatientAge.text = it[position].getAgeAndSex()
            binding.tvPatientId.text = it[position].patientId.toString()
        }
    }

    override fun getItemCount(): Int {
        return patientList?.size ?: 0
    }

    fun addNewPatients(data: ArrayList<PatientModel>) {
        patientList?.run {
            this.clear()
            this.addAll(data)
            notifyItemRangeChanged(0, this.size)
        }

    }

    fun updatePatients(data: ArrayList<PatientModel>) {
        patientList?.run {
            this.clear()
            this.addAll(data)
            notifyItemRangeInserted(itemCount, this.size - 1)
        }
    }

    fun clearPatients() {
        patientList?.run {
            this.clear()
            notifyItemRangeChanged(0, this.size)
        }
    }

    class PatientListViewHolder(binding: PatientItemBinding) : RecyclerView.ViewHolder(binding.root)
}
