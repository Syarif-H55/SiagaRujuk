package com.kukakang.siagarujuk.domain.assessment

import com.kukakang.siagarujuk.domain.model.EmergencyCategory

/*
 * Konversi EmergencyAssessment <-> Map<String, String?> untuk tabel `assessment_field`
 * (pasangan kunci/nilai per kasus).
 *
 * Format nilai:
 * - Angka (Int/Double)  -> toString(), mis. "120", "36.5"
 * - Boolean             -> "true" / "false"
 * - Enum                -> name, mis. "KLL_MOTOR"
 * - null                -> kunci TETAP ada dengan nilai null ("belum diisi")
 * Kunci = nama properti di subclass assessment (sama dengan nama di requiredFields()).
 *
 * Pembacaan TOLERAN: nilai rusak/hilang tidak melempar pengecualian (darurat tidak boleh
 * terblokir). Field nullable menjadi null; field non-null kembali ke nilai default-nya.
 * Desimal menerima koma (mis. "36,5") karena formulir dipakai dengan papan ketik Indonesia.
 */

fun EmergencyAssessment.toFieldMap(): Map<String, String?> = when (this) {
    is StrokeAssessment -> mapOf(
        "hoursSinceLastKnownWell" to hoursSinceLastKnownWell?.toString(),
        "facialDroop" to facialDroop.toString(),
        "armDrift" to armDrift.toString(),
        "speechAbnormal" to speechAbnormal.toString(),
        "gcs" to gcs?.toString(),
        "sbp" to sbp?.toString(),
        "dbp" to dbp?.toString(),
        "glucoseMgDl" to glucoseMgDl?.toString(),
    )

    is ChestPainAssessment -> mapOf(
        "onsetMinutes" to onsetMinutes?.toString(),
        "ongoingPain" to ongoingPain.toString(),
        "radiation" to radiation.toString(),
        "dyspnea" to dyspnea.toString(),
        "diaphoresis" to diaphoresis.toString(),
        "syncope" to syncope.toString(),
        "sbp" to sbp?.toString(),
        "hr" to hr?.toString(),
        "spo2" to spo2?.toString(),
        "knownCardiacHistory" to knownCardiacHistory.toString(),
        "knownDiabetes" to knownDiabetes.toString(),
        "knownHypertension" to knownHypertension.toString(),
        "ecgStElevationSuspected" to ecgStElevationSuspected.toString(),
    )

    is TraumaAssessment -> mapOf(
        "mechanism" to mechanism?.name,
        "highEnergyMechanism" to highEnergyMechanism.toString(),
        "gcs" to gcs?.toString(),
        "sbp" to sbp?.toString(),
        "hr" to hr?.toString(),
        "rr" to rr?.toString(),
        "spo2" to spo2?.toString(),
        "activeBleeding" to activeBleeding.toString(),
        "suspectedHeadInjury" to suspectedHeadInjury.toString(),
        "suspectedNeckSpine" to suspectedNeckSpine.toString(),
        "suspectedFracture" to suspectedFracture.toString(),
        "lossOfConsciousness" to lossOfConsciousness.toString(),
    )

    is MaternalNeonatalAssessment -> mapOf(
        "gestationalAgeWeeks" to gestationalAgeWeeks?.toString(),
        "sbp" to sbp?.toString(),
        "dbp" to dbp?.toString(),
        "hr" to hr?.toString(),
        "rr" to rr?.toString(),
        "spo2" to spo2?.toString(),
        "tempC" to tempC?.toString(),
        "vaginalBleeding" to vaginalBleeding.name,
        "seizure" to seizure.toString(),
        "severeHeadache" to severeHeadache.toString(),
        "visualDisturbance" to visualDisturbance.toString(),
        "laborSigns" to laborSigns.toString(),
        "consciousness" to consciousness.name,
        "babyBreathing" to babyBreathing?.toString(),
        "babyCrying" to babyCrying?.toString(),
    )

    // Hanya terjadi bila ada subclass baru yang belum didaftarkan di sini (kesalahan pemrogram).
    else -> throw IllegalArgumentException("Assessment tidak dikenal: ${this::class.simpleName}")
}

