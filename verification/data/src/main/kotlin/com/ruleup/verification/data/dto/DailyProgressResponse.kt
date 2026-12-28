package com.ruleup.verification.data.dto

import com.ruleup.verification.domain.entity.DailyGoalType
import com.ruleup.verification.domain.entity.DailyMetric
import com.ruleup.verification.domain.entity.DailyProgress
import com.ruleup.verification.domain.entity.DailyUnit
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** 오늘 하루 진행률 응답(진행률 목록 · 오늘 인증 결과 공용). */
@Serializable
data class DailyProgressResponse(
    @SerialName("metric")
    val metric: String? = null,
    @SerialName("unit")
    val unit: String? = null,
    @SerialName("goalType")
    val goalType: String? = null,
    @SerialName("current")
    val current: Int? = null,
    @SerialName("target")
    val target: Int? = null,
    @SerialName("rate")
    val rate: Int? = null,
    @SerialName("measuredAt")
    val measuredAt: String? = null,
)

/** 단위나 목표를 읽을 수 없으면 잘못된 분모를 그리지 않도록 비운다. */
internal fun DailyProgressResponse.toDomain(): DailyProgress? {
    val resolvedUnit = DailyUnit.fromValue(unit) ?: return null
    val resolvedTarget = target?.takeIf { it > 0 } ?: return null
    val resolvedCurrent = (current ?: 0).coerceAtLeast(0)
    val resolvedRate = (rate ?: ((resolvedCurrent.toLong() * 100 / resolvedTarget).toInt())).coerceIn(0, 100)
    return DailyProgress(
        metric = DailyMetric.fromValue(metric),
        unit = resolvedUnit,
        goalType = DailyGoalType.fromValue(goalType),
        current = resolvedCurrent,
        target = resolvedTarget,
        rate = resolvedRate,
        measuredAt = measuredAt?.takeIf { it.isNotBlank() },
    )
}
