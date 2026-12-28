package com.kukakang.siagarujuk.ui.navigation

import com.kukakang.siagarujuk.domain.model.AttachmentType
import com.kukakang.siagarujuk.domain.model.EmergencyCategory

/** Seluruh route aplikasi (lihat CLAUDE.md). Kasus sisi dokter baru didaftarkan di NavHost pada bagian M6 berikutnya. */
object Routes {
    const val ARG_CATEGORY = "category"
    const val ARG_CASE_ID = "caseId"
    const val ARG_TYPE = "type"

    /** Hasil dari layar rekam: lewati rantai kontak sampai tahap ini (nama ChannelType). */
    const val RESULT_SKIP_TO = "skipTo"

    const val ROLE = "role"
    const val HOME = "home"
    const val NEW_CATEGORY = "new/category"
    const val NEW_FORM = "new/form/{$ARG_CATEGORY}"
    const val CASE_CONTACT = "case/{$ARG_CASE_ID}/contact"
    const val CAPTURE = "capture/{$ARG_CASE_ID}/{$ARG_TYPE}"
    const val CASE_DETAIL = "case/{$ARG_CASE_ID}"
    const val DOCTOR_INBOX = "doctor/inbox"
    const val DOCTOR_CASE = "doctor/case/{$ARG_CASE_ID}"
    const val SETTINGS = "settings"

    fun newForm(category: EmergencyCategory) = "new/form/${category.name}"

    fun caseContact(caseId: String) = "case/$caseId/contact"

    fun capture(caseId: String, type: AttachmentType) = "capture/$caseId/${type.name}"

    fun caseDetail(caseId: String) = "case/$caseId"

    fun doctorCase(caseId: String) = "doctor/case/$caseId"
}
