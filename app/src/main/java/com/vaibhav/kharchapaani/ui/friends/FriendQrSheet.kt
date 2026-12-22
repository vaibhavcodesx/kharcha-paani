package com.vaibhav.kharchapaani.ui.friends

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.vaibhav.kharchapaani.R
import com.vaibhav.kharchapaani.data.sync.LinkedFriend
import com.vaibhav.kharchapaani.ui.components.GlassActionBar
import com.vaibhav.kharchapaani.ui.components.KpModalSheet
import com.vaibhav.kharchapaani.ui.components.QrCode
import com.vaibhav.kharchapaani.ui.components.SheetScaffold
import com.vaibhav.kharchapaani.ui.components.SheetTitle
import com.vaibhav.kharchapaani.ui.components.rememberCameraAccess
import com.vaibhav.kharchapaani.ui.groups.InviteQrScanner
import com.vaibhav.kharchapaani.ui.theme.EyebrowText
import com.vaibhav.kharchapaani.ui.theme.OffWhiteText
import com.vaibhav.kharchapaani.ui.theme.Spacing
import com.vaibhav.kharchapaani.ui.theme.WarmAmberLight

@Composable
fun FriendQrSheet(
    state: FriendsState,
    onScanned: (String) -> Unit,
    onConfirmPending: () -> Unit,
    onShare: (String) -> Unit,
    onRemove: (LinkedFriend) -> Unit,
    onDismiss: () -> Unit,
) {
    if (!state.isOpen) return
    var scanning by rememberSaveable { mutableStateOf(false) }
    var cameraError by rememberSaveable { mutableStateOf<Int?>(null) }
    val requestCamera = rememberCameraAccess(
        onGranted = { scanning = true },
        onDenied = { cameraError = R.string.shared_group_qr_camera_denied },
        reason = stringResource(R.string.friend_qr_permission_reason),
    )
    KpModalSheet(onDismiss = onDismiss) {
        FriendQrContent(
            state = state,
            onScan = {
                cameraError = null
                requestCamera()
            },
            onConfirmPending = onConfirmPending,
            onShare = onShare,
            onRemove = onRemove,
            cameraError = cameraError?.let { stringResource(it) },
        )
    }
    if (scanning) {
        InviteQrScanner(
            onResult = {
                scanning = false
                onScanned(it)
            },
            onDismiss = { scanning = false },
            onUnavailable = {
                scanning = false
                cameraError = R.string.shared_group_qr_camera_unavailable
            },
        )
    }
}

/** My code to show, a button to scan theirs, and who is already linked. */
@Composable
fun FriendQrContent(
    state: FriendsState,
    onScan: () -> Unit,
    onConfirmPending: () -> Unit,
    onShare: (String) -> Unit,
    onRemove: (LinkedFriend) -> Unit,
    modifier: Modifier = Modifier,
    cameraError: String? = null,
) {
    val pending = state.pendingCode != null
    val canScan = state.myCode != null
    SheetScaffold(
        modifier = modifier,
        actionBar = {
            GlassActionBar(
                label = stringResource(if (pending) R.string.friend_qr_confirm else R.string.friend_qr_scan),
                disabledLabel = stringResource(R.string.friend_qr_wait),
                enabled = !state.isBusy && (pending || canScan),
                onClick = if (pending) onConfirmPending else onScan,
                buttonTestTag = "friend_qr_action",
            )
        },
    ) {
        SheetTitle(
            title = stringResource(R.string.friend_qr_title),
            supporting = stringResource(if (pending) R.string.friend_qr_pending else R.string.friend_qr_supporting),
        )
        (cameraError ?: state.message)?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = WarmAmberLight, modifier = Modifier.testTag("friend_qr_message"))
        }
        val link = state.myLink
        if (!pending && link != null) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                QrCode(text = link, contentDescription = stringResource(R.string.friend_qr_description))
                TextButton(onClick = { onShare(link) }) { Text(stringResource(R.string.friend_qr_share)) }
            }
        }
        if (!pending && state.friends.isNotEmpty()) {
            Text(stringResource(R.string.friend_qr_list), style = EyebrowText)
            state.friends.forEach { friend ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        friend.displayName ?: stringResource(R.string.friend_qr_unnamed),
                        style = MaterialTheme.typography.bodyLarge,
                        color = OffWhiteText,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { onRemove(friend) }) { Text(stringResource(R.string.friend_qr_remove)) }
                }
            }
        }
    }
}