/** Membangun assessment untuk [category] dari [fields]. Tidak pernah melempar untuk nilai rusak. */
fun assessmentFromFields(category: EmergencyCategory, fields: Map<String, String?>): EmergencyAssessment {
    val f = FieldReader(fields)
    return when (category) {
        EmergencyCategory.STROKE -> StrokeAssessment(
            hoursSinceLastKnownWell = f.double("hoursSinceLastKnownWell"),
            facialDroop = f.bool("facialDroop"),
            armDrift = f.bool("armDrift"),
            speechAbnormal = f.bool("speechAbnormal"),
            gcs = f.int("gcs"),
            sbp = f.int("sbp"),
            dbp = f.int("dbp"),
            glucoseMgDl = f.int("glucoseMgDl"),
        )

        EmergencyCategory.NYERI_DADA -> ChestPainAssessment(
            onsetMinutes = f.int("onsetMinutes"),
            ongoingPain = f.bool("ongoingPain"),
            radiation = f.bool("radiation"),
            dyspnea = f.bool("dyspnea"),
            diaphoresis = f.bool("diaphoresis"),
            syncope = f.bool("syncope"),
            sbp = f.int("sbp"),
            hr = f.int("hr"),
            spo2 = f.int("spo2"),
            knownCardiacHistory = f.bool("knownCardiacHistory"),
            knownDiabetes = f.bool("knownDiabetes"),
            knownHypertension = f.bool("knownHypertension"),
            ecgStElevationSuspected = f.bool("ecgStElevationSuspected"),
        )

        EmergencyCategory.TRAUMA -> TraumaAssessment(
            mechanism = f.enumOrNull<TraumaMechanism>("mechanism"),
            highEnergyMechanism = f.bool("highEnergyMechanism"),
            gcs = f.int("gcs"),
            sbp = f.int("sbp"),
            hr = f.int("hr"),
            rr = f.int("rr"),
            spo2 = f.int("spo2"),
            activeBleeding = f.bool("activeBleeding"),
            suspectedHeadInjury = f.bool("suspectedHeadInjury"),
            suspectedNeckSpine = f.bool("suspectedNeckSpine"),
            suspectedFracture = f.bool("suspectedFracture"),
            lossOfConsciousness = f.bool("lossOfConsciousness"),
        )

        EmergencyCategory.IBU_BAYI -> MaternalNeonatalAssessment(
            gestationalAgeWeeks = f.int("gestationalAgeWeeks"),
            sbp = f.int("sbp"),
            dbp = f.int("dbp"),
            hr = f.int("hr"),
            rr = f.int("rr"),
            spo2 = f.int("spo2"),
            tempC = f.double("tempC"),
            vaginalBleeding = f.enumOrNull<BleedingLevel>("vaginalBleeding") ?: BleedingLevel.TIDAK,
            seizure = f.bool("seizure"),
            severeHeadache = f.bool("severeHeadache"),
            visualDisturbance = f.bool("visualDisturbance"),
            laborSigns = f.bool("laborSigns"),
            consciousness = f.enumOrNull<Consciousness>("consciousness") ?: Consciousness.SADAR,
            babyBreathing = f.boolOrNull("babyBreathing"),
            babyCrying = f.boolOrNull("babyCrying"),
        )
    }
}

/** Pembaca nilai toleran dari map isian. */
private class FieldReader(private val fields: Map<String, String?>) {

    fun raw(key: String): String? = fields[key]?.trim()?.takeIf { it.isNotEmpty() }

    fun int(key: String): Int? = raw(key)?.toIntOrNull()

    fun double(key: String): Double? = raw(key)?.replace(',', '.')?.toDoubleOrNull()

    fun boolOrNull(key: String): Boolean? = raw(key)?.toBooleanStrictOrNull()

    fun bool(key: String): Boolean = boolOrNull(key) ?: false

    inline fun <reified E : Enum<E>> enumOrNull(key: String): E? =
        raw(key)?.let { value -> enumValues<E>().firstOrNull { it.name == value } }
}
