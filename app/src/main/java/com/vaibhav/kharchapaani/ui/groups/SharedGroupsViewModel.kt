package com.vaibhav.kharchapaani.ui.groups

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.vaibhav.kharchapaani.data.db.AppDatabase
import com.vaibhav.kharchapaani.data.remote.SupabaseClientProvider
import com.vaibhav.kharchapaani.data.repository.LedgerRepository
import com.vaibhav.kharchapaani.data.sync.SupabaseFriendRemote
import com.vaibhav.kharchapaani.data.sync.SupabaseGroupMembershipRemote
import com.vaibhav.kharchapaani.data.sync.SyncScheduler
import com.vaibhav.kharchapaani.ui.friends.FriendsController

/** Account-scoped owner of [SharedGroupsController]; lives in the signed-in account's ViewModelStore. */
class SharedGroupsViewModel(
    application: Application,
    db: AppDatabase,
    userId: String,
    isLocal: Boolean = false,
) : AndroidViewModel(application) {

    private val requestSync = { if (!isLocal) SyncScheduler.requestSync(application, userId) }

    private val repository = LedgerRepository(db, onLocalTransactionChange = requestSync, selfProfileId = if (isLocal) null else userId, localMode = isLocal)

    val friends = FriendsController(
        scope = viewModelScope,
        repository = repository,
        remote = if (isLocal) null else SupabaseFriendRemote(SupabaseClientProvider.get(application)),
        requestSync = requestSync,
        resolveText = { id, args -> application.getString(id, *args) },
    )

    val controller = SharedGroupsController(
        scope = viewModelScope,
        repository = repository,
        remote = if (isLocal) null else SupabaseGroupMembershipRemote(SupabaseClientProvider.get(application)),
        selfProfileId = userId,
        requestSync = requestSync,
        resolveText = { id, args -> application.getString(id, *args) },
    )

    companion object {
        fun factory(application: Application, db: AppDatabase, userId: String, isLocal: Boolean = false): ViewModelProvider.Factory =
            viewModelFactory { initializer { SharedGroupsViewModel(application, db, userId, isLocal) } }
    }
}
