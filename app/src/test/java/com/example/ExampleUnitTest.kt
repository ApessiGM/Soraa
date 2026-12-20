package com.example

import com.example.data.model.Track
import com.example.data.remote.AudiusTrackDto
import com.example.data.remote.CatalogTrackMatcher
import org.junit.Assert.*
import org.junit.Test

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun spotifyImportRejectsUnrelatedCatalogResults() {
    val candidate = Track(title = "Different song", artist = "Different artist")

    assertNull(CatalogTrackMatcher.score("Wanted song", "Wanted artist", candidate))
  }

  @Test
  fun spotifyImportMatchesTitleAndArtistRegardlessOfCase() {
    val candidate = Track(title = "Midnight City (Remastered)", artist = "M83")

    assertNotNull(CatalogTrackMatcher.score("Midnight City", "m83", candidate))
  }

  @Test
  fun catalogTrackUsesTheProviderThatReturnedIt() {
    val track = AudiusTrackDto(id = "track-id", title = "Song")
      .toTrack("https://discoveryprovider.audius.co/")

    assertEquals(
      "https://discoveryprovider.audius.co/v1/tracks/track-id/stream?app_name=Sonora",
      track?.streamUrl,
    )
  }
}
