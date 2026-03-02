package com.nasiwak.lifewallpaperengine.wallpaper

import android.app.WallpaperManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Build
import android.text.TextPaint
import android.util.Size
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.ListenableWorker
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.nasiwak.lifewallpaperengine.data.WallpaperConfigStore
import com.nasiwak.lifewallpaperengine.model.DaysLayoutMode
import com.nasiwak.lifewallpaperengine.model.WallpaperConfig
import com.nasiwak.lifewallpaperengine.model.WallpaperMode
import com.nasiwak.lifewallpaperengine.model.WallpaperTarget
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object WallpaperApplier {
    suspend fun apply(context: Context, config: WallpaperConfig): kotlin.Result<Unit> = withContext(Dispatchers.Default) {
        runCatching {
            val size = DisplaySizeResolver.resolve(context, config)
            val bitmap = WallpaperRenderer.render(config = config, width = size.width, height = size.height)
            val manager = WallpaperManager.getInstance(context)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                val which = when (config.target) {
                    WallpaperTarget.HOME -> WallpaperManager.FLAG_SYSTEM
                    WallpaperTarget.LOCK -> WallpaperManager.FLAG_LOCK
                    WallpaperTarget.BOTH -> WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
                }
                manager.setBitmap(bitmap, null, true, which)
            } else {
                manager.setBitmap(bitmap)
            }
            Unit
        }
    }
}

object WallpaperScheduler {
    private const val UNIQUE_WORK_NAME = "daily_wallpaper_refresh"

    fun update(context: Context, config: WallpaperConfig) {
        if (config.scheduleEnabled) {
            schedule(context, config)
        } else {
            cancel(context)
        }
    }

    fun schedule(context: Context, config: WallpaperConfig) {
        val work = OneTimeWorkRequestBuilder<WallpaperUpdateWorker>()
            .setInitialDelay(delayUntilNextRun(config))
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            UNIQUE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            work,
        )
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME)
    }

    fun nextRun(config: WallpaperConfig, now: ZonedDateTime = ZonedDateTime.now()): ZonedDateTime {
        var next = now.withHour(config.scheduleHour).withMinute(config.scheduleMinute).withSecond(0).withNano(0)
        if (!next.isAfter(now)) {
            next = next.plusDays(1)
        }
        return next
    }

    private fun delayUntilNextRun(config: WallpaperConfig): Duration =
        Duration.between(ZonedDateTime.now(), nextRun(config))
}

class WallpaperUpdateWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {
    override suspend fun doWork(): ListenableWorker.Result {
        val config = WallpaperConfigStore.load(applicationContext)
        if (!config.scheduleEnabled) {
            return ListenableWorker.Result.success()
        }

        val applied = WallpaperApplier.apply(applicationContext, config)
        return if (applied.isSuccess) {
            WallpaperScheduler.schedule(applicationContext, config)
            ListenableWorker.Result.success()
        } else {
            ListenableWorker.Result.retry()
        }
    }
}

class WallpaperRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val config = WallpaperConfigStore.load(context)
        WallpaperScheduler.update(context, config)
    }
}

private object DisplaySizeResolver {
    fun resolve(context: Context, config: WallpaperConfig): Size {
        val metrics = context.resources.displayMetrics
        val screenWidth = metrics.widthPixels
        val screenHeight = metrics.heightPixels
        val targetWidth = config.deviceProfile.width
        val targetHeight = config.deviceProfile.height
        val width = if (targetWidth > 0) targetWidth else screenWidth
        val height = if (targetHeight > 0) targetHeight else screenHeight
        return Size(width, height)
    }
}

object WallpaperRenderer {
    fun render(
        config: WallpaperConfig,
        width: Int,
        height: Int,
        now: ZonedDateTime = ZonedDateTime.now(),
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(parseColor(config.palette.background))

        when (config.wallpaperMode) {
            WallpaperMode.YEAR_MONTHS -> drawYearMonths(canvas, config, width, height, now)
            WallpaperMode.YEAR_QUARTERS -> drawYearQuarters(canvas, config, width, height, now)
            WallpaperMode.YEAR_DAYS -> drawYearDays(canvas, config, width, height, now)
            WallpaperMode.LIFE -> drawLife(canvas, config, width, height, now)
        }
        return bitmap
    }

