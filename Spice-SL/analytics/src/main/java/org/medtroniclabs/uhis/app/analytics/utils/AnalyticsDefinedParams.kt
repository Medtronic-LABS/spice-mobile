package org.medtroniclabs.uhis.app.analytics.utils

object AnalyticsDefinedParams {
    const val UPLOAD_WORKER_NAME = "UploadWorker"
    const val UPLOAD_WORKER_FLUSH_NAME = "UploadWorkerFlush"
    const val BASE_URL = "base_url"
    const val AUTHORIZATION = "Authorization"
    const val USER_ID = "userId"
    const val ROLE = "role"
    const val FORCE_UPLOAD = "forceUpload"
    const val START_DATE = "startDate"
    const val START_TIME = "startTime"
    const val SCREEN = "Screen"
    const val DIALOG = "Dialog"
    const val BACK_BUTTON_TRIGGERED = "Back Button Triggered"
    const val ON_HOME_BUTTON_TRIGGERED = "Home Button Triggered"
    const val ON_APPLY_TRIGGERED = "Apply Triggered"
    const val ON_RESET_TRIGGERED = "Reset Triggered"
    const val ON_CLOSE_TRIGGERED = "Close Triggered"
    const val ON_CANCEL_TRIGGERED = "Cancel Triggered"
    const val ON_CONFIRM_TRIGGERED = "Confirm Triggered"
    const val SUMMARY = "Summary"
    const val PREGNANT_WOMEN_PROFILE_ASSESSMENT = "Pregnant Women Registration"
    const val PREGNANCY_OUTCOME_ASSESSMENT = "Pregnancy Outcome"
    const val NCD_ASSESSMENT = "NCD Assessment"
    const val EYE_CARE_ASSESSMENT = "Eye Care Assessment"
    const val CATARACT_ASSESSMENT = "Cataract Assessment"
    const val ANC_ASSESSMENT = "ANC Assessment"
    const val PNC_ASSESSMENT = "PNC Assessment"
    const val CHILD_HOOD_ASSESSMENT = "Child Hood Assessment"
    const val OTHER_SERVICES = "Other Services"
    const val HOUSEHOLD_CREATION = "Household Registration"
    const val HOUSEHOLD_HEAD_REGISTRATION = "Household Head Registration"
    const val HOUSEHOLD_EDIT = "Household Edit"
    const val ADD_NEW_MEMBER = "Add New Member"
    const val ADD_EXTERNAL_MEMBER = "Add External Member"
    const val EDIT_NEW_MEMBER = "Edit Member"
    const val EDIT_EXTERNAL_MEMBER = "Edit External Member"
    const val END_TIME = "endTime"

    /** IANA zone id captured when the event is saved, such as `Asia/Kolkata`. */
    const val DEVICE_TIME_ZONE = "deviceTimeZone"

    /**
     * Minutes east of UTC at save time.
     * India is `330`. New York standard time is `-300`.
     */
    const val UTC_OFFSET_MINUTES = "utcOffsetMinutes"
    const val EVENT_TYPE = "eventType"
    const val IS_COMPLETED = "isCompleted"
    const val USER_JOURNEY = "userJourney"
    const val APPLIED_FILTERS = "appliedFilters"
    const val SESSION_TRACKING = "sessionTracking"
    const val HOUSE_HOLD_SUMMARY = "householdSummary"
    const val SESSION_ID = "sessionId"
    const val CLIENT_CONSTANT = "mob"
    const val YYYYMMDDHHMMSS = "yyyy-MM-dd HH:mm:ss"
    const val CLIENT = "client"
    const val BUILD_TYPE = "BuildType"
    const val MEMBER_DECEASED = "Member Deceased Dialog"
    const val LOGOUT = "logout"
    const val HOUSEHOLD_FILTER = "Household Filter"
    const val MEMBER_EDIT_CHOOSER_DIALOG = "Member Edit Chooser Dialog"
    const val ASSESSMENT_TOOL_SELECTION = "Assessment Tool Selection Screen"
    const val HOUSEHOLD_FILTER_CANCEL_TRIGGERED = "Household Filter Cancel Triggered"
    const val HOUSEHOLD_FILTER_APPLY_TRIGGERED = "Household Filter Apply Triggered"

