package com.azimulkabir.actua.ui.settings

import com.azimulkabir.actua.ui.components.PageBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.azimulkabir.actua.ui.components.ActuaFilterChip as FilterChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import com.azimulkabir.actua.ui.components.ActuaChoiceGroup
import com.azimulkabir.actua.ui.components.ActuaIconButton as IconButton
import com.azimulkabir.actua.ui.components.ActuaTopBarButton
import com.azimulkabir.actua.ui.components.GroupPosition
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.azimulkabir.actua.ui.components.ActuaLoading
import com.azimulkabir.actua.ui.components.ActuaTabPage
import com.azimulkabir.actua.ui.components.ActuaTextButton as TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.ui.components.ExpressiveCard
import com.azimulkabir.actua.ui.components.RollingAmountText
import com.azimulkabir.actua.ui.components.destructiveTextButtonColors
import com.azimulkabir.actua.ui.navigation.floatingBarClearance
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.schedules.BillCalendarItem
import com.azimulkabir.actua.data.schedules.BillFilter
import com.azimulkabir.actua.data.schedules.BillsCalendarEngine
import com.azimulkabir.actua.data.schedules.BillsTabMode
import com.azimulkabir.actua.data.schedules.DayDate
import com.azimulkabir.actua.data.schedules.PayableFilter
import com.azimulkabir.actua.data.schedules.PayableGroupKind
import com.azimulkabir.actua.data.schedules.PayableSummary
import com.azimulkabir.actua.data.schedules.ScheduleStatus
import com.azimulkabir.actua.ui.components.ActuaCardDivider
import com.azimulkabir.actua.ui.components.ActuaSheetAction
import com.azimulkabir.actua.ui.components.ActuaSheetCard
import com.azimulkabir.actua.ui.components.ActuaSheetContent
import com.azimulkabir.actua.ui.components.ActuaSheetTitle
import com.azimulkabir.actua.ui.components.formatMoneyCents
import com.azimulkabir.actua.ui.theme.DecorativeShape
import com.azimulkabir.actua.ui.theme.MotionSpeed
import com.azimulkabir.actua.ui.theme.actuaMotion
import com.azimulkabir.actua.ui.theme.danger
import com.azimulkabir.actua.ui.theme.isExpressive
import com.azimulkabir.actua.ui.theme.success
import com.azimulkabir.actua.ui.components.ActuaAlertDialog as AlertDialog
import com.azimulkabir.actua.ui.components.ActuaModalBottomSheet as ModalBottomSheet
import com.azimulkabir.actua.ui.components.EmptyStateArt
import java.time.Month
import java.time.format.TextStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun BillsCalendarScreen(
    loadItems: (Int, Int, Boolean) -> List<BillCalendarItem>,
    refreshKey: Int,
    hideDecimalPlaces: Boolean,
    onBack: (() -> Unit)?,
    onAddSchedule: () -> Unit,
    onConfigureCards: () -> Unit,
    onEditSchedule: (String) -> Unit,
    onPost: (String, Boolean) -> Unit,
    onSkip: (String) -> Unit,
    onDelete: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val today = remember { DayDate.today() }
    var month by remember { mutableStateOf(DayDate(today.year, today.month, 1)) }
    var mode by remember { mutableStateOf(BillsTabMode.PAYABLE) }
    var filter by remember { mutableStateOf(BillFilter.ALL) }
    var payableFilter by remember { mutableStateOf(PayableFilter.ALL) }
    var selectedDate by remember { mutableStateOf<DayDate?>(null) }
    var showCalendar by rememberSaveable { mutableStateOf(true) }
    var actionItem by remember { mutableStateOf<BillCalendarItem?>(null) }
    var confirmPayItem by remember { mutableStateOf<BillCalendarItem?>(null) }
    var pendingDelete by remember { mutableStateOf<BillCalendarItem?>(null) }
    val loadedItems by produceState<List<BillCalendarItem>?>(null, month, mode, refreshKey) {
        value = null
        value = withContext(Dispatchers.IO) {
            when (mode) {
                BillsTabMode.PAYABLE -> {
                    val scheduled = loadItems(month.year, month.month, false)
                    val cards = loadItems(month.year, month.month, true)
                    BillsCalendarEngine.mergePayableItems(scheduled, cards)
                }
                BillsTabMode.RECURRING -> loadItems(month.year, month.month, false)
                BillsTabMode.CARD_BILLS -> loadItems(month.year, month.month, true)
            }
        }
    }
    val items = loadedItems.orEmpty()
    val summary = BillsCalendarEngine.summarize(items)
    val payableSummary = BillsCalendarEngine.summarizePayable(items)
    val payableSections = BillsCalendarEngine.groupPayable(items, payableFilter, today)
    val visible = BillsCalendarEngine.filter(items, filter, selectedDate)

    if (onBack != null) PageBackHandler(onBack = onBack)
    ActuaTabPage(
        title = stringResource(R.string.fs_bills),
        modifier = modifier,
        onBack = onBack,
        actions = {
            if (mode == BillsTabMode.PAYABLE) {
                ActuaTopBarButton(
                    onClick = onAddSchedule,
                    position = GroupPosition.Only,
                ) {
                    Icon(Icons.Outlined.Add, stringResource(R.string.fs_add_schedule))
                }
            } else {
                ActuaTopBarButton(
                    onClick = { showCalendar = !showCalendar },
                    position = GroupPosition.First,
                ) {
                    Icon(
                        if (showCalendar) Icons.Filled.CalendarMonth else Icons.Outlined.CalendarMonth,
                        contentDescription = stringResource(
                            if (showCalendar) R.string.fs_hide_calendar else R.string.fs_show_calendar,
                        ),
                        tint = if (showCalendar) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                ActuaTopBarButton(
                    onClick = if (mode == BillsTabMode.RECURRING) onAddSchedule else onConfigureCards,
                    position = GroupPosition.Last,
                ) {
                    Icon(
                        Icons.Outlined.Add,
                        if (mode == BillsTabMode.RECURRING) stringResource(R.string.fs_add_schedule)
                        else stringResource(R.string.fs_configure_cards),
                    )
                }
            }
        },
    ) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = floatingBarClearance() + 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            ActuaChoiceGroup(
                options = BillsTabMode.entries.map { tab ->
                    tab to stringResource(
                        when (tab) {
                            BillsTabMode.PAYABLE -> R.string.fs_payable
                            BillsTabMode.RECURRING -> R.string.fs_calendar_tab
                            BillsTabMode.CARD_BILLS -> R.string.fs_card_bills_short
                        },
                    )
                },
                selected = mode,
                onSelect = { mode = it; selectedDate = null },
            )

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { month = month.addingMonths(-1); selectedDate = null }) {
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, stringResource(R.string.fs_previous_month))
                }
                Text(
                    "${Month.of(month.month).getDisplayName(TextStyle.FULL, locale)} ${month.year}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                val clearedCount = if (mode == BillsTabMode.PAYABLE) payableSummary.paidCount else summary.clearedCount
                val totalCount = if (mode == BillsTabMode.PAYABLE) payableSummary.totalCount else summary.totalCount
                if (totalCount > 0) Text(
                    stringResource(R.string.fs_paid_count, clearedCount, totalCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                IconButton(onClick = { month = month.addingMonths(1); selectedDate = null }) {
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, stringResource(R.string.fs_next_month))
                }
            }

            if (mode == BillsTabMode.PAYABLE) {
                PayableSummaryCard(summary = payableSummary, hideDecimalPlaces = hideDecimalPlaces)

                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PayableFilter.entries.forEach { option ->
                        val label = when (option) {
                            PayableFilter.ALL -> stringResource(R.string.fs_payable_all_count, payableSummary.totalCount)
                            PayableFilter.PENDING -> stringResource(R.string.fs_payable_pending_count, payableSummary.pendingCount)
                            PayableFilter.PAID -> stringResource(R.string.fs_payable_paid_count, payableSummary.paidCount)
                        }
                        FilterChip(
                            selected = payableFilter == option,
                            onClick = { payableFilter = option },
                            label = { Text(label) },
                        )
                    }
                }

                if (loadedItems == null) {
                    Box(Modifier.fillMaxWidth().padding(36.dp), contentAlignment = Alignment.Center) {
                        ActuaLoading()
                    }
                } else if (payableSections.isEmpty()) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (isExpressive()) EmptyStateArt(Icons.Outlined.EventAvailable)
                            else Icon(Icons.Outlined.EventAvailable, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(stringResource(R.string.fs_no_schedules_due), fontWeight = FontWeight.SemiBold)
                            Text(
                                stringResource(R.string.fs_no_filter_matches),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                } else {
                    payableSections.forEach { section ->
                        PayableSectionHeader(
                            kind = section.kind,
                            totalCents = section.totalCents,
                            hideDecimalPlaces = hideDecimalPlaces,
                        )
                        BillList(section.items) { item ->
                            PayableBillRow(
                                item = item,
                                today = today,
                                hideDecimalPlaces = hideDecimalPlaces,
                                onClick = {
                                    if (item.isCreditCard) onConfigureCards()
                                    else item.scheduleId?.let(onEditSchedule)
                                },
                                onLongClick = { actionItem = item },
                                onTogglePaid = {
                                    when {
                                        item.isCreditCard -> onConfigureCards()
                                        item.scheduleId != null && item.isCurrentOccurrence &&
                                            item.status != ScheduleStatus.PAID && item.status != ScheduleStatus.COMPLETED -> {
                                            confirmPayItem = item
                                        }
                                        else -> actionItem = item
                                    }
                                },
                            )
                        }
                    }
                }
            } else {
                AnimatedVisibility(
                    visible = showCalendar,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    SlidingMonth(month) { shownMonth ->
                        BillsCalendarGrid(
                            year = shownMonth.year,
                            month = shownMonth.month,
                            today = today,
                            selectedDate = selectedDate,
                            items = items,
                            onSelect = { selectedDate = if (selectedDate == it) null else it },
                        )
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SummaryMetric(stringResource(R.string.fs_filter_upcoming), summary.upcomingCents,
                        MaterialTheme.colorScheme.primary, hideDecimalPlaces, Modifier.weight(1f))
                    SummaryMetric(stringResource(R.string.fs_overdue), summary.overdueCents,
                        MaterialTheme.colorScheme.error, hideDecimalPlaces, Modifier.weight(1f))
                    SummaryMetric(stringResource(R.string.fs_filter_paid), summary.paidCents,
                        MaterialTheme.colorScheme.success, hideDecimalPlaces, Modifier.weight(1f))
                }

                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BillFilter.entries.forEach { option ->
                        FilterChip(
                            selected = filter == option,
                            onClick = { filter = option },
                            label = { Text(billFilterLabel(option)) },
                        )
                    }
                    selectedDate?.let { day ->
                        FilterChip(selected = true, onClick = { selectedDate = null }, label = {
                            Text(stringResource(R.string.fs_day_filter, day.day))
                        })
                    }
                }

                if (loadedItems == null) {
                    Box(Modifier.fillMaxWidth().padding(36.dp), contentAlignment = Alignment.Center) {
                        ActuaLoading()
                    }
                } else if (visible.isEmpty()) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (isExpressive()) EmptyStateArt(Icons.Outlined.EventAvailable)
                            else Icon(Icons.Outlined.EventAvailable, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                stringResource(
                                    if (mode == BillsTabMode.RECURRING) R.string.fs_no_schedules_due
                                    else R.string.fs_no_card_bills_due,
                                ),
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                stringResource(
                                    if (selectedDate != null) R.string.fs_nothing_scheduled_date
                                    else R.string.fs_no_filter_matches,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                } else BillList(visible) { item ->
                    BillRow(
                        item = item,
                        today = today,
                        hideDecimalPlaces = hideDecimalPlaces,
                        onClick = {
                            if (item.isCreditCard) onConfigureCards()
                            else item.scheduleId?.let(onEditSchedule)
                        },
                        onLongClick = { actionItem = item },
                    )
                }
            }
        }
    }

    confirmPayItem?.let { item ->
        PayableMarkPaidSheet(
            item = item,
            hideDecimalPlaces = hideDecimalPlaces,
            onDismiss = { confirmPayItem = null },
            onPost = { todayOnly ->
                confirmPayItem = null
                item.scheduleId?.let { onPost(it, todayOnly) }
            },
        )
    }

    actionItem?.let { item ->
        BillActionsSheet(
            item = item,
            onDismiss = { actionItem = null },
            onEdit = {
                actionItem = null
                if (item.isCreditCard) onConfigureCards() else item.scheduleId?.let(onEditSchedule)
            },
            onPost = { todayOnly -> actionItem = null; item.scheduleId?.let { onPost(it, todayOnly) } },
            onSkip = { actionItem = null; item.scheduleId?.let(onSkip) },
            onDelete = { actionItem = null; pendingDelete = item },
        )
    }

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.fs_delete_schedule_short_question)) },
            text = { Text(stringResource(R.string.fs_delete_schedule_named, item.title)) },
            confirmButton = {
                TextButton(colors = destructiveTextButtonColors(), onClick = {
                    pendingDelete = null
                    item.scheduleId?.let(onDelete)
                }) { Text(stringResource(R.string.fs_delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text(stringResource(R.string.fs_cancel)) } },
        )
    }
}

