package com.vaibhav.kharchapaani.ui.friends

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import android.app.Application
import com.vaibhav.kharchapaani.data.db.AppDatabase
import com.vaibhav.kharchapaani.data.repository.LedgerRepository
import com.vaibhav.kharchapaani.data.sync.FriendRemote
import com.vaibhav.kharchapaani.data.sync.LinkedFriend
import com.vaibhav.kharchapaani.domain.InviteLink
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private class FakeFriends : FriendRemote {
    val codes = mapOf("ABCD2345" to LinkedFriend("profile-asha", "Asha"))
    val added = mutableListOf<String>()

    override suspend fun myCode() = "WXYZ2345"
    override suspend fun addFriend(code: String): LinkedFriend? = codes[code]?.also { added += code }
    override suspend fun friends() = added.map { codes.getValue(it) }
    override suspend fun removeFriend(profileId: String) = Unit
    override suspend fun addToGroup(groupRemoteId: String, profileId: String) = Unit
}

/** Scanning a friend's code puts them on this phone as an ordinary friend, once. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class FriendsControllerTest {
    private val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
        .allowMainThreadQueries().build()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val remote = FakeFriends()
    private val controller = FriendsController(scope, LedgerRepository(db), remote, requestSync = {}, resolveText = { id, _ -> "text-$id" })

    @After
    fun tearDown() {
        scope.cancel()
        db.close()
    }

    private fun await(check: (FriendsState) -> Boolean) = runBlocking { withTimeout(5_000) { controller.state.first(check) } }

    private fun people() = runBlocking { db.personDao().getAllPeopleDirect() }

    @Test
    fun `scanning a friend adds one local friend with no account id, however often it is scanned`() {
        controller.open()
        await { it.myCode == "WXYZ2345" }

        controller.onScanned(InviteLink.friendLinkFor("ABCD2345"))
        await { !it.isBusy && it.friends.size == 1 }
        controller.onScanned(InviteLink.friendLinkFor("ABCD2345"))
        await { !it.isBusy && remote.added.size == 2 }

        assertEquals(listOf("Asha"), people().map { it.name })
        // No profile id: that is what keeps expenses with them backing up like any local friend's.
        assertNull(people().single().profileId)
    }

    @Test
    fun `a link waits for a yes, and a group link is not a friend`() {
        controller.open(pendingCode = "ABCD2345")
        await { it.myCode != null }
        assertEquals(emptyList<String>(), remote.added)

        controller.onScanned(InviteLink.linkFor("ABCD2345"))
        await { it.message != null }
        assertEquals(emptyList<String>(), remote.added)

        controller.confirmPending()
        await { it.pendingCode == null }
        assertEquals(listOf("ABCD2345"), remote.added)
    }
}
