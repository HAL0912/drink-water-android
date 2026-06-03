package com.drinkwater.app.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface SettingsDao {
    @Query("SELECT * FROM settings WHERE id = 1")
    fun observe(): Flow<SettingsEntity?>

    @Query("SELECT * FROM settings WHERE id = 1")
    suspend fun get(): SettingsEntity?

    @Upsert
    suspend fun save(settings: SettingsEntity)
}

@Dao
interface TodayRecordDao {
    @Query("SELECT * FROM today_record WHERE id = 1")
    fun observe(): Flow<TodayRecordEntity?>

    @Query("SELECT * FROM today_record WHERE id = 1")
    suspend fun get(): TodayRecordEntity?

    @Upsert
    suspend fun save(record: TodayRecordEntity)
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history_items ORDER BY dayKey DESC LIMIT :limit")
    suspend fun getRecent(limit: Int = 90): List<HistoryItemEntity>

    @Query("SELECT * FROM history_items WHERE dayKey = :dayKey")
    suspend fun getByDay(dayKey: String): HistoryItemEntity?

    @Upsert
    suspend fun save(item: HistoryItemEntity)

    @Query("DELETE FROM history_items WHERE dayKey = :dayKey")
    suspend fun delete(dayKey: String)
}

@Dao
interface GardenDao {
    // Seeds
    @Query("SELECT * FROM garden_seeds")
    suspend fun getAllSeeds(): List<GardenSeedEntity>

    @Upsert
    suspend fun saveSeed(seed: GardenSeedEntity)

    @Query("DELETE FROM garden_seeds")
    suspend fun clearSeeds()

    // Produce
    @Query("SELECT * FROM garden_produce")
    suspend fun getAllProduce(): List<GardenProduceEntity>

    @Upsert
    suspend fun saveProduce(produce: GardenProduceEntity)

    @Query("DELETE FROM garden_produce")
    suspend fun clearProduce()

    // Crops
    @Query("SELECT * FROM garden_crops")
    suspend fun getAllCrops(): List<GardenCropEntity>

    @Upsert
    suspend fun saveCrop(crop: GardenCropEntity)

    @Query("DELETE FROM garden_crops WHERE dayKey = :dayKey")
    suspend fun deleteCrop(dayKey: String)

    @Query("DELETE FROM garden_crops")
    suspend fun clearCrops()

    // Collection
    @Query("SELECT * FROM garden_collection")
    suspend fun getAllCollection(): List<GardenCollectionEntity>

    @Upsert
    suspend fun saveCollectionItem(item: GardenCollectionEntity)

    @Query("DELETE FROM garden_collection")
    suspend fun clearCollection()

    // Rest
    @Query("SELECT * FROM garden_rest WHERE id = 1")
    suspend fun getRest(): GardenRestEntity?

    @Upsert
    suspend fun saveRest(rest: GardenRestEntity)
}
