package com.lvl3234.material4.ui

import android.text.format.DateFormat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lvl3234.material4.R
import java.text.DateFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.GregorianCalendar
import kotlinx.coroutines.flow.map

/** Um dia do calendário. [month] vai de 1 a 12. */
data class M4Date(val year: Int, val month: Int, val day: Int) {
    internal fun toCalendar(): Calendar = GregorianCalendar(year, month - 1, day)

    /** Meia-noite deste dia no fuso do aparelho. */
    fun toMillis(): Long = toCalendar().timeInMillis

    companion object {
        fun today() = of(System.currentTimeMillis())
        fun of(millis: Long) = Calendar.getInstance().apply { timeInMillis = millis }.let {
            M4Date(it.get(Calendar.YEAR), it.get(Calendar.MONTH) + 1, it.get(Calendar.DAY_OF_MONTH))
        }
    }
}

/** Calendário de um mês. As setas trocam o mês, o dia de hoje tem contorno e o escolhido fica com a cor cheia. */
@Composable
fun M4DatePicker(selected: M4Date?, onSelect: (M4Date) -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val today = remember { M4Date.today() }
    var month by rememberSaveable { mutableIntStateOf((selected ?: today).let { it.year * 12 + it.month - 1 }) }
    val locale = LocalConfiguration.current.locales[0]
    val title = remember(locale) { SimpleDateFormat(DateFormat.getBestDateTimePattern(locale, "MMMMyyyy"), locale) }
    val spoken = remember(locale) { java.text.DateFormat.getDateInstance(java.text.DateFormat.FULL, locale) }
    val firstWeekday = remember(locale) { Calendar.getInstance(locale).firstDayOfWeek }
    val weekdays = remember(locale) { DateFormatSymbols.getInstance(locale).shortWeekdays.map { it.take(3).trimEnd('.') } }

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                title.format(GregorianCalendar(month / 12, month % 12, 1).time).replaceFirstChar { it.titlecase(locale) },
                Modifier.weight(1f).padding(start = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.titleLarge, color = colors.onSurface
            )
            M4IconButton(stringResource(R.string.m4_month_previous), { month-- }) { Icon(painterResource(R.drawable.m4_ic_back), null) }
            Spacer(Modifier.width(8.dp))
            M4IconButton(stringResource(R.string.m4_month_next), { month++ }) {
                Icon(painterResource(R.drawable.m4_ic_back), null, Modifier.graphicsLayer { rotationZ = 180f })
            }
        }
        Row {
            repeat(7) { column ->
                Text(
                    weekdays[(firstWeekday - 1 + column) % 7 + 1], Modifier.weight(1f).clearAndSetSemantics {}, textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant
                )
            }
        }
        AnimatedContent(
            month,
            transitionSpec = {
                val side = if (targetState > initialState) 1 else -1
                (slideInHorizontally(Material4Tokens.motion()) { it * side / 3 } + fadeIn(Material4Tokens.effects())) togetherWith
                    (slideOutHorizontally(Material4Tokens.effects()) { -it * side / 3 } + fadeOut(Material4Tokens.effects()))
            },
            label = "m4_month"
        ) { shown ->
            val first = GregorianCalendar(shown / 12, shown % 12, 1)
            val blank = (first.get(Calendar.DAY_OF_WEEK) - firstWeekday + 7) % 7
            val days = first.getActualMaximum(Calendar.DAY_OF_MONTH)
            // Sempre seis semanas, para a altura não pular de um mês para o outro.
            Column {
                repeat(6) { week ->
                    Row {
                        repeat(7) { column ->
                            val day = week * 7 + column - blank + 1
                            if (day in 1..days) {
                                val date = M4Date(shown / 12, shown % 12 + 1, day)
                                Day(date, date == selected, date == today, spoken.format(date.toCalendar().time), Modifier.weight(1f)) { onSelect(date) }
                            } else {
                                Spacer(Modifier.weight(1f).height(44.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Day(date: M4Date, selected: Boolean, today: Boolean, label: String, modifier: Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val body by animateColorAsState(if (selected) colors.primary else Color.Transparent, Material4Tokens.effects(), label = "m4_day")
    Box(
        modifier
            .height(44.dp)
            .selectable(selected, null, indication = null, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        val shape = m4Shape(14.dp)
        Box(
            Modifier.size(40.dp).background(body, shape).then(if (today) Modifier.border(1.5.dp, colors.primary, shape) else Modifier),
            contentAlignment = Alignment.Center
        ) {
            Text("${date.day}", Modifier.clearAndSetSemantics {}, color = if (selected) colors.onPrimary else colors.onSurface, style = MaterialTheme.typography.bodyLarge)
        }
    }
}
