package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "family_vaults")
data class FamilyVault(
    @PrimaryKey val id: String,
    val name: String,
    val coverPhotoUrl: String?,
    val createdAt: Long,
    val inviteCode: String
)

@Entity(tableName = "vault_members")
data class VaultMember(
    @PrimaryKey val userId: String,
    val role: String, // "STORYTELLER" or "KEEPER"
    val displayName: String,
    val photoUrl: String?,
    val joinedAt: Long
)

@Entity(tableName = "stories")
data class Story(
    @PrimaryKey val id: String,
    val vaultId: String,
    val storytellerId: String,
    val type: String, // "VOICE", "VIDEO", "PHOTO_VOICE"
    val title: String,
    val description: String,
    val mediaUrl: String?, // Local or remote path
    val thumbnailUrl: String?,
    val transcriptText: String?,
    val transcriptSegments: String?, // Plain text or mini-JSON segments
    val aiSummary: String?,
    val aiGoldenQuote: String?,
    val aiTags: String?, // Comma-separated
    val peopleMentioned: String?, // Comma-separated
    val placesMentioned: String?, // Comma-separated
    val estimatedYear: Int?,
    val emotionalTone: String?,
    val timelineYear: Int?,
    val isLegacyLetter: Boolean = false,
    val unlockDate: Long? = null,
    val duration: Long = 0, // In milliseconds
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val playCount: Int = 0,
    val isFavorite: Boolean = false
)

@Entity(tableName = "prompts")
data class Prompt(
    @PrimaryKey val id: String,
    val category: String,
    val questionText: String,
    val isAIGenerated: Boolean = false,
    val scheduledFor: Long? = null,
    val answeredByStoryId: String? = null,
    val createdBy: String? = null
)

@Entity(tableName = "family_tree_relatives")
data class FamilyTreeRelative(
    @PrimaryKey val id: String,
    val firstName: String,
    val lastName: String,
    val relationship: String,
    val birthYear: Int?,
    val deathYear: Int?,
    val photoUrl: String?,
    val fatherId: String?,
    val motherId: String?,
    val spouseId: String?,
    val biography: String?,
    val aiTimelineSummary: String? = null
)

@Entity(tableName = "member_relative_permissions", primaryKeys = ["userId", "relativeId"])
data class MemberRelativePermission(
    val userId: String,
    val relativeId: String,
    val permissionLevel: String // "CONTRIBUTOR", "VIEWER"
)

@Entity(tableName = "life_events")
data class LifeEvent(
    @PrimaryKey val id: String,
    val relativeId: String,
    val title: String,
    val description: String?,
    val eventYear: Int,
    val place: String?,
    val photoUrl: String? = null,
    val contributorId: String? = null
)

@Entity(tableName = "story_reactions", primaryKeys = ["storyId", "userId", "reactionType"])
data class StoryReaction(
    val storyId: String,
    val userId: String,
    val reactionType: String, // "HEART", "TEAR", "SMILE"
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "recipes")
data class Recipe(
    @PrimaryKey val id: String,
    val title: String,
    val contributorId: String,
    val contributorName: String,
    val description: String,
    val ingredients: String, // Comma-separated or newline-separated
    val instructions: String, // Multi-line text
    val category: String, // e.g. "Main Dish", "Dessert", "Baking", "Other"
    val prepTime: String?,
    val cookTime: String?,
    val photoUrl: String? = null,
    val voiceNoteStoryId: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)


