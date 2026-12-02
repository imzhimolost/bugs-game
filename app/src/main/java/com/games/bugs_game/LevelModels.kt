package com.games.bugs_game

import androidx.lifecycle.ViewModel
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "custom_levels")
data class LevelEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val bonusBugIndex: Int,
    val bonusIndex: Int,
    val backgroundIndex: Int
)

data class EditorOption<T>(
    val title: String,
    val description: String,
    val iconResId: Int,
    val value: T
)

object LevelCatalog {
    val bonusBugs = listOf(
        EditorOption("Золотой жук", "3 жизни. Очки зависят от курса золота ЦБ РФ.", R.drawable.bug_gold, BugType.GOLDEN),
        EditorOption("Жук-петарда", "При клике взрывает ВСЕХ жуков на экране и суммирует очки.", R.drawable.bugs_tnt, BugType.FIRECRACKER),
        EditorOption("Жук-пиньята", "При уничтожении высыпаются 5 быстрых жуков!", R.drawable.bugs_pinata, BugType.PINATA)
    )

    val bonuses = listOf(
        EditorOption("Гравитация", "Включает наклон телефона через акселерометр на 5 сек.", android.R.drawable.ic_menu_compass, BonusType.GRAVITY),
        EditorOption("Замедление", "Замедляет текущих и новых жуков на 5 сек.", android.R.drawable.ic_media_rew, BonusType.SLOWDOWN),
        EditorOption("Заморозка", "Полностью замораживает всех текущих и новых жуков на 5 сек.", android.R.drawable.ic_lock_idle_lock, BonusType.FREEZE)
    )

    val backgrounds = listOf(
        EditorOption("Кухня", "Классический светлый кухонный пол.", R.drawable.bg_field_kitchen, R.drawable.bg_field_kitchen),
        EditorOption("Газон", "Зеленая летняя лужайка с травой.", R.drawable.bg_field_grass, R.drawable.bg_field_grass),
        EditorOption("Ночной подвал", "Атмосферный темный фон для сложных испытаний.", R.drawable.bg_field_night, R.drawable.bg_field_night)
    )

    fun nextIndex(current: Int, size: Int): Int = (current + 1) % size
    fun prevIndex(current: Int, size: Int): Int = if (current - 1 < 0) size - 1 else current - 1
}

class EditorViewModel : ViewModel() {
    var editingLevelId: Int = 0
    var editingLevelName: String = ""
    var selectedBugIdx: Int = 0
    var selectedBonusIdx: Int = 0
    var selectedBgIdx: Int = 0

    fun loadLevelForEdit(level: LevelEntity) {
        editingLevelId = level.id
        editingLevelName = level.name
        selectedBugIdx = level.bonusBugIndex.coerceIn(0, LevelCatalog.bonusBugs.lastIndex)
        selectedBonusIdx = level.bonusIndex.coerceIn(0, LevelCatalog.bonuses.lastIndex)
        selectedBgIdx = level.backgroundIndex.coerceIn(0, LevelCatalog.backgrounds.lastIndex)
    }

    fun resetToNew() {
        editingLevelId = 0
        editingLevelName = ""
    }
}