package com.dalmia.anicca.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class SittingPlanTest {
    @Test
    fun `by default the plan is Anapana 10, Vipassana 45, Metta 10`() {
        val plan = SittingPlan(startWithAnapana = true)

        val sections = plan.sections

        assertThat(sections)
            .containsExactly(
                PlanSection(Section.ANAPANA, 600),
                PlanSection(Section.VIPASSANA, 2_700),
                PlanSection(Section.METTA, 600),
            ).inOrder()
    }

    @Test
    fun `without Anapana the plan drops Anapana and keeps the other minutes`() {
        val plan = SittingPlan(startWithAnapana = false)

        val sections = plan.sections

        assertThat(sections)
            .containsExactly(
                PlanSection(Section.VIPASSANA, 2_700),
                PlanSection(Section.METTA, 600),
            ).inOrder()
        assertThat(plan.totalSeconds).isEqualTo(3_300)
    }

    @Test
    fun `each part runs for its chosen minutes`() {
        val plan = SittingPlan(startWithAnapana = true, minutes = PartMinutes(anapana = 5, vipassana = 60, metta = 15))

        val sections = plan.sections

        assertThat(sections)
            .containsExactly(
                PlanSection(Section.ANAPANA, 300),
                PlanSection(Section.VIPASSANA, 3_600),
                PlanSection(Section.METTA, 900),
            ).inOrder()
        assertThat(plan.totalSeconds).isEqualTo(4_800)
    }

    @Test
    fun `with sets one part and leaves the others`() {
        val minutes = PartMinutes().with(Section.VIPASSANA, 90)

        assertThat(minutes).isEqualTo(PartMinutes(anapana = 10, vipassana = 90, metta = 10))
        assertThat(minutes[Section.VIPASSANA]).isEqualTo(90)
    }

    @Test
    fun `with keeps minutes between 5 and 180`() {
        val minutes = PartMinutes()

        assertThat(minutes.with(Section.ANAPANA, 0).anapana).isEqualTo(5)
        assertThat(minutes.with(Section.METTA, 185).metta).isEqualTo(180)
        assertThat(minutes.with(Section.VIPASSANA, 5).vipassana).isEqualTo(5)
        assertThat(minutes.with(Section.VIPASSANA, 180).vipassana).isEqualTo(180)
    }
}
