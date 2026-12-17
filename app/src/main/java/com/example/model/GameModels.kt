package com.example.model

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AnimalCategory(val label: String) {
    MAMMALS("Mammals"),
    BIRDS("Birds"),
    REPTILES("Reptiles"),
    MARINE("Marine"),
    INSECTS("Insects"),
}

enum class RarityTier(val label: String, val statMultiplier: Float) {
    COMMON("Common", 1.0f),
    RARE("Rare", 1.15f),
    LEGENDARY("Legendary", 1.32f),
    MYTHIC("Mythic", 1.5f),
}

enum class DietType(val label: String) {
    CARNIVORE("Carnivore"),
    HERBIVORE("Herbivore"),
    OMNIVORE("Omnivore"),
}

enum class LifeStage(val label: String, val minXp: Long, val powerScale: Float) {
    BABY("Baby", 0L, 0.55f),
    JUVENILE("Juvenile", 120L, 0.8f),
    ADULT("Adult", 350L, 1.0f),
    ALPHA("Alpha Leader", 900L, 1.25f);

    companion object {
        fun fromRaw(raw: String?): LifeStage =
            entries.firstOrNull { it.name == raw } ?: BABY

        fun forXp(xp: Long): LifeStage = when {
            xp >= ALPHA.minXp -> ALPHA
            xp >= ADULT.minXp -> ADULT
            xp >= JUVENILE.minXp -> JUVENILE
            else -> BABY
        }
    }
}

enum class WeatherType(val label: String) {
    CLEAR("Clear Sky"),
    RAIN("Tropical Rain"),
    STORM("Thunderstorm"),
    SNOW("Blizzard"),
    HEATWAVE("Scorching Sun"),
    FOG("Dense Mist"),
}

enum class SeasonType(val label: String) {
    SPRING("Spring Bloom"),
    SUMMER("High Summer"),
    AUTUMN("Dry Harvest"),
    WINTER("Deep Frost"),
}

enum class CameraPerspective(val label: String) {
    THIRD_PERSON("3rd Person"),
    FIRST_PERSON("1st Person"),
    GOD_MODE("God Mode"),
}

enum class RoomMode(val label: String, val maxCap: Int) {
    OPEN_WORLD("Open World", 24),
    ARENA_1V1("1v1 Ranked", 2),
    BATTLE_ROYALE("Battle Royale", 100),
    PRIVATE_SERVER("Private Server", 12),
    CLAN_WAR("Clan War", 20);

    companion object {
        fun fromRaw(raw: String?): RoomMode =
            entries.firstOrNull { it.name == raw } ?: OPEN_WORLD
    }
}

data class Species(
    val id: String,
    val name: String,
    val subtitle: String,
    val category: AnimalCategory,
    val rarity: RarityTier,
    val homeEcosystemId: String,
    val socialGroupName: String,
    val diet: DietType,
    val baseHealth: Int,
    val baseStrength: Int,
    val baseSpeed: Int,
    val baseEndurance: Int,
    val baseIntelligence: Int,
    val specialAbilityName: String,
    val specialAbilityDesc: String,
    val primaryColor: Long,
    val accentColor: Long,
)

data class Ecosystem(
    val id: String,
    val name: String,
    val climateTag: String,
    val description: String,
    val challenge: String,
    @DrawableRes val bannerRes: Int,
    val skyTopColor: Long,
    val skyHorizonColor: Long,
    val groundPrimaryColor: Long,
    val groundSecondaryColor: Long,
    val waterColor: Long,
    val defaultWeather: WeatherType,
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "WildExplorer",
    val activeSpeciesId: String = "african_lion",
    val activeEcosystemId: String = "african_savanna",
    val lifeStage: String = LifeStage.BABY.name,
    val generation: Long = 1L,
    val xp: Long = 0L,
    val dominanceRating: Long = 1000L,
    val strengthBonus: Long = 0L,
    val speedBonus: Long = 0L,
    val enduranceBonus: Long = 0L,
    val huntingBonus: Long = 0L,
    val arenaWins: Long = 0L,
    val battleRoyaleWins: Long = 0L,
    val clanName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FamilyMember(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val speciesId: String = "african_lion",
    val role: String = "OFFSPRING",
    val lifeStage: String = LifeStage.BABY.name,
    val geneticTrait: String = "Keen Senses",
    val generation: Long = 1L,
    val skillLevel: Long = 10L,
    val healthPercent: Long = 100L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val speciesId: String = "african_lion",
    val clanName: String = "",
    val dominanceRating: Long = 1000L,
    val arenaWins: Long = 0L,
    val battleRoyaleWins: Long = 0L,
    val generation: Long = 1L,
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MultiplayerRoom(
    @DocumentId val id: String = "",
    val hostId: String = "",
    val hostName: String = "",
    val roomName: String = "",
    val mode: String = RoomMode.OPEN_WORLD.name,
    val ecosystemId: String = "african_savanna",
    val inviteCode: String = "",
    val publicRoom: Boolean = true,
    val status: String = "WAITING",
    val playerCount: Long = 1L,
    val maxPlayers: Long = 12L,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)
