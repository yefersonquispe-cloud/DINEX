package com.example.dinex

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews

abstract class DinexWidgetProvider : AppWidgetProvider() {
    protected abstract fun build(context: Context, snapshot: DinexWidgetSnapshot, widthDp: Int, heightDp: Int): RemoteViews
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = render(context, manager, ids)
    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) =
        render(context, manager, intArrayOf(id))
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == DinexWidgets.ACTION_TOGGLE_PRIVACY) {
            configureDinexStorage(context)
            toggleDinexWidgetPrivacy()
            DinexWidgets.updateAll(context)
        }
    }

    internal fun renderAll(context: Context, manager: AppWidgetManager) {
        val ids = manager.getAppWidgetIds(ComponentName(context, this::class.java))
        if (ids.isNotEmpty()) render(context, manager, ids)
    }

    private fun render(context: Context, manager: AppWidgetManager, ids: IntArray) {
        configureDinexStorage(context)
        val snapshot = readDinexWidgetSnapshot()
        ids.forEach { id ->
            val options = manager.getAppWidgetOptions(id)
            val width = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250)
            val height = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 170)
            val views = if (snapshot.signedIn) build(context, snapshot, width, height) else DinexWidgets.signedOut(context)
            manager.updateAppWidget(id, views)
        }
    }
}

class DinexBalanceWidget : DinexWidgetProvider() {
    override fun build(context: Context, snapshot: DinexWidgetSnapshot, widthDp: Int, heightDp: Int): RemoteViews {
        val layout = when {
            widthDp >= 250 && heightDp >= LARGE_MIN_HEIGHT -> R.layout.dinex_widget_balance_large
            widthDp >= 250 && heightDp >= 150 -> R.layout.dinex_widget_balance
            else -> R.layout.dinex_widget_balance_compact
        }
        return RemoteViews(context.packageName, layout).apply {
            DinexWidgets.open(context, this, android.R.id.background, null)
            DinexWidgets.bindHeader(context, this, snapshot)
            if (widthDp < 220) setViewVisibility(R.id.widget_streak, View.GONE)
            DinexWidgets.bindBudget(context, this, snapshot)
            setTextViewText(R.id.widget_balance, snapshot.balance)
            setTextViewText(R.id.widget_income, snapshot.monthIncome)
            setTextViewText(R.id.widget_expense, snapshot.monthExpense)
            DinexWidgets.open(context, this, R.id.widget_action_expense, DinexQuickAction.EXPENSE)
            DinexWidgets.open(context, this, R.id.widget_action_income, DinexQuickAction.INCOME)
            DinexWidgets.open(context, this, R.id.widget_action_save, DinexQuickAction.SAVE)
            if (layout == R.layout.dinex_widget_balance_large) bindDetails(context, snapshot, widthDp, heightDp)
        }
    }

