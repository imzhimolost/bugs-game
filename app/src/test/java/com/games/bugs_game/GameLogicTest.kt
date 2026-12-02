package com.games.bugs_game

import org.junit.Assert.*
import org.junit.Test

class GameLogicTest {

    @Test
    fun testFirecrackerDestroysAllBugsAndSumsPoints() {
        val firecracker = Bug(
            x = 500f, y = 500f, speedX = 2f, speedY = 2f, size = 210f,
            type = BugType.FIRECRACKER, points = 85, drawableResId = 0
        )
        val commonBug = Bug(
            x = 100f, y = 100f, speedX = 3f, speedY = 3f, size = 180f,
            type = BugType.COMMON, points = 10, drawableResId = 0
        )
        val fastBug = Bug(
            x = 200f, y = 200f, speedX = 7f, speedY = 7f, size = 130f,
            type = BugType.FAST, points = 25, drawableResId = 0
        )

        val field = mutableListOf(firecracker, commonBug, fastBug)
        val earned = GameMechanics.processBugKill(firecracker, field, targetBugsCount = 5)

        assertEquals(120, earned)
        assertEquals(5, field.size)
        assertFalse(field.contains(commonBug))
        assertFalse(field.contains(fastBug))
    }

    @Test
    fun testPinataSpawnsFiveFastBugsAtDeathPosition() {
        val pinata = Bug(
            x = 333f, y = 777f, speedX = 3f, speedY = 3f, size = 220f,
            type = BugType.PINATA, points = 80, drawableResId = 0
        )
        val field = mutableListOf(pinata)

        val earned = GameMechanics.processBugKill(pinata, field, targetBugsCount = 5)

        assertEquals(80, earned)
        assertEquals(5, field.size)
        assertTrue(field.all { it.type == BugType.FAST })
        assertTrue(field.all { it.x == 333f && it.y == 777f })
    }

    @Test
    fun testBonusSpeedFactors() {
        assertEquals(0f, GameMechanics.getActiveBonusSpeedFactor(BonusType.FREEZE), 0.001f)
        assertEquals(0.35f, GameMechanics.getActiveBonusSpeedFactor(BonusType.SLOWDOWN), 0.001f)
        assertEquals(1.0f, GameMechanics.getActiveBonusSpeedFactor(BonusType.GRAVITY), 0.001f)
        assertEquals(1.0f, GameMechanics.getActiveBonusSpeedFactor(null), 0.001f)
    }

    @Test
    fun testGameViewModelStateAndAccuracy() {
        val vm = GameViewModel()
        vm.startNewGame(duration = 30, maxBugs = 6)

        assertEquals(6, vm.bugs.size)
        assertEquals(30, vm.remainingTimeSeconds)
        assertEquals(0, vm.specialBugsSpawned)
        assertTrue(vm.isGameStarted)

        vm.registerHit(10)
        vm.registerHit(10)
        vm.registerHit(10)
        vm.registerMiss(5)

        assertEquals(25, vm.score)
        assertEquals(3, vm.hits)
        assertEquals(1, vm.misses)
        assertEquals(75, vm.calculateAccuracy())

        vm.registerMiss(100)
        assertEquals(0, vm.score)
    }

    @Test
    fun testGameViewModelBonusLifecycle() {
        val vm = GameViewModel()
        vm.startNewGame(duration = 30, maxBugs = 5)

        assertNull(vm.getCurrentActiveBonus())
        assertEquals(0L, vm.getRemainingBonusMs())

        vm.activateBonus(BonusType.FREEZE, durationMs = 5000L)
        assertEquals(BonusType.FREEZE, vm.getCurrentActiveBonus())
        assertTrue(vm.getRemainingBonusMs() in 1L..5000L)

        vm.cancelBonus()
        assertNull(vm.getCurrentActiveBonus())
        assertEquals(0L, vm.getRemainingBonusMs())
    }

    @Test
    fun testLevelEditorCatalogAndEditLoading() {
        val bugTypes = LevelCatalog.bonusBugs.map { it.value }
        assertTrue(bugTypes.contains(BugType.GOLDEN))
        assertTrue(bugTypes.contains(BugType.FIRECRACKER))
        assertTrue(bugTypes.contains(BugType.PINATA))

        assertEquals(0, LevelCatalog.nextIndex(2, 3))
        assertEquals(2, LevelCatalog.prevIndex(0, 3))

        val editorVM = EditorViewModel()
        val savedLevel = LevelEntity(id = 7, name = "Тестовый", bonusBugIndex = 2, bonusIndex = 1, backgroundIndex = 2)
        editorVM.loadLevelForEdit(savedLevel)

        assertEquals(7, editorVM.editingLevelId)
        assertEquals("Тестовый", editorVM.editingLevelName)
        assertEquals(2, editorVM.selectedBugIdx)
        assertEquals(1, editorVM.selectedBonusIdx)
        assertEquals(2, editorVM.selectedBgIdx)
    }
}