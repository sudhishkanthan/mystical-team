package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.dao.AppDao
import com.example.data.model.Article
import com.example.data.model.UserProfile
import com.example.data.model.InterestTag
import com.example.data.model.ReadingHistoryItem
import com.example.data.model.DefaultNewsData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [Article::class, UserProfile::class, InterestTag::class, ReadingHistoryItem::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun appDao(): AppDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "mystical_team_database"
                )
                    .addCallback(DatabaseCallback(scope))
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private class DatabaseCallback(
            private val scope: CoroutineScope
        ) : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    scope.launch(Dispatchers.IO) {
                        populateDatabase(database.appDao())
                    }
                }
            }

            suspend fun populateDatabase(dao: AppDao) {
                // 1. Save Default User Profile
                dao.saveUserProfile(UserProfile())

                // 2. Insert Interest Tags
                val interests = listOf(
                    InterestTag("Quantum Mechanics", "science"),
                    InterestTag("Medieval Europe", "house"),
                    InterestTag("Ancient Civilizations", "account_balance"),
                    InterestTag("Astrophysics", "rocket_launch")
                )
                dao.insertInterests(interests)

                // 3. Seed Articles from centralized helper
                val articles = DefaultNewsData.getDefaultArticles()
                dao.insertArticles(articles)
            }
        }
    }
}
