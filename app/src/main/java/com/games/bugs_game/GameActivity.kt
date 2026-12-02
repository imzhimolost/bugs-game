package com.games.bugs_game

import android.app.AlertDialog
import android.content.Context
import android.graphics.Canvas
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.os.CountDownTimer
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.Surface
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.content.res.AppCompatResources
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.viewModel
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.random.Random

class GameActivity : FragmentActivity(), SensorEventListener {

    private val gameViewModel: GameViewModel by viewModel()

    private lateinit var tvScore: TextView
    private lateinit var tvTimer: TextView
    private lateinit var gameView: GameView
    private var countDownTimer: CountDownTimer? = null

    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null
    private var tiltX = 0f
    private var tiltY = 0f

    private var mediaPlayer: MediaPlayer? = null

    private val bonusHandler = Handler(Looper.getMainLooper())
    private val bonusDurationHandler = Handler(Looper.getMainLooper())
    private val goldenBugHandler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_game)

        tvScore = findViewById(R.id.tvScore)
        tvTimer = findViewById(R.id.tvTimer)
        val container = findViewById<FrameLayout>(R.id.gameContainer)

        container.setBackgroundResource(GameSettings.activeBgResId)

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        gameView = GameView(this)
        container.addView(gameView)

        CoroutineScope(Dispatchers.IO).launch {
            GoldServiceRetrofit.fetchGoldPrice()
        }

        if (!gameViewModel.isGameStarted) {
            startNewGame()
        } else {
            resumeAfterRotation()
        }
    }

    private fun startNewGame() {
        val duration = GameSettings.roundDuration
        gameViewModel.startNewGame(duration, GameSettings.maxBugs)
        updateScore()

        bonusDurationHandler.removeCallbacksAndMessages(null)

        gameView.startLoop()
        startTimer(duration)
        scheduleBonusSpawn()

        val oneThirdMs = (duration * 1000L) / 3
        scheduleSpecialBugSpawn(oneThirdMs / 2)
    }

    private fun resumeAfterRotation() {
        updateScore()
        gameView.startLoop()

        if (gameViewModel.remainingTimeSeconds > 0 && !gameViewModel.isGameOver) {
            startTimer(gameViewModel.remainingTimeSeconds)
            scheduleBonusSpawn()

            if (gameViewModel.specialBugsSpawned < 3) {
                val remainingToBugMs = maxOf(500L, gameViewModel.nextSpecialBugTime - System.currentTimeMillis())
                scheduleSpecialBugSpawn(remainingToBugMs)
            }

            val remainingBonusMs = gameViewModel.getRemainingBonusMs()
            if (remainingBonusMs > 0) {
                bonusDurationHandler.removeCallbacksAndMessages(null)
                bonusDurationHandler.postDelayed({
                    deactivateActiveBonus()
                }, remainingBonusMs)
            }
        } else {
            tvTimer.text = "Время: 0"
        }
    }

    private fun startTimer(seconds: Int) {
        tvTimer.text = "Время: $seconds"
        countDownTimer?.cancel()
        countDownTimer = object : CountDownTimer((seconds * 1000).toLong(), 1000) {
            override fun onTick(millisUntilFinished: Long) {
                val sec = (millisUntilFinished / 1000).toInt()
                gameViewModel.updateTime(sec)
                tvTimer.text = "Время: $sec"
            }

            override fun onFinish() {
                gameViewModel.updateTime(0)
                tvTimer.text = "Время: 0"
                endGame()
            }
        }.start()
    }

    private fun scheduleBonusSpawn() {
        bonusHandler.removeCallbacksAndMessages(null)
        val delayMillis = (GameSettings.bonusInterval * 1000).toLong()

        bonusHandler.postDelayed({
            if (!gameViewModel.isGameOver) {
                gameView.spawnBonus()
            }
        }, delayMillis)
    }

    private fun scheduleSpecialBugSpawn(delayMs: Long) {
        goldenBugHandler.removeCallbacksAndMessages(null)
        gameViewModel.nextSpecialBugTime = System.currentTimeMillis() + delayMs

        goldenBugHandler.postDelayed({
            if (!gameViewModel.isGameOver && gameViewModel.specialBugsSpawned < 3) {
                gameViewModel.specialBugsSpawned++
                gameView.spawnSpecialBug()

                if (gameViewModel.specialBugsSpawned < 3) {
                    val oneThirdMs = (GameSettings.roundDuration * 1000L) / 3
                    scheduleSpecialBugSpawn(oneThirdMs)
                }
            }
        }, delayMs)
    }

    private fun activateSelectedBonus() {
        val durationMs = 5000L
        val bonusType = GameSettings.activeBonusType
        gameViewModel.activateBonus(bonusType, durationMs)

        val message = when (bonusType) {
            BonusType.GRAVITY -> {
                playScreamSound()
                "ГРАВИТАЦИЯ! Наклоняйте телефон!"
            }
            BonusType.SLOWDOWN -> "ЗАМЕДЛЕНИЕ НА 5 СЕКУНД!"
            BonusType.FREEZE -> "ЗАМОРОЗКА НА 5 СЕКУНД!"
        }
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

        bonusDurationHandler.removeCallbacksAndMessages(null)
        bonusDurationHandler.postDelayed({
            deactivateActiveBonus()
        }, durationMs)
    }

    private fun deactivateActiveBonus() {
        gameViewModel.cancelBonus()
        gameView.normalizeBugsSpeed()
        Toast.makeText(this, "Действие бонуса закончилось!", Toast.LENGTH_SHORT).show()
    }

    private fun playScreamSound() {
        try {
            mediaPlayer?.release()
            val soundId = resources.getIdentifier("bug_scream", "raw", packageName)
            if (soundId != 0) {
                mediaPlayer = MediaPlayer.create(this, soundId)
                mediaPlayer?.start()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event != null && event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
            val rawX = event.values[0]
            val rawY = event.values[1]

            val rotation = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display?.rotation ?: Surface.ROTATION_0
            } else {
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay.rotation
            }

            when (rotation) {
                Surface.ROTATION_0 -> {
                    tiltX = -rawX
                    tiltY = rawY
                }
                Surface.ROTATION_90 -> {
                    tiltX = rawY
                    tiltY = rawX
                }
                Surface.ROTATION_180 -> {
                    tiltX = rawX
                    tiltY = -rawY
                }
                Surface.ROTATION_270 -> {
                    tiltX = -rawY
                    tiltY = -rawX
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onResume() {
        super.onResume()
        accelerometer?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
        mediaPlayer?.release()
        mediaPlayer = null
    }

    private fun updateScore() {
        tvScore.text = "Очки: ${gameViewModel.score}"
    }

    private fun endGame() {
        gameViewModel.isGameOver = true
        bonusHandler.removeCallbacksAndMessages(null)
        goldenBugHandler.removeCallbacksAndMessages(null)
        bonusDurationHandler.removeCallbacksAndMessages(null)
        gameView.stopGame()

        val accuracy = gameViewModel.calculateAccuracy()

        val currentDate = java.text.SimpleDateFormat("dd.MM.yyyy HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
        val db = AppDatabase.getDatabase(this)
        db.appDao().insertRecord(
            RecordEntity(
                playerName = GameSettings.currentPlayerName,
                score = gameViewModel.score,
                difficulty = GameSettings.speedMultiplier.toInt(),
                date = currentDate,
                accuracy = accuracy
            )
        )

        AlertDialog.Builder(this)
            .setTitle("Раунд завершен!")
            .setMessage(
                """
                ИТОГОВЫЙ СЧЕТ: ${gameViewModel.score}
                -------------------------
                Попаданий: ${gameViewModel.hits}
                Промахов: ${gameViewModel.misses}
                Точность: $accuracy%
                """.trimIndent()
            )
            .setCancelable(false)
            .setPositiveButton("Играть снова") { _, _ -> startNewGame() }
            .setNegativeButton("В меню") { _, _ -> finish() }
            .show()
    }

    override fun onDestroy() {
        super.onDestroy()
        countDownTimer?.cancel()
        bonusHandler.removeCallbacksAndMessages(null)
        goldenBugHandler.removeCallbacksAndMessages(null)
        bonusDurationHandler.removeCallbacksAndMessages(null)
        mediaPlayer?.release()
        gameView.stopGame()
    }

    inner class GameView(context: Context) : View(context) {

        private val handler = Handler(Looper.getMainLooper())
        private val missPenalty = 5
        private val bonusSize = 130f

        private val gameLoop = object : Runnable {
            override fun run() {
                if (!gameViewModel.isGameOver) {
                    updatePhysics()
                    invalidate()
                    handler.postDelayed(this, 30)
                }
            }
        }

        fun startLoop() {
            handler.removeCallbacks(gameLoop)
            handler.post(gameLoop)
        }

        fun normalizeBugsSpeed() {
            for (bug in gameViewModel.bugs) {
                val currentSpeed = hypot(bug.speedX, bug.speedY)
                if (currentSpeed > 0f) {
                    val factor = bug.baseSpeed / currentSpeed
                    bug.speedX *= factor
                    bug.speedY *= factor
                }
            }
        }

        fun spawnSpecialBug() {
            val specialBug = Bug.createBonusBugByType(GameSettings.activeBonusBugType)
            gameViewModel.bugs.add(specialBug)
            invalidate()

            val bugTitle = when (specialBug.type) {
                BugType.FIRECRACKER -> "ЖУК-ПЕТАРДА"
                BugType.PINATA -> "ЖУК-ПИНЬЯТА"
                else -> "ЗОЛОТОЙ ТАРАКАН"
            }
            Toast.makeText(
                context,
                "$bugTitle! Награда: ${specialBug.points} очков!",
                Toast.LENGTH_SHORT
            ).show()
        }

        fun stopGame() {
            handler.removeCallbacks(gameLoop)
        }

        fun spawnBonus() {
            gameViewModel.bonusX = Random.nextFloat() * 700 + 150
            gameViewModel.bonusY = Random.nextFloat() * 700 + 150
            gameViewModel.isBonusOnScreen = true
            invalidate()

            bonusHandler.postDelayed({
                if (gameViewModel.isBonusOnScreen && !gameViewModel.isGameOver) {
                    gameViewModel.isBonusOnScreen = false
                    scheduleBonusSpawn()
                    invalidate()
                }
            }, 7000)
        }

        private fun updatePhysics() {
            val speedFactor = GameSettings.speedMultiplier
            val activeBonus = gameViewModel.getCurrentActiveBonus()
            val bonusSpeedFactor = GameMechanics.getActiveBonusSpeedFactor(activeBonus)

            for (bug in gameViewModel.bugs) {
                if (activeBonus == BonusType.GRAVITY) {
                    bug.speedX += tiltX * 1.5f
                    bug.speedY += tiltY * 1.5f

                    bug.speedX *= 0.95f
                    bug.speedY *= 0.95f
                }

                bug.x += bug.speedX * speedFactor * bonusSpeedFactor
                bug.y += bug.speedY * speedFactor * bonusSpeedFactor

                val bound = bug.size / 2
                if (bug.x <= bound) {
                    bug.x = bound
                    bug.speedX = kotlin.math.abs(bug.speedX)
                }
                if (bug.x >= 1000 - bound) {
                    bug.x = 1000 - bound
                    bug.speedX = -kotlin.math.abs(bug.speedX)
                }
                if (bug.y <= bound) {
                    bug.y = bound
                    bug.speedY = kotlin.math.abs(bug.speedY)
                }
                if (bug.y >= 1000 - bound) {
                    bug.y = 1000 - bound
                    bug.speedY = -kotlin.math.abs(bug.speedY)
                }
            }
        }

        private fun getUnitScale(): Float {
            val isLandscape = width > height
            val multiplier = if (isLandscape) 1.6f else 1.0f
            return (minOf(width, height) / 1000f) * multiplier
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val scaleX = width / 1000f
            val scaleY = height / 1000f
            val unitScale = getUnitScale()

            if (gameViewModel.isBonusOnScreen) {
                val bx = gameViewModel.bonusX * scaleX
                val by = gameViewModel.bonusY * scaleY
                val bSize = bonusSize * unitScale

                val bonusResId = when (GameSettings.activeBonusType) {
                    BonusType.GRAVITY -> android.R.drawable.ic_menu_compass
                    BonusType.SLOWDOWN -> android.R.drawable.ic_media_rew
                    BonusType.FREEZE -> android.R.drawable.ic_lock_idle_lock
                }

                val bonusDrawable = AppCompatResources.getDrawable(context, bonusResId)
                bonusDrawable?.let {
                    it.setBounds(
                        (bx - bSize / 2).toInt(),
                        (by - bSize / 2).toInt(),
                        (bx + bSize / 2).toInt(),
                        (by + bSize / 2).toInt()
                    )
                    it.draw(canvas)
                }
            }

            for (bug in gameViewModel.bugs) {
                val px = bug.x * scaleX
                val py = bug.y * scaleY
                val pSize = bug.size * unitScale

                val drawable = AppCompatResources.getDrawable(context, bug.drawableResId)
                drawable?.let {
                    it.setBounds(
                        (px - pSize / 2).toInt(),
                        (py - pSize / 2).toInt(),
                        (px + pSize / 2).toInt(),
                        (py + pSize / 2).toInt()
                    )

                    val angle = Math.toDegrees(
                        atan2(bug.speedY.toDouble(), bug.speedX.toDouble())
                    ).toFloat() + 90f

                    canvas.save()
                    canvas.rotate(angle, px, py)
                    it.draw(canvas)
                    canvas.restore()
                }
            }
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (event.action == MotionEvent.ACTION_DOWN && !gameViewModel.isGameOver) {
                val scaleX = width / 1000f
                val scaleY = height / 1000f
                val unitScale = getUnitScale()

                val touchPx = event.x
                val touchPy = event.y

                if (gameViewModel.isBonusOnScreen) {
                    val bx = gameViewModel.bonusX * scaleX
                    val by = gameViewModel.bonusY * scaleY
                    val bSize = bonusSize * unitScale
                    val distToBonus = hypot(touchPx - bx, touchPy - by)
                    if (distToBonus <= bSize / 1.2f) {
                        gameViewModel.isBonusOnScreen = false
                        activateSelectedBonus()
                        scheduleBonusSpawn()
                        invalidate()
                        return true
                    }
                }

                var hitBug: Bug? = null
                for (bug in gameViewModel.bugs.reversed()) {
                    val px = bug.x * scaleX
                    val py = bug.y * scaleY
                    val pSize = bug.size * unitScale
                    val distance = hypot(touchPx - px, touchPy - py)
                    if (distance <= pSize / 1.4f) {
                        hitBug = bug
                        break
                    }
                }

                if (hitBug != null) {
                    hitBug.health--
                    if (hitBug.health <= 0) {
                        val earnedPoints = GameMechanics.processBugKill(hitBug, gameViewModel.bugs, GameSettings.maxBugs)
                        gameViewModel.registerHit(earnedPoints)
                    } else {
                        hitBug.speedX *= 1.3f
                        hitBug.speedY *= 1.3f
                    }
                } else {
                    gameViewModel.registerMiss(missPenalty)
                }

                updateScore()
                invalidate()
                return true
            }
            return super.onTouchEvent(event)
        }
    }
}