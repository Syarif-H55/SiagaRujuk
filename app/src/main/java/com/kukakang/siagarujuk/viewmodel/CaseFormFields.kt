package com.kukakang.siagarujuk.viewmodel

import com.kukakang.siagarujuk.domain.assessment.assessmentFromFields
import com.kukakang.siagarujuk.domain.assessment.toFieldMap
import com.kukakang.siagarujuk.domain.model.EmergencyCategory

/** Jenis isian formulir, menentukan cara ViewModel mem-parse dan cara UI menggambar. */
enum class FieldKind {
    INTEGER,
    DECIMAL,
    CHECKBOX,
    CHOICE,

    /** Jam dinding HH:mm; dikonversi ViewModel menjadi "jam sejak", bukan oleh domain. */
    TIME_OF_DAY,
}

/** Satu pilihan untuk [FieldKind.CHOICE]. [value] null = "belum dipilih". */
data class ChoiceOption(val value: String?, val label: String)

/** Bagian formulir, sesuai urutan tampil. */
enum class FormSection { PASIEN, TANDA_VITAL, GEJALA }

data class FormField(
    val key: String,
    val label: String,
    val kind: FieldKind,
    val options: List<ChoiceOption> = emptyList(),
) {
    val section: FormSection
        get() = when (key) {
            in PATIENT_KEYS -> FormSection.PASIEN
            in VITAL_KEYS -> FormSection.TANDA_VITAL
            else -> FormSection.GEJALA
        }
}

/** Waktu kejadian, cara kejadian, dan riwayat. */
private val PATIENT_KEYS = setOf(
    CaseFormFields.KEY_LKW_TIME, CaseFormFields.KEY_LKW_PREVIOUS_DAY, "onsetMinutes", "mechanism",
    "highEnergyMechanism", "gestationalAgeWeeks", "knownCardiacHistory", "knownDiabetes", "knownHypertension",
)

private val VITAL_KEYS = setOf("gcs", "sbp", "dbp", "hr", "rr", "spo2", "tempC", "glucoseMgDl", "consciousness")

/** Definisi isian per kategori (label Bahasa Indonesia). Kunci = kunci di AssessmentFieldCodec. */
object CaseFormFields {

    /** Kunci khusus formulir (tidak disimpan): jam dinding last known well + penanda kemarin. */
    const val KEY_LKW_TIME = "lastKnownWellTime"
    const val KEY_LKW_PREVIOUS_DAY = "lastKnownWellPreviousDay"

    /** Kunci domain hasil konversi dari [KEY_LKW_TIME]. */
    const val KEY_HOURS_SINCE_LKW = "hoursSinceLastKnownWell"

    private val yesNoUnknown = listOf(
        ChoiceOption(null, "Belum dinilai"),
        ChoiceOption("true", "Ya"),
        ChoiceOption("false", "Tidak"),
    )

    private val stroke = listOf(
        FormField(KEY_LKW_TIME, "Terakhir terlihat normal (jam, HH:mm)", FieldKind.TIME_OF_DAY),
        FormField(KEY_LKW_PREVIOUS_DAY, "Terakhir normal kemarin", FieldKind.CHECKBOX),
        FormField("facialDroop", "Wajah mencong (CPSS)", FieldKind.CHECKBOX),
        FormField("armDrift", "Lengan lemah/turun (CPSS)", FieldKind.CHECKBOX),
        FormField("speechAbnormal", "Bicara pelo/abnormal (CPSS)", FieldKind.CHECKBOX),
        FormField("gcs", "GCS (3–15)", FieldKind.INTEGER),
        FormField("sbp", "TD sistolik (mmHg)", FieldKind.INTEGER),
        FormField("dbp", "TD diastolik (mmHg)", FieldKind.INTEGER),
        FormField("glucoseMgDl", "Glukosa darah (mg/dL)", FieldKind.INTEGER),
    )

    private val chestPain = listOf(
        FormField("onsetMinutes", "Lama nyeri (menit)", FieldKind.INTEGER),
        FormField("ongoingPain", "Nyeri masih berlangsung", FieldKind.CHECKBOX),
        FormField("radiation", "Nyeri menjalar (rahang/lengan/punggung)", FieldKind.CHECKBOX),
        FormField("dyspnea", "Sesak napas", FieldKind.CHECKBOX),
        FormField("diaphoresis", "Keringat dingin", FieldKind.CHECKBOX),
        FormField("syncope", "Pingsan", FieldKind.CHECKBOX),
        FormField("sbp", "TD sistolik (mmHg)", FieldKind.INTEGER),
        FormField("hr", "Nadi (x/menit)", FieldKind.INTEGER),
        FormField("spo2", "SpO2 (%)", FieldKind.INTEGER),
        FormField("knownCardiacHistory", "Riwayat penyakit jantung", FieldKind.CHECKBOX),
        FormField("knownDiabetes", "Riwayat diabetes", FieldKind.CHECKBOX),
        FormField("knownHypertension", "Riwayat hipertensi", FieldKind.CHECKBOX),
        FormField("ecgStElevationSuspected", "EKG: diduga ST elevasi (dinilai petugas)", FieldKind.CHECKBOX),
    )

