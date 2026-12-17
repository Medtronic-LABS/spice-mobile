package org.medtroniclabs.uhis.formgeneration

import org.medtroniclabs.uhis.formgeneration.config.DefinedParams
import org.medtroniclabs.uhis.formgeneration.config.ViewType
import org.medtroniclabs.uhis.formgeneration.model.FormLayout

/**
 * Builds the summary form rows that [org.medtroniclabs.uhis.formgeneration.FormGenerator.populateViews] can draw.
 *
 * Each card is followed by the expandable rows whose family matches that card.
 * A row with conditions is included only when every condition matches.
 * A row with no condition is always included.
 * Two matching rows with the same title stay one row.
 * A blank title is matched on the message text, so a different message on that card still shows.
 * Included rows are marked visible so the form draws them.
 *
 * Saved answers are grouped by family, the same way [org.medtroniclabs.uhis.formgeneration.ui.FormResultComposer]
 * stores them. [answerLayouts] is the form that was filled, so each condition can read its field from that family.
 * A value written into a family after the form is filled, such as an average blood pressure, is still read.
 */
fun resolveSummaryLayouts(
    layouts: List<FormLayout>,
    answers: Map<*, *>?,
    answerLayouts: List<FormLayout>,
): List<FormLayout> {
    val rows = layouts.filter {
        it.viewType != ViewType.VIEW_TYPE_FORM_CARD_FAMILY
    }
    val cards = layouts.filter { it.viewType == ViewType.VIEW_TYPE_FORM_CARD_FAMILY }
    return buildList {
        cards.forEach { card ->
            val items = rowsForCard(rows.filter { it.family == card.id }, answers, answerLayouts)
            if (items.isEmpty()) {
                return@forEach
            }
            card.visibility = DefinedParams.VISIBLE
            add(card)
            items.forEach { item ->
                item.visibility = DefinedParams.VISIBLE
                add(item)
            }
        }
    }
}

/**
 * Splits one card's rows into matched conditions and always-shown rows.
 *
 * Rows with the same title stay one row, such as fasting and random "Blood glucose".
 *
 * A blank title is matched on the message text. Nutritional Counseling needs this when
 * hemoglobin is normal and blood sugar is low: the food message and the low sugar line
 * both have no title, so matching on the title alone would drop the low sugar line.
 */
private fun rowsForCard(
    rows: List<FormLayout>,
    answers: Map<*, *>?,
    answerLayouts: List<FormLayout>,
): List<FormLayout> {
    val matched = rows
        .filter { item ->
            val conditions = item.condition
            conditions.isNullOrEmpty() ||
                conditions.all { it.matches(answerValue(it.targetId, answers, answerLayouts)) }
        }
        // Same title stays one row. A blank title is compared by its message, so two
        // different messages both show, and the same message still stays one row.
        .distinctBy { item ->
            if (item.title.isBlank()) item.instructions else item.title
        }.sortedBy { it.orderId ?: Int.MAX_VALUE }
    return matched
}

/**
 * Reads one saved answer from the family group the form used for that field.
 *
 * When the field is not on the form, the value is taken from whichever family group holds it.
 */
private fun answerValue(
    targetId: String?,
    answers: Map<*, *>?,
    answerLayouts: List<FormLayout>,
): String? {
    if (targetId == null || answers == null) {
        return null
    }
    val family = answerLayouts.find { it.id == targetId }?.family
    val group = if (family.isNullOrBlank()) answers else answers[family] as? Map<*, *>
    val direct = group?.get(targetId) ?: answers[targetId]
    if (direct != null) {
        return direct.toString()
    }
    return answers.values
        .filterIsInstance<Map<*, *>>()
        .firstNotNullOfOrNull { nested -> nested[targetId]?.toString() }
}
