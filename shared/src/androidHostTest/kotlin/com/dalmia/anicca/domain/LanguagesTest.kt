package com.dalmia.anicca.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class LanguagesTest {
    private fun names(list: List<Language>) = list.map { it.englishName }

    @Test
    fun `there are 33 languages, sorted by English name`() {
        assertThat(Languages.all).hasSize(33)
        assertThat(names(Languages.all)).isInOrder()
        assertThat(Languages.all.map { it.code }.toSet()).hasSize(33)
    }

    @Test
    fun `the default is the first phone language the app has`() {
        assertThat(Languages.defaultFor(listOf("sv", "ta", "hi"))).isEqualTo("ta")
    }

    @Test
    fun `the default is English when the app has none of the phone's languages`() {
        assertThat(Languages.defaultFor(listOf("sv", "fi"))).isEqualTo("en")
        assertThat(Languages.defaultFor(emptyList())).isEqualTo("en")
    }

    @Test
    fun `the chosen language comes first, then the rest by English name`() {
        val list = Languages.ordered(first = "hi")

        assertThat(list.first().code).isEqualTo("hi")
        assertThat(names(list.drop(1))).isInOrder()
        assertThat(list).hasSize(33)
    }

    @Test
    fun `search matches the start of the English name, ignoring case`() {
        assertThat(names(Languages.search(Languages.all, "HIN"))).containsExactly("Hindi")
    }

    @Test
    fun `search matches the start of the language's own name`() {
        assertThat(names(Languages.search(Languages.all, "தமி"))).containsExactly("Tamil")
    }

    @Test
    fun `search does not match the middle of a name`() {
        assertThat(Languages.search(Languages.all, "ndi")).isEmpty()
    }

    @Test
    fun `an empty search keeps every language in the same order`() {
        val list = Languages.ordered(first = "hi")

        assertThat(Languages.search(list, " ")).isEqualTo(list)
    }

    @Test
    fun `a saved language not yet applied is applied`() {
        assertThat(Languages.toApply(saved = "hi", applied = "")).isEqualTo("hi")
        assertThat(Languages.toApply(saved = "hi", applied = "en")).isEqualTo("hi")
    }

    @Test
    fun `nothing changes when no language is saved or it is already applied`() {
        assertThat(Languages.toApply(saved = null, applied = "hi")).isNull()
        assertThat(Languages.toApply(saved = "hi", applied = "hi")).isNull()
    }
}
