package com.ruleup.verification.data.dto

import com.ruleup.verification.domain.entity.AppealChance
import com.ruleup.verification.domain.entity.FailureReason
import com.ruleup.verification.domain.entity.PendingReason
import com.ruleup.verification.domain.entity.TodayResult
import com.ruleup.verification.domain.entity.TodayResultStatus
import com.ruleup.verification.domain.entity.UnacknowledgedResult
import com.ruleup.verification.domain.entity.VerificationStreak
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// 오늘 인증 결과 (GET /challenges/{id}/verifications/today)

@Serializable
data class StreakResponse(
    @SerialName("before")
    val before: Int? = null,
    @SerialName("after")
    val after: Int? = null,
)

@Serializable
data class UnacknowledgedResultResponse(
    @SerialName("verificationId")
    val verificationId: String? = null,
    @SerialName("result")
    val result: String? = null,
)

@Serializable
data class AppealChanceResponse(
    // 귀속일+2일 00:00 KST
    @SerialName("eligibleUntil")
    val eligibleUntil: String? = null,
    @SerialName("eligible")
    val eligible: Boolean? = null,
)

@Serializable
data class TodayResultResponse(
    @SerialName("date")
    val date: String? = null,
    // 이의 접수 대상 인증 건 ID.
    @SerialName("verificationId")
    val verificationId: String? = null,
    @SerialName("status")
    val status: String? = null,
    @SerialName("window")
    val window: String? = null,
    @SerialName("confirmedAt")
    val confirmedAt: String? = null,
    @SerialName("failureReason")
    val failureReason: String? = null,
    @SerialName("streak")
    val streak: StreakResponse? = null,
    @SerialName("unacknowledgedResult")
    val unacknowledgedResult: UnacknowledgedResultResponse? = null,
    // FAILED·FAIL_EXPECTED 에서 내려온다
    @SerialName("appeal")
    val appeal: AppealChanceResponse? = null,
    // 판정 불가 사유 PERMISSION_MISSING / NO_SIGNAL
    @SerialName("pendingReason")
    val pendingReason: String? = null,
    @SerialName("evidenceSummary")
    val evidenceSummary: String? = null,
    @SerialName("dailyProgress")
    val dailyProgress: DailyProgressResponse? = null,
)

internal fun TodayResultResponse.toDomain(): TodayResult =
    TodayResult(
        date = date.orEmpty(),
        verificationId = verificationId ?: unacknowledgedResult?.verificationId,
        // 미인식 상태는 null
        status = TodayResultStatus.fromValue(status),
        window = window,
        confirmedAt = confirmedAt,
        failureReason = FailureReason.fromValue(failureReason),
        streak =
            streak?.let {
                VerificationStreak(before = it.before ?: 0, after = it.after ?: 0)
            },
        // verificationId 가 없으면 ack 를 부를 수 없어 모달을 띄울 의미가 없다.
        unacknowledged =
            unacknowledgedResult?.verificationId?.let {
                UnacknowledgedResult(verificationId = it, result = unacknowledgedResult.result.orEmpty())
            },
        appeal =
            appeal?.let {
                AppealChance(
                    eligibleUntil = it.eligibleUntil,
                    // 한도가 없어졌으므로 eligible 이 없으면 기한만 남은 조건이다
                    eligible = it.eligible ?: true,
                )
            },
        pendingReason = PendingReason.fromValue(pendingReason),
        evidenceSummary = evidenceSummary?.takeIf { it.isNotBlank() },
        dailyProgress = dailyProgress?.toDomain(),
    )

// 판정 결과 확인 (POST /verifications/{verificationId}/ack)

/** 멱등 응답 */
@Serializable
data class AcknowledgeResponse(
    @SerialName("acknowledged")
    val acknowledged: Boolean? = null,
)
