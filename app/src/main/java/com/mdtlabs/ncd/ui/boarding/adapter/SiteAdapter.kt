package com.mdtlabs.ncd.ui.boarding.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.mdtlabs.ncd.databinding.RowSiteListBinding
import com.mdtlabs.ncd.db.tables.SiteEntity
import com.mdtlabs.ncd.ui.boarding.listener.SiteSelectionListener

class SiteAdapter(
    private val siteList: List<SiteEntity>,
    private val selectedSiteEntity: SiteEntity?,
    val listener: SiteSelectionListener
) :
    RecyclerView.Adapter<SiteAdapter.SiteViewHolder>() {

    class SiteViewHolder(val binding: RowSiteListBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SiteViewHolder {
        return SiteViewHolder(
            RowSiteListBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
        )
    }

    override fun onBindViewHolder(holder: SiteViewHolder, position: Int) {
       val siteModel = siteList[position]
       holder.binding.tvSiteName.text = siteModel.name
       holder.binding.tvRole.text = siteModel.role
       if (selectedSiteEntity!=null){
           if (siteModel.id == selectedSiteEntity.id){
               holder.binding.ivChecked.visibility = View.VISIBLE
           }else {
               holder.binding.ivChecked.visibility = View.INVISIBLE
           }
       }else{
           holder.binding.ivChecked.visibility = View.GONE
       }
        holder.binding.root.setOnClickListener {
            listener.onSiteSelected(siteModel)
        }
    }

    override fun getItemCount(): Int {
      return siteList.size
    }
}