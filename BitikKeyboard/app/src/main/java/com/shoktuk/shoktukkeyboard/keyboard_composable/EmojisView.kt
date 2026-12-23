package com.shoktuk.shoktukkeyboard.keyboard

import android.content.Context
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shoktuk.shoktukkeyboard.emoji.EmojiCategory
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.shoktuk.shoktukkeyboard.R
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.offset
import androidx.core.graphics.toColorInt
import Haptics
import com.shoktuk.shoktukkeyboard.emoji.EmojiSkinTones
import com.shoktuk.shoktukkeyboard.ui.theme.KeyboardTheme
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** The recents live where the old keyboard keeps them (same file, same JSON list), so switching keyboards keeps them. */
private object RecentsStore {
    private const val PREFS = "emoji_prefs"
    private const val key = "emojiRecents.v1"
    fun load(ctx: Context): List<String> {
        val raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(key, null) ?: return emptyList()
        return try {
            val arr = org.json.JSONArray(raw)
            List(arr.length()) { i -> arr.optString(i) }.filter { it.isNotEmpty() }
        } catch (_: Throwable) { emptyList() }
    }

    fun save(ctx: Context, list: List<String>) {
        val arr = org.json.JSONArray()
        list.forEach { arr.put(it) }
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(key, arr.toString()).apply()
    }
}

/** The open skin-tone strip: where it is in the window (pixels), what it offers and which tone the finger is over. */
private class ToneStrip(val variants: List<String>, private val wantedLeft: Float, val anchorTopPx: Float, val cellPx: Float, val padPx: Float) {
    var highlighted by mutableIntStateOf(-1)
    /** Where the strip really is (window x) once it is kept inside the keyboard; the finger is matched against this. */
    var shiftedLeft = wantedLeft
    val left get() = shiftedLeft
    var shiftedTop = anchorTopPx
    val top get() = shiftedTop
    val perRow = 6
    val width get() = padPx * 2 + min(variants.size, perRow) * cellPx
    val height get() = padPx * 2 + ((variants.size + perRow - 1) / perRow) * cellPx

    fun indexAt(p: Offset): Int {
        val col = ((p.x - left - padPx) / cellPx).toInt()
        val row = ((p.y - top - padPx) / cellPx).toInt()
        if (p.x < left + padPx || p.y < top + padPx || col !in 0 until perRow || row < 0) return -1
        return (row * perRow + col).takeIf { it < variants.size } ?: -1
    }
}

private const val TONE_HOLD_MS = 350L

