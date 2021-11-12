package com.mdtlabs.ncd.ui.screening.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.mdtlabs.ncd.databinding.RowAccountSiteBinding
import com.mdtlabs.ncd.db.tables.SiteEntity
import com.mdtlabs.ncd.ui.screening.listener.SiteChangeListener

class ScreeningAccountSiteAdapter(
    private val accountSiteList: ArrayList<SiteEntity>,
    val listener: SiteChangeListener
) :
    RecyclerView.Adapter<ScreeningAccountSiteAdapter.ScreeningAccountSiteViewHolder>() {

    class ScreeningAccountSiteViewHolder(val binding: RowAccountSiteBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ScreeningAccountSiteViewHolder {
        return ScreeningAccountSiteViewHolder(
            RowAccountSiteBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
        )
    }

    override fun onBindViewHolder(holder: ScreeningAccountSiteViewHolder, position: Int) {
       val siteModel = accountSiteList[position]
       holder.binding.spinnerName.text = siteModel.name
       holder.binding.root.setOnClickListener {
           listener.onSiteChange(siteModel)
       }
    }

    override fun getItemCount(): Int {
        return accountSiteList.size
    }

}