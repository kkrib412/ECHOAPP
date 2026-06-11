package com.example.data

import android.content.Context
import com.example.data.local.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

class FamilyArchiveRepository(private val db: AppDatabase) {

    // DAOs
    private val vaultDao = db.familyVaultDao()
    private val memberDao = db.vaultMemberDao()
    private val storyDao = db.storyDao()
    private val promptDao = db.promptDao()
    private val relativeDao = db.familyTreeRelativeDao()
    private val lifeEventDao = db.lifeEventDao()
    private val memberPermissionDao = db.memberRelativePermissionDao()
    private val storyReactionDao = db.storyReactionDao()
    private val recipeDao = db.recipeDao()

    // Exposed Flows
    val currentVaultFlow: Flow<FamilyVault?> = vaultDao.getVaultFlow()
    val membersFlow: Flow<List<VaultMember>> = memberDao.getMembersFlow()
    val allStoriesFlow: Flow<List<Story>> = storyDao.getAllStoriesFlow()
    val allPromptsFlow: Flow<List<Prompt>> = promptDao.getAllPromptsFlow()
    val unansweredPromptsFlow: Flow<List<Prompt>> = promptDao.getUnansweredPromptsFlow()
    val legacyLettersFlow: Flow<List<Story>> = storyDao.getLegacyLettersFlow()
    val allRelativesFlow: Flow<List<FamilyTreeRelative>> = relativeDao.getAllRelativesFlow()
    val allLifeEventsFlow: Flow<List<LifeEvent>> = lifeEventDao.getAllLifeEventsFlow()
    val allPermissionsFlow: Flow<List<MemberRelativePermission>> = memberPermissionDao.getAllPermissionsFlow()
    val allReactionsFlow: Flow<List<StoryReaction>> = storyReactionDao.getAllReactionsFlow()
    val allRecipesFlow: Flow<List<Recipe>> = recipeDao.getAllRecipesFlow()


    // Session State: Offline Auth & Active Role
    private val _currentUserRole = MutableStateFlow<String?>(null) // "STORYTELLER" or "KEEPER"
    val currentUserRole: StateFlow<String?> = _currentUserRole.asStateFlow()

    private val _currentUserId = MutableStateFlow<String?>(null)
    val currentUserId: StateFlow<String?> = _currentUserId.asStateFlow()

    private val _currentUserName = MutableStateFlow<String?>(null)
    val currentUserName: StateFlow<String?> = _currentUserName.asStateFlow()

    suspend fun getActiveVault(): FamilyVault? = vaultDao.getVault()

    suspend fun getStoryById(id: String): Story? = storyDao.getStoryById(id)

    suspend fun selectRole(role: String, userName: String) {
        val userId = _currentUserId.value ?: UUID.randomUUID().toString()
        _currentUserRole.value = role
        _currentUserId.value = userId
        _currentUserName.value = userName

        // Also add as member of current vault (if exists)
        val vault = getActiveVault()
        if (vault != null) {
            val member = VaultMember(
                userId = userId,
                role = role,
                displayName = userName,
                photoUrl = null,
                joinedAt = System.currentTimeMillis()
            )
            memberDao.insertMember(member)
        }
    }

