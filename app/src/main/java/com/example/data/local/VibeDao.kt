package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VibeDao {
  @Query("SELECT * FROM friends ORDER BY displayName ASC")
  fun observeFriends(): Flow<List<FriendEntity>>

  @Query("SELECT COUNT(*) FROM friends")
  suspend fun countFriends(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertFriends(items: List<FriendEntity>)

  @Query("SELECT * FROM squads ORDER BY streakDays DESC")
  fun observeSquads(): Flow<List<SquadEntity>>

  @Query("SELECT * FROM squads WHERE id = :id LIMIT 1")
  suspend fun getSquadById(id: String): SquadEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSquad(item: SquadEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSquads(items: List<SquadEntity>)

  @Query("SELECT * FROM snap_messages WHERE isAutoDeleted = 0 ORDER BY createdAtMillis DESC")
  fun observeMessages(): Flow<List<SnapMessageEntity>>

  @Query("SELECT * FROM snap_messages WHERE id = :id LIMIT 1")
  suspend fun getMessageById(id: String): SnapMessageEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertMessage(item: SnapMessageEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertMessages(items: List<SnapMessageEntity>)

  @Query("UPDATE snap_messages SET isOpened = 1 WHERE id = :id")
  suspend fun markMessageOpened(id: String)

  @Query("UPDATE snap_messages SET isAutoDeleted = 1, isOpened = 1 WHERE id = :id")
  suspend fun markMessageAutoDeleted(id: String)

  @Query("SELECT * FROM stories ORDER BY createdAtMillis DESC")
  fun observeStories(): Flow<List<StoryEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertStory(item: StoryEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertStories(items: List<StoryEntity>)

  @Query("UPDATE stories SET isViewed = 1 WHERE id = :id")
  suspend fun markStoryViewed(id: String)

  @Query("SELECT * FROM time_capsules ORDER BY isUnlocked ASC, unlockAtMillis ASC")
  fun observeCapsules(): Flow<List<TimeCapsuleEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCapsule(item: TimeCapsuleEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCapsules(items: List<TimeCapsuleEntity>)

  @Query("UPDATE time_capsules SET isUnlocked = 1 WHERE id = :id")
  suspend fun unlockCapsule(id: String)

  @Query("SELECT * FROM vibe_zones ORDER BY label ASC")
  fun observeZones(): Flow<List<VibeZoneEntity>>

  @Query("SELECT * FROM vibe_zones")
  suspend fun getZonesSnapshot(): List<VibeZoneEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertZones(items: List<VibeZoneEntity>)
}
