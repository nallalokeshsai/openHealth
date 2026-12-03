package app.openhealth.ui.screens.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.clickable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import app.openhealth.ui.R
import app.openhealth.ui.components.OhIconButton
import app.openhealth.ui.components.OhModalSheet
import app.openhealth.ui.components.ohClickable
import app.openhealth.ui.components.rememberInteraction
import app.openhealth.ui.icons.OhIcons
import app.openhealth.ui.theme.OhTheme
import app.openhealth.ui.theme.OhWeight
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.WeekFields

private const val DAYS_IN_WEEK = 7
private const val YEAR_COLUMNS = 4
private const val YEAR_ROWS_VISIBLE = 6

/**
 * A calendar sheet for picking one date: month grid with previous/next arrows and a
 * year list behind the month title, so a birth date is three taps instead of typing a
 * format. Days outside [min]..[max] are dimmed and cannot be chosen.
 */
@Composable
fun CalendarSheet(
    visible: Boolean,
    title: String,
    selected: LocalDate?,
    min: LocalDate,
    max: LocalDate,
    onPick: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    startAt: LocalDate = max,
) {
    if (!visible) return
    val locale = observedLocale()
    val anchor = (selected ?: startAt).coerceIn(min, max)
    var month by remember { mutableStateOf(YearMonth.from(anchor)) }
    var choosing by remember { mutableStateOf<LocalDate?>(selected) }
    var yearMode by remember { mutableStateOf(false) }
    val pickYear = stringResource(R.string.onb_calendar_pick_year)
    val minMonth = YearMonth.from(min)
    val maxMonth = YearMonth.from(max)
    OhModalSheet(
        visible = true,
        onDismiss = onDismiss,
        title = title,
        primaryLabel = stringResource(R.string.onb_birth_select),
        primaryEnabled = choosing != null,
        onPrimary = { choosing?.let(onPick) },
    ) {
        Column(modifier = Modifier.padding(horizontal = OhTheme.space.s6)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = OhTheme.dims.touchTarget)
                        .semantics {
                            contentDescription = pickYear
                            role = Role.Button
                        }
                        .ohClickable(rememberInteraction(), role = Role.Button) {
                            yearMode = !yearMode
                        },
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        text = month.month.getDisplayName(TextStyle.FULL_STANDALONE, locale) +
                            " " + month.year,
                        style = OhTheme.type.body.copy(fontWeight = OhWeight.semibold),
                        color = OhTheme.colors.label,
                    )
                }
                OhIconButton(
                    icon = OhIcons.chevronLeft,
                    contentDescription = stringResource(R.string.onb_calendar_prev),
                    enabled = !yearMode && month > minMonth,
                    onClick = { month = month.minusMonths(1) },
                )
                OhIconButton(
                    icon = OhIcons.chevronRight,
                    contentDescription = stringResource(R.string.onb_calendar_next),
                    enabled = !yearMode && month < maxMonth,
                    onClick = { month = month.plusMonths(1) },
                )
            }
            Spacer8()
            if (yearMode) {
                YearGrid(
                    current = month.year,
                    from = min.year,
                    to = max.year,
                    onPick = { year ->
                        month = YearMonth.of(year, month.monthValue)
                            .coerceIn(minMonth, maxMonth)
                        yearMode = false
                    },
                )
            } else {
                MonthGrid(
                    month = month,
                    selected = choosing,
                    min = min,
                    max = max,
                    onPick = { choosing = it },
                )
            }
            Spacer8()
        }
    }
}

@Composable
private fun Spacer8() {
    Box(modifier = Modifier.height(OhTheme.space.s3))
}

@Composable
private fun MonthGrid(
    month: YearMonth,
    selected: LocalDate?,
    min: LocalDate,
    max: LocalDate,
    onPick: (LocalDate) -> Unit,
) {
    val locale = observedLocale()
    val firstDay = WeekFields.of(locale).firstDayOfWeek
    val weekdays = (0 until DAYS_IN_WEEK).map { firstDay.plus(it.toLong()) }
    val lead = (month.atDay(1).dayOfWeek.value - firstDay.value + DAYS_IN_WEEK) % DAYS_IN_WEEK
    val cells: List<LocalDate?> = List(lead) { null } +
        (1..month.lengthOfMonth()).map { month.atDay(it) }
    Row(modifier = Modifier.fillMaxWidth()) {
        weekdays.forEach { day ->
            Text(
                text = day.getDisplayName(TextStyle.NARROW, locale),
                style = OhTheme.type.footnote,
                color = OhTheme.colors.label3,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
        }
    }
    Spacer8()
    cells.chunked(DAYS_IN_WEEK).forEach { week ->
        Row(modifier = Modifier.fillMaxWidth()) {
            week.forEach { date ->
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    if (date != null) {
                        DayCell(
                            date = date,
                            chosen = date == selected,
                            enabled = date in min..max,
                            onClick = { onPick(date) },
                        )
                    }
                }
            }
            repeat(DAYS_IN_WEEK - week.size) { Box(modifier = Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun DayCell(date: LocalDate, chosen: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val colors = OhTheme.colors
    Box(
        modifier = Modifier
            .size(OhTheme.dims.touchTarget)
            .padding(OhTheme.space.s0)
            .clip(CircleShape)
            .background(if (chosen) colors.acc else colors.bgEl)
            .semantics {
                selected = chosen
                role = Role.Button
            }
            .clickable(enabled = enabled, indication = null, interactionSource = rememberInteraction()) {
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = date.dayOfMonth.toString(),
            style = OhTheme.type.callout.copy(
                fontWeight = if (chosen) OhWeight.semibold else OhWeight.regular,
            ),
            color = when {
                chosen -> colors.onAcc
                enabled -> colors.label
                else -> colors.label4
            },
        )
    }
}

@Composable
private fun YearGrid(current: Int, from: Int, to: Int, onPick: (Int) -> Unit) {
    val years = (to downTo from).toList()
    val state = rememberLazyGridState()
    LaunchedEffect(Unit) {
        val index = years.indexOf(current).coerceAtLeast(0)
        state.scrollToItem((index - YEAR_COLUMNS).coerceAtLeast(0))
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(YEAR_COLUMNS),
        state = state,
        modifier = Modifier.fillMaxWidth().height(OhTheme.dims.touchTarget * YEAR_ROWS_VISIBLE),
        verticalArrangement = Arrangement.spacedBy(OhTheme.space.s1),
    ) {
        items(years) { year ->
            val chosen = year == current
            Box(
                modifier = Modifier
                    .heightIn(min = OhTheme.dims.touchTarget)
                    .clip(RoundedCornerShape(OhTheme.radius.full))
                    .background(if (chosen) OhTheme.colors.acc else OhTheme.colors.bgEl)
                    .semantics {
                        selected = chosen
                        role = Role.Button
                    }
                    .clickable(indication = null, interactionSource = rememberInteraction()) {
                        onPick(year)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = year.toString(),
                    style = OhTheme.type.callout.copy(
                        fontWeight = if (chosen) OhWeight.semibold else OhWeight.regular,
                    ),
                    color = if (chosen) OhTheme.colors.onAcc else OhTheme.colors.label,
                )
            }
        }
    }
}

private fun YearMonth.coerceIn(min: YearMonth, max: YearMonth): YearMonth = when {
    this < min -> min
    this > max -> max
    else -> this
}

private fun LocalDate.coerceIn(min: LocalDate, max: LocalDate): LocalDate = when {
    this < min -> min
    this > max -> max
    else -> this
}