    const val HOUSE_HOLD_SORT_DIALOG = "Household Sort Dialog"
    const val HOUSE_HOLD_SORT_CLOSE_TRIGGERED = "Household Sort Close Triggered"
    const val HOUSE_HOLD_SORT_RESET_TRIGGERED = "Household Sort Reset Triggered"
    const val HOUSE_HOLD_SORT_APPLY_TRIGGERED = "Household Sort Apply Triggered"

    const val REFERRED_SORT_DIALOG = "Referred Sort Dialog"
    const val REFERRED_SORT_CLOSE_TRIGGERED = "Referred Sort Close Triggered"
    const val REFERRED_SORT_RESET_TRIGGERED = "Referred Sort Reset Triggered"
    const val REFERRED_SORT_APPLY_TRIGGERED = "Referred Sort Apply Triggered"

    const val HOUSEHOLDS = "Household List Screen"
    const val SIGNATURE_DIALOG_DISMISS = "Signature Dialog Close Triggered"
    const val SIGNATURE_DIALOG_CANCEL = "Signature Dialog Cancel Triggered"
    const val SIGNATURE_DIALOG_CONFIRM = "Signature Dialog Confirm Triggered"
    const val CANCEL_BUTTON_TRIGGERED = "Cancel Button Triggered"
    const val SUBMIT_BUTTON_TRIGGERED = "Submit Button Triggered"
    const val START_BUTTON_TRIGGERED = "Start Button Triggered"
    const val RETRY_BUTTON_TRIGGERED = "Retry Button Triggered"
    const val OKAY_BUTTON_TRIGGERED = "OKAY Button Triggered"
    const val MEMBER_EDIT_CLOSE_BUTTON_TRIGGERED = "Member Edit Dialog Close Triggered"
    const val MEMBER_EDIT_OKAY_BUTTON_TRIGGERED = "Member Edit Dialog Okay Triggered"
    const val START_ASSESSMENT_TRIGGERED = "Start Assessment Button Triggered"
    const val MEMBER_DECEASED_CLOSE_TRIGGERED = "Member Deceased Close Triggered"
    const val MEMBER_DECEASED_SUBMIT_TRIGGERED = "Member Deceased Submit Triggered"
    const val FOLLOW_UP_PATIENTS = "Followup Patient List Screen"
    const val MY_PATIENTS_SCREEN = "My Patients Search Screen"
    const val REGISTRATION_SCREEN = "Registration Member Search Screen"
    const val DISPENSE_SEARCH_SCREEN = "Dispense Member Search Screen"
    const val ON_MORE_BUTTON_TRIGGERED = "More Icon Triggered"
    const val PRESCRIPTION_SCREEN = "Prescription Screen"
    const val DISPENSE_MEDICATION = "Dispense Medication"

    const val NCD_MEDICAL_REVIEW_SUMMARY_CREATION = "Medical Review Summary Screen"
    const val NCD_CONFIRM_DIAGNOSIS_CREATION = "Confirm Diagnosis Screen"
    const val NCD_PRESCRIPTION_UPDATED = "PrescriptionUpdated"
    const val NCD_PATIENT_EDIT = "Patient Edit Screen"
    const val NCD_DASH_BOARD_COUNT = "DashBoardCount"
    const val FAMILY_PLANNING = "Family Planning"
    const val ADD_HOUSEHOLD_BUTTON_TRIGGERED = "Add HouseHold Button Triggered"
    const val FINISH_BUTTON_TRIGGERED = "Finish Registration Button Triggered"
    const val INSTRUCTION_DIALOG = "Instruction Dialog"

    const val SERVICES = "Services Recipient List"
    const val EXTERNAL_MEMBERS = "External Members"

