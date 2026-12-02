package com.example.camui

import android.graphics.BitmapFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FujiLeatherTextureDecodeTest {
    @Test
    fun bundledLeatherWebpDecodesToExpectedBitmap() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val bitmap = context.resources.openRawResource(R.drawable.fuji_leather_texture).use { stream ->
            BitmapFactory.decodeStream(stream)
        }

        assertNotNull("The bundled leather WebP must decode with BitmapFactory", bitmap)
        assertEquals(1600, bitmap!!.width)
        assertEquals(758, bitmap.height)
    }
}
