package com.trozovka.pocketvdr.core.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

/** One card of the How to use page. [number] is the big step number; cards that are not a step have none. */
class HowToCard(
    val title: String,
    val lines: List<String>,
    val number: Int? = null,
    val picture: (@Composable () -> Unit)? = null,
)

/**
 * The How to use page: one card at a time, swiped sideways. Back and Next do the same as a swipe,
 * and the last card's button says Done and closes the page. Each card is short enough to show
 * without scrolling on an upright phone; the scroll is only a safety net for very small screens.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HowToPager(cards: List<HowToCard>, onDone: () -> Unit, modifier: Modifier = Modifier) {
    val state = rememberPagerState(pageCount = { cards.size })
    val scope = rememberCoroutineScope()
    val cfg = LocalConfiguration.current
    val wide = cfg.screenWidthDp > cfg.screenHeightDp && cfg.screenWidthDp >= 560
    Column(modifier = modifier.fillMaxSize()) {
        HorizontalPager(
            state = state,
            verticalAlignment = Alignment.Top,
            modifier = Modifier.fillMaxWidth().weight(1f),
        ) { index ->
            val card = cards[index]
            Box(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(16.dp), modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                    val words: @Composable () -> Unit = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            card.number?.let { Text("$it", fontSize = 40.sp, lineHeight = 44.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) }
                            Text(card.title, fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold)
                        }
                        card.lines.forEach { Text(it, fontSize = 16.sp, lineHeight = 22.sp) }
                    }
                    val picture = card.picture
                    if (wide && picture != null) {
                        // Sideways: the words on the left, the picture on the right.
                        Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) { words() }
                            Box(modifier = Modifier.weight(1f)) { picture() }
                        }
                    } else {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            words()
                            picture?.invoke()
                        }
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            val first = state.currentPage == 0
            val last = state.currentPage == cards.lastIndex
            // On the first card Back is not shown, but its place is kept so the dots do not jump.
            TextButton(enabled = !first, modifier = Modifier.alpha(if (first) 0f else 1f), onClick = { scope.launch { state.animateScrollToPage(state.currentPage - 1) } }) {
                Text("Back", fontWeight = FontWeight.Bold)
            }
            // Page dots: only a picture, the card itself is what a screen reader reads.
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.clearAndSetSemantics { }) {
                cards.indices.forEach { i ->
                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(if (i == state.currentPage) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)))
                }
            }
            TextButton(onClick = { if (last) onDone() else scope.launch { state.animateScrollToPage(state.currentPage + 1) } }) {
                Text(if (last) "Done" else "Next", fontWeight = FontWeight.Bold)
            }
        }
    }
}