    suspend fun initializeWithDemoData() {
        val count = db.openHelper.writableDatabase.compileStatement("SELECT COUNT(*) FROM prompts").simpleQueryForLong()
        if (count == 0L) {
            // Seed 10 beautiful heirloom starter questions across core categories
            val initialPrompts = listOf(
                Prompt(
                    id = "p1",
                    category = "Childhood & Growing Up",
                    questionText = "What is your earliest childhood memory, and what did your childhood home smell like?",
                    isAIGenerated = false
                ),
                Prompt(
                    id = "p2",
                    category = "Love & Marriage",
                    questionText = "How did you meet your first love, and how did you know they were the one?",
                    isAIGenerated = false
                ),
                Prompt(
                    id = "p3",
                    category = "Raising Children",
                    questionText = "What was the most surprising thing about becoming a parent for the first time?",
                    isAIGenerated = false
                ),
                Prompt(
                    id = "p4",
                    category = "Career & Life's Work",
                    questionText = "What was your very first job, and what did you buy with your first paycheck?",
                    isAIGenerated = false
                ),
                Prompt(
                    id = "p5",
                    category = "Hardest Moments / Surviving Hard Times",
                    questionText = "When times got incredibly tough during your life, what kept you going day after day?",
                    isAIGenerated = false
                ),
                Prompt(
                    id = "p6",
                    category = "Greatest Joys",
                    questionText = "If you could relive just one day from your entire life with absolute clarity, which day would it be?",
                    isAIGenerated = false
                ),
                Prompt(
                    id = "p7",
                    category = "Lessons & Wisdom",
                    questionText = "What is the most important lesson your parents ever taught you that you still live by today?",
                    isAIGenerated = false
                ),
                Prompt(
                    id = "p8",
                    category = "Things You Wish You'd Said",
                    questionText = "Is there an apology or a deep 'thank you' that you never quite got the chance to deliver? Say it here.",
                    isAIGenerated = false
                ),
                Prompt(
                    id = "p9",
                    category = "The World You Grew Up In",
                    questionText = "How has the world changed the most since you were a teenager? What do you miss the most?",
                    isAIGenerated = false
                ),
                Prompt(
                    id = "p10",
                    category = "Your Parents & Grandparents",
                    questionText = "What do you know about your grandparents? Tell us what kind of people they were.",
                    isAIGenerated = false
                )
            )
            for (p in initialPrompts) {
                promptDao.insertPrompt(p)
            }
        }
    }

    suspend fun createVault(vaultName: String, coverPhotoUrl: String? = null): FamilyVault {
        val vaultId = UUID.randomUUID().toString()
        val suffix = (Math.random() * 9000).toInt() + 1000
        val inviteCode = "VAULT-$suffix"

        val newVault = FamilyVault(
            id = vaultId,
            name = vaultName,
            coverPhotoUrl = coverPhotoUrl,
            createdAt = System.currentTimeMillis(),
            inviteCode = inviteCode
        )
        vaultDao.insertVault(newVault)

        // Add creator as member
        val userId = _currentUserId.value ?: UUID.randomUUID().toString()
        _currentUserId.value = userId
        val role = _currentUserRole.value ?: "KEEPER"

        val member = VaultMember(
            userId = userId,
            role = role,
            displayName = _currentUserName.value ?: "Family Member",
            photoUrl = null,
            joinedAt = System.currentTimeMillis()
        )
        memberDao.insertMember(member)

        // Add some default members to make the vault feel alive
        if (role == "STORYTELLER") {
            memberDao.insertMember(VaultMember("demo_keeper", "KEEPER", "Grandchild Sarah", null, System.currentTimeMillis() - 86400000))
        } else {
            memberDao.insertMember(VaultMember("demo_storyteller", "STORYTELLER", "Grandma Eleanor", null, System.currentTimeMillis() - 86400000))
        }

        // Auto-seed demo content
        insertDemos(vaultId)

        return newVault
    }

    suspend fun joinVault(code: String): FamilyVault? {
        // Mock join vault locally
        val vaultId = UUID.randomUUID().toString()
        val cleanCode = code.uppercase().trim()
        val newVault = FamilyVault(
            id = vaultId,
            name = "Eleanor's Family Box",
            coverPhotoUrl = null,
            createdAt = System.currentTimeMillis() - 604800000,
            inviteCode = cleanCode
        )
        vaultDao.insertVault(newVault)

        // Add active member
        val userId = _currentUserId.value ?: UUID.randomUUID().toString()
        _currentUserId.value = userId
        val role = _currentUserRole.value ?: "STORYTELLER"

        val member = VaultMember(
            userId = userId,
            role = role,
            displayName = _currentUserName.value ?: "Family Member",
            photoUrl = null,
            joinedAt = System.currentTimeMillis()
        )
        memberDao.insertMember(member)

        // Populate a demo storyteller/keeper based on selected role
        if (role == "KEEPER") {
            memberDao.insertMember(VaultMember("storyteller_id", "STORYTELLER", "Grandma Eleanor", null, System.currentTimeMillis() - 604800000))
        } else {
            memberDao.insertMember(VaultMember("keeper_id", "KEEPER", "Keeper Thomas", null, System.currentTimeMillis() - 604800000))
        }

        // Auto-seed stories and family tree elements
        insertDemos(vaultId)

        return newVault
    }

