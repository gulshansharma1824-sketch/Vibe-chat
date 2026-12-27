package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [
    FriendEntity::class,
    SquadEntity::class,
    SnapMessageEntity::class,
    StoryEntity::class,
    TimeCapsuleEntity::class,
    VibeZoneEntity::class,
  ],
  version = 1,
  exportSchema = false,
)
abstract class VibeDatabase : RoomDatabase() {
  abstract fun vibeDao(): VibeDao

  companion object {
    @Volatile
    private var INSTANCE: VibeDatabase? = null

    fun getInstance(context: Context): VibeDatabase =
      INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          VibeDatabase::class.java,
          "vibesnap_local.db",
        ).build().also { INSTANCE = it }
      }
  }
}
