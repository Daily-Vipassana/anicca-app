package com.dalmia.anicca.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ProfilePhotoTest {
    @Test
    fun `a google photo is asked for at the size we show it`() {
        assertThat(sizedProfilePhoto("https://lh3.googleusercontent.com/a/abc=s96-c", 288))
            .isEqualTo("https://lh3.googleusercontent.com/a/abc=s288-c")
    }

    @Test
    fun `a google photo without the crop flag still gets resized`() {
        assertThat(sizedProfilePhoto("https://lh3.googleusercontent.com/a/abc=s96", 96))
            .isEqualTo("https://lh3.googleusercontent.com/a/abc=s96-c")
    }

    @Test
    fun `any other photo address is left alone`() {
        assertThat(sizedProfilePhoto("https://example.com/me.jpg", 288)).isEqualTo("https://example.com/me.jpg")
    }

    @Test
    fun `no photo stays no photo`() {
        assertThat(sizedProfilePhoto(null, 96)).isNull()
        assertThat(sizedProfilePhoto("  ", 96)).isNull()
    }
}
