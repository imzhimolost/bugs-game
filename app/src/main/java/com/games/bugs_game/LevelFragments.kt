package com.games.bugs_game

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.Fragment
import org.koin.androidx.viewmodel.ext.android.activityViewModel

class LevelEditorFragment : Fragment() {

    private val editorVM: EditorViewModel by activityViewModel()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val view = inflater.inflate(R.layout.fragment_level_editor, container, false)

        val ivBug = view.findViewById<ImageView>(R.id.ivEditorBugPhoto)
        val tvBugName = view.findViewById<TextView>(R.id.tvEditorBugName)
        val tvBugDesc = view.findViewById<TextView>(R.id.tvEditorBugDesc)

        val ivBonus = view.findViewById<ImageView>(R.id.ivEditorBonusPhoto)
        val tvBonusName = view.findViewById<TextView>(R.id.tvEditorBonusName)
        val tvBonusDesc = view.findViewById<TextView>(R.id.tvEditorBonusDesc)

        val ivBg = view.findViewById<ImageView>(R.id.ivEditorBgPhoto)
        val tvBgName = view.findViewById<TextView>(R.id.tvEditorBgName)
        val tvBgDesc = view.findViewById<TextView>(R.id.tvEditorBgDesc)

        fun renderUI() {
            val bug = LevelCatalog.bonusBugs[editorVM.selectedBugIdx]
            ivBug.setImageResource(bug.iconResId)
            tvBugName.text = bug.title
            tvBugDesc.text = bug.description

            val bonus = LevelCatalog.bonuses[editorVM.selectedBonusIdx]
            ivBonus.setImageResource(bonus.iconResId)
            tvBonusName.text = bonus.title
            tvBonusDesc.text = bonus.description

            val bg = LevelCatalog.backgrounds[editorVM.selectedBgIdx]
            ivBg.setImageResource(bg.iconResId)
            tvBgName.text = bg.title
            tvBgDesc.text = bg.description
        }

        renderUI()

        view.findViewById<Button>(R.id.btnPrevBug).setOnClickListener {
            editorVM.selectedBugIdx = LevelCatalog.prevIndex(editorVM.selectedBugIdx, LevelCatalog.bonusBugs.size)
            renderUI()
        }
        view.findViewById<Button>(R.id.btnNextBug).setOnClickListener {
            editorVM.selectedBugIdx = LevelCatalog.nextIndex(editorVM.selectedBugIdx, LevelCatalog.bonusBugs.size)
            renderUI()
        }

        view.findViewById<Button>(R.id.btnPrevBonus).setOnClickListener {
            editorVM.selectedBonusIdx = LevelCatalog.prevIndex(editorVM.selectedBonusIdx, LevelCatalog.bonuses.size)
            renderUI()
        }
        view.findViewById<Button>(R.id.btnNextBonus).setOnClickListener {
            editorVM.selectedBonusIdx = LevelCatalog.nextIndex(editorVM.selectedBonusIdx, LevelCatalog.bonuses.size)
            renderUI()
        }

        view.findViewById<Button>(R.id.btnPrevBg).setOnClickListener {
            editorVM.selectedBgIdx = LevelCatalog.prevIndex(editorVM.selectedBgIdx, LevelCatalog.backgrounds.size)
            renderUI()
        }
        view.findViewById<Button>(R.id.btnNextBg).setOnClickListener {
            editorVM.selectedBgIdx = LevelCatalog.nextIndex(editorVM.selectedBgIdx, LevelCatalog.backgrounds.size)
            renderUI()
        }

        view.findViewById<Button>(R.id.btnPreviewLevel).setOnClickListener {
            GameSettings.activeBonusBugType = LevelCatalog.bonusBugs[editorVM.selectedBugIdx].value
            GameSettings.activeBonusType = LevelCatalog.bonuses[editorVM.selectedBonusIdx].value
            GameSettings.activeBgResId = LevelCatalog.backgrounds[editorVM.selectedBgIdx].value
            startActivity(Intent(requireContext(), GameActivity::class.java))
        }

