package com.ruleup.home.presentation

import com.ruleup.challenge.domain.entity.ChallengeMode
import com.ruleup.challenge.domain.entity.ChallengePeriod
import com.ruleup.challenge.domain.entity.ChallengeStatus
import com.ruleup.challenge.domain.entity.MemberRole
import com.ruleup.challenge.domain.entity.MyChallenge
import com.ruleup.challenge.domain.entity.MyChallengeSummary
import com.ruleup.challenge.domain.entity.OwnerType
import com.ruleup.domain.entity.category.Category
import com.ruleup.verification.domain.entity.ChallengeProgress
import com.ruleup.verification.domain.entity.DailyGoalType
import com.ruleup.verification.domain.entity.DailyMetric
import com.ruleup.verification.domain.entity.DailyProgress
import com.ruleup.verification.domain.entity.DailyUnit
import com.ruleup.verification.domain.entity.ProgressSnapshot
import com.ruleup.verification.domain.entity.TodayStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 홈 카드 병합. */
class HomeChallengeMergeTest {
    @Test
    fun `서버 목록이 비어도 진행률에 있는 챌린지는 남는다`() {
        // 목록 조회만 실패한 경우다.
        val merged = mergeHomeChallenges(myChallenges = null, snapshot(progress("ch1")), emptyList())

        assertEquals(listOf("ch1"), merged.map { it.challengeId })
    }

    @Test
    fun `진행률이 없어도 서버 목록의 챌린지는 남는다`() {
        val merged = mergeHomeChallenges(listOf(myChallenge("ch1")), progress = null, locals = emptyList())

        assertEquals(listOf("ch1"), merged.map { it.challengeId })
    }

    @Test
    fun `목록 조회가 실패하면 방금 만든 챌린지를 로컬 기록으로 메운다`() {
        val merged = mergeHomeChallenges(myChallenges = null, progress = null, locals = listOf(local("ch1")))

        assertEquals(listOf("ch1"), merged.map { it.challengeId })
    }

    @Test
    fun `서버가 아는 챌린지는 로컬 기록으로 중복되지 않는다`() {
        val merged =
            mergeHomeChallenges(
                myChallenges = listOf(myChallenge("ch1")),
                progress = snapshot(progress("ch1")),
                locals = listOf(local("ch1")),
            )

        assertEquals(listOf("ch1"), merged.map { it.challengeId })
    }

    @Test
    fun `서버 목록을 받았으면 거기 없는 로컬 기록은 그리지 않는다`() {
        // 로컬에만 남은 건 나간 방이다. 그리면 앱을 다시 켤 때까지 홈에 남는다.
        val merged =
            mergeHomeChallenges(
                myChallenges = listOf(myChallenge("server")),
                progress = null,
                locals = listOf(local("left")),
            )

        assertEquals(listOf("server"), merged.map { it.challengeId })
    }

    @Test
    fun `서버 목록이 비어 있어도 조회에 성공했으면 로컬 기록을 그리지 않는다`() {
        val merged = mergeHomeChallenges(myChallenges = emptyList(), progress = null, locals = listOf(local("left")))

        assertTrue(merged.isEmpty())
    }

    @Test
    fun `목록 조회가 실패하면 방금 만든 챌린지가 진행률 카드보다 앞에 온다`() {
        // 만든 직후 그것부터 보이는 게 사용자의 기대다.
        val merged =
            mergeHomeChallenges(
                myChallenges = null,
                progress = snapshot(progress("ongoing")),
                locals = listOf(local("just-made")),
            )

        assertEquals(listOf("just-made", "ongoing"), merged.map { it.challengeId })
    }

    @Test
    fun `진행률에만 있는 끝난 챌린지는 진행 중 카드로 붙이지 않는다`() {
        val done = progress("done").copy(status = ChallengeStatus.COMPLETED.value)

        val merged = mergeHomeChallenges(emptyList(), snapshot(done, progress("ongoing")), emptyList())

        assertEquals(listOf("ongoing"), merged.map { it.challengeId })
    }

    @Test
    fun `진행률은 0에서 1 사이로 갇힌다`() {
        // 서버가 100 을 넘겨 보내도 진행바가 넘치지 않아야 한다.
        val merged = mergeHomeChallenges(emptyList(), snapshot(progress("ch1", progressRate = 140.0)), emptyList())

        assertEquals(1f, merged.single().progress)
    }

    @Test
    fun `아직 하루도 성공하지 못했으면 며칠째라고 세지 않는다`() {
        val merged = mergeHomeChallenges(emptyList(), snapshot(progress("ch1", successDays = 0)), emptyList())

        assertTrue(merged.single().subtitle.startsWith("진행중"))
    }

    @Test
    fun `진행률이 모르는 참여 형태를 보내면 지어내지 않는다`() {
        val merged = mergeHomeChallenges(emptyList(), snapshot(progress("ch1", participationType = "COUPLE")), emptyList())

        val subtitle = merged.single().subtitle
        assertTrue(!subtitle.contains("솔로") && !subtitle.contains("함께"), subtitle)
    }

    @Test
    fun `진행 중인 챌린지만 오늘 하루 진행 수치를 홈 카드로 옮긴다`() {
        val daily = DailyProgress(DailyMetric.STEPS, DailyUnit.STEP, DailyGoalType.AT_LEAST, 5000, 10000, 50)
        val active = myChallenge("active")
        val upcoming = myChallenge("upcoming").copy(status = ChallengeStatus.UPCOMING)

        val merged =
            mergeHomeChallenges(
                myChallenges = listOf(active, upcoming),
                progress = snapshot(progress("active", dailyProgress = daily), progress("upcoming", dailyProgress = daily)),
                locals = emptyList(),
            )

        assertEquals(daily, merged.first { it.challengeId == "active" }.dailyProgress)
        assertNull(merged.first { it.challengeId == "upcoming" }.dailyProgress)
    }

    private fun myChallenge(id: String) =
        MyChallenge(
            challengeId = id,
            title = "아침 6시 기상",
            description = null,
            imageUrl = null,
            category = Category.entries.first(),
            mode = ChallengeMode.SOLO,
            status = ChallengeStatus.ACTIVE,
            visibility = null,
            participantCount = 1,
            capacity = 1,
            minTier = null,
            weeklyCount = 7,
            period = ChallengePeriod(start = "2026-09-01", end = "2026-10-01"),
            myRole = MemberRole.OWNER,
            ownerType = OwnerType.USER,
            leftType = null,
            leftAt = null,
            successRate = null,
        )

    private fun local(id: String) =
        MyChallengeSummary(
            challengeId = id,
            title = "방금 만든 챌린지",
            category = Category.entries.first(),
            mode = ChallengeMode.SOLO,
            durationDays = 30,
        )

    private fun progress(
        id: String,
        progressRate: Double = 40.0,
        successDays: Int = 4,
        participationType: String? = ChallengeMode.SOLO.value,
        dailyProgress: DailyProgress? = null,
    ) = ChallengeProgress(
        challengeId = id,
        title = "아침 6시 기상",
        category = Category.entries.first(),
        participationType = participationType,
        status = ChallengeStatus.ACTIVE.value,
        progressRate = progressRate,
        successDays = successDays,
        targetDays = 20,
        remainingDays = 16,
        todayTarget = true,
        todayStatus = TodayStatus.IN_PROGRESS,
        lastSyncedAt = null,
        dailyProgress = dailyProgress,
    )

    private fun snapshot(vararg items: ChallengeProgress) = ProgressSnapshot(asOf = "2026-09-01T00:00:00Z", challenges = items.toList())
}