    private fun drawYearQuarters(
        canvas: Canvas,
        config: WallpaperConfig,
        width: Int,
        height: Int,
        now: ZonedDateTime,
    ) {
        val today = now.toLocalDate()
        val currentYear = today.year
        val aspectRatio = height.toFloat() / width.toFloat()
        val topPadding = if (aspectRatio > 2f) max(config.topPaddingRatio, 0.28f) else config.topPaddingRatio
        val sidePadding = when {
            aspectRatio > 2.1f -> min(config.sidePaddingRatio, 0.12f)
            aspectRatio > 2f -> min(config.sidePaddingRatio, 0.15f)
            else -> config.sidePaddingRatio
        }

        val safeTop = height * topPadding
        val safeBottom = height * config.bottomPaddingRatio
        val safeHeight = height - safeTop - safeBottom
        val paddingX = width * sidePadding
        val availableWidth = width - (paddingX * 2f)
        val monthModeCellWidth = availableWidth / 3f
        val monthModeMaxDotSizeH = monthModeCellWidth / 8f
        val monthModeMaxMonthBlockHeight = safeHeight / 4f
        val monthModeMaxDotSizeV = monthModeMaxMonthBlockHeight / 9f
        val monthModeDotSize = min(min(monthModeMaxDotSizeH, monthModeMaxDotSizeV), 20f)
        val monthModeStatsFontSize = monthModeDotSize * 1.6f
        val quarterGap = 0f
        val quarterWidth = (availableWidth - quarterGap) / 2f
        val quarterHeight = (safeHeight - quarterGap) / 2f
        val innerPadding = quarterWidth * 0.012f
        val monthGridWidth = quarterWidth - (2f * innerPadding)
        val maxDotWidth = monthGridWidth / 8f
        val maxDotHeight = quarterHeight / 33f
        val dotSize = min(min(maxDotWidth, maxDotHeight), monthModeDotSize)
        val dotGap = dotSize * 0.42f
        val quarterLabelSize = dotSize * 0.95f
        val monthTopInset = dotSize * 0.12f
        val monthBlockHeight = monthTopInset + dotSize + (6f * dotSize) + (5f * dotGap)
        val monthGap = dotSize * 0.09f
        val quarterGridWidth = (7f * dotSize) + (6f * dotGap)
        val quarterContentHeight = (3f * monthBlockHeight) + (2f * monthGap)
        val quarterHorizontalSlack = max(0f, monthGridWidth - quarterGridWidth)
        val quarterVerticalSlack = max(0f, quarterHeight - quarterContentHeight)
        val targetCenterGap = dotSize * 3f
        val currentHorizontalGap = innerPadding * 2f
        val horizontalCenterInset = min(quarterHorizontalSlack, max(0f, (targetCenterGap - currentHorizontalGap) / 2f))
        val verticalCenterInset = min(quarterVerticalSlack, targetCenterGap / 2f)
        val statsFontSize = monthModeStatsFontSize
        val statsGapFromQuarterBlocks = dotSize * 4f
        val contentHeight = safeHeight + if (config.showStats) statsFontSize + statsGapFromQuarterBlocks else 0f
        val baseY = max(safeTop * 0.9f, safeTop + ((safeHeight - contentHeight.coerceAtMost(safeHeight)) / 2f))
        val bottomQuarterTop = baseY + quarterHeight + verticalCenterInset
        val bottomQuarterBottom = bottomQuarterTop + quarterContentHeight
        val statsY = bottomQuarterBottom + statsGapFromQuarterBlocks

        for (quarterIndex in 0 until 4) {
            val quarterRow = quarterIndex / 2
            val quarterCol = quarterIndex % 2
            val quarterX = paddingX + (quarterCol * (quarterWidth + quarterGap))
            val quarterY = baseY + (quarterRow * (quarterHeight + quarterGap))
            val horizontalContentOffset = if (quarterCol == 0) {
                quarterHorizontalSlack - horizontalCenterInset
            } else {
                horizontalCenterInset
            }
            val verticalContentOffset = if (quarterRow == 0) {
                quarterVerticalSlack - verticalCenterInset
            } else {
                verticalCenterInset
            }
            val quarterLabelX = quarterX + innerPadding + horizontalContentOffset
            val startMonth = quarterIndex * 3

            repeat(3) { monthOffset ->
                val monthIndex = startMonth + monthOffset
                val monthTop = quarterY + verticalContentOffset + (monthOffset * (monthBlockHeight + monthGap))
                val gridStartX = quarterX + innerPadding + horizontalContentOffset
                val gridStartY = monthTop + monthTopInset + dotSize
                val ym = YearMonth.of(currentYear, monthIndex + 1)
                val offset = weekdayOffset(LocalDate.of(currentYear, monthIndex + 1, 1), config.isMondayFirst)

                if (monthOffset == 0) {
                    canvas.drawText(
                        "Q${quarterIndex + 1}",
                        quarterLabelX,
                        gridStartY + (dotSize * 0.32f),
                        textPaint(config.palette.text, quarterLabelSize, true).apply { textAlign = Paint.Align.LEFT },
                    )
                }

                for (cell in 0 until 42) {
                    val dayNumber = cell - offset + 1
                    if (dayNumber !in 1..ym.lengthOfMonth()) continue
                    val row = cell / 7
                    val column = cell % 7
                    val day = LocalDate.of(currentYear, monthIndex + 1, dayNumber)
                    canvas.drawCircle(
                        gridStartX + (column * (dotSize + dotGap)) + (dotSize / 2f),
                        gridStartY + (row * (dotSize + dotGap)) + (dotSize / 2f),
                        dotSize / 2f,
                        fillPaint(dayColor(config, day, today)),
                    )
                }
            }
        }

        if (config.showStats) {
            val totalDays = today.lengthOfYear()
            drawDualToneStats(
                canvas = canvas,
                centerX = width / 2f,
                baselineY = statsY,
                leftText = "${totalDays - today.dayOfYear}d left",
                rightText = "${((today.dayOfYear / totalDays.toFloat()) * 100f).toInt()}%",
                fontSize = statsFontSize,
                currentColor = config.palette.current,
                futureColor = config.palette.future,
                separatorColor = config.palette.text,
            )
        }
    }

