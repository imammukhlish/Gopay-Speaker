package com.gopaysoundbox.app

import com.gopaysoundbox.app.service.DeviceBrand
import com.gopaysoundbox.app.service.DeviceOptimizationHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceOptimizationHelperTest {

    @Test
    fun `detects major phone brands accurately`() {
        assertEquals(DeviceBrand.XIAOMI, DeviceOptimizationHelper.detectBrand("Xiaomi", "Redmi"))
        assertEquals(DeviceBrand.XIAOMI, DeviceOptimizationHelper.detectBrand("Xiaomi", "POCO"))
        assertEquals(DeviceBrand.SAMSUNG, DeviceOptimizationHelper.detectBrand("samsung", "samsung"))
        assertEquals(DeviceBrand.OPPO_REALME_ONEPLUS, DeviceOptimizationHelper.detectBrand("OPPO", "OPPO"))
        assertEquals(DeviceBrand.OPPO_REALME_ONEPLUS, DeviceOptimizationHelper.detectBrand("realme", "realme"))
        assertEquals(DeviceBrand.OPPO_REALME_ONEPLUS, DeviceOptimizationHelper.detectBrand("OnePlus", "OnePlus"))
        assertEquals(DeviceBrand.VIVO, DeviceOptimizationHelper.detectBrand("vivo", "vivo"))
        assertEquals(DeviceBrand.VIVO, DeviceOptimizationHelper.detectBrand("vivo", "iQOO"))
        assertEquals(DeviceBrand.TRANSSION, DeviceOptimizationHelper.detectBrand("INFINIX", "Infinix"))
        assertEquals(DeviceBrand.TRANSSION, DeviceOptimizationHelper.detectBrand("TECNO", "TECNO"))
        assertEquals(DeviceBrand.TRANSSION, DeviceOptimizationHelper.detectBrand("itel", "itel"))
        assertEquals(DeviceBrand.HUAWEI_HONOR, DeviceOptimizationHelper.detectBrand("HUAWEI", "HUAWEI"))
        assertEquals(DeviceBrand.HUAWEI_HONOR, DeviceOptimizationHelper.detectBrand("HONOR", "HONOR"))
        assertEquals(DeviceBrand.ASUS, DeviceOptimizationHelper.detectBrand("asus", "asus"))
        assertEquals(DeviceBrand.GENERIC, DeviceOptimizationHelper.detectBrand("Google", "google"))
    }

    @Test
    fun `returns tailored guidance per detected brand`() {
        val samsung = DeviceOptimizationHelper.getGuideInfo("samsung", "samsung")
        assertTrue(samsung.sectionTitle.contains("Samsung"))
        assertTrue(samsung.actionSubtitle.contains("Unrestricted"))

        val oppo = DeviceOptimizationHelper.getGuideInfo("OPPO", "OPPO")
        assertTrue(oppo.sectionTitle.contains("OPPO"))

        val generic = DeviceOptimizationHelper.getGuideInfo("Google", "Pixel")
        assertEquals(DeviceBrand.GENERIC, generic.brand)
        assertTrue(generic.sectionTitle.contains("Android"))
    }
}
