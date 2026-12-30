package com.kukakang.siagarujuk.ui.navigation

import com.kukakang.siagarujuk.domain.model.AttachmentType
import com.kukakang.siagarujuk.domain.model.EmergencyCategory

/** Seluruh route aplikasi (lihat CLAUDE.md). */
object Routes {
    const val ARG_CATEGORY = "category"
    const val ARG_CASE_ID = "caseId"
    const val ARG_TYPE = "type"

    /** Hasil dari layar rekam: lewati rantai kontak sampai tahap ini (nama ChannelType). */
    const val RESULT_SKIP_TO = "skipTo"

    const val LOGIN = "login"
    const val HOME = "home"
    const val NEW_CATEGORY = "new/category"
    const val NEW_FORM = "new/form/{$ARG_CATEGORY}"
    const val CASE_CONTACT = "case/{$ARG_CASE_ID}/contact"
    const val CAPTURE = "capture/{$ARG_CASE_ID}/{$ARG_TYPE}"
    const val CASE_DETAIL = "case/{$ARG_CASE_ID}"
    const val DOCTOR_INBOX = "doctor/inbox"
    const val DOCTOR_CASE = "doctor/case/{$ARG_CASE_ID}"
    const val SETTINGS = "settings"
    const val ARG_USER_ID = "userId"
    const val ADMIN_DASHBOARD = "admin/dashboard"
    const val ADMIN_USERS = "admin/users"
    const val ADMIN_USER_FORM = "admin/users/form?$ARG_USER_ID={$ARG_USER_ID}"
    const val ADMIN_FASKES = "admin/faskes"
    const val ADMIN_CASES = "admin/cases"
    const val ADMIN_LOGS = "admin/logs"

    /** null = akun baru. */
    fun userForm(userId: String?) = "admin/users/form" + userId?.let { "?$ARG_USER_ID=$it" }.orEmpty()

    fun newForm(category: EmergencyCategory) = "new/form/${category.name}"

    fun caseContact(caseId: String) = "case/$caseId/contact"

    fun capture(caseId: String, type: AttachmentType) = "capture/$caseId/${type.name}"

    fun caseDetail(caseId: String) = "case/$caseId"

    fun doctorCase(caseId: String) = "doctor/case/$caseId"
}
