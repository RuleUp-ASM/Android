package com.ruleup.verification.domain.entity

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** 오늘 인증 카드의 진행 막대가 읽는 비율. */
class TodayResultProgressTest {
    @Test
    fun `값과 목표가 있는 근거는 그 비율로 막대를 채운다`() {
        assertEquals(0.52, today("걸음 3,120 / 목표 6,000").evidenceProgress)
        assertEquals(0.7, today("체류 42분 / 목표 60분").evidenceProgress)
    }

    @Test
    fun `목표를 넘겨도 막대는 가득 찬 데서 멈춘다`() {
        assertEquals(1.0, today("걸음 8,000 / 목표 6,000").evidenceProgress)
    }

    @Test
    fun `목표가 없거나 0 인 근거에는 막대를 그리지 않는다`() {
        // 막대가 0% 로 보이면 하나도 안 한 것처럼 읽힌다.
        assertNull(today("첫 잠금 해제 06:12").evidenceProgress)
        assertNull(today("걸음 3,120 / 목표 0").evidenceProgress)
        assertNull(today(null).evidenceProgress)
    }

    @Test
    fun `구조화된 dailyProgress 가 있으면 근거 문구가 없어도 그 비율로 막대를 채운다`() {
        val daily =
            DailyProgress(
                metric = DailyMetric.STEPS,
                unit = DailyUnit.STEP,
                goalType = DailyGoalType.AT_LEAST,
                current = 5000,
                target = 10000,
                rate = 50,
            )

        assertEquals(0.5, today(evidence = null, dailyProgress = daily).evidenceProgress)
    }

    @Test
    fun `홈과 상세 라벨은 단위와 목표 방향에 맞게 포맷된다`() {
        val steps = DailyProgress(DailyMetric.STEPS, DailyUnit.STEP, DailyGoalType.AT_LEAST, 5000, 10000, 50)
        val reading = DailyProgress(DailyMetric.USAGE_TIME, DailyUnit.MINUTE, DailyGoalType.AT_LEAST, 3, 20, 15)
        val limit = DailyProgress(DailyMetric.USAGE_TIME, DailyUnit.MINUTE, DailyGoalType.AT_MOST, 38, 60, 63)
        val distance = DailyProgress(DailyMetric.DISTANCE, DailyUnit.METER, DailyGoalType.AT_LEAST, 1250, 3000, 41)
        val nearGoalDistance = DailyProgress(DailyMetric.DISTANCE, DailyUnit.METER, DailyGoalType.AT_LEAST, 2999, 3000, 99)

        assertEquals(DailyFractionLabel("5,000", "/10,000보"), steps.homeLabel())
        assertEquals("걸음 5,000 / 목표 10,000", steps.detailLabel())
        assertEquals(DailyFractionLabel("3", "/20분"), reading.homeLabel())
        assertEquals("사용 3분 / 목표 20분", reading.detailLabel())
        assertEquals("사용 38분 / 상한 60분", limit.detailLabel())
        assertEquals(DailyFractionLabel("1.25", "/3km"), distance.homeLabel())
        assertEquals("이동 1.25km / 목표 3km", distance.detailLabel())
        assertEquals(DailyFractionLabel("2.99", "/3km"), nearGoalDistance.homeLabel())
    }

    private fun today(
        evidence: String?,
        dailyProgress: DailyProgress? = null,
    ) = TodayResult(
        date = "2026-10-06",
        verificationId = null,
        status = TodayResultStatus.IN_PROGRESS,
        window = null,
        confirmedAt = null,
        failureReason = null,
        streak = null,
        unacknowledged = null,
        appeal = null,
        evidenceSummary = evidence,
        dailyProgress = dailyProgress,
    )
}
