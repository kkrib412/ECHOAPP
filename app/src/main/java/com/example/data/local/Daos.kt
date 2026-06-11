package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface FamilyVaultDao {
    @Query("SELECT * FROM family_vaults LIMIT 1")
    fun getVaultFlow(): Flow<FamilyVault?>

    @Query("SELECT * FROM family_vaults LIMIT 1")
    suspend fun getVault(): FamilyVault?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVault(vault: FamilyVault)

    @Query("DELETE FROM family_vaults")
    suspend fun clearVaults()
}

@Dao
interface VaultMemberDao {
    @Query("SELECT * FROM vault_members ORDER BY joinedAt ASC")
    fun getMembersFlow(): Flow<List<VaultMember>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMember(member: VaultMember)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMembers(members: List<VaultMember>)

    @Delete
    suspend fun deleteMember(member: VaultMember)

    @Query("DELETE FROM vault_members")
    suspend fun clearMembers()
}

@Dao
interface StoryDao {
    @Query("SELECT * FROM stories ORDER BY createdAt DESC")
    fun getAllStoriesFlow(): Flow<List<Story>>

    @Query("SELECT * FROM stories WHERE id = :storyId LIMIT 1")
    fun getStoryByIdFlow(storyId: String): Flow<Story?>

    @Query("SELECT * FROM stories WHERE id = :storyId LIMIT 1")
    suspend fun getStoryById(storyId: String): Story?

    @Query("SELECT * FROM stories WHERE isLegacyLetter = 1 ORDER BY createdAt DESC")
    fun getLegacyLettersFlow(): Flow<List<Story>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStory(story: Story)

    @Update
    suspend fun updateStory(story: Story)

    @Query("DELETE FROM stories WHERE id = :storyId")
    suspend fun deleteStoryById(storyId: String)

    @Query("DELETE FROM stories")
    suspend fun clearAllStories()
}

@Dao
interface PromptDao {
    @Query("SELECT * FROM prompts ORDER BY scheduledFor ASC, id DESC")
    fun getAllPromptsFlow(): Flow<List<Prompt>>

    @Query("SELECT * FROM prompts WHERE answeredByStoryId IS NULL ORDER BY scheduledFor ASC, id DESC")
    fun getUnansweredPromptsFlow(): Flow<List<Prompt>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPrompt(prompt: Prompt)

    @Update
    suspend fun updatePrompt(prompt: Prompt)

    @Query("DELETE FROM prompts WHERE id = :promptId")
    suspend fun deletePromptById(promptId: String)

    @Query("DELETE FROM prompts")
    suspend fun clearAllPrompts()
}

@Dao
interface FamilyTreeRelativeDao {
    @Query("SELECT * FROM family_tree_relatives ORDER BY birthYear ASC")
    fun getAllRelativesFlow(): Flow<List<FamilyTreeRelative>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRelative(relative: FamilyTreeRelative)

    @Update
    suspend fun updateRelative(relative: FamilyTreeRelative)

    @Query("DELETE FROM family_tree_relatives WHERE id = :relativeId")
    suspend fun deleteRelativeById(relativeId: String)

    @Query("DELETE FROM family_tree_relatives")
    suspend fun clearAllRelatives()
}

@Dao
interface LifeEventDao {
    @Query("SELECT * FROM life_events ORDER BY eventYear ASC")
    fun getAllLifeEventsFlow(): Flow<List<LifeEvent>>

    @Query("SELECT * FROM life_events WHERE relativeId = :relativeId ORDER BY eventYear ASC")
    fun getLifeEventsForRelativeFlow(relativeId: String): Flow<List<LifeEvent>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLifeEvent(lifeEvent: LifeEvent)

    @Query("DELETE FROM life_events WHERE id = :eventId")
    suspend fun deleteLifeEventById(eventId: String)

    @Query("DELETE FROM life_events WHERE relativeId = :relativeId")
    suspend fun deleteEventsForRelative(relativeId: String)

    @Query("DELETE FROM life_events")
    suspend fun clearAllLifeEvents()
}

@Dao
interface MemberRelativePermissionDao {
    @Query("SELECT * FROM member_relative_permissions")
    fun getAllPermissionsFlow(): Flow<List<MemberRelativePermission>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPermission(permission: MemberRelativePermission)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPermissions(permissions: List<MemberRelativePermission>)

    @Query("DELETE FROM member_relative_permissions WHERE userId = :userId AND relativeId = :relativeId")
    suspend fun deletePermission(userId: String, relativeId: String)

    @Query("DELETE FROM member_relative_permissions")
    suspend fun clearPermissions()
}

@Dao
interface StoryReactionDao {
    @Query("SELECT * FROM story_reactions")
    fun getAllReactionsFlow(): Flow<List<StoryReaction>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReaction(reaction: StoryReaction)

    @Query("DELETE FROM story_reactions WHERE storyId = :storyId AND userId = :userId AND reactionType = :reactionType")
    suspend fun deleteReaction(storyId: String, userId: String, reactionType: String)

    @Query("DELETE FROM story_reactions")
    suspend fun clearReactions()
}

@Dao
interface RecipeDao {
    @Query("SELECT * FROM recipes ORDER BY createdAt DESC")
    fun getAllRecipesFlow(): Flow<List<Recipe>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecipe(recipe: Recipe)

    @Query("DELETE FROM recipes WHERE id = :id")
    suspend fun deleteRecipe(id: String)

    @Query("UPDATE recipes SET voiceNoteStoryId = :storyId WHERE id = :recipeId")
    suspend fun updateRecipeVoiceNote(recipeId: String, storyId: String?)

    @Query("DELETE FROM recipes")
    suspend fun clearRecipes()
}


