package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("GlassPulse Audio", appName)
  }

  @Test
  fun `test audio track formatting and badges`() {
    val track = com.example.model.AudioTrack(
      id = 1L,
      title = "Test Track",
      artist = "Test Artist",
      album = "Test Album",
      durationMs = 185000L,
      uriString = "sample://test",
      format = "FLAC",
      bitrateKbps = 1411,
      sampleRateHz = 96000,
      bitDepth = 24
    )

    assertEquals("03:05", track.durationFormatted)
    assertEquals(true, track.isHiRes)
    assertEquals("FLAC 24-BIT", track.formatBadgeText)
  }
}
