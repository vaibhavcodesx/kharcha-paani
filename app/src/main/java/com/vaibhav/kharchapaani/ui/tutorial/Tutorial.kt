package com.vaibhav.kharchapaani.ui.tutorial

import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.vaibhav.kharchapaani.R
import com.vaibhav.kharchapaani.ui.icons.KpIcons
import com.vaibhav.kharchapaani.ui.theme.CharcoalBg
import com.vaibhav.kharchapaani.ui.theme.OffWhiteText
import com.vaibhav.kharchapaani.ui.theme.Spacing
import com.vaibhav.kharchapaani.ui.theme.SubMutedWarmGray
import com.vaibhav.kharchapaani.ui.theme.WarmAmberPrimary
import kotlinx.coroutines.launch

private data class Card(val icon: ImageVector, val title: Int, val body: Int)

/** Five cards (docs/designs/tutorial.md). Skip is on every one of them, and Back does the same. */
@Composable
fun TutorialDialog(onDone: () -> Unit) {
    Dialog(onDismissRequest = onDone, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        TutorialContent(onDone)
    }
}

@Composable
fun TutorialContent(onDone: () -> Unit) {
    val cards = remember {
        listOf(
            Card(KpIcons.Add, R.string.tutorial_add_title, R.string.tutorial_add_body),
            Card(KpIcons.Splits, R.string.tutorial_split_title, R.string.tutorial_split_body),
            Card(KpIcons.Group, R.string.tutorial_group_title, R.string.tutorial_group_body),
            Card(KpIcons.Settle, R.string.tutorial_settle_title, R.string.tutorial_settle_body),
            Card(KpIcons.Check, R.string.tutorial_control_title, R.string.tutorial_control_body),
        )
    }
    val pager = rememberPagerState { cards.size }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val last = pager.currentPage == cards.lastIndex

    Column(Modifier.fillMaxSize().background(CharcoalBg).systemBarsPadding().padding(Spacing.l).testTag("tutorial")) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            TextButton(onClick = onDone, modifier = Modifier.testTag("tutorial_skip")) {
                Text(stringResource(R.string.tutorial_skip), color = SubMutedWarmGray)
            }
        }
        HorizontalPager(state = pager, modifier = Modifier.weight(1f).fillMaxWidth()) { page ->
            val card = cards[page]
            // Scrolls, so the largest text size cuts nothing off.
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.l),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.l, Alignment.CenterVertically),
            ) {
                Icon(card.icon, contentDescription = null, tint = WarmAmberPrimary, modifier = Modifier.size(56.dp))
                Text(stringResource(card.title), style = MaterialTheme.typography.titleLarge, color = OffWhiteText, textAlign = TextAlign.Center)
                Text(stringResource(card.body), style = MaterialTheme.typography.bodyLarge, color = SubMutedWarmGray, textAlign = TextAlign.Center)
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.tutorial_position, pager.currentPage + 1, cards.size),
                style = MaterialTheme.typography.bodySmall,
                color = SubMutedWarmGray,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = {
                    if (last) {
                        onDone()
                    } else {
                        val next = pager.currentPage + 1
                        // Animations switched off on the phone means no sliding here either.
                        val still = Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
                        scope.launch { if (still) pager.scrollToPage(next) else pager.animateScrollToPage(next) }
                    }
                },
                modifier = Modifier.testTag("tutorial_next"),
            ) {
                Text(stringResource(if (last) R.string.tutorial_start else R.string.tutorial_next), color = WarmAmberPrimary)
            }
        }
    }
}
