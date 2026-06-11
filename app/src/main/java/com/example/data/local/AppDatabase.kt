package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        FamilyVault::class,
        VaultMember::class,
        Story::class,
        Prompt::class,
        FamilyTreeRelative::class,
        LifeEvent::class,
        MemberRelativePermission::class,
        StoryReaction::class,
        Recipe::class
    ],
    version = 7,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun familyVaultDao(): FamilyVaultDao
    abstract fun vaultMemberDao(): VaultMemberDao
    abstract fun storyDao(): StoryDao
    abstract fun promptDao(): PromptDao
    abstract fun familyTreeRelativeDao(): FamilyTreeRelativeDao
    abstract fun lifeEventDao(): LifeEventDao
    abstract fun memberRelativePermissionDao(): MemberRelativePermissionDao
    abstract fun storyReactionDao(): StoryReactionDao
    abstract fun recipeDao(): RecipeDao


    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "family_archive_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