    private fun drawYearMonths(
        canvas: Canvas,
        config: WallpaperConfig,
        width: Int,
        height: Int,
        now: ZonedDateTime,
    ) {
        val today = now.toLocalDate()
        val currentYear = today.year
        val aspectRatio = height.toFloat() / width.toFloat()
        val topPadding = if (aspectRatio > 2f) max(config.topPaddingRatio, 0.28f) else config.topPaddingRatio
        val sidePadding = when {
            aspectRatio > 2.1f -> min(config.sidePaddingRatio, 0.12f)
            aspectRatio > 2f -> min(config.sidePaddingRatio, 0.15f)
            else -> config.sidePaddingRatio
        }

        val safeTop = height * topPadding
        val safeBottom = height * config.bottomPaddingRatio
        val safeHeight = height - safeTop - safeBottom
        val paddingX = width * sidePadding
        val availableWidth = width - (paddingX * 2f)
        val cellWidth = availableWidth / 3f
        val maxDotSizeH = cellWidth / 8f
        val maxMonthBlockHeight = safeHeight / 4f
        val maxDotSizeV = maxMonthBlockHeight / 9f
        val dotSize = min(min(maxDotSizeH, maxDotSizeV), 20f)
        val dotGap = dotSize * config.dotSpacingRatio
        val labelSize = dotSize * 1.6f
        val monthBlockHeight = labelSize + dotSize + (6f * dotSize) + (5f * dotGap)
        val rowGap = labelSize
        val statsFontSize = labelSize
        val statsMargin = rowGap * 2.5f
        val gridHeight = (4f * monthBlockHeight) + (3f * rowGap)
        val totalHeight = gridHeight + if (config.showStats) statsMargin + statsFontSize else 0f
        val startY = max(safeTop * 0.9f, safeTop + ((safeHeight - totalHeight) / 2f))

        val monthLabelPaint = textPaint(config.palette.text, labelSize, true).apply {
            textAlign = Paint.Align.CENTER
        }

        repeat(12) { monthIndex ->
            val colIndex = monthIndex % 3
            val rowIndex = monthIndex / 3
            val monthStartX = paddingX + (colIndex * cellWidth)
            val monthTopY = startY + (rowIndex * (monthBlockHeight + rowGap))
            val labelY = monthTopY + labelSize
            val gridStartX = monthStartX + ((cellWidth - ((7f * dotSize) + (6f * dotGap))) / 2f)
            val gridStartY = labelY + dotSize
            val ym = YearMonth.of(currentYear, monthIndex + 1)
            val offset = weekdayOffset(LocalDate.of(currentYear, monthIndex + 1, 1), config.isMondayFirst)

            canvas.drawText(ym.month.name.take(3), monthStartX + (cellWidth / 2f), labelY, monthLabelPaint)

            for (cell in 0 until 42) {
                val dayNumber = cell - offset + 1
                if (dayNumber !in 1..ym.lengthOfMonth()) continue
                val row = cell / 7
                val column = cell % 7
                val day = LocalDate.of(currentYear, monthIndex + 1, dayNumber)
                val color = dayColor(config, day, today)
                canvas.drawCircle(
                    gridStartX + (column * (dotSize + dotGap)) + (dotSize / 2f),
                    gridStartY + (row * (dotSize + dotGap)) + (dotSize / 2f),
                    dotSize / 2f,
                    fillPaint(color),
                )
            }
        }

        if (config.showStats) {
            val totalDays = today.lengthOfYear()
            drawDualToneStats(
                canvas = canvas,
                centerX = width / 2f,
                baselineY = startY + gridHeight + statsMargin,
                leftText = "${totalDays - today.dayOfYear}d left",
                rightText = "${((today.dayOfYear / totalDays.toFloat()) * 100f).toInt()}%",
                fontSize = statsFontSize,
                currentColor = config.palette.current,
                futureColor = config.palette.future,
                separatorColor = config.palette.text,
            )
        }
    }