        view.findViewById<Button>(R.id.btnSaveLevel).setOnClickListener {
            val input = EditText(requireContext()).apply {
                hint = "Введите название уровня"
                setText(editorVM.editingLevelName)
            }
            AlertDialog.Builder(requireContext())
                .setTitle(if (editorVM.editingLevelId == 0) "Сохранить новый уровень" else "Изменить уровень")
                .setView(input)
                .setPositiveButton("Сохранить") { _, _ ->
                    val name = input.text.toString().trim().ifEmpty { "Мой уровень" }
                    val entity = LevelEntity(
                        id = editorVM.editingLevelId,
                        name = name,
                        bonusBugIndex = editorVM.selectedBugIdx,
                        bonusIndex = editorVM.selectedBonusIdx,
                        backgroundIndex = editorVM.selectedBgIdx
                    )
                    AppDatabase.getDatabase(requireContext()).appDao().insertLevel(entity)
                    editorVM.resetToNew()
                    Toast.makeText(requireContext(), "Уровень «$name» сохранен!", Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton("Отмена", null)
                .show()
        }

        return view
    }

    override fun onResume() {
        super.onResume()
        view?.let {
            val bug = LevelCatalog.bonusBugs[editorVM.selectedBugIdx]
            it.findViewById<ImageView>(R.id.ivEditorBugPhoto).setImageResource(bug.iconResId)
            it.findViewById<TextView>(R.id.tvEditorBugName).text = bug.title
            it.findViewById<TextView>(R.id.tvEditorBugDesc).text = bug.description

            val bonus = LevelCatalog.bonuses[editorVM.selectedBonusIdx]
            it.findViewById<ImageView>(R.id.ivEditorBonusPhoto).setImageResource(bonus.iconResId)
            it.findViewById<TextView>(R.id.tvEditorBonusName).text = bonus.title
            it.findViewById<TextView>(R.id.tvEditorBonusDesc).text = bonus.description

            val bg = LevelCatalog.backgrounds[editorVM.selectedBgIdx]
            it.findViewById<ImageView>(R.id.ivEditorBgPhoto).setImageResource(bg.iconResId)
            it.findViewById<TextView>(R.id.tvEditorBgName).text = bg.title
            it.findViewById<TextView>(R.id.tvEditorBgDesc).text = bg.description
        }
    }
}

class SavedLevelsFragment : Fragment() {

    private val editorVM: EditorViewModel by activityViewModel()
    private lateinit var lvSavedLevels: ListView

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val view = inflater.inflate(R.layout.fragment_saved_levels, container, false)
        lvSavedLevels = view.findViewById(R.id.lvSavedLevels)
        loadLevels()
        return view
    }

    override fun onResume() {
        super.onResume()
        loadLevels()
    }

    private fun loadLevels() {
        val db = AppDatabase.getDatabase(requireContext())
        val levels = db.appDao().getAllLevels()

        lvSavedLevels.adapter = object : ArrayAdapter<LevelEntity>(requireContext(), R.layout.item_saved_level, levels) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val row = convertView ?: layoutInflater.inflate(R.layout.item_saved_level, parent, false)
                val level = getItem(position)!!

                val bugOpt = LevelCatalog.bonusBugs.getOrElse(level.bonusBugIndex) { LevelCatalog.bonusBugs[0] }
                val bonusOpt = LevelCatalog.bonuses.getOrElse(level.bonusIndex) { LevelCatalog.bonuses[0] }
                val bgOpt = LevelCatalog.backgrounds.getOrElse(level.backgroundIndex) { LevelCatalog.backgrounds[0] }

                row.findViewById<ImageView>(R.id.ivThumbBug).setImageResource(bugOpt.iconResId)
                row.findViewById<ImageView>(R.id.ivThumbBonus).setImageResource(bonusOpt.iconResId)
                row.findViewById<ImageView>(R.id.ivThumbBg).setImageResource(bgOpt.iconResId)
                row.findViewById<TextView>(R.id.tvSavedLevelName).text = level.name

                row.setOnClickListener {
                    editorVM.loadLevelForEdit(level)
                    (activity as? MainActivity)?.switchToEditorTab()
                    Toast.makeText(requireContext(), "Редактирование: ${level.name}", Toast.LENGTH_SHORT).show()
                }

                row.findViewById<Button>(R.id.btnPlaySavedLevel).setOnClickListener {
                    GameSettings.activeBonusBugType = bugOpt.value
                    GameSettings.activeBonusType = bonusOpt.value
                    GameSettings.activeBgResId = bgOpt.value
                    startActivity(Intent(requireContext(), GameActivity::class.java))
                }

                row.findViewById<Button>(R.id.btnDeleteSavedLevel).setOnClickListener {
                    db.appDao().deleteLevel(level)
                    loadLevels()
                    Toast.makeText(requireContext(), "Уровень «${level.name}» удален", Toast.LENGTH_SHORT).show()
                }

                return row
            }
        }
    }
}