package com.kukakang.siagarujuk.ui.navigation

import com.kukakang.siagarujuk.domain.model.UserRole

/** Tujuan notifikasi yang diketuk; [caseId] null = kotak masuk/beranda peran itu. */
data class NotificationTarget(val role: UserRole, val caseId: String?)
