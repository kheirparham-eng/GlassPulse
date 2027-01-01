package com.example

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.example.scanner.AudioScanner
import com.example.ui.components.VinylDiscArt
import com.example.ui.theme.GlassPulseTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class GreetingScreenshotTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun greeting_screenshot() {
    val sampleTrack = com.example.model.AudioTrack(
      id = 1L,
      title = "Liquid Glass Reflection",
      artist = "Obsidian Resonance",
      album = "Pure Acoustic Echoes",
      durationMs = 210000L,
      uriString = "content://media/test/1",
      format = "FLAC",
      bitrateKbps = 1411,
      sampleRateHz = 96000,
      bitDepth = 24
    )

    composeTestRule.setContent {
      GlassPulseTheme {
        VinylDiscArt(
          track = sampleTrack,
          isPlaying = true
        )
      }
    }

    composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/greeting.png")
  }
}
