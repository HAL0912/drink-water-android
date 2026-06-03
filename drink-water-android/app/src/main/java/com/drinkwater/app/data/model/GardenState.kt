package com.drinkwater.app.data.model

data class GardenState(
    val initialGrantClaimed: Boolean = true,
    val produceMigrationClaimed: Boolean = true,
    val seeds: List<SeedInventoryItem> = listOf(
        SeedInventoryItem(seedType = Companion.BASIC_SEED_TYPE, count = 12)
    ),
    val produce: List<ProduceInventoryItem> = emptyList(),
    val crops: List<PlantedCrop> = emptyList(),
    val collection: List<GardenCollectionItem> = emptyList(),
    val rest: RestState = RestState()
) {
    companion object {
        const val POTATO_SEED = "potatoSeed"
        const val BELL_PEPPER_SEED = "bellPepperSeed"
        const val CARROT_SEED = "carrotSeed"
        const val NAPA_CABBAGE_SEED = "napaCabbageSeed"
        const val BROCCOLI_SEED = "broccoliSeed"
        const val RADISH_SEED = "radishSeed"
        const val PUMPKIN_SEED = "pumpkinSeed"
        const val ONION_SEED = "onionSeed"
        const val EGGPLANT_SEED = "eggplantSeed"
        const val PEA_SEED = "gardenPeaSeed"

        const val POTATO_CROP = "potato"
        const val BELL_PEPPER_CROP = "bellPepper"
        const val CARROT_CROP = "carrot"
        const val NAPA_CABBAGE_CROP = "napaCabbage"
        const val BROCCOLI_CROP = "broccoli"
        const val RADISH_CROP = "radish"
        const val PUMPKIN_CROP = "pumpkin"
        const val ONION_CROP = "onion"
        const val EGGPLANT_CROP = "eggplant"
        const val PEA_CROP = "gardenPea"

        const val BASIC_SEED_TYPE = POTATO_SEED
        const val INITIAL_BASIC_SEEDS = 12
        const val REST_COOLDOWN_MINUTES = 20L
        const val REST_SHORT_BREAK_SECONDS = 60
        const val REST_MEDIUM_BREAK_SECONDS = 120
        const val REST_LONG_BREAK_SECONDS = 180
        const val REST_SHORT_BOOST_SECONDS = 3600  // 1 hour
        const val REST_MEDIUM_BOOST_SECONDS = 7200  // 2 hours
        const val REST_LONG_BOOST_SECONDS = 10800   // 3 hours
        const val DAY_SECONDS = 86400L
        const val SNOOZE_MINUTES = 10L

        fun seedTier(seedType: String): Int = when (seedType) {
            POTATO_SEED, BELL_PEPPER_SEED, CARROT_SEED, NAPA_CABBAGE_SEED, PEA_SEED -> 1
            BROCCOLI_SEED, RADISH_SEED, ONION_SEED, PUMPKIN_SEED -> 2
            EGGPLANT_SEED -> 3
            else -> 1
        }

        fun cropTier(cropType: String): Int = when (cropType) {
            POTATO_CROP, BELL_PEPPER_CROP, CARROT_CROP, NAPA_CABBAGE_CROP, PEA_CROP -> 1
            BROCCOLI_CROP, RADISH_CROP, ONION_CROP, PUMPKIN_CROP -> 2
            EGGPLANT_CROP -> 3
            else -> 1
        }

        fun cropTypeForSeed(seedType: String): String = when (seedType) {
            BELL_PEPPER_SEED -> BELL_PEPPER_CROP
            CARROT_SEED -> CARROT_CROP
            NAPA_CABBAGE_SEED -> NAPA_CABBAGE_CROP
            BROCCOLI_SEED -> BROCCOLI_CROP
            RADISH_SEED -> RADISH_CROP
            ONION_SEED -> ONION_CROP
            EGGPLANT_SEED -> EGGPLANT_CROP
            PEA_SEED -> PEA_CROP
            PUMPKIN_SEED -> PUMPKIN_CROP
            else -> POTATO_CROP
        }

        fun seedTypeForCrop(cropType: String): String = when (cropType) {
            BELL_PEPPER_CROP -> BELL_PEPPER_SEED
            CARROT_CROP -> CARROT_SEED
            NAPA_CABBAGE_CROP -> NAPA_CABBAGE_SEED
            BROCCOLI_CROP -> BROCCOLI_SEED
            RADISH_CROP -> RADISH_SEED
            ONION_CROP -> ONION_SEED
            EGGPLANT_CROP -> EGGPLANT_SEED
            PEA_CROP -> PEA_SEED
            PUMPKIN_CROP -> PUMPKIN_SEED
            else -> POTATO_SEED
        }
    }
}

data class SeedInventoryItem(
    val seedType: String,
    val count: Int
)

data class ProduceInventoryItem(
    val cropType: String,
    val count: Int
)

data class PlantedCrop(
    val dayKey: String,
    val seedType: String,
    val plantedAt: String,
    val harvestedAt: String? = null,
    val boostAppliedSeconds: Int = 0
)

data class GardenCollectionItem(
    val cropType: String,
    val harvestCount: Int = 0,
    val firstHarvestedAt: String? = null,
    val lastHarvestedAt: String? = null
)

data class RestState(
    val active: Boolean = false,
    val startedAt: String? = null,
    val endsAt: String? = null,
    val cooldownEndsAt: String? = null,
    val maxDurationSeconds: Int = 0,
    val plannedBoostSeconds: Int = 0
)