    const val TERMS_AND_CONDITIONS = "Terms and Conditions Screen"
    const val HOME_SCREEN = "Home Screen"
    const val INITIAL_LOADING_SCREEN = "Initial Loading Screen"
    const val SQLCIPHER_RECOVERY_SCREEN = "SQLCipher Recovery Screen"
    const val SQLCIPHER_RECOVERY_OPEN_PLAY_STORE_TRIGGERED = "SQLCipher Recovery Open Play Store Triggered"
    const val SQLCIPHER_RECOVERY_RETRY_TRIGGERED = "SQLCipher Recovery Retry Triggered"
    const val SQLCIPHER_RECOVERY_CLOSE_APP_TRIGGERED = "SQLCipher Recovery Close App Triggered"
    const val DASHBOARD_SCREEN = "Dashboard Screen"
    const val MEMBER_DETAILS_SCREEN = "Member Details Screen"
    const val LOGIN_SCREEN = "Login Screen"
    const val OFFLINE_SYNC_SCREEN = "Offline Sync Screen"
    const val FORGOT_PASSWORD_SCREEN = "Forgot Password Screen"
    const val MEDICAL_REVIEW_SCREEN = "Medical Review Screen"
    const val USER_PROFILE_DIALOG = "User Profile Dialog"
    const val LANGUAGE_PREFERENCE_DIALOG = "Language Preference Dialog"
    const val LANGUAGE_PREFERENCE_DIALOG_CLOSE = "Language Preference Dialog Close Triggered"
    const val LANGUAGE_PREFERENCE_DIALOG_CANCEL = "Language Preference Dialog Cancel Triggered"
    const val LANGUAGE_PREFERENCE_DIALOG_CONFIRM = "Language Preference Dialog Confirm Triggered"
    const val SELECTED_LANGUAGE = "selectedLanguage"
    const val LAB_TEST_RESULT_DIALOG = "Lab Test Result Dialog"
    const val PRESCRIPTION_INSTRUCTION_DIALOG = "Prescription Instruction Dialog"
    const val PRESCRIPTION_INSTRUCTION_DIALOG_DONE = "Prescription Instruction Dialog Done Triggered"
    const val PRESCRIPTION_INSTRUCTION_DIALOG_CLOSE = "Prescription Instruction Dialog Close Triggered"
    const val CONFIRM_DIAGNOSIS_DIALOG = "Confirm Diagnosis Dialog"
    const val CALL_RESULT_DIALOG = "Call Result Dialog"
    const val SIGNATURE_DIALOG = "Signature Dialog"

    const val DUPLICATE_PATIENT_NUDGE_DIALOG = "Duplicate Patient Nudge Dialog"
    const val DUPLICATE_PATIENT_NUDGE_DIALOG_PROCEED = "Duplicate Patient Nudge Dialog Proceed Triggered"
    const val DUPLICATE_PATIENT_NUDGE_DIALOG_EDIT = "Duplicate Patient Nudge Dialog Edit Triggered"
    const val DUPLICATE_PATIENT_NUDGE_DIALOG_CLOSE = "Duplicate Patient Nudge Dialog Close Triggered"
    const val PRESCRIPTION_HISTORY_DIALOG = "Prescription History Dialog"
    const val DOWNWARD_REFERRAL_DIALOG = "Downward Referral Dialog"
    const val DOWNWARD_REFERRAL_DIALOG_SUBMIT = "Downward Referral Dialog Submit Triggered"
    const val DOWNWARD_REFERRAL_DIALOG_CLOSE = "Downward Referral Dialog Close Triggered"
    const val SUPPORT_DIALOG = "Support Dialog"
    const val SUPPORT_DIALOG_SUBMIT = "Support Dialog Submit Triggered"
    const val SUPPORT_DIALOG_CLOSE = "Support Dialog Close Triggered"

    // "true" or "false" on the submit and upload failed events: whether app data was included.
    const val SUPPORT_DATA_INCLUDED = "appDataIncluded"

    // One per failed support request attempt, with the bundle size (none without app data) and the
    // HTTP code (none when there was no response, or the bundle was too large to upload), so
    // oversized bundles can be found.
    const val SUPPORT_APP_DATA_UPLOAD_FAILED = "Support App Data Upload Failed"
    const val SUPPORT_DATA_REQUEST_ID = "requestId"
    const val SUPPORT_DATA_SIZE_BYTES = "sizeBytes"
    const val SUPPORT_DATA_HTTP_CODE = "httpCode"
    const val TELE_SUPPORT_PATIENT_DIALOG = "Tele Support Patient Detail Dialog"
    const val TELE_SUPPORT_PATIENT_DIALOG_CALL = "Tele Support Patient Detail Dialog Call Triggered"
    const val TELE_SUPPORT_PATIENT_DIALOG_CLOSE = "Tele Support Patient Detail Dialog Close Triggered"
    const val TELE_SUPPORT_CALL_BUTTON_TRIGGERED = "Tele Support Call Triggered"
    const val REFERRED_CALL_BUTTON_TRIGGERED = "Referred Call Triggered"
    const val LAB_TEST_REVIEW_DIALOG = "Lab Test Review Dialog"
    const val LAB_TEST_REVIEW_DIALOG_CLOSE = "Lab Test Review Dialog Close Triggered"
    const val LAB_TEST_REVIEW_DIALOG_CANCEL = "Lab Test Review Dialog Cancel Triggered"
    const val LAB_TEST_REVIEW_DIALOG_CONFIRM = "Lab Test Review Dialog Confirm Triggered"

