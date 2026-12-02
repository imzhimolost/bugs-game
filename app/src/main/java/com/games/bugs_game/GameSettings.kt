package com.games.bugs_game

object GameSettings {
    var currentPlayerName: String = "Неизвестный жук"
    var speedMultiplier: Float = 1.0f
    var maxBugs: Int = 5
    var bonusInterval: Int = 10
    var roundDuration: Int = 30

    var activeBonusBugType: BugType = BugType.GOLDEN
    var activeBonusType: BonusType = BonusType.GRAVITY
    var activeBgResId: Int = R.drawable.bg_field_kitchen
}