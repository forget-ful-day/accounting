package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RecyclingEntryDao {
    @Query("SELECT * FROM recycling_entries ORDER BY completedAt IS NOT NULL ASC, dateMillis DESC, createdAt DESC")
    fun observeAll(): Flow<List<RecyclingEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: RecyclingEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<RecyclingEntryEntity>)

    @Update
    suspend fun update(entry: RecyclingEntryEntity)

    @Delete
    suspend fun delete(entry: RecyclingEntryEntity)

    @Query("DELETE FROM recycling_entries")
    suspend fun deleteAll()
}
