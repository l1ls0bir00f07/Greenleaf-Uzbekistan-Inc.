package com.example

import com.example.util.ImageStorageHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CloudImageAndOnlineCatalogTest {

    @Test
    fun sanitizeCloudImageUrl_allowsOnlyHttpAndHttps() {
        assertEquals(
            "https://greenleaf-uzbekistan-inc.onrender.com/uploads/img_123.jpg",
            ImageStorageHelper.sanitizeCloudImageUrl("  https://greenleaf-uzbekistan-inc.onrender.com/uploads/img_123.jpg  ")
        )
        assertEquals(
            "http://example.com/photo.png",
            ImageStorageHelper.sanitizeCloudImageUrl("http://example.com/photo.png")
        )
    }

    @Test
    fun sanitizeCloudImageUrl_rejectsLocalDeviceAndUnsafeSchemes() {
        assertNull(ImageStorageHelper.sanitizeCloudImageUrl("file:///data/user/0/com.example/files/prod_1.jpg"))
        assertNull(ImageStorageHelper.sanitizeCloudImageUrl("content://media/picker/0/123"))
        assertNull(ImageStorageHelper.sanitizeCloudImageUrl("javascript:alert(1)"))
        assertNull(ImageStorageHelper.sanitizeCloudImageUrl("data:image/png;base64,abc"))
        assertNull(ImageStorageHelper.sanitizeCloudImageUrl("   "))
        assertNull(ImageStorageHelper.sanitizeCloudImageUrl(null))
        assertNull(ImageStorageHelper.sanitizeCloudImageUrl("https://example.com/" + "a".repeat(600)))
    }
}
