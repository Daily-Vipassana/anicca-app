package com.dalmia.anicca.ui.share

import platform.Photos.PHAuthorizationStatusAuthorized
import platform.Photos.PHAuthorizationStatusDenied
import platform.Photos.PHAuthorizationStatusLimited
import platform.Photos.PHAuthorizationStatusNotDetermined
import platform.Photos.PHAuthorizationStatusRestricted
import kotlin.test.Test
import kotlin.test.assertEquals

class PhotosStepTest {
    @Test
    fun `allowed fully or for some photos saves`() {
        assertEquals(PhotosStep.SAVE, photosStep(PHAuthorizationStatusAuthorized))
        assertEquals(PhotosStep.SAVE, photosStep(PHAuthorizationStatusLimited))
    }

    @Test
    fun `never asked asks first`() {
        assertEquals(PhotosStep.ASK, photosStep(PHAuthorizationStatusNotDetermined))
    }

    @Test
    fun `refused earlier or blocked on this iPhone offers Settings`() {
        assertEquals(PhotosStep.OFFER_SETTINGS, photosStep(PHAuthorizationStatusDenied))
        assertEquals(PhotosStep.OFFER_SETTINGS, photosStep(PHAuthorizationStatusRestricted))
    }
}
