package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DiagnosticSnapshotDao {

    @Query("SELECT * FROM diagnostic_snapshots ORDER BY timestampMs DESC")
    fun observeAll(): Flow<List<DiagnosticSnapshotEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(snapshot: DiagnosticSnapshotEntity): Long

    @Query("DELETE FROM diagnostic_snapshots WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM diagnostic_snapshots")
    suspend fun clearAll()
}