    const val MY_PATIENTS_FILTER_DIALOG = "My Patients Filter Dialog"
    const val MY_PATIENTS_FILTER_CLOSE_TRIGGERED = "My Patients Filter Close Triggered"
    const val MY_PATIENTS_FILTER_RESET_TRIGGERED = "My Patients Filter Reset Triggered"
    const val MY_PATIENTS_FILTER_CANCEL_TRIGGERED = "My Patients Filter Cancel Triggered"
    const val MY_PATIENTS_FILTER_APPLY_TRIGGERED = "My Patients Filter Apply Triggered"

    const val TELE_SUPPORT_FILTER = "Tele Support Filter"

    const val TELE_SUPPORT_SCREEN = "Tele Support Screen"

    const val TELE_SUPPORT_SORT = "Tele Support Sort"

    const val DASHBOARD_FILTER_DIALOG = "Dashboard Filter Dialog"
    const val DASHBOARD_FILTER_CANCEL_TRIGGERED = "Dashboard Filter Cancel Triggered"
    const val DASHBOARD_FILTER_APPLY_TRIGGERED = "Dashboard Filter Apply Triggered"

    const val SERVICES_FILTER = "Services Filter"
    const val EXTERNAL_MEMBER_FILTERS = "External Members Filter"

    const val SCHEDULED_VISIT_FILTER_DIALOG = "Scheduled Visit Filter Dialog"
    const val SCHEDULED_VISIT_FILTER_CANCEL_TRIGGERED = "Scheduled Visit Filter Cancel Triggered"
    const val SCHEDULED_VISIT_FILTER_APPLY_TRIGGERED = "Scheduled Visit Filter Apply Triggered"

    const val REFERRED_FILTER_DIALOG = "Referred Filter Dialog"
    const val REFERRED_FILTER_CANCEL_TRIGGERED = "Referred Filter Cancel Triggered"
    const val REFERRED_FILTER_APPLY_TRIGGERED = "Referred Filter Apply Triggered"
    const val PRIVACY_POLICY_SCREEN = "Privacy Policy Screen"
    const val SORT_TRIGGERED = "Sort Button Triggered"
    const val FILTER_TRIGGERED = "Filter Button Triggered"
    const val DROPDOWN_FILTER_TRIGGERED = "Dropdown Filter Triggered"
    const val QR_SEARCH_TRIGGERED = "QR Search Button Triggered"
    const val SEARCH_TRIGGERED = "Search Button Triggered"
    const val ADD_EXTERNAL_MEMBER_BUTTON_TRIGGERED = "Add External Member Button Triggered"
    const val ADD_MEMBER_BUTTON_FO_PO = "PO/FO/CHCP Add Member Button Triggered"

    const val HOME_MENU_ITEM_TRIGGERED = "Home Screen Menu Item Triggered"
    const val ASSESSMENT_TOOL_MENU_ITEM_TRIGGERED = "Assessment Tool Menu Item Triggered"
    const val SELECTED_MENU_ID = "selectedMenuId"
    const val SELECTED_SUB_MODULE = "selectedSubModule"

    const val DASHBOARD_DATE_RANGE_APPLY_TRIGGERED = "Dashboard Screen Date Range Apply Triggered"
    const val DASHBOARD_DATE_RANGE_FROM = "fromDate"
    const val DASHBOARD_DATE_RANGE_TO = "toDate"

    const val MEMBER_ASSESSMENT_HISTORY_PREVIOUS_DATE_TRIGGERED = "Member Assessment History Previous Date Triggered"
    const val MEMBER_ASSESSMENT_HISTORY_NEXT_DATE_TRIGGERED = "Member Assessment History Next Date Triggered"
    const val MEMBER_ASSESSMENT_HISTORY_DATE_SELECTED_TRIGGERED = "Member Assessment History Date Selected Triggered"
    const val MEMBER_ASSESSMENT_HISTORY_SELECTED_DATE = "selectedVisitDate"
    const val MEMBER_ASSESSMENT_HISTORY_MIN_DATE = "historyMinDate"
    const val MEMBER_ASSESSMENT_HISTORY_MAX_DATE = "historyMaxDate"

