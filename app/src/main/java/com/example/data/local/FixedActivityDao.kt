package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FixedActivityDao {
    @Query("SELECT * FROM fixed_activities ORDER BY isEnabled DESC, sortOrder ASC, COALESCE(defaultStartMinute, 9999) ASC, title COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<FixedActivityEntity>>

    @Query("SELECT * FROM fixed_activities ORDER BY isEnabled DESC, sortOrder ASC, title COLLATE NOCASE ASC")
    suspend fun getAllOneShot(): List<FixedActivityEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: FixedActivityEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<FixedActivityEntity>)

    @Update
    suspend fun update(entity: FixedActivityEntity)

    @Query("DELETE FROM fixed_activities WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM fixed_activities")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(entities: List<FixedActivityEntity>) {
        deleteAll()
        insertAll(entities)
    }
}
