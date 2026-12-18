package cz.pronounce

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/** Daily goal, today's progress, streaks, and a calendar: green days met the goal, red days didn't. */
@Composable
fun DailyScreen(daily: DailyLog) {
    daily.version // refresh when it changes
    val history = daily.load()
    val today = daily.today()
    val todayEntry = history.entry(today)
    var month by remember { mutableStateOf(YearMonth.from(today)) }
    var selected by remember { mutableStateOf<LocalDate?>(null) }

    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Daily practice", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)

        // Today
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("Today", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Text(
                        "${todayEntry.count} / ${history.goal}",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (todayEntry.met) ScoreGreen else MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                LinearProgressIndicator(
                    progress = { (todayEntry.count.toFloat() / history.goal).coerceAtMost(1f) },
                    color = if (todayEntry.met) ScoreGreen else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).height(10.dp).clip(CircleShape),
                )
                Text(
                    if (todayEntry.met) "Goal reached. Nice work!"
                    else "${history.goal - todayEntry.count} more exercises to reach today's goal.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceAround) {
                    BigNumber("${history.streak(today)}", "day streak")
                    BigNumber("${history.bestStreak(today)}", "best streak")
                    val (met, counted) = history.monthTally(today.year, today.monthValue, today)
                    BigNumber("$met/$counted", "days this month")
                }
            }
        }

        // Goal
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Daily goal", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Exercises a day. Every try counts as one.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                FilledTonalIconButton(
                    onClick = { daily.setGoal(history.goal - DailyLog.GOAL_STEP) },
                    enabled = history.goal > DailyLog.MIN_GOAL,
                ) { Icon(Icons.Filled.Remove, "Lower goal") }
                Text(
                    "${history.goal}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(56.dp),
                )
                FilledTonalIconButton(
                    onClick = { daily.setGoal(history.goal + DailyLog.GOAL_STEP) },
                    enabled = history.goal < DailyLog.MAX_GOAL,
                ) { Icon(Icons.Filled.Add, "Raise goal") }
            }
        }

        // Calendar
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
            Column(Modifier.fillMaxWidth().padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { month = month.minusMonths(1); selected = null }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Previous month")
                    }
                    Text(
                        month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)),
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = { month = month.plusMonths(1); selected = null },
                        enabled = month < YearMonth.from(today),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Next month")
                    }
                }
                MonthGrid(month, history, today, selected) { selected = if (selected == it) null else it }
                Spacer(Modifier.height(8.dp))
                val sel = selected
                if (sel != null) {
                    val e = history.entry(sel)
                    val label = sel.format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.ENGLISH))
                    val what = when (history.status(sel, today)) {
                        DayStatus.MET -> "${e.count} of ${e.goal}: goal met"
                        DayStatus.MISSED -> "${e.count} of ${e.goal}: not enough"
                        DayStatus.TODAY -> "${e.count} of ${e.goal} so far"
                        DayStatus.NONE -> "Not tracked"
                    }
                    Text("$label · $what", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 4.dp))
                } else {
                    Legend()
                }
            }
        }
    }
}

@Composable
private fun MonthGrid(
    month: YearMonth,
    history: History,
    today: LocalDate,
    selected: LocalDate?,
    onSelect: (LocalDate) -> Unit,
) {
    val week = DayOfWeek.entries // Monday first
    Row(Modifier.fillMaxWidth()) {
        week.forEach {
            Text(
                it.getDisplayName(TextStyle.NARROW, Locale.ENGLISH),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
        }
    }
    val lead = month.atDay(1).dayOfWeek.value - 1
    val cells = List(lead) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
    cells.chunked(7).forEach { row ->
        Row(Modifier.fillMaxWidth()) {
            for (i in 0 until 7) {
                Box(Modifier.weight(1f).aspectRatio(1f).padding(3.dp), contentAlignment = Alignment.Center) {
                    row.getOrNull(i)?.let { DayCell(it, history.status(it, today), it == selected, onSelect) }
                }
            }
        }
    }
}

@Composable
private fun DayCell(day: LocalDate, status: DayStatus, selected: Boolean, onSelect: (LocalDate) -> Unit) {
    val (bg, fg) = when (status) {
        DayStatus.MET -> ScoreGreen to Color.White
        DayStatus.MISSED -> ScoreRed to Color.White
        DayStatus.TODAY -> Color.Transparent to MaterialTheme.colorScheme.primary
        DayStatus.NONE -> Color.Transparent to MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
    }
    var m = Modifier.size(40.dp).clip(CircleShape).background(bg)
    if (status == DayStatus.TODAY) m = m.border(BorderStroke(2.dp, MaterialTheme.colorScheme.primary), CircleShape)
    if (selected) m = m.border(BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface), CircleShape)
    if (status != DayStatus.NONE) m = m.clickable { onSelect(day) }
    Box(m, contentAlignment = Alignment.Center) {
        Text(
            "${day.dayOfMonth}",
            color = fg,
            fontWeight = if (status == DayStatus.NONE) FontWeight.Normal else FontWeight.Bold,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun Legend() {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        Dot(ScoreGreen); Text(" goal met", style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.width(16.dp))
        Dot(ScoreRed); Text(" not enough", style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.width(16.dp))
        Text("Tap a day for details", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Dot(color: Color) = Box(Modifier.size(10.dp).clip(CircleShape).background(color))

@Composable
private fun BigNumber(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.bodySmall)
    }
}