/** The [month] grid. In Expressive a new month slides in from the side it lies on. */
@Composable
private fun SlidingMonth(month: DayDate, content: @Composable (DayDate) -> Unit) {
    if (!isExpressive()) {
        content(month)
        return
    }
    val motion = actuaMotion()
    AnimatedContent(
        targetState = month,
        transitionSpec = { motion.pageChange(forward = initialState.daysUntil(targetState) >= 0) },
        label = "billsMonth",
    ) { content(it) }
}

/** The bills, each in its own card in Classic and as the rows of one card in Expressive. */
@Composable
private fun BillList(items: List<BillCalendarItem>, row: @Composable (BillCalendarItem) -> Unit) {
    if (isExpressive()) {
        ExpressiveCard {
            items.forEachIndexed { index, item ->
                if (index > 0) ActuaCardDivider()
                row(item)
            }
        }
        return
    }
    items.forEach { item ->
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer) { row(item) }
    }
}

@Composable
private fun BillsCalendarGrid(
    year: Int,
    month: Int,
    today: DayDate,
    selectedDate: DayDate?,
    items: List<BillCalendarItem>,
    onSelect: (DayDate) -> Unit,
) {
    val byDate = items.groupBy(BillCalendarItem::date)
    val cells = List<DayDate?>(BillsCalendarEngine.leadingEmptyDays(year, month)) { null } +
        BillsCalendarEngine.daysInMonth(year, month)
    val weekdayInitials = stringResource(R.string.fs_weekdays_narrow).split(',')
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(Modifier.fillMaxWidth()) {
                weekdayInitials.forEach { label ->
                    Text(label, style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f))
                }
            }
            cells.chunked(7).forEach { week ->
                Row(Modifier.fillMaxWidth()) {
                    (week + List(7 - week.size) { null }).forEach { day ->
                        if (day == null) Spacer(Modifier.weight(1f).height(44.dp))
                        else CalendarDay(day, day == today, day == selectedDate, byDate[day].orEmpty(),
                            { onSelect(day) }, Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CalendarDay(
    day: DayDate,
    isToday: Boolean,
    isSelected: Boolean,
    items: List<BillCalendarItem>,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    Column(
        modifier.height(44.dp).semantics { selected = isSelected }.combinedClickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            if (isExpressive()) Modifier.size(34.dp).selectedDayBackground(isToday, isSelected)
            else Modifier.size(28.dp).background(
                when { isSelected -> MaterialTheme.colorScheme.primary; isToday -> MaterialTheme.colorScheme.primaryContainer
                    else -> Color.Transparent }, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(day.day.toString(), style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal,
                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.height(6.dp)) {
            items.take(2).forEach { item -> Spacer(Modifier.size(5.dp).background(statusColor(item.status), CircleShape)) }
        }
    }
}

/** Today's circle, which turns into a scalloped shape and takes the main color as its day is chosen. */
@Composable
private fun Modifier.selectedDayBackground(isToday: Boolean, isSelected: Boolean): Modifier {
    val motion = actuaMotion()
    val roundness = animateFloatAsState(if (isSelected) 0f else 1f, motion.spatial(0, MotionSpeed.Fast), label = "dayShape")
    val color by animateColorAsState(
        when {
            isSelected -> MaterialTheme.colorScheme.primary
            isToday -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.primary.copy(alpha = 0f)
        },
        motion.effects(0, MotionSpeed.Fast),
        label = "dayColor",
    )
    return background(color, DecorativeShape.SelectedDay.morphToCircle(remember(roundness) { { roundness.value } }))
}

@Composable
private fun SummaryMetric(title: String, cents: Long, color: Color, hideDecimals: Boolean, modifier: Modifier) {
    Surface(modifier, shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Spacer(Modifier.size(7.dp).background(color, CircleShape))
                Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (isExpressive()) {
                RollingAmountText(
                    formatMoneyCents(cents, hideDecimals),
                    MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    MaterialTheme.colorScheme.onSurface,
                )
            } else Text(formatMoneyCents(cents, hideDecimals), style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BillRow(
    item: BillCalendarItem,
    today: DayDate,
    hideDecimalPlaces: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    Row(
        Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLongClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val paid = isExpressive() && (item.status == ScheduleStatus.PAID || item.status == ScheduleStatus.COMPLETED)
        Surface(
            shape = if (paid) DecorativeShape.Cleared.toShape() else CircleShape,
            color = when {
                paid -> statusColor(item.status).copy(alpha = 0.18f)
                else -> MaterialTheme.colorScheme.surfaceContainerHigh
            },
            modifier = Modifier.size(40.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    when {
                        paid -> Icons.Outlined.Check
                        item.isCreditCard -> Icons.Outlined.CreditCard
                        else -> Icons.Outlined.Repeat
                    },
                    null,
                    tint = statusColor(item.status),
                )
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(item.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(formatMoneyCents(item.amountCents, hideDecimalPlaces), modifier = Modifier.alignByBaseline(),
                    color = when {
                        item.amountCents < 0L -> MaterialTheme.colorScheme.danger
                        item.amountCents > 0L -> MaterialTheme.colorScheme.success
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                )
                Text("·", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.alignByBaseline())
                Text(relativeDueLabel(item, today), style = MaterialTheme.typography.bodySmall, modifier = Modifier.alignByBaseline(),
                    color = statusColor(item.status))
            }
            Text(listOfNotNull(item.categoryName, item.accountName).joinToString(" · "),
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Column(Modifier.padding(horizontal = 9.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(item.date.day.toString().padStart(2, '0'), fontWeight = FontWeight.Bold)
                Text(Month.of(item.date.month).getDisplayName(TextStyle.SHORT, locale).uppercase(locale),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BillActionsSheet(
    item: BillCalendarItem,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onPost: (Boolean) -> Unit,
    onSkip: () -> Unit,
    onDelete: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        ActuaSheetContent {
            ActuaSheetTitle(item.title)
            if (item.scheduleId != null && item.isCurrentOccurrence && item.status != ScheduleStatus.COMPLETED) {
                ActuaSheetCard {
                    ActuaSheetAction(stringResource(R.string.fs_post_transaction), icon = Icons.Outlined.Add, onClick = { onPost(false) })
                    ActuaCardDivider()
                    ActuaSheetAction(stringResource(R.string.fs_post_transaction_today), icon = Icons.Outlined.EventAvailable,
                        onClick = { onPost(true) })
                    if (item.isRecurring) {
                        ActuaCardDivider()
                        ActuaSheetAction(stringResource(R.string.fs_skip_next_date), icon = Icons.Outlined.SkipNext, onClick = onSkip)
                    }
                }
            }
            ActuaSheetCard {
                ActuaSheetAction(
                    stringResource(
                        if (item.isCreditCard) R.string.fs_configure_credit_cards
                        else R.string.fs_edit_schedule_description,
                    ),
                    icon = Icons.Outlined.Edit, onClick = onEdit,
                )
                if (item.scheduleId != null) {
                    ActuaCardDivider()
                    ActuaSheetAction(stringResource(R.string.fs_delete_schedule), icon = Icons.Outlined.DeleteOutline, destructive = true,
                        onClick = onDelete)
                }
            }
        }
    }
}

@Composable
private fun PayableSummaryCard(summary: PayableSummary, hideDecimalPlaces: Boolean) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        stringResource(R.string.fs_payable_total_month),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                    )
                    if (isExpressive()) {
                        RollingAmountText(
                            formatMoneyCents(summary.totalCents, hideDecimalPlaces),
                            MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    } else {
                        Text(
                            formatMoneyCents(summary.totalCents, hideDecimalPlaces),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.2f),
                ) {
                    Text(
                        stringResource(R.string.fs_payable_bills_count, summary.totalCount),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PayableMetricBox(
                    label = stringResource(R.string.fs_payable_pending_count, summary.pendingCount),
                    cents = summary.pendingCents,
                    dotColor = MaterialTheme.colorScheme.tertiary,
                    hideDecimalPlaces = hideDecimalPlaces,
                    modifier = Modifier.weight(1f),
                )
                PayableMetricBox(
                    label = stringResource(R.string.fs_payable_paid_count, summary.paidCount),
                    cents = summary.paidCents,
                    dotColor = MaterialTheme.colorScheme.success,
                    hideDecimalPlaces = hideDecimalPlaces,
                    modifier = Modifier.weight(1f),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.fs_payable_progress),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f),
                    )
                    Text(
                        stringResource(R.string.fs_payable_settled_percent, summary.progressPercent),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                LinearProgressIndicator(
                    progress = { summary.progressFraction },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.16f),
                    strokeCap = StrokeCap.Round,
                )
                Text(
                    if (summary.pendingCents <= 0L && summary.totalCount > 0) {
                        stringResource(R.string.fs_payable_all_settled_caption)
                    } else {
                        stringResource(
                            R.string.fs_payable_remaining_caption,
                            formatMoneyCents(summary.pendingCents, hideDecimalPlaces),
                        )
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                )
            }
        }
    }
}

@Composable
private fun PayableMetricBox(
    label: String,
    cents: Long,
    dotColor: Color,
    hideDecimalPlaces: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.18f),
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Spacer(Modifier.size(7.dp).background(dotColor, CircleShape))
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                formatMoneyCents(cents, hideDecimalPlaces),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PayableSectionHeader(
    kind: PayableGroupKind,
    totalCents: Long,
    hideDecimalPlaces: Boolean,
) {
    val accent = when (kind) {
        PayableGroupKind.OVERDUE -> MaterialTheme.colorScheme.error
        PayableGroupKind.THIS_WEEK -> MaterialTheme.colorScheme.tertiary
        PayableGroupKind.LATER -> MaterialTheme.colorScheme.onSurfaceVariant
        PayableGroupKind.PAID -> MaterialTheme.colorScheme.success
    }
    Row(
        Modifier.fillMaxWidth().padding(top = 4.dp, start = 2.dp, end = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(
                when (kind) {
                    PayableGroupKind.OVERDUE -> R.string.fs_payable_group_overdue
                    PayableGroupKind.THIS_WEEK -> R.string.fs_payable_group_this_week
                    PayableGroupKind.LATER -> R.string.fs_payable_group_later
                    PayableGroupKind.PAID -> R.string.fs_payable_group_paid
                },
            ),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = accent,
        )
        Text(
            formatMoneyCents(totalCents, hideDecimalPlaces),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = accent,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PayableBillRow(
    item: BillCalendarItem,
    today: DayDate,
    hideDecimalPlaces: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onTogglePaid: () -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val isPaid = item.status == ScheduleStatus.PAID || item.status == ScheduleStatus.COMPLETED
    val isOverdue = !isPaid && (item.status == ScheduleStatus.MISSED || item.date < today)
    val badgeColor = when {
        isPaid -> MaterialTheme.colorScheme.success
        isOverdue -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.tertiary
    }
    val badgeText = stringResource(
        when {
            isPaid -> R.string.fs_payable_status_paid
            isOverdue -> R.string.fs_payable_status_overdue
            else -> R.string.fs_payable_status_pending
        },
    )
    val shortDate = "${item.date.day.toString().padStart(2, '0')} ${Month.of(item.date.month).getDisplayName(TextStyle.SHORT, locale)}"

    Row(
        Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLongClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = badgeColor.copy(alpha = 0.14f),
            modifier = Modifier.size(38.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    when {
                        isPaid -> Icons.Outlined.Check
                        item.isCreditCard -> Icons.Outlined.CreditCard
                        else -> Icons.Outlined.Repeat
                    },
                    contentDescription = null,
                    tint = badgeColor,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                item.title,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (isPaid) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    stringResource(R.string.fs_payable_due_on, shortDate),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = badgeColor.copy(alpha = 0.14f),
                ) {
                    Text(
                        badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
            item.accountName?.let { acc ->
                Text(
                    acc,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                formatMoneyCents(item.amountCents, hideDecimalPlaces),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = if (isPaid) MaterialTheme.colorScheme.success else MaterialTheme.colorScheme.danger,
            )
        }
        Surface(
            shape = CircleShape,
            color = if (isPaid) MaterialTheme.colorScheme.success else Color.Transparent,
            border = if (isPaid) null else BorderStroke(2.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .clickable(onClick = onTogglePaid),
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (isPaid) {
                    Icon(
                        Icons.Outlined.Check,
                        contentDescription = stringResource(R.string.fs_payable_status_paid),
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PayableMarkPaidSheet(
    item: BillCalendarItem,
    hideDecimalPlaces: Boolean,
    onDismiss: () -> Unit,
    onPost: (Boolean) -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val shortDate = "${item.date.day.toString().padStart(2, '0')} ${Month.of(item.date.month).getDisplayName(TextStyle.SHORT, locale)}"
    ModalBottomSheet(onDismissRequest = onDismiss) {
        ActuaSheetContent {
            ActuaSheetTitle(stringResource(R.string.fs_payable_mark_paid_title))
            Text(
                "${item.title} · ${formatMoneyCents(item.amountCents, hideDecimalPlaces)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            ActuaSheetCard {
                ActuaSheetAction(
                    stringResource(R.string.fs_post_transaction_today),
                    icon = Icons.Outlined.EventAvailable,
                    onClick = { onPost(true) },
                )
                ActuaCardDivider()
                ActuaSheetAction(
                    stringResource(R.string.fs_payable_post_scheduled, shortDate),
                    icon = Icons.Outlined.Check,
                    onClick = { onPost(false) },
                )
            }
        }
    }
}

@Composable
private fun billFilterLabel(option: BillFilter): String = stringResource(
    when (option) {
        BillFilter.ALL -> R.string.fs_filter_all
        BillFilter.UPCOMING -> R.string.fs_filter_upcoming
        BillFilter.OVERDUE -> R.string.fs_filter_overdue
        BillFilter.PAID -> R.string.fs_filter_paid
    },
)

/** Localized "Paid"/"Overdue by N days"/"Due …" text for a calendar card (mirrors BillCalendarItem). */
@Composable
private fun relativeDueLabel(item: BillCalendarItem, today: DayDate): String {
    if (item.status == ScheduleStatus.PAID) return stringResource(R.string.fs_status_paid)
    if (item.status == ScheduleStatus.COMPLETED) return stringResource(R.string.fs_status_completed)
    if (item.isPartlyPaid) return stringResource(R.string.fs_status_partly_paid)
    val days = today.daysUntil(item.date)
    return when {
        days < -1 -> pluralStringResource(R.plurals.fs_overdue_by_days, -days, -days)
        days == -1 -> pluralStringResource(R.plurals.fs_overdue_by_days, 1, 1)
        days == 0 -> stringResource(R.string.fs_due_today)
        days == 1 -> stringResource(R.string.fs_due_tomorrow)
        else -> pluralStringResource(R.plurals.fs_due_in_days, days, days)
    }
}

@Composable
private fun statusColor(status: ScheduleStatus): Color = when (status) {
    ScheduleStatus.MISSED -> MaterialTheme.colorScheme.error
    ScheduleStatus.PAID, ScheduleStatus.COMPLETED -> MaterialTheme.colorScheme.success
    ScheduleStatus.DUE -> MaterialTheme.colorScheme.tertiary
    else -> MaterialTheme.colorScheme.primary
}
