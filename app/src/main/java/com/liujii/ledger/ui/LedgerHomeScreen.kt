package com.liujii.ledger.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Book
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.SouthWest
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liujii.ledger.LedgerViewModel
import com.liujii.ledger.data.*
import java.time.YearMonth
import java.time.ZoneId
import java.time.LocalDate

@Composable
fun HomeScreen(vm: LedgerViewModel, onSeeAll: () -> Unit, onManageBudget: () -> Unit,
    onManageAccounts: () -> Unit, onAdd: () -> Unit = {}) {
    val all by vm.transactions.collectAsState()
    val books by vm.accounts.collectAsState()
    val transfers by vm.transfers.collectAsState()
    val budgets by vm.budgets.collectAsState()
    val recurring by vm.recurring.collectAsState()
    val today = rememberCurrentDate()
    val month = YearMonth.from(today)
    val zone = ZoneId.systemDefault()
    val summary = remember(all, month, zone) { statisticsSummary(all, month.atDay(1), month.atEndOfMonth(), zone) }
    val trail = remember(summary.rows, today, zone) {
        if (summary.rows.isEmpty()) emptyList() else statisticsChartSeries(summary.rows, month.atDay(1), today, zone)
            .let { it.income.zip(it.expense) { income, expense -> income - expense } }
    }
    val budget = remember(budgets, month) { budgets.lastOrNull { it.yearMonth == month.toString() && it.categoryId == null } }
    val upcoming = rememberHomeUpcomingRules(recurring, today, zone)
    val recent = remember(all, transfers) {
        (all.map { it.occurredAt to it } + transfers.map { it.occurredAt to it }).sortedByDescending { it.first }.take(5)
    }
    var editing by remember { mutableStateOf<TransactionRow?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    val postingIds by vm.postingRuleIds
    LaunchedEffect(all.isNotEmpty(), today) { vm.refreshBackupStatus(all.isNotEmpty()) }
    LedgerHomeContent(today,summary,trail,budget,recent,books.size,upcoming,postingIds,
        onSeeAll,onManageBudget,onManageAccounts,onAdd,onEdit={editing=it},onPostRule={rule->
            vm.postRecurring(rule,onError={message=it}){inserted->if(!inserted)message="这期账单已经入账，请刷新后查看。"}
        })
    editing?.let { row -> TransactionEditor(vm, row, onDismiss = { editing = null }) }
    message?.let { AlertDialog(onDismissRequest = { message = null }, title = { Text("账单提示") }, text = { Text(it) },
        confirmButton = { TextButton(onClick = { message = null }) { Text("知道了") } }) }
}

@Composable
internal fun rememberHomeUpcomingRules(rules:List<RecurringRuleEntity>,today:LocalDate,zone:ZoneId):List<RecurringRuleEntity> =
    remember(rules,today,zone) {
        rules.filter { it.isEffective() && java.time.Instant.ofEpochMilli(it.nextAt).atZone(zone).toLocalDate() <= today.plusDays(7) }
            .sortedBy { it.nextAt }.take(3)
    }

/** 纯展示层也用于合成截图测试，不需要接触用户数据库。 */
@Composable
internal fun LedgerHomeContent(today:LocalDate,summary:StatisticsSummary,trail:List<Long>,budget:BudgetEntity?,
    recent:List<Pair<Long,Any>>,bookCount:Int,upcoming:List<RecurringRuleEntity>,postingIds:Set<Long>,
    onSeeAll:()->Unit,onManageBudget:()->Unit,onManageAccounts:()->Unit,onAdd:()->Unit,
    onEdit:(TransactionRow)->Unit,onPostRule:(RecurringRuleEntity)->Unit) {
    val month=YearMonth.from(today)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 14.dp, bottom = 32.dp)) {
        Column(Modifier.padding(horizontal = 16.dp)) {
            Row(Modifier.fillMaxWidth().padding(bottom=12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                Text("流迹",Modifier.weight(1f),style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.Bold)
                FilledTonalButton(onClick=onManageAccounts,contentPadding=PaddingValues(horizontal=14.dp),
                    colors=ButtonDefaults.filledTonalButtonColors(containerColor=MaterialTheme.colorScheme.surface,contentColor=MaterialTheme.colorScheme.primary),
                    modifier=Modifier.heightIn(min=48.dp).semantics{contentDescription="管理账本，已启用$bookCount 个"}) {
                    Icon(Icons.Default.Book,null,Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("账本",maxLines=1)
                }
                FilledIconButton(onAdd,Modifier.size(48.dp),shape=CircleShape) { Icon(Icons.Default.Add,"记一笔") }
            }
            LedgerPaper(Modifier.fillMaxWidth()) {
                LedgerCover {
                    FlowRow(Modifier.fillMaxWidth().padding(end = 38.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.Start),
                        verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("本月结余", style = MaterialTheme.typography.labelLarge)
                        Text("${month.year} 年 ${month.monthValue} 月", style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = .85f))
                    }
                    Spacer(Modifier.height(6.dp))
                    LedgerBalance(money(summary.incomeCents - summary.expenseCents))
                }
                Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 12.dp)) {
                    HomeIncomeExpense(summary.incomeCents, summary.expenseCents)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .5f))
                    Spacer(Modifier.height(10.dp))
                    CashTrail(trail, compact = true)
                }
            }
            Spacer(Modifier.height(12.dp))
            GlassCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                SectionHeader("本月预算", "管理", onManageBudget)
                if (budget == null) {
                    Text("尚未设置总预算",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    val remaining = budget.limitCents - summary.expenseCents
                    val pace = remember(summary.expenseCents, budget.limitCents, today) { budgetPace(summary.expenseCents, budget.limitCents, today) }
                    val paceColor = if (pace == BudgetPace.NORMAL) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary
                    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(if (remaining < 0) "已超出 ${money(-remaining)}" else "还可使用 ${money(remaining)}",
                            fontWeight = FontWeight.SemiBold, color = if (remaining < 0) paceColor else MaterialTheme.colorScheme.onSurface)
                        Text(pace.label, Modifier.background(paceColor.copy(alpha = .09f), CircleShape).padding(horizontal = 8.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelMedium, color = paceColor)
                    }
                    BudgetTicks(summary.expenseCents, budget.limitCents, Modifier.padding(top = 10.dp, bottom = 6.dp))
                    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("已用 ${money(summary.expenseCents)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("额度 ${money(budget.limitCents)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            Spacer(Modifier.height(6.dp))
            SectionHeader("最近流水", "查看全部", onSeeAll)
        }
        if (recent.isEmpty()) {
            GlassCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Text("还没有账目", fontWeight = FontWeight.SemiBold)
                FilledTonalButton(onClick = onAdd, modifier = Modifier.padding(top = 8.dp)) {
                    Icon(Icons.Default.Add, null, Modifier.size(18.dp))
                    Text("记下第一笔")
                }
            }
        }
        recent.forEachIndexed { index, (_, movement) ->
            val at = when (movement) { is TransactionRow -> movement.occurredAt; is TransferRow -> movement.occurredAt; else -> 0L }
            val previousAt = recent.getOrNull(index - 1)?.first
            val first = previousAt == null || dateOf(previousAt) != dateOf(at)
            val last = recent.getOrNull(index + 1)?.first?.let { dateOf(it) != dateOf(at) } ?: true
            if (first) {
                Text(dateText(at), Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 4.dp, bottom = 8.dp),
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            val top = if (first) 18.dp else 0.dp
            val bottom = if (last) 18.dp else 0.dp
            Surface(Modifier.padding(horizontal = 16.dp), shape = RoundedCornerShape(top, top, bottom, bottom),
                color = MaterialTheme.colorScheme.surface.copy(alpha = .96f)) {
                Column(Modifier.fillMaxWidth().then(if (movement is TransactionRow) Modifier.clickable { onEdit(movement) } else Modifier).padding(start = 14.dp)) {
                    when (movement) { is TransactionRow -> TransactionCompact(movement, showDate = false); is TransferRow -> TransferCompact(movement) }
                    if (!last) HorizontalDivider(Modifier.padding(start = 48.dp, end = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .45f))
                }
            }
        }
        if (upcoming.isNotEmpty()) Column(Modifier.padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(20.dp))
            SectionHeader("待入账与近期账单")
            GlassCard(Modifier.fillMaxWidth()) {
                upcoming.forEach { rule ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(rule.title, fontWeight = FontWeight.Medium)
                            Text(dateText(rule.nextAt), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        val posting = rule.id in postingIds
                        TextButton(onClick = { onPostRule(rule) }, enabled = !posting) {
                            Icon(Icons.Default.Check, null, Modifier.size(18.dp)); Text(if (posting) "处理中" else "入账")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LedgerBalance(value: String) {
    val style = MaterialTheme.typography.headlineLarge.copy(fontSize = 36.sp, lineHeight = 44.sp,
        fontWeight = FontWeight.Bold, letterSpacing = (-.6).sp, fontFeatureSettings = "tnum")
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // 优先单行，超长金额允许换行，保留分位和负号。
        val width = measurer.measure(value, style, softWrap = false).size.width
        val ratio = (constraints.maxWidth.toFloat() / width).coerceIn(.55f, 1f)
        Text(value, style = style.copy(fontSize = style.fontSize * ratio, lineHeight = style.lineHeight * ratio))
    }
}

@Composable
private fun HomeIncomeExpense(income: Long, expense: Long) {
    val style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum")
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val incomeText = money(income)
        val expenseText = money(expense)
        val widest = maxOf(measurer.measure(incomeText, style, softWrap = false).size.width,
            measurer.measure(expenseText, style, softWrap = false).size.width)
        val stacked = LocalDensity.current.fontScale >= 1.5f || widest * 2 + with(LocalDensity.current) { 30.dp.roundToPx() } > constraints.maxWidth
        val incomePart: @Composable () -> Unit = { HomeAmount("收入", incomeText, MaterialTheme.colorScheme.secondary, Icons.Default.SouthWest, style) }
        val expensePart: @Composable () -> Unit = { HomeAmount("支出", expenseText, MaterialTheme.colorScheme.tertiary, Icons.Default.NorthEast, style) }
        if (stacked) Column(Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { incomePart(); expensePart() }
        else Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(Modifier.weight(1f)) { incomePart() }
            Box(Modifier.width(1.dp).height(45.dp).background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = .5f)))
            Column(Modifier.weight(1f)) { expensePart() }
        }
    }
}

@Composable
private fun HomeAmount(label: String, amount: String, color: Color, icon: ImageVector, style: TextStyle) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Icon(icon, null,
            Modifier.size(18.dp).background(color.copy(alpha = .12f), CircleShape).padding(2.dp), tint = color)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Text(amount, Modifier.padding(top = 2.dp), style = style, color = color)
}
