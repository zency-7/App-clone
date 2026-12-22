package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ClonedSpaceDao {

    @Query("SELECT * FROM cloned_spaces ORDER BY isPinnedFavorite DESC, lastOpenedAt DESC, createdAt DESC")
    fun observeAllSpaces(): Flow<List<ClonedSpace>>

    @Query("SELECT * FROM cloned_spaces WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ClonedSpace?

    @Query("SELECT slotIndex FROM cloned_spaces WHERE spaceType = 'WEB_CLONE' AND slotIndex > 0")
    suspend fun getUsedWebSlotIndices(): List<Int>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(space: ClonedSpace): Long

    @Update
    suspend fun update(space: ClonedSpace)

    @Query("DELETE FROM cloned_spaces WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE cloned_spaces SET launchCount = launchCount + 1, lastOpenedAt = :timestamp, pendingClearData = 0 WHERE id = :id")
    suspend fun recordLaunchAndConsumeClearFlag(id: Long, timestamp: Long)

    @Query("UPDATE cloned_spaces SET pendingClearData = 1 WHERE id = :id AND spaceType = 'WEB_CLONE'")
    suspend fun markClearDataPending(id: Long)

    @Query("UPDATE cloned_spaces SET pendingClearData = 1 WHERE spaceType = 'WEB_CLONE'")
    suspend fun markAllClearDataPending()
}
