package com.example.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        AccountEntity::class,
        ChatEntity::class,
        MessageEntity::class,
        ContactEntity::class,
        FeedPostEntity::class,
        DiscoverChannelEntity::class,
        BookmarkEntity::class,
        FolderEntity::class,
        AutomationRuleEntity::class,
        AutomationLogEntity::class,
        DownloadEntity::class,
        NotificationEntity::class,
        SearchHistoryEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class TygramDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun chatDao(): ChatDao
    abstract fun messageDao(): MessageDao
    abstract fun contactDao(): ContactDao
    abstract fun feedPostDao(): FeedPostDao
    abstract fun discoverChannelDao(): DiscoverChannelDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun folderDao(): FolderDao
    abstract fun automationDao(): AutomationDao
    abstract fun downloadDao(): DownloadDao
    abstract fun notificationDao(): NotificationDao
    abstract fun searchHistoryDao(): SearchHistoryDao

    companion object {
        @Volatile
        private var instance: TygramDatabase? = null

        fun getInstance(context: Context): TygramDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    TygramDatabase::class.java,
                    "tygram_local.db",
                ).build().also { instance = it }
            }
        }
    }
}
