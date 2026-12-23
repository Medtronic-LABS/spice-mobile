package org.medtroniclabs.uhis.repo

/**
 * Preference and in-memory writes that belong with a Room transaction but live outside it.
 *
 * [org.medtroniclabs.uhis.common.SecuredPreference], [org.medtroniclabs.uhis.workflow.WorkflowRegistry],
 * and [org.medtroniclabs.uhis.common.RiskBands] are not rows in the database. A Room rollback restores
 * the tables and leaves these values on whatever was last written, so they are queued while the
 * transaction runs and applied only after it has committed.
 *
 * The config pull in [MetaRepository.getMetaDataInformation] is the user today. [MetaRepository]
 * builds one of these, passes it into the transaction, and calls [run] after `runInTransaction`
 * returns. Inside that transaction the pull queues:
 *
 * - Site and profile preferences: default site, the nurse's default chiefdom, linked village ids,
 *   the user and organization FHIR ids, tenant, district, chiefdom, peer supervisor, community flags,
 *   and identity types.
 * - The selected culture.
 * - Blood-pressure and glucose thresholds ([org.medtroniclabs.uhis.common.RiskBands]).
 * - The workflow manifest registry, and whether the facility is NCD-360.
 *
 * A later transaction reuses the same type: [queue] each outside write while the transaction is
 * open, then [run] once, and only once, after the commit.
 */
class AfterCommit {
    private val actions = mutableListOf<() -> Unit>()

    /**
     * Remembers [action] until [run]. Call this from inside the Room transaction.
     */
    fun queue(action: () -> Unit) {
        actions += action
    }

    /**
     * Applies every queued action, in the order they were queued. Call this after the transaction has committed.
     */
    fun run() = actions.forEach { it() }
}
