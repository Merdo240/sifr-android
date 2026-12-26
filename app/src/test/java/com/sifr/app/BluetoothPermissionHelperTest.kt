package com.sifr.app

import android.Manifest
import com.sifr.app.bluetooth.connection.BluetoothPermissionHelper
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class BluetoothPermissionHelperTest {

    @Test
    @Config(sdk = [34])
    fun `android 12 plus requests only BLUETOOTH_CONNECT and BLUETOOTH_SCAN`() {
        val perms = BluetoothPermissionHelper.requiredPermissions().toSet()
        assertTrue(perms.contains(Manifest.permission.BLUETOOTH_CONNECT))
        assertTrue(perms.contains(Manifest.permission.BLUETOOTH_SCAN))
        assertTrue(!perms.contains(Manifest.permission.ACCESS_FINE_LOCATION))
    }

    @Test
    @Config(sdk = [30])
    fun `android 11 and below requests legacy bluetooth and fine location`() {
        val perms = BluetoothPermissionHelper.requiredPermissions().toSet()
        assertTrue(perms.contains(Manifest.permission.BLUETOOTH))
        assertTrue(perms.contains(Manifest.permission.BLUETOOTH_ADMIN))
        assertTrue(perms.contains(Manifest.permission.ACCESS_FINE_LOCATION))
    }
}
