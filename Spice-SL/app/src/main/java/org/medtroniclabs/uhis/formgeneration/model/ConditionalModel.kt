package org.medtroniclabs.uhis.formgeneration.model

data class ConditionalModel(
    var targetId: String?,
    var visibility: String?,
    var eq: String?,
    var eqList: ArrayList<String>? = null,
    var lengthGreaterThan: Int? = null,
    var greaterThanOrEqual: Double? = null,
    var lessThanOrEqual: Double? = null,
    var enabled: Boolean? = null,
    var targetOption: String? = null,
) {
    /**
     * Returns true when this condition matches one answered value.
     *
     * The checks follow the same order the form uses when a field changes.
     * A condition with no check does not match.
     */
    fun matches(actualValue: String?): Boolean {
        if (!eq.isNullOrBlank()) {
            return eq == actualValue
        }
        if (lengthGreaterThan != null) {
            return actualValue != null && actualValue.length > lengthGreaterThan!!
        }
        if (greaterThanOrEqual != null) {
            return actualValue?.toDoubleOrNull()?.let { it >= greaterThanOrEqual!! } ?: false
        }
        if (lessThanOrEqual != null) {
            return actualValue?.toDoubleOrNull()?.let { it <= lessThanOrEqual!! } ?: false
        }
        if (!eqList.isNullOrEmpty()) {
            return eqList!!.contains(actualValue)
        }
        return false
    }
}
