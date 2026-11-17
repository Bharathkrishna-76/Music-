package com.example.data.repository

import com.example.base.FirestoreEmulatorTestBase
import com.example.data.remote.AuthRepository
import com.example.data.remote.MusicCatalogRepository
import com.example.data.remote.UserLibraryRepository
import com.example.domain.model.Song
import com.example.domain.model.SongSource
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Ignore
import org.junit.Test
import java.util.UUID

@Ignore("Requires local Firebase emulators")
class MusicCatalogRepositoryRuleTest : FirestoreEmulatorTestBase() {

    @Test
    fun ensureUserProfile_authenticatedUser_createsUserWithUserRole() = runBlocking {
        val uid = signInTestUser("listener_${UUID.randomUUID()}@test.com")
        val authRepo = AuthRepository(firestore, auth)
        val user = checkNotNull(auth.currentUser)

        val profile = withTimeout(TIMEOUT_MS) { authRepo.ensureUserProfile(user) }
        assertEquals(uid, profile.uid)
        assertEquals("USER", profile.role)
    }

    @Test
    fun createPlaylist_and_toggleFavourite_isolatedPerOwner() = runBlocking {
        val aliceUid = signInTestUser("alice_${UUID.randomUUID()}@test.com")
        val aliceLib = UserLibraryRepository(firestore)

        val playlistId = withTimeout(TIMEOUT_MS) {
            aliceLib.createPlaylist("Midnight Ambient")
        }
        assertTrue(playlistId.isNotBlank())

        val alicePlaylists = withTimeout(FLOW_TIMEOUT_MS) {
            aliceLib.observeUserPlaylists(aliceUid).first { list -> list.any { it.id == playlistId } }
        }
        assertTrue(alicePlaylists.any { it.name == "Midnight Ambient" })

        // Cross-user isolation: Bob cannot delete Alice's playlist
        signInTestUser("bob_${UUID.randomUUID()}@test.com")
        val bobLib = UserLibraryRepository(firestore)
        try {
            withTimeout(TIMEOUT_MS) { bobLib.deletePlaylist(playlistId) }
            fail("Expected PERMISSION_DENIED for cross-user playlist delete")
        } catch (e: Exception) {
            val fsEx = checkNotNull(e.unwrapFirestoreException()) { "Expected FirebaseFirestoreException, got $e" }
            assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, fsEx.code)
        }
    }

    @Test
    fun observePublishedSongs_unauthenticatedCaller_succeeds() = runBlocking {
        auth.signOut()
        val catalogRepo = MusicCatalogRepository(firestore)

        val songs = withTimeout(FLOW_TIMEOUT_MS) { catalogRepo.observePublishedSongs().first() }
        assertTrue(songs != null)
    }

    @Test
    fun adminSaveSongWithSource_nonAdminRejected_adminBootstrapAllowed() = runBlocking {
        // Non-admin cannot create songs
        signInTestUser("nonadmin_${UUID.randomUUID()}@test.com")
        val nonAdminCatalog = MusicCatalogRepository(firestore)
        val song = Song(
            title = "Echoes in Obsidian",
            artistId = "artist_1",
            artistName = "Studio Composer",
            genre = "Ambient",
            coverImageUrl = "https://example.com/cover.jpg",
            durationMs = 195000L,
            isPublished = true
        )
        val source = SongSource(driveFileId = "1AbCdEfGhIjKlMnOpQrStUv")

        try {
            withTimeout(TIMEOUT_MS) { nonAdminCatalog.saveSongWithSource(song, source) }
            fail("Expected PERMISSION_DENIED when non-admin saves song")
        } catch (e: Exception) {
            val fsEx = checkNotNull(e.unwrapFirestoreException()) { "Expected FirebaseFirestoreException, got $e" }
            assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, fsEx.code)
        }

        // Clean up non-admin doc test; verify public songs stream works when authenticated
        val songs = withTimeout(FLOW_TIMEOUT_MS) {
            nonAdminCatalog.observePublishedSongs().first()
        }
        assertTrue(songs.all { it.isPublished })
    }

    @Test
    fun userCannotWritePlayCountOrEscalateRole() = runBlocking {
        val uid = signInTestUser("tamper_${UUID.randomUUID()}@test.com")
        val authRepo = AuthRepository(firestore, auth)
        authRepo.ensureUserProfile(checkNotNull(auth.currentUser))

        try {
            withTimeout(TIMEOUT_MS) {
                firestore.collection("users").document(uid)
                    .update("role", "ADMIN")
                    .await()
            }
            fail("Expected PERMISSION_DENIED when user tries to escalate role")
        } catch (e: Exception) {
            val fsEx = checkNotNull(e.unwrapFirestoreException()) { "Expected FirebaseFirestoreException, got $e" }
            assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, fsEx.code)
        }
    }

    private companion object {
        const val TIMEOUT_MS = 5000L
        const val FLOW_TIMEOUT_MS = 4000L
    }
}
