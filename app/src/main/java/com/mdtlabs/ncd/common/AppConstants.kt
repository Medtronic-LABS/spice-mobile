package com.mdtlabs.ncd.common

object AppConstants {

    @kotlin.jvm.JvmStatic
    val SALT:String = "ncd"

    @kotlin.jvm.JvmStatic
    val SHA_MAC = "HmacSHA512"


    const val INTENT_SPINNER_ITEMS = "intent_spinner_items"
    const val INTENT_SPINNER_SELECTED_ITEM = "intent_spinner_selected_item"
    const val INTENT_ID = "intent_id"
    const val INTENT_SPINNER_LABEL = "intent_spinner_label"

    const val TEMP_ERROR_MESSAGE = "something went wrong!"
    const val TEMP_CONSENT = "<!DOCTYPE html>\n" +
            "<html>\n" +
            "<head>\n" +
            "<link href='https://fonts.googleapis.com/css?family=DM Sans' rel='stylesheet'>\n" +
            "<style>\n" +
            "body {\n" +
            "    font-family: 'DM Sans';\n" +
            "    font-size: 16px;\n" +
            "}\n" +
            "</style>\n" +
            "</head>\n" +
            "<body>\n" +
            "\n" +
            "<p style=\"color:#001E46;\" >1. I, the undersigned, grant to Ear screening partner (hereinafter 'Healthcare Partner'): Site Name &#xA;<br><br>&#xA;A.My consent to use my personal data listed above, on the Telemedicine Platform and Medtronic Server, in conjunction with the screening camp held for the diagnostic purpose by using Oto-Edoscope kit for diagnosing ear problem; &#xA;<br><br>&#xA;B. I understand that, upon my request, I may (i) have access to the Materials and to my personal data as stored and used by Hospital Partner, (ii) ask for the correction of any incorrectly stated information, and (iii) revoke the consents given in paragraphs 1A at any time by providing written notice to Healthcare Partner by registered post (whereupon Healthcare Partner will cease using the personal data on any &#xA;<br><br>&#xA; 2. I agree that all the Materials will be the property of Healthcare Partner or its assignees and that I will have no interest in any intellectual property rights which may subsist in the Images or the Materials. &#xA;<br><br>&#xA;3. Healthcare Partner excludes, to the fullest extent permitted by law, all liability for loss or damage of any nature suffered by me in connection with the creation of the Images or any use of them by Healthcare Partner in accordance with the terms of this Patient Consent Form. &#xA;<br><br>&#xA;4. All references to Healthcare Partner shall include all entities or branches in which Healthcare Partner has a direct or indirect ownership.</p>\n" +
            "\n" +
            "</body>\n" +
            "</html>\n"
}