package com.games.bugs_game

import kotlin.math.hypot
import kotlin.random.Random

enum class BugType {
    COMMON,
    FAST,
    RARE,
    GOLDEN,
    FIRECRACKER,
    PINATA
}

data class Bug(
    val id: Long = System.nanoTime(),
    var x: Float,
    var y: Float,
    var speedX: Float,
    var speedY: Float,
    val size: Float,
    val type: BugType,
    val points: Int,
    val drawableResId: Int,
    var health: Int = 1,
    val baseSpeed: Float = hypot(speedX, speedY)
) {
    companion object {
        fun createRandom(): Bug {
            val roll = Random.nextInt(100)
            return when {
                roll < 15 -> Bug(
                    x = Random.nextFloat() * 700 + 150,
                    y = Random.nextFloat() * 700 + 150,
                    speedX = (Random.nextFloat() * 4 - 2) * 2f,
                    speedY = (Random.nextFloat() * 4 - 2) * 2f,
                    size = 230f,
                    type = BugType.RARE,
                    points = 50,
                    drawableResId = R.drawable.bug_rare,
                    health = 3
                )
                roll < 50 -> createFast(
                    Random.nextFloat() * 700 + 150,
                    Random.nextFloat() * 700 + 150
                )
                else -> Bug(
                    x = Random.nextFloat() * 700 + 150,
                    y = Random.nextFloat() * 700 + 150,
                    speedX = (if (Random.nextBoolean()) 1 else -1) * (Random.nextFloat() * 4 + 3),
                    speedY = (if (Random.nextBoolean()) 1 else -1) * (Random.nextFloat() * 4 + 3),
                    size = 180f,
                    type = BugType.COMMON,
                    points = 10,
                    drawableResId = R.drawable.bug_common,
                    health = 1
                )
            }
        }

        fun createFast(startX: Float, startY: Float): Bug {
            return Bug(
                x = startX,
                y = startY,
                speedX = (if (Random.nextBoolean()) 1 else -1) * (Random.nextFloat() * 6 + 7),
                speedY = (if (Random.nextBoolean()) 1 else -1) * (Random.nextFloat() * 6 + 7),
                size = 130f,
                type = BugType.FAST,
                points = 25,
                drawableResId = R.drawable.bug_fast,
                health = 1
            )
        }

        fun createGolden(goldPrice: Float = GoldServiceRetrofit.cachedGoldPrice): Bug {
            val dynamicGoldPoints = (goldPrice / 100).toInt()
            return Bug(
                x = Random.nextFloat() * 700 + 150,
                y = Random.nextFloat() * 700 + 150,
                speedX = (Random.nextFloat() * 4 - 2) * 2f,
                speedY = (Random.nextFloat() * 4 - 2) * 2f,
                size = 230f,
                type = BugType.GOLDEN,
                points = dynamicGoldPoints,
                drawableResId = R.drawable.bug_gold,
                health = 3
            )
        }

        fun createFirecracker(goldPrice: Float = GoldServiceRetrofit.cachedGoldPrice): Bug {
            val dynamicGoldPoints = (goldPrice / 100).toInt()
            return Bug(
                x = Random.nextFloat() * 700 + 150,
                y = Random.nextFloat() * 700 + 150,
                speedX = (if (Random.nextBoolean()) 1 else -1) * 4f,
                speedY = (if (Random.nextBoolean()) 1 else -1) * 4f,
                size = 210f,
                type = BugType.FIRECRACKER,
                points = dynamicGoldPoints,
                drawableResId = R.drawable.bugs_tnt,
                health = 1
            )
        }

        fun createPinata(goldPrice: Float = GoldServiceRetrofit.cachedGoldPrice): Bug {
            val dynamicGoldPoints = (goldPrice / 100).toInt()
            return Bug(
                x = Random.nextFloat() * 700 + 150,
                y = Random.nextFloat() * 700 + 150,
                speedX = (if (Random.nextBoolean()) 1 else -1) * 3.5f,
                speedY = (if (Random.nextBoolean()) 1 else -1) * 3.5f,
                size = 220f,
                type = BugType.PINATA,
                points = dynamicGoldPoints,
                drawableResId = R.drawable.bugs_pinata,
                health = 1
            )
        }

        fun createBonusBugByType(type: BugType): Bug {
            return when (type) {
                BugType.FIRECRACKER -> createFirecracker()
                BugType.PINATA -> createPinata()
                else -> createGolden()
            }
        }
    }
}