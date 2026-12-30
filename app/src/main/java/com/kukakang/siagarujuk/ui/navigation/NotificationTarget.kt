package com.kukakang.siagarujuk.ui.navigation

import com.kukakang.siagarujuk.domain.model.UserRole

/** Tujuan notifikasi yang diketuk, hanya dibuka bila [role] sama dengan pengguna yang masuk; [caseId] null = kotak masuk/beranda peran itu. */
data class NotificationTarget(val role: UserRole, val caseId: String?)
