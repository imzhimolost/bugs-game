package com.games.bugs_game

import android.content.Context
import androidx.room.*

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String
)

@Entity(tableName = "game_records")
data class RecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val playerName: String,
    val score: Int,
    val difficulty: Int,
    val date: String,
    val accuracy: Int
)

@Dao
interface AppDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertUser(user: UserEntity)

    @Query("SELECT * FROM users")
    fun getAllUsers(): List<UserEntity>

    @Insert
    fun insertRecord(record: RecordEntity)

    @Query("SELECT * FROM game_records ORDER BY score DESC")
    fun getAllRecords(): List<RecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertLevel(level: LevelEntity)

    @Query("SELECT * FROM custom_levels ORDER BY id DESC")
    fun getAllLevels(): List<LevelEntity>

    @Delete
    fun deleteLevel(level: LevelEntity)
}

@Database(entities = [UserEntity::class, RecordEntity::class, LevelEntity::class], version = 2)
abstract class AppDatabase : RoomDatabase() {
    abstract fun appDao(): AppDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "bugs_game_database"
                )
                    .fallbackToDestructiveMigration()
                    .allowMainThreadQueries()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}