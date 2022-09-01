package com.medtroniclabs.spice.ui.medicalreview.adapter

import android.animation.ObjectAnimator
import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.appextensions.safeClickListener
import com.medtroniclabs.spice.common.DateUtils
import com.medtroniclabs.spice.data.model.LifeStyleManagement
import com.medtroniclabs.spice.databinding.LifestyleManagementAdapterBinding
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams
import com.medtroniclabs.spice.ui.BaseActivity
import com.medtroniclabs.spice.ui.UIConstants
import com.medtroniclabs.spice.ui.medicalreview.LifeStyleInterface

class LifeStyleManagementAdapter(
    private val lifeStyleInterface: LifeStyleInterface
) :
    RecyclerView.Adapter<LifeStyleManagementAdapter.ViewHolder>() {

    private var adapterList = ArrayList<LifeStyleManagement>()
    private var selectedItem: String = ""

    inner class ViewHolder(val binding: LifestyleManagementAdapterBinding) :
        RecyclerView.ViewHolder(binding.root), View.OnClickListener {
        val context: Context = binding.root.context

        fun bind(position: Int, item: LifeStyleManagement) {

            binding.headerDivider.visibility =
                if (position == adapterList.size - 1) View.GONE else View.VISIBLE
            binding.tvRefferedFor.text =
                item.referred_for
                    ?: item.lifestyle?.mapNotNull { if (it is Map<*, *>) it[DefinedParams.NAME] as String else null }
                        ?.joinToString(separator = ", ") ?: "-"
            binding.tvRefDate.text = "-"
            binding.tvAssessedDate.text = context.getString(R.string.not_assessed)
            binding.tvAssessedDate.setTextColor(getTextColor(context, item.assessed_date))

            item.referred_date?.let {
                binding.tvRefDate.text = DateUtils.convertDateTimeToDate(
                    it,
                    DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ,
                    DateUtils.DATE_FORMAT_ddMMMyyyy
                )
            }

            item.assessed_date?.let {
                binding.tvAssessedDate.text = DateUtils.convertDateTimeToDate(
                    it,
                    DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ,
                    DateUtils.DATE_FORMAT_ddMMMyyyy
                )
            }
            binding.tvRefBy.text = "-"

            var text = ""
            if (item.referred_by != null && item.referred_by is Map<*, *>) {
                (item.referred_by as Map<*, *>).let { map ->
                    if (map.containsKey(DefinedParams.First_Name))
                        text = map[DefinedParams.First_Name] as String
                    if (map.containsKey(DefinedParams.Last_Name))
                        text = "$text ${map[DefinedParams.Last_Name] as String}"
                }
            } else {
                text = item.referred_by_display ?: ""
            }
            binding.tvRefBy.text = text

            binding.tvRefBy.setTextColor(getTextColor(context, item.referred_by))

            binding.tvAssessedBy.text = context.getString(R.string.not_available)
            item.assessed_by?.let { map ->
                var text = ""
                if (map.containsKey(DefinedParams.First_Name))
                    text = map[DefinedParams.First_Name] as String
                if (map.containsKey(DefinedParams.Last_Name))
                    text = "$text ${map[DefinedParams.Last_Name] as String}"

                binding.tvAssessedBy.text = text
            }
            binding.tvAssessedBy.setTextColor(getTextColor(context, item.assessed_by))

            binding.ivDropDown.visibility = if (item._id != null) View.VISIBLE else View.INVISIBLE
            binding.ivRemove.visibility =
                if (item._id == null) View.VISIBLE else View.GONE

            binding.ivDelete.visibility =
                if (item._id != null && item.assessed_date == null) View.VISIBLE else View.GONE

            binding.clinicianNotesLayout.root.visibility = View.VISIBLE
            binding.clinicianNotesLayout.tvKey.text = context.getString(R.string.clinician_notes)
            binding.clinicianNotesLayout.tvValue.text =
                if (item.clinician_note.isNullOrBlank()) "-" else item.clinician_note

            binding.ivDropDown.rotation = 0f

            binding.ivDropDown.safeClickListener(this)
            binding.tvRefferedFor.safeClickListener(this)
            binding.ivRemove.safeClickListener(this)
            binding.ivDelete.safeClickListener(this)
            binding.root.safeClickListener(this)

            if (item._id == selectedItem) {
                binding.resultsLayout.visibility = View.VISIBLE
                rotateArrow180f(binding.ivDropDown)
                selectedItem = ""
                if (item.assessed_date != null) {
                    updateResultLayout(context, binding, View.VISIBLE, item)
                } else {
                    updateResultLayout(context, binding, View.GONE, item)
                }
            } else {
                binding.resultsLayout.visibility = View.GONE
            }
        }

        override fun onClick(mView: View?) {
            when (mView?.id) {
                binding.ivRemove.id -> {
                    if (layoutPosition < adapterList.size) {
                        adapterList[layoutPosition].let { item ->
                            if (item._id == null)
                                lifeStyleInterface.removeElement(item)
                            else {
                                if ((context as BaseActivity).connectivityManager.isNetworkAvailable()) {
                                    context.showAlertDialogWithComments(
                                        title = context.getString(R.string.confirmation),
                                        message = context.getString(R.string.delete_confirmation),
                                        positiveButtonName = context.getString(
                                            R.string.ok
                                        ),
                                        isNegativeButtonNeed = true,
                                        negativeButtonName = context.getString(R.string.cancel),
                                        showComment = false
                                    ) { isPositiveResult, _ ->
                                        if (isPositiveResult) {
                                            lifeStyleInterface.removeElement(item)
                                        }
                                    }
                                } else {
                                    context.showErrorDialogue(
                                        context.getString(R.string.error),
                                        UIConstants.noInternetMessage,
                                        false,
                                        {})
                                }
                            }
                        }
                    }
                }

                binding.ivDelete.id -> {
                    binding.ivRemove.performClick()
                }

                binding.tvRefferedFor.id, binding.root.id -> {
                    if (binding.ivDropDown.visibility == View.VISIBLE)
                        binding.ivDropDown.performClick()
                }

                binding.ivDropDown.id -> {
                    if (binding.resultsLayout.visibility == View.GONE) {
                        if (layoutPosition < adapterList.size) {
                            selectedItem = adapterList[layoutPosition]._id ?: ""
                            notifyItemChanged(layoutPosition)
                        }
                    } else {
                        rotateArrow0f(binding.ivDropDown)
                        binding.resultsLayout.visibility = View.GONE
                    }
                }
            }
        }
    }

    private fun updateResultLayout(
        context: Context,
        binding: LifestyleManagementAdapterBinding,
        visibility: Int,
        item: LifeStyleManagement
    ) {

        binding.assessmentNotesLayout.root.visibility = visibility
        binding.otherNotesLayout.root.visibility = visibility

        if (visibility == View.VISIBLE) {

            binding.assessmentNotesLayout.tvKey.text =
                context.getString(R.string.lifestyle_assessment_label)
            binding.assessmentNotesLayout.tvValue.text =
                if (item.lifestyle_assessment.isNullOrBlank()) "-" else item.lifestyle_assessment

            binding.otherNotesLayout.tvKey.text = context.getString(R.string.other_notes)
            binding.otherNotesLayout.tvValue.text =
                if (item.other_note.isNullOrBlank()) "-" else item.other_note
        }
    }

    private fun rotateArrow180f(view: View) {
        val ivArrow = ObjectAnimator.ofFloat(view, "rotation", 0f, 180f)
        ivArrow.start()
    }

    private fun rotateArrow0f(view: View) {
        val ivArrow = ObjectAnimator.ofFloat(view, "rotation", 180f, 0f)
        ivArrow.start()
    }

    private fun getTextColor(context: Context, enteredBy: Any?): Int {
        return if (enteredBy == null) context.getColor(R.color.disabled_text_color) else context.getColor(
            R.color.navy_blue
        )
    }

    fun getData() = adapterList

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(
            LifestyleManagementAdapterBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
        )
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        adapterList.let {
            holder.bind(position, it[position])
        }
    }

    override fun getItemCount(): Int = adapterList.size

    fun submitData(list: ArrayList<LifeStyleManagement>) {
        adapterList = ArrayList(list)
        notifyItemRangeChanged(0, adapterList.size)
    }
}