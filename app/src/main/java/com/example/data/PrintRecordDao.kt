package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PrintRecordDao {
    @Query("SELECT * FROM print_records ORDER BY printDateMillis DESC, createdAt DESC")
    fun observeAll(): Flow<List<PrintRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: PrintRecordEntity): Long

    @Update
    suspend fun update(record: PrintRecordEntity)

    @Delete
    suspend fun delete(record: PrintRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(records: List<PrintRecordEntity>)

    @Query("DELETE FROM print_records")
    suspend fun deleteAll()

    @Query("SELECT * FROM print_records WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): PrintRecordEntity?
}
