package com.kukakang.siagarujuk.data.local

import androidx.room.TypeConverter
import com.kukakang.siagarujuk.domain.channel.ChannelType
import com.kukakang.siagarujuk.domain.model.AttachmentType
import com.kukakang.siagarujuk.domain.model.CaseStatus
import com.kukakang.siagarujuk.domain.model.ContactAttemptStatus
import com.kukakang.siagarujuk.domain.model.DoctorDecision
import com.kukakang.siagarujuk.domain.model.EmergencyCategory
import com.kukakang.siagarujuk.domain.model.FaskesType
import com.kukakang.siagarujuk.domain.model.LogAction
import com.kukakang.siagarujuk.domain.model.SyncState
import com.kukakang.siagarujuk.domain.model.TriageLevel
import com.kukakang.siagarujuk.domain.model.UserRole

/** Mengubah enum domain ⇄ String untuk disimpan Room. */
class Converters {
    @TypeConverter fun triageToString(v: TriageLevel): String = v.name
    @TypeConverter fun stringToTriage(v: String): TriageLevel = TriageLevel.valueOf(v)

    @TypeConverter fun categoryToString(v: EmergencyCategory): String = v.name
    @TypeConverter fun stringToCategory(v: String): EmergencyCategory = EmergencyCategory.valueOf(v)

    @TypeConverter fun caseStatusToString(v: CaseStatus): String = v.name
    @TypeConverter fun stringToCaseStatus(v: String): CaseStatus = CaseStatus.valueOf(v)

    @TypeConverter fun syncStateToString(v: SyncState): String = v.name
    @TypeConverter fun stringToSyncState(v: String): SyncState = SyncState.valueOf(v)

    @TypeConverter fun attachmentTypeToString(v: AttachmentType): String = v.name
    @TypeConverter fun stringToAttachmentType(v: String): AttachmentType = AttachmentType.valueOf(v)

    @TypeConverter fun doctorDecisionToString(v: DoctorDecision): String = v.name
    @TypeConverter fun stringToDoctorDecision(v: String): DoctorDecision = DoctorDecision.valueOf(v)

    @TypeConverter fun channelTypeToString(v: ChannelType): String = v.name
    @TypeConverter fun stringToChannelType(v: String): ChannelType = ChannelType.valueOf(v)

    @TypeConverter fun contactStatusToString(v: ContactAttemptStatus): String = v.name
    @TypeConverter fun stringToContactStatus(v: String): ContactAttemptStatus = ContactAttemptStatus.valueOf(v)

    @TypeConverter fun userRoleToString(v: UserRole): String = v.name
    @TypeConverter fun stringToUserRole(v: String): UserRole = UserRole.valueOf(v)

    @TypeConverter fun faskesTypeToString(v: FaskesType): String = v.name
    @TypeConverter fun stringToFaskesType(v: String): FaskesType = FaskesType.valueOf(v)

    @TypeConverter fun logActionToString(v: LogAction): String = v.name
    @TypeConverter fun stringToLogAction(v: String): LogAction = LogAction.valueOf(v)
}