    private suspend fun insertDemos(vaultId: String) {
        val dem1 = Story(
            id = "demo_s1",
            vaultId = vaultId,
            storytellerId = "storyteller_id",
            type = "VOICE",
            title = "Setting Root in our Backyard",
            description = "The day we planted the old walnut tree in the backyard in 1968.",
            mediaUrl = null,
            thumbnailUrl = "photo_backyard",
            transcriptText = "We bought this house in the winter of 1967. The following spring, Thomas and I bought a tiny walnut sapling from the garden center on the corner. We spent the whole afternoon digging. The soil was so tough! But we watered it, and we said: 'this will grow as our children grow.' Today, that walnut tree is fifty feet tall, and my grandchildren swing from its branches. Life settles in roots like that.",
            transcriptSegments = null,
            aiSummary = "Eleanor shares the memory of planting their backyard walnut tree in 1968, reflecting on how it grew alongside her children and now serves her grand-kids.",
            aiGoldenQuote = "Today, that walnut tree is fifty feet tall... Life settles in roots like that.",
            aiTags = "Home, Gardening, Nature, 1960s",
            peopleMentioned = "Thomas, Eleanor",
            placesMentioned = "Backyard, Garden Center",
            estimatedYear = 1968,
            emotionalTone = "Joy",
            timelineYear = 1968,
            duration = 142000,
            createdAt = System.currentTimeMillis() - 172800000
        )
        val dem2 = Story(
            id = "demo_s2",
            vaultId = vaultId,
            storytellerId = "storyteller_id",
            type = "VOICE",
            title = "A Wedding in the Parlor",
            description = "How our parlor wedding came together on a shoestring budget during the winter snows.",
            mediaUrl = null,
            thumbnailUrl = "photo_parlor",
            transcriptText = "We didn't have money for a grand hall, let alone a fancy dress. But my mother spun the lace from a table runner. We opened up the parlor, lit every single lamp, and cooked warm cherry pies. It was snowing so heavily outside that the guests had to stay in the hallway to warm their coats. But inside, it smelled like vanilla and sugar and wood-smoke. It was the warmest room in the world.",
            transcriptSegments = null,
            aiSummary = "Eleanor describes her intimate parlor wedding, detailing how her mother made lace from a tablecloth and how they served cherry pies in a cozy room during a heavy snowstorm.",
            aiGoldenQuote = "It was snowing heavily outside... but inside, it was the warmest room in the world.",
            aiTags = "Marriage, Weddings, Family, Love",
            peopleMentioned = "Mother, Thomas",
            placesMentioned = "The Parlor, Family Home",
            estimatedYear = 1962,
            emotionalTone = "Love",
            timelineYear = 1962,
            duration = 185000,
            createdAt = System.currentTimeMillis() - 86400000
        )
        storyDao.insertStory(dem1)
        storyDao.insertStory(dem2)

        // Seed default family heirloom recipes
        val rcp1 = Recipe(
            id = "demo_r1",
            title = "Grandma Eleanor's Soft Peach Cobbler",
            contributorId = "demo_storyteller",
            contributorName = "Grandma Eleanor",
            description = "A warm, rustic peach cobbler with a golden flaky grid topping. Passed down through four generations of Iowa bakers.",
            ingredients = "6 cups fresh sliced peaches\n1 cup white sugar\n1/2 cup unsalted butter\n1 tsp ground cinnamon\n1.5 cups all-purpose flour\n2 tsp baking powder\n1/2 cup whole milk",
            instructions = "1. Preheat oven to 375°F (190°C) and grease a baking dish.\n2. Toss peaches with sugar, cinnamon, and butter in the dish.\n3. Whisk flour, baking powder, and sugar with milk and melted butter into a batter.\n4. Drop tablespoons of batter evenly over peaches.\n5. Bake for 40-45 minutes until topping is beautifully golden.",
            category = "Dessert",
            prepTime = "20 mins",
            cookTime = "45 mins"
        )
        val rcp2 = Recipe(
            id = "demo_r2",
            title = "Arthur's Seasoned Skillet Cornbread",
            contributorId = "arthur_vance",
            contributorName = "Great-Grandfather Arthur",
            description = "A crispy, honey-sweetened southern-style baked cornbread inside a fully seasoned cast-iron skillet.",
            ingredients = "1 cup yellow cornmeal\n1 cup all-purpose flour\n1/4 cup sugar\n4 tsp baking powder\n1 cup whole milk\n1 egg\n1/4 cup melted butter\n2 tbsp warm honey",
            instructions = "1. Preheat a cast-iron skillet inside the oven to 400°F (200°C).\n2. Whisk cornmeal, flour, sugar, baking powder together.\n3. Combine milk, egg, butter, honey, then pour into dry ingredients.\n4. Pour batter into the hot greased sizzle skillet.\n5. Bake for 22 minutes until clean toothpick center insert.",
            category = "Baking",
            prepTime = "10 mins",
            cookTime = "22 mins"
        )
        recipeDao.insertRecipe(rcp1)
        recipeDao.insertRecipe(rcp2)

        insertDemoRelatives()
    }

