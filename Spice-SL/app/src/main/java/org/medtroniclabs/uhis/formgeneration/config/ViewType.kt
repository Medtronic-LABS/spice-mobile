package org.medtroniclabs.uhis.formgeneration.config

/**
 * Type of field
 */
object ViewType {
    const val VIEW_TYPE_FORM_CARD_FAMILY = "CardView"
    const val VIEW_TYPE_FORM_EDITTEXT = "EditText"
    const val VIEW_TYPE_FORM_EDITTEXT_AREA = "EditTextArea"
    const val VIEW_TYPE_FORM_RADIOGROUP = "RadioGroup"
    const val VIEW_TYPE_FORM_DATEPICKER = "DatePicker"
    const val VIEW_TYPE_FORM_MULTISELECT_DATEPICKER = "MultiSelectDatePicker"
    const val VIEW_TYPE_FORM_SPINNER = "Spinner"
    const val VIEW_TYPE_FORM_BP = "BP"
    const val VIEW_TYPE_FORM_TEXTLABEL = "TextLabel"
    const val VIEW_TYPE_FORM_AGE = "Age"
    const val VIEW_TYPE_FORM_AGE_YMD = "AgeYMD"
    const val VIEW_TYPE_FORM_AGE_OR_DOB = "AgeOrDob"
    const val VIEW_TYPE_TIME = "TimeView"
    const val VIEW_TYPE_MENTAL_HEALTH = "MentalHealthView"

    const val VIEW_TYPE_FORM_MULTI_SELECT_SPINNER = "MultiSelectSpinner"
    const val VIEW_TYPE_INSTRUCTION = "Instruction"
    const val VIEW_TYPE_EXPANDABLE_INSTRUCTION = "ExpandableInstruction"
    const val VIEW_INFORMATION_LABEL = "InformationLabel"
    const val VIEW_TYPE_DIALOG_CHECKBOX = "DialogCheckbox"
    const val VIEW_TYPE_FORM_QR = "QRView"
    const val VIEW_TYPE_SINGLE_SELECTION = "SingleSelectionView"
    const val VIEW_TYPE_NO_OF_DAYS = "NoOfDaysView"

    /**
     * Every view type [org.medtroniclabs.uhis.formgeneration.FormGenerator] can render. A new
     * constant above must be added here, or the form generator skips fields that use it.
     */
    val KNOWN =
        setOf(
            VIEW_TYPE_FORM_CARD_FAMILY,
            VIEW_TYPE_FORM_EDITTEXT,
            VIEW_TYPE_FORM_EDITTEXT_AREA,
            VIEW_TYPE_FORM_RADIOGROUP,
            VIEW_TYPE_FORM_DATEPICKER,
            VIEW_TYPE_FORM_MULTISELECT_DATEPICKER,
            VIEW_TYPE_FORM_SPINNER,
            VIEW_TYPE_FORM_BP,
            VIEW_TYPE_FORM_TEXTLABEL,
            VIEW_TYPE_FORM_AGE,
            VIEW_TYPE_FORM_AGE_YMD,
            VIEW_TYPE_FORM_AGE_OR_DOB,
            VIEW_TYPE_TIME,
            VIEW_TYPE_MENTAL_HEALTH,
            VIEW_TYPE_FORM_MULTI_SELECT_SPINNER,
            VIEW_TYPE_INSTRUCTION,
            VIEW_TYPE_EXPANDABLE_INSTRUCTION,
            VIEW_INFORMATION_LABEL,
            VIEW_TYPE_DIALOG_CHECKBOX,
            VIEW_TYPE_FORM_QR,
            VIEW_TYPE_SINGLE_SELECTION,
            VIEW_TYPE_NO_OF_DAYS,
        )
}
