package com.games.bugs_game

import androidx.lifecycle.ViewModel

class GameViewModel : ViewModel() {

    val bugs = mutableListOf<Bug>()
    var isBonusOnScreen: Boolean = false
    var bonusX: Float = 500f
    var bonusY: Float = 500f

    var specialBugsSpawned: Int = 0
    var nextSpecialBugTime: Long = 0L

    var score: Int = 0
        private set
    var hits: Int = 0
        private set
    var misses: Int = 0
        private set

    var remainingTimeSeconds: Int = -1
    var isGameOver: Boolean = false
    var isGameStarted: Boolean = false

    var activeBonusType: BonusType? = null
        private set
    var bonusEndTime: Long = 0L
        private set

    fun activateBonus(type: BonusType, durationMs: Long = 5000L) {
        activeBonusType = type
        bonusEndTime = System.currentTimeMillis() + durationMs
    }

    fun getCurrentActiveBonus(): BonusType? {
        return if (System.currentTimeMillis() < bonusEndTime) activeBonusType else null
    }

    fun getRemainingBonusMs(): Long = maxOf(0L, bonusEndTime - System.currentTimeMillis())

    fun cancelBonus() {
        activeBonusType = null
        bonusEndTime = 0L
    }

    fun startNewGame(duration: Int, maxBugs: Int) {
        score = 0
        hits = 0
        misses = 0
        remainingTimeSeconds = duration
        isGameOver = false
        isGameStarted = true
        cancelBonus()

        specialBugsSpawned = 0
        nextSpecialBugTime = 0L

        isBonusOnScreen = false
        bugs.clear()
        repeat(maxBugs) {
            bugs.add(Bug.createRandom())
        }
    }

    fun registerHit(points: Int) {
        if (isGameOver) return
        hits++
        score += points
    }

    fun registerMiss(penalty: Int) {
        if (isGameOver) return
        misses++
        score = maxOf(0, score - penalty)
    }

    fun updateTime(secondsLeft: Int) {
        remainingTimeSeconds = secondsLeft
    }

    fun calculateAccuracy(): Int {
        val total = hits + misses
        return if (total > 0) (hits * 100) / total else 0
    }
}