@Composable
fun EmojisView(
    onKeyPress: (String) -> Unit,
    onABC: () -> Unit = {},
    onBackspace: () -> Unit = {},
    emojiByType: List<EmojiCategory>,
    tabOrder: List<Int> = listOf(0, 1, 2, 3, 4, 5, 6, 7),
    modifier: Modifier = Modifier
) {
    val ctx = LocalContext.current
    val keyFeedback = rememberKeyFeedback()
    val view0 = androidx.compose.ui.platform.LocalView.current
    var selectedType by rememberSaveable { mutableIntStateOf(tabOrder.firstOrNull() ?: 0) }
    var recents by remember { mutableStateOf(RecentsStore.load(ctx)) }
    val rowState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val tones = remember { mutableStateMapOf<String, String>().apply { putAll(EmojiSkinTones.load(ctx)) } }
    var strip by remember { mutableStateOf<ToneStrip?>(null) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    var boxWidth by remember { mutableStateOf(0f) }
    val density = LocalDensity.current
    fun addRecent(e: String) {
        var list = recents.toMutableList()
        list.remove(e)
        list.add(0, e)
        if (list.size > 30) list = list.take(30).toMutableList()
        recents = list
        RecentsStore.save(ctx, list)
    }

    val rowsCount = 4
    val keyboardRowH = KeyboardStyle.rowHeight()
    val dividerH = 1.dp
    // The same height as the main keyboard (top bar included), so switching to emojis does not resize it; like the old keyboard,
    // the grid takes whatever the recents row, the bottom strip and the divider line leave.
    val totalH = keyboardRowH * 4 + keyboardRowH / 1.5f
    val gridHeight = max((keyboardRowH * 3).value, (totalH - keyboardRowH - keyboardRowH / 2 - dividerH).value).dp
    // Whole pixels, as the old grid (it floors its cell side): a fractional cell made the columns drift a pixel wider.
    val cellSide = with(LocalDensity.current) { kotlin.math.max(1, kotlin.math.floor(gridHeight.toPx() / rowsCount).toInt()).toDp() }

    // Only emoji the phone's font can draw (newer ones would show as empty boxes), each category padded to whole columns so every
    // category starts at the top of a column: the grid is one continuous scroll, as in the old keyboard.
    val sections = remember(emojiByType) {
        val paint = android.graphics.Paint()
        tabOrder.mapNotNull { t -> emojiByType.find { it.type == t } }
            .map { c -> c.type to c.emojis.filter { paint.hasGlyph(it) } }
            .filter { it.second.isNotEmpty() }
    }
    val starts = remember(sections) {
        val m = LinkedHashMap<Int, Int>(); var n = 0
        sections.forEach { (t, l) -> m[t] = n; n += (l.size + rowsCount - 1) / rowsCount * rowsCount }
        m
    }
    val cells = remember(sections) {
        buildList<String?> { sections.forEach { (_, l) -> addAll(l); repeat((rowsCount - l.size % rowsCount) % rowsCount) { add(null) } } }
    }
    val gridState = rememberLazyGridState()
    val leadingType by remember(starts) {
        androidx.compose.runtime.derivedStateOf {
            val first = gridState.firstVisibleItemIndex
            starts.entries.lastOrNull { it.value <= first }?.key ?: starts.keys.firstOrNull() ?: 0
        }
    }

    Box(modifier = modifier.fillMaxWidth().onGloballyPositioned { origin = it.positionInWindow(); boxWidth = it.size.width.toFloat() }) {
    Column(
        modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.fillMaxWidth().height(dividerH).background(Color(KeyboardTheme.getColor(5).toColorInt())))

        Row(
            modifier = Modifier
                .height(keyboardRowH)
                .fillMaxWidth()
                .padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically
        ) {
            if (recents.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState())
                ) {
                    recents.forEach { e ->
                        // As in the old keyboard: half a key row tall, in the key colour, 8 dp either side.
                        Text(
                            text = e, fontSize = with(LocalDensity.current) { (keyboardRowH / 2f).toSp() }, color = KeyboardStyle.getColor(1),
                            modifier = Modifier
                                .padding(horizontal = 8.dp)
                                .clickable { keyFeedback(); onKeyPress(e) })
                    }
                }
            } else {
                // The old keyboard centres this line across the whole row, in the Bitik font, a third of a key row tall.
                Text(
                    text = "𐰁𐰶𐰺𐰶 𐰅𐰢𐰈𐰙𐰄𐰠𐰅𐰼 𐰢𐰃𐰣𐰑𐰁 𐰉𐰆𐰞𐱇",
                    // 0.958: measured on a phone, the same size draws this line 4% wider in Compose than in the old TextView (680 px against 710 px).
                    fontSize = with(LocalDensity.current) { (keyboardRowH / 3f * 0.958f).toSp() },
                    color = KeyboardStyle.getColor(3),
                    fontFamily = FontFamily(Font(KeyboardTheme.zamanchakRes(LocalContext.current))),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Box(
            modifier = Modifier
                .height(gridHeight)
                .fillMaxWidth()
        ) {
            EmojiGrid(state = gridState, cells = cells, rowsCount = rowsCount, cellSide = cellSide,
                tones = tones,
                onTapEmoji = { shown ->
                    keyFeedback()
                    onKeyPress(shown)
                    addRecent(shown)
                },
                onOpenStrip = { variants, anchorLeft, anchorTop, anchorWidth ->
                    // The old tone picker opens with the long-press tap (and its sound), not a key tap.
                    Haptics.longPress(view0)
                    val cellPx = max(anchorWidth, with(density) { 44.dp.toPx() })
                    val pad = with(density) { 6.dp.toPx() }
                    val w = pad * 2 + min(variants.size, 6) * cellPx
                    strip = ToneStrip(variants, anchorLeft + anchorWidth / 2 - w / 2, anchorTop, cellPx, pad)
                },
                stripState = { strip },
                onStripPick = { base, variant ->
                    tones[base] = variant
                    EmojiSkinTones.save(ctx, tones)
                    onKeyPress(variant)
                    addRecent(variant)
                },
                onStripClose = { strip = null })
        }

        // ABC and delete keep their size at the edges; the picker takes everything between (the old keyboard's bottom strip).
        val sideW = LocalConfiguration.current.screenWidthDp.dp * 0.174f
        // ABC and delete slide away while the picker is dragged, so it can use the whole width (the old keyboard's behaviour); each category change ticks.
        var scrubbing by remember { mutableStateOf(false) }
        val hostView = androidx.compose.ui.platform.LocalView.current
        LaunchedEffect(leadingType) { if (scrubbing) Haptics.perform(hostView, android.view.HapticFeedbackConstants.KEYBOARD_TAP) }
        Row(
            modifier = Modifier
                .height(keyboardRowH / 2)
                .fillMaxWidth(), verticalAlignment = Alignment.CenterVertically
        ) {
            androidx.compose.animation.AnimatedVisibility(
                visible = !scrubbing,
                enter = androidx.compose.animation.expandHorizontally() + androidx.compose.animation.fadeIn(),
                exit = androidx.compose.animation.shrinkHorizontally() + androidx.compose.animation.fadeOut()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.width(sideW).fillMaxHeight().clickable { keyFeedback(); onABC() }
                ) {
                    Text(text = "ABC", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = KeyboardStyle.getColor(2))
                }
            }

            CategoryPicker(
                types = sections.map { it.first },
                labels = sections.map { s -> emojiByType.find { it.type == s.first }?.displayName ?: "?" },
                selected = leadingType,
                height = keyboardRowH / 2,
                modifier = Modifier.weight(1f).fillMaxHeight(),
                onTap = { t ->
                    keyFeedback()
                    scope.launch { gridState.animateScrollToItem(starts[t] ?: 0) }
                },
                scrubbing = scrubbing,
                onScrubbing = { scrubbing = it },
                onScrub = { fraction ->
                    scope.launch { gridState.scrollToItem((fraction * (cells.size - 1)).toInt().coerceIn(0, cells.lastIndex)) }
                }
            )

            androidx.compose.animation.AnimatedVisibility(
                visible = !scrubbing,
                enter = androidx.compose.animation.expandHorizontally() + androidx.compose.animation.fadeIn(),
                exit = androidx.compose.animation.shrinkHorizontally() + androidx.compose.animation.fadeOut()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.width(sideW).fillMaxHeight().clickable { keyFeedback(); onBackspace() }
                ) {
                    AssetIcon(assetPath = "icons/delete_icon.png", tint = KeyboardStyle.getColor(2))
                }
            }
        }
    }
    strip?.let { st ->
        val x = (st.left - origin.x).coerceIn(0f, max(0f, boxWidth - st.width))
        val y = (st.anchorTopPx - origin.y - st.height - with(density) { 4.dp.toPx() }).coerceAtLeast(0f)
        st.shiftedLeft = origin.x + x
        st.shiftedTop = origin.y + y
        Box(
            modifier = Modifier
                .offset { IntOffset(x.roundToInt(), y.roundToInt()) }
                .size(with(density) { st.width.toDp() }, with(density) { st.height.toDp() })
                .background(Color(KeyboardTheme.getColor(0).toColorInt()), RoundedCornerShape(14.dp))
                .border(1.dp, Color(KeyboardTheme.getColor(5).toColorInt()), RoundedCornerShape(14.dp))
        ) {
            st.variants.forEachIndexed { i, v ->
                val cx = st.padPx + (i % 6) * st.cellPx
                val cy = st.padPx + (i / 6) * st.cellPx
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .offset { IntOffset(cx.roundToInt(), cy.roundToInt()) }
                        .size(with(density) { st.cellPx.toDp() })
                        .background(if (st.highlighted == i) Color(0x33007AFF) else Color.Transparent, RoundedCornerShape(10.dp))
                ) { Text(text = v, fontSize = with(density) { (st.cellPx * 0.55f).toSp() }) }
            }
        }
    }
    }
}

