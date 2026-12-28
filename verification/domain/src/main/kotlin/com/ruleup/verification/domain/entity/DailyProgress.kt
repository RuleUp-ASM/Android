package com.ruleup.verification.domain.entity

import java.util.Locale

/** 오늘 하루 측정 항목. */
enum class DailyMetric {
    STEPS,
    DISTANCE,
    USAGE_TIME,
    STAY_TIME,
    ;

    companion object {
        fun fromValue(value: String?): DailyMetric? = entries.find { it.name == value }
    }
}

/** 오늘 하루 진행 단위. 거리는 미터로 내려온다. */
enum class DailyUnit {
    STEP,
    METER,
    MINUTE,
    ;

    companion object {
        fun fromValue(value: String?): DailyUnit? = entries.find { it.name == value }
    }
}

/** 목표 달성 방향. */
enum class DailyGoalType {
    AT_LEAST,
    AT_MOST,
    ;

    companion object {
        fun fromValue(value: String?): DailyGoalType = entries.find { it.name == value } ?: AT_LEAST
    }
}

/** 홈 우측 2-톤 표기 조각(「5,000」 + 「/10,000보」). */
data class DailyFractionLabel(
    val currentText: String,
    val targetWithUnitText: String,
)

/** 오늘 하루 진행률. 홈 목록과 챌린지 상세 오늘 인증 카드가 공유한다. */
data class DailyProgress(
    val metric: DailyMetric?,
    val unit: DailyUnit,
    val goalType: DailyGoalType,
    val current: Int,
    val target: Int,
    val rate: Int,
    val measuredAt: String? = null,
) {
    /** 0.0..1.0 진행 막대 비율. */
    val ratio: Double
        get() = rate.coerceIn(0, 100) / 100.0

    /** 홈 루틴 행 우측 표기(「5,000」 + 「/10,000보」, 「3」 + 「/20분」, 「1.25」 + 「/3km」). */
    fun homeLabel(): DailyFractionLabel =
        when (unit) {
            DailyUnit.STEP ->
                DailyFractionLabel(
                    currentText = current.withComma(),
                    targetWithUnitText = "/${target.withComma()}보",
                )
            DailyUnit.MINUTE ->
                DailyFractionLabel(
                    currentText = current.withComma(),
                    targetWithUnitText = "/${target.withComma()}분",
                )
            DailyUnit.METER ->
                DailyFractionLabel(
                    currentText = formatKm(current),
                    targetWithUnitText = "/${formatKm(target)}km",
                )
        }

    /** 챌린지 상세 「오늘 내 인증」 한 줄(「걸음 3,120 / 목표 6,000」, 「사용 38분 / 상한 60분」). */
    fun detailLabel(): String {
        val goalWord = if (goalType == DailyGoalType.AT_MOST) "상한" else "목표"
        return when (metric) {
            DailyMetric.STEPS -> "걸음 ${current.withComma()} / $goalWord ${target.withComma()}"
            DailyMetric.DISTANCE -> "이동 ${formatKm(current)}km / $goalWord ${formatKm(target)}km"
            DailyMetric.USAGE_TIME -> "사용 ${current.withComma()}분 / $goalWord ${target.withComma()}분"
            DailyMetric.STAY_TIME -> "체류 ${current.withComma()}분 / $goalWord ${target.withComma()}분"
            null ->
                when (unit) {
                    DailyUnit.STEP -> "걸음 ${current.withComma()} / $goalWord ${target.withComma()}"
                    DailyUnit.METER -> "이동 ${formatKm(current)}km / $goalWord ${formatKm(target)}km"
                    DailyUnit.MINUTE -> "${current.withComma()}분 / $goalWord ${target.withComma()}분"
                }
        }
    }
}

private fun Int.withComma(): String = String.format(Locale.US, "%,d", coerceAtLeast(0))

/** 미터 정수를 km 표기로 바꾼다. 소수 둘째 자리 내림으로 목표 도달 전 반올림 역전을 막는다. */
private fun formatKm(meters: Int): String {
    val hundredths = meters.coerceAtLeast(0) / 10
    val whole = (hundredths / 100).withComma()
    return when (val frac = hundredths % 100) {
        0 -> whole
        else -> if (frac % 10 == 0) "$whole.${frac / 10}" else "$whole.${frac.toString().padStart(2, '0')}"
    }
}
