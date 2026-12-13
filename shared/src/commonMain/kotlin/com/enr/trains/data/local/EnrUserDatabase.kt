package com.enr.trains.data.local

import androidx.room.ConstructedBy
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.Upsert

@Entity(tableName = "app_preference")
data class AppPreferenceEntity(
    @PrimaryKey val key: String,
    val value: String,
)

@Dao
interface AppPreferenceDao {
    @Query("SELECT value FROM app_preference WHERE key = :key")
    suspend fun get(key: String): String?

    @Upsert
    suspend fun set(entity: AppPreferenceEntity)
}

@Database(
    entities = [AppPreferenceEntity::class],
    version = 1,
)
@ConstructedBy(EnrUserDatabaseConstructor::class)
abstract class EnrUserDatabase : RoomDatabase() {
    abstract fun preferenceDao(): AppPreferenceDao
}

@Suppress("NO_ACTUAL_FOR_EXPECT")
expect object EnrUserDatabaseConstructor : RoomDatabaseConstructor<EnrUserDatabase> {
    override fun initialize(): EnrUserDatabase
}

expect class UserDatabaseBuilder {
    fun build(): EnrUserDatabase
}