    // Offline sync worker/repository events
    const val SCHEDULED_SYNC_STARTED = "Scheduled Sync Started"
    const val SCHEDULED_SYNC_SUCCESS = "Scheduled Sync Success"
    const val SCHEDULED_SYNC_FAILED = "Scheduled Sync Failed"
    const val SCHEDULED_SYNC_SKIPPED_STATUS_ACTIVE = "Scheduled Sync Skipped - Status Worker Active"
    const val GET_SYNC_STATUS_STARTED = "Get Sync Status Started"
    const val GET_SYNC_STATUS_GATE_WAIT_TIMEOUT = "Get Sync Status Failed - Gate Wait Timeout"
    const val GET_SYNC_STATUS_FAILED_NETWORK_UNAVAILABLE = "Get Sync Status Failed - Network Unavailable"
    const val GET_SYNC_STATUS_FAILED_RETRIES_EXHAUSTED = "Get Sync Status Failed - Retries Exhausted"
    const val GET_SYNC_STATUS_FAILED_FETCH = "Get Sync Status Failed - Fetch Synced Data"
    const val GET_SYNC_STATUS_SUCCESS = "Get Sync Status Success"
    const val POST_OFFLINE_SYNC_TRIGGERED = "Post Offline Sync Triggered"
    const val POST_OFFLINE_SYNC_API_EXCEPTION = "Post Offline Sync API Exception"
    const val GET_SYNC_STATUS_API_EXCEPTION = "Get Sync Status API Exception"

    // Three low-volume counters that make the offline-sync pipeline self-reporting. Deliberately
    // not one event per entity: logEvent writes to the analytics DB, and the upload is capped and
    // runs over CHW connections, so per-entity events would both cost writes inside the apply loop
    // and bury these in volume. Detail stays on Timber.
    const val OFFLINE_SYNC_REQUEST_ID_SUPERSEDED = "Offline Sync Request Id Superseded"
    const val OFFLINE_SYNC_BATCH_UNKNOWN_TO_SERVER = "Offline Sync Batch Unknown To Server"
    const val OFFLINE_SYNC_STATUS_NOT_APPLIED = "Offline Sync Status Results Not Applied"

    // Status stamp found another local member already holding the same fhir id (download
    // duplicate), remapped child links, deleted that row, then stamped the status referenceId.
    const val OFFLINE_SYNC_MEMBER_FHIR_DUPLICATE_RESOLVED = "Offline Sync Member Fhir Duplicate Resolved"
    const val SYNC_LOCAL_REFERENCE_ID = "localReferenceId"
    const val SYNC_DUPLICATE_MEMBER_ID = "duplicateMemberId"
    const val SYNC_FHIR_ID = "fhirId"

    const val SYNC_STAGE = "stage"
    const val SYNC_MODE = "syncMode"
    const val SYNC_REQUEST_ID = "requestId"
    const val SYNC_ERROR = "error"
    const val SYNC_ENTITY_TOTAL_COUNT = "entityCount"
    const val SYNC_ENTITY_APPLIED_COUNT = "appliedCount"
    const val SYNC_ENTITY_UNMATCHED_COUNT = "unmatchedCount"
    const val SYNC_REQUEST_ID_COUNT = "requestIdCount"
    const val SYNC_HOUSEHOLD_COUNT = "householdCount"
    const val SYNC_HOUSEHOLD_MEMBER_COUNT = "householdMemberCount"
    const val SYNC_ASSESSMENT_COUNT = "assessmentCount"
    const val SYNC_FOLLOW_UP_COUNT = "followUpCount"

    // A downloaded assessment-history row matched no local row, while the same member already has
    // a local row for that service that the server's copy has not replaced (no encounterId, or a
    // stamped encounterId that did not come down) - the shape of a duplicate history entry.
    // One event per download save: HISTORY_UNMATCHED_COUNT is the number of such pairs and
    // HISTORY_UNMATCHED_RECORDS lists the first 10 (each keyed by the HISTORY_* fields below) so
    // the differing field shows. No member identifier is sent; the server encounter id is enough
    // to find the visit on the backend.
    const val ASSESSMENT_HISTORY_UNMATCHED_LOCAL_ROW = "Assessment History Unmatched Local Row"
    const val HISTORY_UNMATCHED_COUNT = "unmatchedHistoryCount"
    const val HISTORY_UNMATCHED_RECORDS = "records"

