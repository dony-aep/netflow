package com.donyaep.netflow.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SpeedTestResultDao {
    @Query("SELECT * FROM speed_test_result ORDER BY finishedAtMillis DESC")
    fun observeAll(): Flow<List<SpeedTestResultEntity>>

    @Insert
    suspend fun insert(entity: SpeedTestResultEntity)
}
