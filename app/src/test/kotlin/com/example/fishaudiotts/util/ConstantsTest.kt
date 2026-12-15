package com.example.fishaudiotts.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConstantsTest {

    @Test
    fun retiredFreeModelMigratesToS3ProFree() {
        assertEquals("s3-pro-free", Constants.resolveModel("s2.1-pro-free"))
    }

    @Test
    fun retiredS1MigratesToS3Pro() {
        assertEquals("s3-pro", Constants.resolveModel("s1"))
    }

    @Test
    fun currentModelsAreKept() {
        assertEquals("s3-pro", Constants.resolveModel("s3-pro"))
        assertEquals("s3-pro-free", Constants.resolveModel("s3-pro-free"))
        assertEquals("drama-3", Constants.resolveModel("drama-3"))
        assertEquals("s2.1-pro", Constants.resolveModel("s2.1-pro"))
    }

    @Test
    fun missingModelUsesDefault() {
        assertEquals("s3-pro-free", Constants.resolveModel(null))
        assertEquals("s3-pro-free", Constants.resolveModel(""))
    }

    @Test
    fun lowLatencyIsNotAvailableOnS3ProFree() {
        assertEquals("balanced", Constants.resolveLatency("s3-pro-free", "low"))
        assertEquals("low", Constants.resolveLatency("s3-pro", "low"))
        assertEquals("low", Constants.resolveLatency("s2.1-pro", "low"))
    }

    @Test
    fun latencyDefaultsToBalanced() {
        assertEquals("balanced", Constants.resolveLatency("s3-pro", null))
        assertEquals("balanced", Constants.resolveLatency("s3-pro-free", ""))
        assertEquals("normal", Constants.resolveLatency("s3-pro", "normal"))
    }

    @Test
    fun s3FamilyDetection() {
        assertTrue(Constants.isS3Model("s3-pro"))
        assertTrue(Constants.isS3Model("s3-pro-free"))
        assertFalse(Constants.isS3Model("drama-3"))
        assertFalse(Constants.isS3Model("s2.1-pro"))
        assertFalse(Constants.isS3Model(null))
    }
}
