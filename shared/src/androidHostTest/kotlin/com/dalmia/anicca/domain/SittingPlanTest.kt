package com.dalmia.anicca.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class SittingPlanTest {
    @Test
    fun `with Anapana the plan is Anapana 10, Vipassana 45, Metta 10`() {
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
    fun `without Anapana the plan is Vipassana 55, Metta 10`() {
        val plan = SittingPlan(startWithAnapana = false)

        val sections = plan.sections

        assertThat(sections)
            .containsExactly(
                PlanSection(Section.VIPASSANA, 3_300),
                PlanSection(Section.METTA, 600),
            ).inOrder()
    }

    @Test
    fun `both plans last 1 hour 5 minutes`() {
        assertThat(SittingPlan(startWithAnapana = true).totalSeconds).isEqualTo(3_900)
        assertThat(SittingPlan(startWithAnapana = false).totalSeconds).isEqualTo(3_900)
    }
}
