package com.games.bugs_game

enum class BonusType {
    GRAVITY,
    SLOWDOWN,
    FREEZE
}

object GameMechanics {
    fun processBugKill(
        killedBug: Bug,
        bugsOnField: MutableList<Bug>,
        targetBugsCount: Int
    ): Int {
        var totalPoints = killedBug.points
        bugsOnField.remove(killedBug)

        when (killedBug.type) {
            BugType.FIRECRACKER -> {
                val destroyedPoints = bugsOnField.sumOf { it.points }
                totalPoints += destroyedPoints
                bugsOnField.clear()
                repeat(targetBugsCount) { bugsOnField.add(Bug.createRandom()) }
            }
            BugType.PINATA -> {
                repeat(5) {
                    bugsOnField.add(Bug.createFast(killedBug.x, killedBug.y))
                }
            }
            else -> {
                if (bugsOnField.size < targetBugsCount) {
                    bugsOnField.add(Bug.createRandom())
                }
            }
        }

        return totalPoints
    }

    fun getActiveBonusSpeedFactor(activeBonus: BonusType?): Float {
        return when (activeBonus) {
            BonusType.FREEZE -> 0f
            BonusType.SLOWDOWN -> 0.35f
            else -> 1.0f
        }
    }
}