    // A confirmed assessment's local history row was deleted because the server's copy of the same
    // encounter had already been downloaded as a separate row. Rare by design, so one event per
    // deletion, carrying both rows' HISTORY_* fields.
    const val ASSESSMENT_HISTORY_LOCAL_ROW_DELETED = "Assessment History Local Row Deleted"
    const val HISTORY_SERVICE_PROVIDED = "serviceProvided"
    const val HISTORY_SERVER_VISIT_DATE = "serverVisitDate"
    const val HISTORY_SERVER_ENCOUNTER_ID = "serverEncounterId"
    const val HISTORY_LOCAL_ID = "localHistoryId"
    const val HISTORY_LOCAL_MEMBER_ID = "localMemberId"
    const val HISTORY_LOCAL_VISIT_DATE = "localVisitDate"
    const val HISTORY_LOCAL_ASSESSMENT_ID = "localAssessmentId"

    // Remote resync: the backend makes a user's devices delete part of their synced data and
    // download it again, optionally holding the login while the data is corrected (frozen)
    const val REMOTE_RESYNC_REQUESTED = "Remote Resync Requested"
    const val REMOTE_RESYNC_STARTED = "Remote Resync Started"
    const val REMOTE_RESYNC_BLOCKED = "Remote Resync Blocked"
    const val REMOTE_RESYNC_FAILED = "Remote Resync Failed"
    const val REMOTE_RESYNC_SUCCESS = "Remote Resync Success"
    const val REMOTE_RESYNC_FROZEN = "Remote Resync Frozen"
    const val RESYNC_TOKEN = "resyncToken"
    const val RESYNC_SCOPE = "resyncScope"
    const val RESYNC_FAILED_ROWS_DROPPED = "failedRowsDropped"
    const val RESYNC_UPLOAD_RESOLVED = "uploadResolved"

    // Server-driven clinical config. One event when a phone stores a config version, one per process
    // while it keeps that version, and one per form when the server copy is missing or unsafe and the
    // bundled copy is used. The version stays in ConfigVersionStore as well; these events are what
    // leaves the device.
    const val CONFIG_VERSION_APPLIED = "Config Version Applied"
    const val CONFIG_VERSION_IN_USE = "Config Version In Use"
    const val FORM_BUNDLED_FALLBACK = "Form Bundled Fallback"
    const val FORM_KEY = "formKey"
    const val FORM_FALLBACK_REASON = "fallbackReason"
    const val APPLIED_CONFIG_VERSION = "appliedConfigVersion"

    const val DEVICE_SYSTEM_INFO = "device_system_info"
    const val TOTAL_DEVICE_STORAGE = "totalDeviceStorage"
    const val AVAILABLE_DEVICE_STORAGE = "availableDeviceStorage"
    const val APP_STORAGE = "appStorage"
    const val TOTAL_RAM = "totalRam"
    const val USED_RAM = "usedRam"
    const val DEVICE_MANUFACTURER = "deviceManufacturer"
    const val DEVICE_MODEL = "deviceModel"
    const val OS_VERSION = "osVersion"
    const val SCREEN_INFO = "screenInfo"

    // Upload drain limits (UHIS-3045). Module-internal - they describe how the local store is
    // emptied, which is not part of the API :app consumes.
    //
    // MAX_EVENTS_PER_UPLOAD caps how many events one upload carries; with infrequent runs this is
    // far more headroom than a normal device needs, and it only bites on a long-offline backlog.
    // DELETE_BATCH_SIZE stays comfortably under SQLite's 999 bind-variable limit on API <= 30.
    internal const val MAX_EVENTS_PER_UPLOAD = 5000
    internal const val DELETE_BATCH_SIZE = 500

    /**
     * Delay before a one-time upload starts. With KEEP, later enqueues in this window
     * do not stack another upload.
     */
    internal const val ONE_TIME_UPLOAD_INITIAL_DELAY_MINUTES = 10L

    /** Periodic analytics upload interval. */
    internal const val PERIODIC_UPLOAD_INTERVAL_HOURS = 4L

    /**
     * Skip writing a new report file until enough events are waiting, unless the oldest row
     * has been sitting longer than [MAX_EVENT_AGE_BEFORE_UPLOAD_MS].
     */
    internal const val MIN_EVENTS_BEFORE_UPLOAD = 100

    /** Age of the oldest waiting event that forces a new report even below [MIN_EVENTS_BEFORE_UPLOAD]. */
    internal const val MAX_EVENT_AGE_BEFORE_UPLOAD_MS = 60L * 60L * 1000L
}