    private val trauma = listOf(
        FormField(
            "mechanism",
            "Mekanisme cedera",
            FieldKind.CHOICE,
            listOf(
                ChoiceOption(null, "Belum dipilih"),
                ChoiceOption("KLL_MOTOR", "KLL motor"),
                ChoiceOption("KLL_MOBIL", "KLL mobil"),
                ChoiceOption("JATUH", "Jatuh"),
                ChoiceOption("LAIN", "Lain"),
            ),
        ),
        FormField("highEnergyMechanism", "Berenergi tinggi (kecepatan/ketinggian tinggi)", FieldKind.CHECKBOX),
        FormField("gcs", "GCS (3–15)", FieldKind.INTEGER),
        FormField("sbp", "TD sistolik (mmHg)", FieldKind.INTEGER),
        FormField("hr", "Nadi (x/menit)", FieldKind.INTEGER),
        FormField("rr", "Laju napas (x/menit)", FieldKind.INTEGER),
        FormField("spo2", "SpO2 (%)", FieldKind.INTEGER),
        FormField("activeBleeding", "Perdarahan aktif tidak terkontrol", FieldKind.CHECKBOX),
        FormField("suspectedHeadInjury", "Dugaan cedera kepala", FieldKind.CHECKBOX),
        FormField("lossOfConsciousness", "Sempat tidak sadar", FieldKind.CHECKBOX),
        FormField("suspectedNeckSpine", "Dugaan cedera leher/tulang belakang", FieldKind.CHECKBOX),
        FormField("suspectedFracture", "Dugaan patah tulang", FieldKind.CHECKBOX),
    )

    private val maternal = listOf(
        FormField("gestationalAgeWeeks", "Usia kehamilan (minggu)", FieldKind.INTEGER),
        FormField("sbp", "TD sistolik (mmHg)", FieldKind.INTEGER),
        FormField("dbp", "TD diastolik (mmHg)", FieldKind.INTEGER),
        FormField("hr", "Nadi (x/menit)", FieldKind.INTEGER),
        FormField("rr", "Laju napas (x/menit)", FieldKind.INTEGER),
        FormField("spo2", "SpO2 (%)", FieldKind.INTEGER),
        FormField("tempC", "Suhu (°C)", FieldKind.DECIMAL),
        FormField(
            "consciousness",
            "Kesadaran",
            FieldKind.CHOICE,
            listOf(
                ChoiceOption("SADAR", "Sadar"),
                ChoiceOption("SUARA", "Respons suara"),
                ChoiceOption("NYERI", "Respons nyeri"),
                ChoiceOption("TIDAK_RESPON", "Tidak respons"),
            ),
        ),
        FormField(
            "vaginalBleeding",
            "Perdarahan pervaginam",
            FieldKind.CHOICE,
            listOf(
                ChoiceOption("TIDAK", "Tidak"),
                ChoiceOption("SEDIKIT", "Sedikit"),
                ChoiceOption("BANYAK", "Banyak"),
            ),
        ),
        FormField("seizure", "Kejang", FieldKind.CHECKBOX),
        FormField("severeHeadache", "Sakit kepala hebat", FieldKind.CHECKBOX),
        FormField("visualDisturbance", "Gangguan penglihatan", FieldKind.CHECKBOX),
        FormField("laborSigns", "Tanda persalinan", FieldKind.CHECKBOX),
        FormField("babyBreathing", "Bayi bernapas (bila sudah lahir)", FieldKind.CHOICE, yesNoUnknown),
        FormField("babyCrying", "Bayi menangis (bila sudah lahir)", FieldKind.CHOICE, yesNoUnknown),
    )

    fun forCategory(category: EmergencyCategory): List<FormField> = when (category) {
        EmergencyCategory.STROKE -> stroke
        EmergencyCategory.NYERI_DADA -> chestPain
        EmergencyCategory.TRAUMA -> trauma
        EmergencyCategory.IBU_BAYI -> maternal
    }

    /**
     * Nilai awal formulir = nilai default domain (lewat codec), lalu kunci domain
     * [KEY_HOURS_SINCE_LKW] diganti kunci formulir jam dinding.
     */
    fun initialValues(category: EmergencyCategory): Map<String, String?> {
        val defaults = assessmentFromFields(category, emptyMap()).toFieldMap()
        if (category != EmergencyCategory.STROKE) return defaults
        return defaults - KEY_HOURS_SINCE_LKW +
            mapOf(KEY_LKW_TIME to null, KEY_LKW_PREVIOUS_DAY to false.toString())
    }

    /** Isian tersimpan yang bermakna untuk ditampilkan: kosong dan temuan "tidak" dilewati. */
    fun describe(category: EmergencyCategory, values: Map<String, String?>): List<Pair<String, String>> {
        val hours = values[KEY_HOURS_SINCE_LKW]?.toDoubleOrNull()
            ?.let { "Sejak terakhir terlihat normal" to "%.1f jam".format(it) }
        return listOfNotNull(hours) + forCategory(category).mapNotNull { field ->
            val value = values[field.key] ?: return@mapNotNull null
            when (field.kind) {
                FieldKind.CHECKBOX -> if (value.toBoolean()) field.label to "Ya" else null
                FieldKind.CHOICE -> field.label to (field.options.firstOrNull { it.value == value }?.label ?: value)
                else -> field.label to value
            }
        }
    }

    /** Label tampilan untuk kunci domain (dipakai daftar "Belum diisi"). */
    fun labelOf(category: EmergencyCategory, key: String): String {
        if (key == KEY_HOURS_SINCE_LKW) return "Jam terakhir terlihat normal"
        return forCategory(category).firstOrNull { it.key == key }?.label ?: key
    }
}
