package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SpoolWeighInDao {
    @Query("SELECT * FROM spool_weigh_ins ORDER BY dateMillis DESC, createdAt DESC")
    fun observeAll(): Flow<List<SpoolWeighInEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: SpoolWeighInEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<SpoolWeighInEntity>)

    @Query("DELETE FROM spool_weigh_ins")
    suspend fun deleteAll()

    @Delete
    suspend fun delete(entry: SpoolWeighInEntity)
}