    private fun RemoteViews.bindDetails(context: Context, snapshot: DinexWidgetSnapshot, widthDp: Int, heightDp: Int) {
        setTextViewText(R.id.widget_pill_income_value, snapshot.monthIncome)
        setTextViewText(R.id.widget_pill_expense_value, snapshot.monthExpense)
        setTextViewText(R.id.widget_pill_balance_value, snapshot.monthBalance)
        DinexWidgets.textColor(context, this, R.id.widget_pill_balance_value, if (snapshot.monthBalanceNum >= 0) R.color.dinex_widget_income else R.color.dinex_widget_expense)
        val chartBitmap = renderCashFlowBitmap(snapshot, (widthDp - 24).coerceAtLeast(120) * 3, CHART_HEIGHT * 3)
        setImageViewBitmap(R.id.widget_cashflow_chart, chartBitmap)
        val rowsThatFit = ((heightDp - DETAILS_BASE_HEIGHT) / RECENT_ROW_HEIGHT).coerceIn(0, DinexWidgets.RecentRows.size)
        val emptyText = if (snapshot.privateMode) R.string.widget_recent_hidden else R.string.widget_recent_none
        setViewVisibility(R.id.widget_recent_heading, if (rowsThatFit > 0) View.VISIBLE else View.GONE)
        setTextViewText(R.id.widget_recent_empty, context.getString(emptyText))
        setViewVisibility(R.id.widget_recent_empty, if (rowsThatFit > 0 && snapshot.recent.isEmpty()) View.VISIBLE else View.GONE)
        DinexWidgets.RecentRows.forEachIndexed { index, row ->
            val item = snapshot.recent.getOrNull(index)?.takeIf { index < rowsThatFit }
            setViewVisibility(row.root, if (item == null) View.GONE else View.VISIBLE)
            if (item != null) {
                setTextViewText(row.title, item.title)
                setTextViewText(row.detail, item.detail)
                setTextViewText(row.amount, item.amount)
                DinexWidgets.textColor(context, this, row.amount, if (item.income) R.color.dinex_widget_income else R.color.dinex_widget_on_surface)
            }
        }
        DinexWidgets.open(context, this, R.id.widget_cashflow_chart, DinexQuickAction.HISTORY)
    }
    private fun renderCashFlowBitmap(snapshot: DinexWidgetSnapshot, width: Int, height: Int): android.graphics.Bitmap {
        val w = if (width > 0) width else 600
        val h = if (height > 0) height else 240
        val bitmap = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        val gridColor = 0x668A948F.toInt()
        val incomeColor = 0xFF2FB676.toInt()
        val expenseColor = 0xFFE5594F.toInt()
        val lineColor = 0xFF6C70E6.toInt()
        val mid = h / 2f
        val reach = mid * 0.82f
        paint.color = gridColor
        paint.strokeWidth = 2f
        paint.pathEffect = android.graphics.DashPathEffect(floatArrayOf(6f, 8f), 0f)
        canvas.drawLine(0f, mid, w.toFloat(), mid, paint)
        paint.pathEffect = null

        val days = snapshot.cashFlowDays
        if (days.isEmpty()) return bitmap
        val n = days.size.coerceAtLeast(1)
        val slot = w.toFloat() / n
        val barWidth = (slot * 0.52f).coerceIn(3f, 24f)
        val peak = maxOf(days.maxOf { it.income }, days.maxOf { it.expense }).takeIf { it > 0.0 } ?: 1.0
        val maxRun = days.maxOf { kotlin.math.abs(it.runningBalance) }.takeIf { it > 0.0 } ?: 1.0
        val lastPastIndex = days.indexOfLast { it.dateIso <= snapshot.todayIso }
        if (lastPastIndex >= 0) {
            val cx = slot * lastPastIndex + slot / 2f
            paint.style = android.graphics.Paint.Style.FILL
            paint.color = 0x226C70E6
            canvas.drawRoundRect(cx - slot * 0.45f, 0f, cx + slot * 0.45f, h.toFloat(), slot * 0.3f, slot * 0.3f, paint)
        }
        days.forEachIndexed { i, day ->
            val cx = slot * i + slot / 2f
            val future = i > lastPastIndex
            val inH = (day.income / peak * reach).toFloat()
            val outH = (day.expense / peak * reach).toFloat()
            paint.style = android.graphics.Paint.Style.FILL
            if (inH > 0f) {
                paint.color = if (future) (incomeColor and 0x00FFFFFF) or 0x66000000 else incomeColor
                canvas.drawRoundRect(cx - barWidth / 2f, mid - inH, cx + barWidth / 2f, mid, barWidth / 2f, barWidth / 2f, paint)
            }
            if (outH > 0f) {
                paint.color = if (future) (expenseColor and 0x00FFFFFF) or 0x66000000 else expenseColor
                canvas.drawRoundRect(cx - barWidth / 2f, mid, cx + barWidth / 2f, mid + outH, barWidth / 2f, barWidth / 2f, paint)
            }
        }

        if (lastPastIndex >= 1) {
            fun point(i: Int) = android.graphics.PointF(
                slot * i + slot / 2f,
                mid - (days[i].runningBalance.toFloat() / maxRun.toFloat() * reach * 0.7f),
            )
            val path = android.graphics.Path()
            val p0 = point(0)
            path.moveTo(p0.x, p0.y)
            for (i in 1..lastPastIndex) {
                val a = point(i - 1)
                val b = point(i)
                val cx = (a.x + b.x) / 2f
                path.cubicTo(cx, a.y, cx, b.y, b.x, b.y)
            }
            paint.style = android.graphics.Paint.Style.STROKE
            paint.strokeWidth = 4f
            paint.strokeCap = android.graphics.Paint.Cap.ROUND
            paint.color = lineColor
            paint.pathEffect = android.graphics.DashPathEffect(floatArrayOf(12f, 8f), 0f)
            canvas.drawPath(path, paint)
            paint.pathEffect = null

            val last = point(lastPastIndex)
            paint.style = android.graphics.Paint.Style.FILL
            paint.color = 0xFFFFFFFF.toInt()
            canvas.drawCircle(last.x, last.y, 9f, paint)
            paint.color = lineColor
            canvas.drawCircle(last.x, last.y, 6f, paint)
        }
        return bitmap
    }