/** The category icons spread over the whole width with a pill behind the one at the grid's leading edge; tap one to jump there, drag to scrub. */
@Composable
private fun CategoryPicker(
    types: List<Int>, labels: List<String>, selected: Int, height: Dp, modifier: Modifier,
    onTap: (Int) -> Unit, onScrub: (Float) -> Unit, scrubbing: Boolean = false, onScrubbing: (Boolean) -> Unit = {}
) {
    val density = LocalDensity.current
    var widthPx by remember { mutableStateOf(0f) }
    var leftInWindow by remember { mutableStateOf(0f) }
    val screenPx = with(density) { LocalConfiguration.current.screenWidthDp.dp.toPx() }
    val margin = with(density) { 12.dp.toPx() }
    val cellPx = if (types.isEmpty()) 0f else widthPx / types.size
    val index = types.indexOf(selected).coerceAtLeast(0)
    val pillX by animateFloatAsState(cellPx * index, label = "emoji-pill")
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .onGloballyPositioned { widthPx = it.size.width.toFloat(); leftInWindow = it.positionInWindow().x }
            .pointerInput(types) {
                val slop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var dragging = false
                    var last = down.position.x
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull() ?: break
                        last = ch.position.x
                        if (!dragging && kotlin.math.abs(last - down.position.x) > slop) { dragging = true; onScrubbing(true) }
                        if (dragging) {
                            // The finger's place across the whole screen sets the grid's scroll position, like a scrollbar handle.
                            onScrub(((leftInWindow + last - margin) / (screenPx - margin * 2)).coerceIn(0f, 1f))
                            ch.consume()
                        }
                        if (ch.changedToUpIgnoreConsumed()) {
                            if (dragging) { onScrub(((leftInWindow + last - margin) / (screenPx - margin * 2)).coerceIn(0f, 1f)); onScrubbing(false) }
                            if (!dragging && cellPx > 0f) onTap(types[(last / cellPx).toInt().coerceIn(0, types.lastIndex)])
                            break
                        }
                    }
                }
            }
    ) {
        if (cellPx > 0f) {
            Box(
                Modifier
                    .offset { IntOffset(pillX.roundToInt(), 0) }
                    .size(with(density) { cellPx.toDp() }, height)
                    .graphicsLayer { alpha = if (scrubbing) 0f else 1f }
                    .background(Color(0x2E007AFF), RoundedCornerShape(50))
            )
        }
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            types.forEachIndexed { i, t ->
                val on = t == selected
                val alpha by animateFloatAsState(if (on) 1f else 0.55f, label = "emoji-chip-a")
                val scale by animateFloatAsState(if (on) 1.12f else 1f, label = "emoji-chip-s")
                Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Text(
                        text = labels[i], maxLines = 1,
                        fontSize = with(density) { (height.toPx() * 2 / 4f).toSp() },
                        modifier = Modifier.graphicsLayer { this.alpha = alpha; scaleX = scale; scaleY = scale }
                    )
                }
            }
        }
    }
}

