package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.LocalLibraryRepository
import com.example.data.model.Track
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
  }

  @Test
  fun `playlists and likes are stored locally`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    context.deleteDatabase("sonora_library.db")
    val library = LocalLibraryRepository(context)
    val track = Track(
      trackId = "track-1",
      title = "Local track",
      artist = "Local artist",
      streamUrl = "https://example.com/track.mp3",
    )
    val playlistId = library.createPlaylist("My playlist").getOrThrow()

    assertTrue(library.addTrackToPlaylist(playlistId, track).isSuccess)
    assertTrue(library.addTrackToPlaylist(playlistId, track).isSuccess)
    assertEquals(1L, library.observePlaylists("local-user").first().single().trackCount)
    assertEquals("Local track", library.observePlaylistTracks("local-user", playlistId).first().single().title)
    assertEquals(true, library.toggleLike(track).getOrThrow())
    assertEquals("track-1", library.observeLikedTracks("local-user").first().single().trackId)
    assertEquals(false, library.toggleLike(track).getOrThrow())
  }
}