    private companion object {
        const val LARGE_MIN_HEIGHT = 420
        const val CHART_HEIGHT = 60
        const val DETAILS_BASE_HEIGHT = 428
        const val RECENT_ROW_HEIGHT = 56
    }
}

class DinexBudgetWidget : DinexWidgetProvider() {
    override fun build(context: Context, snapshot: DinexWidgetSnapshot, widthDp: Int, heightDp: Int) =
        RemoteViews(context.packageName, if (heightDp >= 185) R.layout.dinex_widget_budget else R.layout.dinex_widget_budget_compact).apply {
            DinexWidgets.open(context, this, android.R.id.background, DinexQuickAction.PLAN)
            DinexWidgets.open(context, this, R.id.widget_action_expense, DinexQuickAction.EXPENSE)
            DinexWidgets.bindBudget(context, this, snapshot, compactToday = true)
            setViewVisibility(R.id.widget_today, if (heightDp >= 150) View.VISIBLE else View.GONE)
            val active = if (snapshot.overBudget) R.id.widget_ring_over else R.id.widget_ring
            setViewVisibility(R.id.widget_ring, if (snapshot.overBudget) View.GONE else View.VISIBLE)
            setViewVisibility(R.id.widget_ring_over, if (snapshot.overBudget) View.VISIBLE else View.GONE)
            setProgressBar(active, 100, snapshot.todayPercent.coerceIn(0, 100), false)
            setTextViewText(R.id.widget_ring_percent, if (snapshot.privateMode) "••" else "${snapshot.todayPercent}%")
        }
}

class DinexGoalsWidget : DinexWidgetProvider() {
    override fun build(context: Context, snapshot: DinexWidgetSnapshot, widthDp: Int, heightDp: Int) =
        RemoteViews(context.packageName, R.layout.dinex_widget_goals).apply {
            DinexWidgets.open(context, this, android.R.id.background, DinexQuickAction.GOALS)
            DinexWidgets.open(context, this, R.id.widget_action_save, DinexQuickAction.SAVE)
            DinexWidgets.bindHeader(context, this, snapshot)
            setTextViewText(R.id.widget_savings, snapshot.savings)
            setViewVisibility(R.id.widget_goals_empty, if (snapshot.goals.isEmpty()) View.VISIBLE else View.GONE)
            setViewVisibility(R.id.widget_goals_spacer, if (snapshot.goals.isEmpty()) View.GONE else View.VISIBLE)
            val visibleRows = if (heightDp >= 190) 3 else 2
            DinexWidgets.GoalRows.forEachIndexed { index, row ->
                val goal = snapshot.goals.getOrNull(index)?.takeIf { index < visibleRows }
                setViewVisibility(row.root, if (goal == null) View.GONE else View.VISIBLE)
                if (goal != null) {
                    setTextViewText(row.name, goal.name)
                    setTextViewText(row.saved, goal.saved)
                    setTextViewText(row.percent, goal.percent?.let { "$it%" } ?: context.getString(R.string.widget_no_target))
                    setProgressBar(row.bar, 100, goal.percent ?: 0, false)
                }
            }
        }
}

internal object DinexWidgets {
    const val ACTION_TOGGLE_PRIVACY = "com.example.dinex.TOGGLE_WIDGET_PRIVACY"
    const val EXTRA_ACTION = "com.example.dinex.WIDGET_ACTION"