@Composable
private fun EmojiGrid(
    state: LazyGridState, cells: List<String?>, rowsCount: Int, cellSide: Dp, tones: Map<String, String>, onTapEmoji: (String) -> Unit,
    onOpenStrip: (List<String>, Float, Float, Float) -> Unit, stripState: () -> ToneStrip?, onStripPick: (String, String) -> Unit, onStripClose: () -> Unit
) {
    val ctx = LocalContext.current
    LazyHorizontalGrid(
        state = state,
        rows = GridCells.Fixed(rowsCount),
        horizontalArrangement = Arrangement.spacedBy(0.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 1.8.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(cells.size, key = { it }) { idx ->
            val e = cells[idx]
            if (e == null) { Spacer(Modifier.size(cellSide)); return@items }
            val shown = EmojiSkinTones.preferred(ctx, e, tones)
            var cellPos by remember { mutableStateOf(Offset.Zero) }
            var cellW by remember { mutableStateOf(0f) }
            val pickerView = androidx.compose.ui.platform.LocalView.current
            Box(
                contentAlignment = Alignment.Center, modifier = Modifier
                    .size(cellSide)
                    .onGloballyPositioned { cellPos = it.positionInWindow(); cellW = it.size.width.toFloat() }
                    .pointerInput(e, shown) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            val variants = EmojiSkinTones.variants(ctx, e)
                            var cancelled = false
                            val up = if (variants.size < 2) {
                                waitForUpOrCancellation().also { if (it == null) cancelled = true }
                            } else {
                                withTimeoutOrNull(TONE_HOLD_MS) { waitForUpOrCancellation().also { if (it == null) cancelled = true } }
                            }
                            if (up != null) { onTapEmoji(shown); return@awaitEachGesture }
                            if (cancelled) return@awaitEachGesture
                            // Held: open the strip of tones, slide over one and lift to pick it.
                            onOpenStrip(variants, cellPos.x, cellPos.y, cellW)
                            val st = stripState() ?: return@awaitEachGesture
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val change = event.changes.firstOrNull() ?: break
                                change.consume()
                                val at = change.position + cellPos
                                if (change.changedToUpIgnoreConsumed()) {
                                    st.indexAt(at).takeIf { it >= 0 }?.let { onStripPick(EmojiSkinTones.base(e), variants[it]) }
                                    break
                                }
                                val idx = st.indexAt(at)
                                if (idx != st.highlighted && idx >= 0) Haptics.perform(pickerView, android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                                st.highlighted = idx
                            }
                            onStripClose()
                        }
                    }) {
                Text(text = shown, style = MaterialTheme.typography.titleLarge)
            }
        }
    }
}
