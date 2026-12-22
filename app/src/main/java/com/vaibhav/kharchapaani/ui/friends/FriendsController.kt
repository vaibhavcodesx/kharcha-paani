package com.vaibhav.kharchapaani.ui.friends

import com.vaibhav.kharchapaani.R
import com.vaibhav.kharchapaani.data.repository.LedgerRepository
import com.vaibhav.kharchapaani.data.sync.FriendRemote
import com.vaibhav.kharchapaani.data.sync.LinkedFriend
import com.vaibhav.kharchapaani.domain.InviteLink
import io.github.jan.supabase.exceptions.RestException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException

data class FriendsState(
    /** The friend QR sheet. */
    val isOpen: Boolean = false,
    val myCode: String? = null,
    val friends: List<LinkedFriend> = emptyList(),
    /** A code from a tapped link, waiting for a yes. */
    val pendingCode: String? = null,
    val isBusy: Boolean = false,
    val message: String? = null,
) {
    val myLink: String? get() = myCode?.let(InviteLink::friendLinkFor)
}

/** Friends by QR or link, and adding them to groups. Kept free of Android types so it can be tested with fakes. */
class FriendsController(
    private val scope: CoroutineScope,
    private val repository: LedgerRepository,
    private val remote: FriendRemote?,
    private val requestSync: () -> Unit,
    private val resolveText: (Int, Array<out Any>) -> String,
) {
    private val _state = MutableStateFlow(FriendsState())
    val state: StateFlow<FriendsState> = _state.asStateFlow()
    private var watch: Job? = null

    private fun text(id: Int, vararg args: Any) = resolveText(id, args)

    fun open(pendingCode: String? = null) {
        val network = remote ?: run {
            _state.update { FriendsState(isOpen = true, message = text(R.string.friend_qr_needs_account)) }
            return
        }
        _state.update { FriendsState(isOpen = true, pendingCode = pendingCode) }
        watch?.cancel()
        watch = scope.launch {
            val mine = run(network) { myCode() } ?: return@launch
            var known = run(network) { friends() } ?: return@launch
            _state.update { it.copy(myCode = mine, friends = known) }
            // While my code is on screen someone may be scanning it: pick them up as they arrive.
            while (true) {
                delay(WATCH_MILLIS)
                val now = try {
                    network.friends()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    continue
                }
                (now - known.toSet()).forEach { keep(it) }
                known = now
                _state.update { it.copy(friends = now) }
            }
        }
    }

    fun dismiss() {
        watch?.cancel()
        _state.update { FriendsState(friends = it.friends) }
    }

    /** What the camera read. Scanning is a deliberate act, so it adds straight away. */
    fun onScanned(payload: String) {
        val code = InviteLink.parseFriend(payload)
        if (code == null) {
            _state.update { it.copy(message = text(R.string.friend_qr_not_one)) }
            return
        }
        add(code)
    }

    fun confirmPending() {
        _state.value.pendingCode?.let(::add)
    }

    private fun add(code: String) {
        val network = remote ?: return
        if (_state.value.isBusy) return
        _state.update { it.copy(isBusy = true, message = null) }
        scope.launch {
            var failed = false
            val friend = run(network, { failed = true }) { addFriend(code) }
            if (friend == null) {
                _state.update {
                    it.copy(isBusy = false, message = if (failed) it.message else text(R.string.friend_qr_expired))
                }
                return@launch
            }
            keep(friend)
            _state.update {
                it.copy(
                    isBusy = false,
                    pendingCode = null,
                    friends = (it.friends.filterNot { f -> f.profileId == friend.profileId } + friend),
                    message = text(R.string.friend_qr_added, nameOf(friend)),
                )
            }
        }
    }

    /** Puts them on this phone's friend list, once, so they can be split with right away. */
    private suspend fun keep(friend: LinkedFriend) {
        repository.addLinkedFriend(friend.profileId, nameOf(friend))
    }

    fun nameOf(friend: LinkedFriend): String =
        friend.displayName?.trim()?.takeIf { it.isNotEmpty() } ?: text(R.string.friend_qr_unnamed)

    fun remove(friend: LinkedFriend) {
        val network = remote ?: return
        scope.launch {
            run(network) { removeFriend(friend.profileId) } ?: return@launch
            _state.update { it.copy(friends = it.friends.filterNot { f -> f.profileId == friend.profileId }) }
        }
    }

    /** For a group's "Add a friend" list. */
    fun refresh() {
        val network = remote ?: return
        scope.launch {
            val list = run(network) { friends() } ?: return@launch
            _state.update { it.copy(friends = list, message = null) }
        }
    }

    fun addToGroup(groupRemoteId: String, friend: LinkedFriend) {
        val network = remote ?: return
        scope.launch {
            run(network) { addToGroup(groupRemoteId, friend.profileId) } ?: return@launch
            _state.update { it.copy(message = text(R.string.friend_qr_in_group, nameOf(friend))) }
            requestSync()
        }
    }

    private suspend fun <T> run(network: FriendRemote, onFailure: () -> Unit = {}, block: suspend FriendRemote.() -> T): T? = try {
        network.block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: IOException) {
        fail(R.string.shared_group_notice_offline, onFailure)
    } catch (e: RestException) {
        if (e.error.contains("too many invite attempts", ignoreCase = true)) {
            fail(R.string.shared_group_notice_too_many, onFailure)
        } else {
            _state.update { it.copy(message = text(R.string.shared_group_notice_problem, e.statusCode)) }
            onFailure()
            null
        }
    }

    private fun fail(id: Int, onFailure: () -> Unit): Nothing? {
        _state.update { it.copy(message = text(id)) }
        onFailure()
        return null
    }

    private companion object {
        const val WATCH_MILLIS = 3_000L
    }
}