    class RecentRow(val root: Int, val title: Int, val detail: Int, val amount: Int)
    class GoalRow(val root: Int, val name: Int, val saved: Int, val percent: Int, val bar: Int)

    val RecentRows = listOf(
        RecentRow(R.id.widget_recent_0, R.id.widget_recent_title_0, R.id.widget_recent_detail_0, R.id.widget_recent_amount_0),
        RecentRow(R.id.widget_recent_1, R.id.widget_recent_title_1, R.id.widget_recent_detail_1, R.id.widget_recent_amount_1),
        RecentRow(R.id.widget_recent_2, R.id.widget_recent_title_2, R.id.widget_recent_detail_2, R.id.widget_recent_amount_2),
    )
    val GoalRows = listOf(
        GoalRow(R.id.widget_goal_0, R.id.widget_goal_name_0, R.id.widget_goal_saved_0, R.id.widget_goal_percent_0, R.id.widget_goal_bar_0),
        GoalRow(R.id.widget_goal_1, R.id.widget_goal_name_1, R.id.widget_goal_saved_1, R.id.widget_goal_percent_1, R.id.widget_goal_bar_1),
        GoalRow(R.id.widget_goal_2, R.id.widget_goal_name_2, R.id.widget_goal_saved_2, R.id.widget_goal_percent_2, R.id.widget_goal_bar_2),
    )
    fun updateAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        listOf(DinexBalanceWidget(), DinexBudgetWidget(), DinexGoalsWidget()).forEach { it.renderAll(context, manager) }
    }
    fun signedOut(context: Context) = RemoteViews(context.packageName, R.layout.dinex_widget_signed_out).apply {
        open(context, this, android.R.id.background, null)
    }

    fun open(context: Context, views: RemoteViews, viewId: Int, action: DinexQuickAction?) {
        val intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        action?.let { intent.putExtra(EXTRA_ACTION, it.name) }
        val pending = PendingIntent.getActivity(context, (action?.ordinal ?: -1) + 1, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        views.setOnClickPendingIntent(viewId, pending)
    }

    fun bindHeader(context: Context, views: RemoteViews, snapshot: DinexWidgetSnapshot) = with(views) {
        setViewVisibility(R.id.widget_streak, if (snapshot.streakDays > 0) View.VISIBLE else View.GONE)
        setTextViewText(R.id.widget_streak, snapshot.streakLabel)
        setImageViewResource(R.id.widget_eye, if (snapshot.privateMode) R.drawable.ic_widget_eye_off else R.drawable.ic_widget_eye)
        val toggle = Intent(context, DinexBalanceWidget::class.java).setAction(ACTION_TOGGLE_PRIVACY)
        setOnClickPendingIntent(R.id.widget_eye, PendingIntent.getBroadcast(context, 100, toggle, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
    }

    fun textColor(context: Context, views: RemoteViews, viewId: Int, colorRes: Int) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            views.setColor(viewId, "setTextColor", colorRes)
        } else {
            views.setTextColor(viewId, context.getColor(colorRes))
        }
    }
    fun bindBudget(context: Context, views: RemoteViews, snapshot: DinexWidgetSnapshot, compactToday: Boolean = false) = with(views) {
        val today = if (compactToday) "${snapshot.todaySpent} de ${snapshot.dailyLimit}" else "Hoy ${snapshot.todaySpent} de ${snapshot.dailyLimit}"
        setTextViewText(R.id.widget_today, today.replace("S/ ", "S/ "))
        setTextViewText(R.id.widget_status, snapshot.todayStatus.replace("S/ ", "S/ "))
        textColor(context, this, R.id.widget_status, if (snapshot.overBudget) R.color.dinex_widget_expense else R.color.dinex_widget_income)
        setViewVisibility(R.id.widget_budget_bar, if (snapshot.overBudget) View.GONE else View.VISIBLE)
        setViewVisibility(R.id.widget_budget_bar_over, if (snapshot.overBudget) View.VISIBLE else View.GONE)
        setProgressBar(if (snapshot.overBudget) R.id.widget_budget_bar_over else R.id.widget_budget_bar, 100, snapshot.todayPercent.coerceIn(0, 100), false)
    }
}