    private suspend fun insertDemoRelatives() {
        val r1 = FamilyTreeRelative("eleanor_vance", "Eleanor", "Vance", "Grandmother (Storyteller)", 1939, null, "eleanor_vance", null, null, "thomas_vance", "Primary storyteller of our legacy. Born in rural Iowa, survived the massive blizzards, loved classical music, and planted the old walnut tree.")
        val r2 = FamilyTreeRelative("thomas_vance", "Thomas", "Vance", "Grandfather", 1936, 2018, "thomas_vance", null, null, "eleanor_vance", "Determined gardener, local history teacher, and storyteller of quiet virtues. Devoted his summer afternoons to tending the family peach orchards.")
        val r3 = FamilyTreeRelative("marie_miller", "Marie", "Vance-Miller", "Mother", 1964, null, "marie_miller", "thomas_vance", "eleanor_vance", "charles_miller", "Librarian and family preservationist. Holds a lifetime interest in restoring vintage printed photos and capturing stories.")
        val r4 = FamilyTreeRelative("charles_miller", "Charles", "Miller", "Father", 1961, null, "charles_miller", null, null, "marie_miller", "Local cabinet maker and woodworking artisan. Built the swing-sets and the children's wooden toybox under the backyard walnut tree.")
        val r5 = FamilyTreeRelative("sarah_miller", "Sarah", "Miller", "Grandchild (Keeper)", 1994, null, "sarah_miller", "charles_miller", "marie_miller", null, "Devoted grandchild and active keeper. Coordinates the spoken recordings and helps grandmother preserve physical artifacts.")
        val r6 = FamilyTreeRelative("arthur_vance", "Arthur", "Vance", "Great-Grandfather", 1910, 1992, "arthur_vance", null, null, null, "Pioneering midwest railroad engineer and fiddle player. Loved spinning logs and telling tall tales during the long winter hearth evenings.")

        val relatives = listOf(r1, r2, r3, r4, r5, r6)
        for (r in relatives) {
            relativeDao.insertRelative(r)
        }

        // Seeding chronicled major life events for relatives
        val demoEvents = listOf(
            LifeEvent("le1", "eleanor_vance", "Graduated High Honors", "Graduated top of her class from Iowa State Academy, studying classic literature.", 1957, "Iowa State Academy"),
            LifeEvent("le2", "eleanor_vance", "Parlor Wedding", "Married Thomas Vance in an intimate winter parlor ceremony during a heavy blizzard.", 1962, "Vance Parlor, Family Homestead"),
            LifeEvent("le3", "eleanor_vance", "Welcomed Marie", "Gave birth to Marie Vance-Miller, her first child.", 1964, "Local Mercy Hospital"),
            LifeEvent("le4", "eleanor_vance", "Planted Walnut Tree", "Planted the backyard walnut sapling with Thomas, which today is over 50 feet tall.", 1968, "Backyard Homestead"),
            
            LifeEvent("le5", "thomas_vance", "Began Teaching History", "Accepted position as History Instructor at the local high school, starting his lifelong journey in education.", 1958, "Oak Ridge High School"),
            LifeEvent("le6", "thomas_vance", "Heirloom Orchard Start", "Planted the backyard peach orchard, tending thousands of fruits each summer.", 1985, "Vance Peach Orchard"),
            LifeEvent("le7", "thomas_vance", "Peaceful Passing", "Passed away peacefully at home, leaving a beautiful legacy of oral history.", 2018, "Homestead Parlor"),
            
            LifeEvent("le8", "marie_miller", "Library Science Degree", "Successfully finished her studies in archival preservation and library management.", 1986, "Iowa State Library"),
            LifeEvent("le9", "marie_miller", "Married Charles Miller", "Sealed vows under the backyard walnut tree in an elegant summer wedding.", 1989, "Homestead Backyard"),
            
            LifeEvent("le10", "arthur_vance", "Midwest Railroad Engineer", "Promoted to primary engineer line leader under Missouri-Iowa railroad division.", 1932, "Midwest Terminal"),
            LifeEvent("le11", "arthur_vance", "Fiddler Victory Solo", "Led local square dance victory celebration performing classic pioneer tunes.", 1945, "County Fair Grounds")
        )

        for (event in demoEvents) {
            lifeEventDao.insertLifeEvent(event)
        }

        // Seed default member-relative permissions
        val defaultPermissions = listOf(
            MemberRelativePermission("demo_keeper", "eleanor_vance", "CONTRIBUTOR"),
            MemberRelativePermission("demo_keeper", "thomas_vance", "VIEWER"),
            MemberRelativePermission("demo_storyteller", "eleanor_vance", "CONTRIBUTOR"),
            MemberRelativePermission("demo_storyteller", "thomas_vance", "CONTRIBUTOR"),
            MemberRelativePermission("keeper_id", "eleanor_vance", "CONTRIBUTOR"),
            MemberRelativePermission("keeper_id", "thomas_vance", "CONTRIBUTOR"),
            MemberRelativePermission("storyteller_id", "eleanor_vance", "CONTRIBUTOR"),
            MemberRelativePermission("storyteller_id", "thomas_vance", "CONTRIBUTOR")
        )
        for (perm in defaultPermissions) {
            memberPermissionDao.insertPermission(perm)
        }

    }

