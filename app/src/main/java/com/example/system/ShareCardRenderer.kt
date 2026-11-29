package com.example.system

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.example.domain.CharacterPack
import com.example.domain.DailyActivitySummary
import com.example.domain.ProgressionEngine
import com.example.domain.StrideTask
import com.example.domain.TaskCategory
import com.example.domain.TaskStatus
import com.example.domain.TimeUtils
import com.example.domain.UserProgress
import com.example.domain.WidgetType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object ShareCardRenderer {

    suspend fun shareWidgetCard(
        context: Context,
        widgetType: WidgetType?,
        progress: UserProgress,
        character: CharacterPack,
        tasks: List<StrideTask>,
        dailySummaries: List<DailyActivitySummary>
    ) {
        val uri = withContext(Dispatchers.IO) {
            val bitmap = renderCardBitmap(
                widgetType = widgetType,
                progress = progress,
                character = character,
                tasks = tasks,
                dailySummaries = dailySummaries
            )
            val dir = File(context.cacheDir, "share_cards").apply { mkdirs() }
            val name = widgetType?.name?.lowercase() ?: "stride_profile"
            val file = File(dir, "stride_${name}_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            bitmap.recycle()
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "Stride Progress · ${character.name} · Level ${ProgressionEngine.levelFromXp(progress.overallXp)}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Stride Card"))
    }

    private fun renderCardBitmap(
        widgetType: WidgetType?,
        progress: UserProgress,
        character: CharacterPack,
        tasks: List<StrideTask>,
        dailySummaries: List<DailyActivitySummary>
    ): Bitmap {
        val w = 1080
        val h = 1080
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val isGold = progress.yearlyThemeEnabled
        val bgTop = if (isGold) Color.parseColor("#0B0B0E") else Color.parseColor("#0B0D11")
        val bgBottom = if (isGold) Color.parseColor("#181409") else Color.parseColor("#141923")
        val accent = if (isGold) Color.parseColor("#FACC15") else Color.parseColor("#FC4C02")
        val cyan = if (isGold) Color.parseColor("#E2E8F0") else Color.parseColor("#00D4FF")

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), bgTop, bgBottom, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        // Border frame
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#161C26")
            style = Paint.Style.FILL
        }
        val cardRect = RectF(56f, 56f, w - 56f, h - 56f)
        canvas.drawRoundRect(cardRect, 48f, 48f, cardPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            style = Paint.Style.STROKE
            strokeWidth = 4f
            alpha = 160
        }
        canvas.drawRoundRect(cardRect, 48f, 48f, borderPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 54f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 32f
        }
        val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textSize = 84f
            typeface = Typeface.MONOSPACE
        }

        // Header
        canvas.drawText("STRIDE", 112f, 152f, titlePaint.apply { textSize = 38f; color = accent })
        val cardHeading = widgetType?.title ?: "Athlete Profile"
        canvas.drawText(cardHeading, 112f, 224f, titlePaint.apply { textSize = 58f; color = Color.WHITE })
        canvas.drawText("${character.name} · ${character.tagline.take(44)}", 112f, 276f, subPaint)

        val level = ProgressionEngine.levelFromXp(progress.overallXp)
        val levelTitle = ProgressionEngine.titleForLevel(level)
        val todayKey = TimeUtils.todayLocalDateKey()
        val (disciplineScore, trend) = ProgressionEngine.computeDisciplineScoreAndTrend(
            tasks = tasks,
            dailyStreak = progress.dailyStreak,
            todayDateKey = todayKey
        )

        when (widgetType) {
            WidgetType.STREAK -> {
                canvas.drawText("${progress.dailyStreak} DAYS", 112f, 440f, monoPaint)
                canvas.drawText("Daily Streak · Best ${progress.bestDailyStreak}d", 112f, 500f, subPaint)
                canvas.drawText("Weekly: ${progress.weeklyStreak} wks   |   Monthly: ${progress.monthlyStreak} mos", 112f, 600f, subPaint.apply { color = Color.WHITE })
                canvas.drawText("Yearly Track: ${progress.yearlyDaysAccumulated % 365}/365 days", 112f, 670f, subPaint.apply { color = cyan })
            }
            WidgetType.DISCIPLINE_SCORE -> {
                canvas.drawText("$disciplineScore", 112f, 440f, monoPaint)
                canvas.drawText("30-Day Discipline Rating", 112f, 500f, subPaint)
                drawSparklineOnCanvas(canvas, trend, 112f, 580f, w - 224f, 260f, cyan)
            }
            WidgetType.CATEGORY_SPLIT -> {
                val acMin = tasks.filter { it.status == TaskStatus.COMPLETED && it.category == TaskCategory.ACADEMICS }.sumOf { it.plannedMinutes }
                val spMin = tasks.filter { it.status == TaskStatus.COMPLETED && it.category == TaskCategory.SPORTS }.sumOf { it.plannedMinutes }
                val heMin = tasks.filter { it.status == TaskStatus.COMPLETED && it.category == TaskCategory.HEALTH }.sumOf { it.plannedMinutes }
                canvas.drawText("Academics: ${TimeUtils.formatDurationMinutes(acMin)}", 112f, 430f, titlePaint.apply { textSize = 44f; color = Color.parseColor("#60A5FA") })
                canvas.drawText("Sports: ${TimeUtils.formatDurationMinutes(spMin)}", 112f, 520f, titlePaint.apply { textSize = 44f; color = Color.parseColor("#FC4C02") })
                canvas.drawText("Health: ${TimeUtils.formatDurationMinutes(heMin)}", 112f, 610f, titlePaint.apply { textSize = 44f; color = Color.parseColor("#22C55E") })
            }
            WidgetType.HEATMAP -> {
                canvas.drawText("12-Week Activity Heatmap", 112f, 380f, subPaint.apply { color = Color.WHITE })
                drawHeatmapOnCanvas(canvas, dailySummaries, todayKey, 112f, 440f, accent)
            }
            else -> {
                // Combined profile / level / status / yearly card
                canvas.drawText("LVL $level · $levelTitle", 112f, 410f, monoPaint.apply { textSize = 56f })
                canvas.drawText("XP ${ProgressionEngine.formatCompact(progress.overallXp)}   ·   Discipline $disciplineScore", 112f, 480f, subPaint.apply { color = Color.WHITE })
                canvas.drawText("HP ${progress.hp}/200   ·   SHIELD ${progress.shieldPoints}/1000", 112f, 560f, subPaint.apply { color = cyan })
                canvas.drawText("Streaks: ${progress.dailyStreak}d daily  |  ${progress.weeklyStreak}w weekly  |  ${progress.monthlyStreak}m monthly", 112f, 640f, subPaint.apply { color = Color.parseColor("#94A3B8") })
                drawSparklineOnCanvas(canvas, trend, 112f, 700f, w - 224f, 180f, accent)
            }
        }

        // Footer
        canvas.drawText("Offline Verified · Progress Over Perfection", 112f, h - 108f, subPaint.apply { textSize = 28f; color = Color.parseColor("#64748B") })
        return bmp
    }

    private fun drawSparklineOnCanvas(
        canvas: Canvas,
        values: List<Float>,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        lineColor: Int
    ) {
        if (values.size < 2) return
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = lineColor
            strokeWidth = 8f
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        val minVal = values.minOrNull() ?: 0f
        val maxVal = (values.maxOrNull() ?: 1000f).coerceAtLeast(minVal + 1f)
        val stepX = width / (values.size - 1)
        for (i in 0 until values.size - 1) {
            val x1 = left + i * stepX
            val x2 = left + (i + 1) * stepX
            val y1 = top + height - ((values[i] - minVal) / (maxVal - minVal)) * height
            val y2 = top + height - ((values[i + 1] - minVal) / (maxVal - minVal)) * height
            canvas.drawLine(x1, y1, x2, y2, paint)
        }
    }

    private fun drawHeatmapOnCanvas(
        canvas: Canvas,
        summaries: List<DailyActivitySummary>,
        todayKey: String,
        left: Float,
        top: Float,
        accentColor: Int
    ) {
        val map = summaries.associateBy { it.localDateKey }
        val cellSize = 52f
        val gap = 14f
        val totalDays = 84
        val startKey = TimeUtils.shiftDateKey(todayKey, -(totalDays - 1))
        val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until totalDays) {
            val key = TimeUtils.shiftDateKey(startKey, i)
            val count = map[key]?.completionsCount ?: 0
            val col = i / 7
            val row = i % 7
            cellPaint.color = when {
                count <= 0 -> Color.parseColor("#1E293B")
                count == 1 -> Color.argb(120, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
                count == 2 -> Color.argb(190, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
                else -> accentColor
            }
            val x = left + col * (cellSize + gap)
            val y = top + row * (cellSize + gap)
            canvas.drawRoundRect(RectF(x, y, x + cellSize, y + cellSize), 10f, 10f, cellPaint)
        }
    }
}
