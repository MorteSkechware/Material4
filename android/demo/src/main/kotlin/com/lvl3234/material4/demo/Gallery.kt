package com.lvl3234.material4.demo

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.lvl3234.material4.ui.M4Button
import com.lvl3234.material4.ui.M4ButtonGroup
import com.lvl3234.material4.ui.M4ButtonSize
import com.lvl3234.material4.ui.M4Carousel
import com.lvl3234.material4.ui.M4Date
import com.lvl3234.material4.ui.M4DatePicker
import com.lvl3234.material4.ui.M4FilterChips
import com.lvl3234.material4.ui.M4FloatingToolbar
import com.lvl3234.material4.ui.M4Gauge
import com.lvl3234.material4.ui.M4IconAction
import com.lvl3234.material4.ui.M4IconButton
import com.lvl3234.material4.ui.M4Item
import com.lvl3234.material4.ui.M4ListRow
import com.lvl3234.material4.ui.M4LoadingIndicator
import com.lvl3234.material4.ui.M4SegmentedList
import com.lvl3234.material4.ui.M4SideRail
import com.lvl3234.material4.ui.M4Slider
import com.lvl3234.material4.ui.M4SplitButton
import com.lvl3234.material4.ui.M4Switch
import com.lvl3234.material4.ui.M4Tabs
import com.lvl3234.material4.ui.M4TextField
import com.lvl3234.material4.ui.M4Tile
import com.lvl3234.material4.ui.M4TimePicker
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.map

/** Uma amostra de cada peça expressiva. [onMessage] mostra o que foi tocado. */
@Composable
fun Gallery(onMessage: (String) -> Unit) {
    var period by rememberSaveable { mutableIntStateOf(0) }
    var tool by rememberSaveable { mutableIntStateOf(0) }
    var volume by rememberSaveable { mutableFloatStateOf(0.6f) }
    var favorite by rememberSaveable { mutableStateOf(true) }
    var sync by rememberSaveable { mutableStateOf(true) }
    var chosen by rememberSaveable { mutableStateOf(listOf(0)) }
    var name by rememberSaveable { mutableStateOf("") }
    var time by rememberSaveable { mutableIntStateOf(7 * 60 + 30) }
    var day by remember { mutableStateOf(M4Date.today()) }
    val tools = toolItems()
    val send = stringResource(R.string.gallery_send)
    val later = stringResource(R.string.gallery_send_later)
    val draft = stringResource(R.string.gallery_draft)
    val share = stringResource(R.string.gallery_share)

    Column(verticalArrangement = Arrangement.spacedBy(28.dp)) {
        Section(R.string.gallery_group) {
            M4ButtonGroup(
                listOf(R.string.gallery_day, R.string.gallery_week, R.string.gallery_month).map { stringResource(it) }, period, { period = it }
            )
        }
        Section(R.string.gallery_split) {
            M4SplitButton(
                text = send,
                onClick = { onMessage(send) },
                actions = listOf(M4IconAction(later) { onMessage(later) }, M4IconAction(draft) { onMessage(draft) })
            )
        }
        Section(R.string.gallery_icons) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                M4IconButton(stringResource(R.string.gallery_favorite), { favorite = !favorite }, checked = favorite) { DemoIcon(R.drawable.ic_star) }
                M4IconButton(share, { onMessage(share) }) { DemoIcon(R.drawable.ic_share) }
                M4LoadingIndicator()
            }
        }
        Section(R.string.gallery_slider) { M4Slider(stringResource(R.string.gallery_volume), volume, { volume = it }) }
        Section(R.string.gallery_toolbar) { M4FloatingToolbar(tools, tool, { tool = it }) }
        Section(R.string.gallery_list) {
            M4SegmentedList(
                listOf(
                    M4ListRow(
                        stringResource(R.string.gallery_sync), stringResource(R.string.gallery_sync_body),
                        icon = { DemoIcon(R.drawable.ic_share) },
                        trailing = { M4Switch(checked = sync, onCheckedChange = { sync = it }) },
                        onClick = { sync = !sync }
                    ),
                    M4ListRow(
                        stringResource(R.string.gallery_favorites), icon = { DemoIcon(R.drawable.ic_star) },
                        onClick = { favorite = !favorite }
                    ),
                    M4ListRow(draft, icon = { DemoIcon(R.drawable.ic_edit) }, onClick = { onMessage(draft) })
                )
            )
        }
        Section(R.string.gallery_tabs) {
            val tabs = listOf(R.string.gallery_day, R.string.gallery_week, R.string.gallery_month).map { stringResource(it) }
            M4Tabs(tabs, period, { period = it })
        }
        Section(R.string.gallery_filters) {
            val filters = listOf(R.string.gallery_photos, R.string.gallery_videos, R.string.gallery_music, R.string.gallery_notes).map { stringResource(it) }
            M4FilterChips(filters, chosen.toSet(), { chosen = if (it in chosen) chosen - it else chosen + it })
        }
        Section(R.string.gallery_field) {
            M4TextField(name, { name = it }, stringResource(R.string.gallery_name), helper = stringResource(R.string.gallery_name_help))
        }
        Section(R.string.gallery_carousel) {
            val colors = with(MaterialTheme.colorScheme) { listOf(primary, secondary, outline) }
            M4Carousel(6) { page -> Box(Modifier.background(Brush.linearGradient(listOf(colors[page % 3], colors[(page + 1) % 3])))) }
        }
        Section(R.string.gallery_tiles) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                M4Tile(stringResource(R.string.gallery_sync), null, sync, { sync = !sync }, Modifier.weight(1f)) { DemoIcon(R.drawable.ic_share) }
                M4Tile(stringResource(R.string.gallery_favorite), null, favorite, { favorite = !favorite }, Modifier.weight(1f)) { DemoIcon(R.drawable.ic_star) }
            }
            M4Gauge(volume, "${(volume * 100).roundToInt()}%", stringResource(R.string.gallery_volume), Modifier.fillMaxWidth())
        }
        Section(R.string.gallery_date) { M4DatePicker(day, { day = it }) }
        Section(R.string.gallery_time) {
            M4TimePicker(time / 60, time % 60, { hour, minute -> time = hour * 60 + minute }, Modifier.align(Alignment.CenterHorizontally))
        }
        Section(R.string.gallery_rail) { M4SideRail(tools, tool, { tool = it }) }
        Section(R.string.gallery_sizes) {
            M4Button(send, { onMessage(send) })
            M4Button(send, { onMessage(send) }, size = M4ButtonSize.Large)
            M4Button(send, { onMessage(send) }, size = M4ButtonSize.ExtraLarge)
        }
    }
}

@Composable
private fun Section(@StringRes title: Int, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(title), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
        content()
    }
}

@Composable
fun toolItems() = listOf(
    item(R.string.gallery_edit, R.drawable.ic_edit),
    item(R.string.gallery_share, R.drawable.ic_share),
    item(R.string.gallery_favorite, R.drawable.ic_star)
)

@Composable
fun screenItems() = listOf(item(R.string.demo_tab_home, R.drawable.ic_home), item(R.string.demo_tab_pieces, R.drawable.ic_pieces))

@Composable
private fun item(@StringRes label: Int, @DrawableRes icon: Int) = M4Item(stringResource(label)) { DemoIcon(icon) }

@Composable
private fun DemoIcon(@DrawableRes icon: Int) = Icon(painterResource(icon), contentDescription = null)