    private fun drawYearDays(
        canvas: Canvas,
        config: WallpaperConfig,
        width: Int,
        height: Int,
        now: ZonedDateTime,
    ) {
        val today = now.toLocalDate()
        val currentYear = today.year
        val totalDays = today.lengthOfYear()
        val aspectRatio = height.toFloat() / width.toFloat()
        val topPadding = if (aspectRatio > 2f) max(config.topPaddingRatio, 0.28f) else config.topPaddingRatio
        val sidePadding = when {
            aspectRatio > 2.1f -> min(config.sidePaddingRatio, 0.12f)
            aspectRatio > 2f -> min(config.sidePaddingRatio, 0.15f)
            else -> config.sidePaddingRatio
        }

        val safeTop = height * topPadding
        val safeBottom = height * config.bottomPaddingRatio
        val safeHeight = height - safeTop - safeBottom
        val paddingX = width * sidePadding
        val availableWidth = width - (paddingX * 2f)
        val colsPerRow = 14
        val startOffset = if (config.daysLayoutMode == DaysLayoutMode.CALENDAR) {
            weekdayOffset(LocalDate.of(currentYear, 1, 1), config.isMondayFirst)
        } else {
            0
        }

        val rows = ceil((startOffset + totalDays) / colsPerRow.toFloat()).toInt()
        val maxDotSizeH = availableWidth / colsPerRow
        val maxDotSizeV = safeHeight / (rows + 2f)
        val dotSize = min(maxDotSizeH, maxDotSizeV) * 0.7f
        val dotGap = dotSize * config.dotSpacingRatio * 0.5f
        val gridWidth = colsPerRow * (dotSize + dotGap) - dotGap
        val gridHeight = rows * (dotSize + dotGap) - dotGap
        val statsFontSize = dotSize * 0.8f
        val statsMargin = dotSize * 2f
        val startX = paddingX + ((availableWidth - gridWidth) / 2f)
        val startY = safeTop + ((safeHeight - gridHeight - statsMargin - statsFontSize) / 2f)

        for (dayOfYear in 1..totalDays) {
            val cellIndex = dayOfYear - 1 + startOffset
            val row = cellIndex / colsPerRow
            val col = cellIndex % colsPerRow
            val color = when {
                dayOfYear < today.dayOfYear -> config.palette.past
                dayOfYear == today.dayOfYear -> config.palette.current
                else -> config.palette.future
            }
            canvas.drawCircle(
                startX + (col * (dotSize + dotGap)) + (dotSize / 2f),
                startY + (row * (dotSize + dotGap)) + (dotSize / 2f),
                dotSize / 2f,
                fillPaint(color),
            )
        }

        if (config.showStats) {
            drawDualToneStats(
                canvas = canvas,
                centerX = width / 2f,
                baselineY = startY + gridHeight + statsMargin,
                leftText = "${totalDays - today.dayOfYear}d left",
                rightText = "${((today.dayOfYear / totalDays.toFloat()) * 100f).toInt()}%",
                fontSize = statsFontSize,
                currentColor = config.palette.current,
                futureColor = config.palette.future,
                separatorColor = config.palette.text,
            )
        }
    }