    suspend fun saveVault(vault: FamilyVault) = vaultDao.insertVault(vault)
    suspend fun saveMember(member: VaultMember) = memberDao.insertMember(member)
    suspend fun deleteMember(member: VaultMember) = memberDao.deleteMember(member)
    suspend fun saveStory(story: Story) = storyDao.insertStory(story)
    suspend fun updateStory(story: Story) = storyDao.updateStory(story)
    suspend fun deleteStory(id: String) = storyDao.deleteStoryById(id)
    suspend fun savePrompt(prompt: Prompt) = promptDao.insertPrompt(prompt)
    suspend fun deletePrompt(id: String) = promptDao.deletePromptById(id)
    suspend fun saveRelative(relative: FamilyTreeRelative) = relativeDao.insertRelative(relative)
    suspend fun updateRelative(relative: FamilyTreeRelative) = relativeDao.updateRelative(relative)
    suspend fun deleteRelative(id: String) = relativeDao.deleteRelativeById(id)
    suspend fun saveLifeEvent(lifeEvent: LifeEvent) = lifeEventDao.insertLifeEvent(lifeEvent)
    suspend fun deleteLifeEvent(id: String) = lifeEventDao.deleteLifeEventById(id)
    suspend fun deleteEventsForRelative(relativeId: String) = lifeEventDao.deleteEventsForRelative(relativeId)

    suspend fun savePermission(permission: MemberRelativePermission) = memberPermissionDao.insertPermission(permission)
    suspend fun savePermissions(permissions: List<MemberRelativePermission>) = memberPermissionDao.insertPermissions(permissions)
    suspend fun deletePermission(userId: String, relativeId: String) = memberPermissionDao.deletePermission(userId, relativeId)

    suspend fun saveReaction(reaction: StoryReaction) = storyReactionDao.insertReaction(reaction)
    suspend fun deleteReaction(storyId: String, userId: String, reactionType: String) = storyReactionDao.deleteReaction(storyId, userId, reactionType)

    suspend fun saveRecipe(recipe: Recipe) = recipeDao.insertRecipe(recipe)
    suspend fun deleteRecipe(id: String) = recipeDao.deleteRecipe(id)
    suspend fun updateRecipeVoiceNote(recipeId: String, storyId: String?) = recipeDao.updateRecipeVoiceNote(recipeId, storyId)

    suspend fun clearVault() {
        vaultDao.clearVaults()
        memberDao.clearMembers()
        storyDao.clearAllStories()
        promptDao.clearAllPrompts()
        relativeDao.clearAllRelatives()
        lifeEventDao.clearAllLifeEvents()
        memberPermissionDao.clearPermissions()
        storyReactionDao.clearReactions()
        recipeDao.clearRecipes()
        _currentUserRole.value = null
        _currentUserId.value = null
        _currentUserName.value = null
    }
}
