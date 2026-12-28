package com.kukakang.siagarujuk.util

import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.ui.components.label
import com.kukakang.siagarujuk.ui.components.style

/**
 * Ringkasan siap salin. HANYA alias, kategori, triase, dan isian klinis: tidak ada id, waktu,
 * status, lampiran, atau balasan, karena teks ini bisa ditempel ke luar aplikasi.
 *
 * [findings] = isian kategori yang sudah siap tampil (label ke nilai).
 */
fun ConsultationCase.toSummaryText(findings: List<Pair<String, String>> = emptyList()): String = buildList {
    add(alias)
    add("Kategori: ${category.label()}")
    add("Triase: ${triageLevel.name} (${triageLevel.style().label})")
    if (complaint.isNotBlank()) add("Keluhan: $complaint")
    findings.forEach { (label, value) -> add("$label: $value") }
}.joinToString("\n")