    private fun drawLife(
        canvas: Canvas,
        config: WallpaperConfig,
        width: Int,
        height: Int,
        now: ZonedDateTime,
    ) {
        val totalDots = 4160
        val weeksLived = ChronoUnit.WEEKS.between(config.birthDate, now.toLocalDate()).coerceIn(0, totalDots.toLong()).toInt()
        val aspectRatio = height.toFloat() / width.toFloat()
        val topPadding = if (aspectRatio > 2f) max(config.topPaddingRatio, 0.28f) else config.topPaddingRatio
        val sidePadding = when {
            aspectRatio > 2.1f -> min(config.sidePaddingRatio, 0.08f)
            aspectRatio > 2f -> min(config.sidePaddingRatio, 0.09f)
            else -> config.sidePaddingRatio
        }

        val safeTop = height * topPadding
        val safeBottom = height * config.bottomPaddingRatio
        val availableWidth = width - (2f * width * sidePadding)
        val availableHeight = height - safeTop - safeBottom
        val outputRatio = availableWidth / availableHeight
        val cols = max(40, floor(sqrt(totalDots * outputRatio)).toInt())
        val rows = ceil(totalDots / cols.toFloat()).toInt()
        val gapRatio = min(config.dotSpacingRatio, 0.5f)
        val dotSizeFromWidth = availableWidth / (cols + ((cols - 1) * gapRatio))
        val dotSizeFromHeight = availableHeight / (rows + ((rows - 1) * gapRatio))
        val dotSize = floor(min(dotSizeFromWidth, dotSizeFromHeight))
        val gap = max(1f, floor(dotSize * gapRatio))
        val gridWidth = (cols * dotSize) + ((cols - 1) * gap)
        val gridHeight = (rows * dotSize) + ((rows - 1) * gap)
        val startX = max(width * sidePadding, (width - gridWidth) / 2f)
        val startY = max(safeTop * 0.9f, safeTop + ((availableHeight - gridHeight) / 2f))

        for (index in 0 until totalDots) {
            val row = index / cols
            val col = index % cols
            val color = when {
                index < weeksLived -> config.palette.past
                index == weeksLived -> config.palette.current
                else -> config.palette.future
            }
            canvas.drawCircle(
                startX + (col * (dotSize + gap)) + (dotSize / 2f),
                startY + (row * (dotSize + gap)) + (dotSize / 2f),
                dotSize / 2f,
                fillPaint(color),
            )
        }

        if (config.showStats) {
            val lifePct = "%.1f%% to 80".format((weeksLived / totalDots.toFloat()) * 100f)
            canvas.drawText(
                lifePct,
                width / 2f,
                startY + gridHeight + (height * 0.03f),
                textPaint(config.palette.text, width * 0.035f).apply { textAlign = Paint.Align.CENTER },
            )
        }
    }

    private fun fillPaint(color: String) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        this.color = parseColor(color)
    }

    private fun textPaint(color: String, size: Float, fakeBold: Boolean = false) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = parseColor(color)
        textSize = size
        isFakeBoldText = fakeBold
    }

    private fun drawDualToneStats(
        canvas: Canvas,
        centerX: Float,
        baselineY: Float,
        leftText: String,
        rightText: String,
        fontSize: Float,
        currentColor: String,
        futureColor: String,
        separatorColor: String,
    ) {
        val leftPaint = textPaint(currentColor, fontSize, true).apply { textAlign = Paint.Align.LEFT }
        val separatorPaint = textPaint(separatorColor, fontSize).apply { textAlign = Paint.Align.LEFT }
        val rightPaint = textPaint(futureColor, fontSize, true).apply { textAlign = Paint.Align.LEFT }
        val separator = " - "
        val totalWidth =
            leftPaint.measureText(leftText) +
            separatorPaint.measureText(separator) +
            rightPaint.measureText(rightText)
        var x = centerX - (totalWidth / 2f)
        canvas.drawText(leftText, x, baselineY, leftPaint)
        x += leftPaint.measureText(leftText)
        canvas.drawText(separator, x, baselineY, separatorPaint)
        x += separatorPaint.measureText(separator)
        canvas.drawText(rightText, x, baselineY, rightPaint)
    }

    private fun parseColor(value: String): Int = runCatching { Color.parseColor(value) }.getOrDefault(Color.WHITE)

    private fun dayColor(config: WallpaperConfig, day: LocalDate, today: LocalDate): String = when {
        day.isBefore(today) -> config.palette.past
        day.isEqual(today) -> config.palette.current
        else -> config.palette.future
    }

    private fun weekdayOffset(date: LocalDate, mondayFirst: Boolean): Int {
        val day = date.dayOfWeek.value
        return if (mondayFirst) {
            day - 1
        } else {
            if (day == DayOfWeek.SUNDAY.value) 0 else day
        }
    }

}
