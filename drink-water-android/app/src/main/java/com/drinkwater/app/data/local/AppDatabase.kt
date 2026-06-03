package com.drinkwater.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        SettingsEntity::class,
        TodayRecordEntity::class,
        HistoryItemEntity::class,
        GardenSeedEntity::class,
        GardenProduceEntity::class,
        GardenCropEntity::class,
        GardenCollectionEntity::class,
        GardenRestEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun settingsDao(): SettingsDao
    abstract fun todayRecordDao(): TodayRecordDao
    abstract fun historyDao(): HistoryDao
    abstract fun gardenDao(): GardenDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "drink_water_db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
