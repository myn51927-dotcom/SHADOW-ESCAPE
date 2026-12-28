package com.example.game

import android.graphics.RectF

enum class GamePhase {
    MAIN_MENU,
    PLAYING,
    PAUSED,
    GAME_OVER,
    ENDING,
    VICTORY
}

enum class Biome {
    DARK_FOREST,
    RUINED_BRIDGE,
    UNDERGROUND_CAVE,
    ANCIENT_TEMPLE,
    SANCTUARY
}

enum class PlatformType {
    GROUND,
    STONE_LEDGE,
    RUINED_BRIDGE,
    WOOD_PLATFORM,
    MOVING_HORIZONTAL,
    MOVING_VERTICAL,
    CAVE_ROCK,
    TEMPLE_PILLAR,
    CEILING_ROCK,
    SECRET_FLOOR
}

data class Platform(
    val id: Int,
    var x: Float,
    var y: Float,
    val width: Float,
    val height: Float,
    val type: PlatformType,
    val oneWay: Boolean = false,
    val startX: Float = x,
    val startY: Float = y,
    val moveRangeX: Float = 0f,
    val moveRangeY: Float = 0f,
    val moveSpeed: Float = 0f,
    var movePhase: Float = 0f,
    var prevX: Float = x,
    var prevY: Float = y
) {
    val deltaX: Float get() = x - prevX
    val deltaY: Float get() = y - prevY
    val right: Float get() = x + width
    val bottom: Float get() = y + height
}

data class Ladder(
    val x: Float, // center X
    val topY: Float,
    val bottomY: Float,
    val width: Float = 36f
) {
    val left: Float get() = x - width * 0.5f
    val right: Float get() = x + width * 0.5f
}

enum class HidingType {
    BUSH,
    STONE_ARCH,
    TEMPLE_ALCOVE,
    PILLAR_SHADOW
}

data class HidingSpot(
    val id: Int,
    val x: Float,
    val y: Float, // top Y
    val width: Float,
    val height: Float,
    val type: HidingType
) {
    val centerX: Float get() = x + width * 0.5f
    val bottom: Float get() = y + height
}

enum class TrapType {
    SPIKES,
    PENDULUM_SCYTHE,
    SHADOW_FLAME,
    FALLING_STALACTITE
}

data class Trap(
    val id: Int,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val type: TrapType,
    val period: Float = 2.6f,
    val phaseOffset: Float = 0f,
    val armLength: Float = 135f,
    val maxAngleRad: Float = 0.85f,
    var currentAngle: Float = 0f,
    var activeRatio: Float = 1f, // used for flame pulse / spike state
    var fallingY: Float = y,
    var fallingVy: Float = 0f,
    var triggered: Boolean = false,
    var resetTimer: Float = 0f
)

enum class CollectibleType {
    COIN,
    HIDDEN_RELIC
}

data class Collectible(
    val id: Int,
    val x: Float,
    val y: Float,
    val type: CollectibleType,
    var collected: Boolean = false,
    val bobOffset: Float = 0f
)

data class Checkpoint(
    val index: Int,
    val x: Float,
    val y: Float, // ground Y where lantern stands
    var activated: Boolean = false,
    var glowProgress: Float = 0f
)

data class SecretPassage(
    val id: Int,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    var revealAlpha: Float = 1f // 1f = opaque dark wall/foliage, fades to 0.12f when player enters
)

enum class EnemyBehavior {
    PATROL,
    STALKER,
    HUNTER
}

enum class EnemyState {
    PATROLLING,
    ALERTED,
    CHASING,
    SEARCHING,
    VANISHING
}

data class ShadowEnemy(
    val id: Int,
    var x: Float,
    val y: Float, // feet Y
    val patrolMinX: Float,
    val patrolMaxX: Float,
    val behavior: EnemyBehavior,
    val speed: Float,
    val detectRange: Float,
    val width: Float = 44f,
    val height: Float = 74f,
    var vx: Float = speed,
    var facingRight: Boolean = true,
    var state: EnemyState = EnemyState.PATROLLING,
    var alertTimer: Float = 0f,
    var searchTimer: Float = 0f,
    var lastSeenPlayerX: Float = x,
    var animPhase: Float = 0f,
    var vanishAlpha: Float = 1f,
    var wispSeed: Float = id * 1.7f,
    var hp: Int = if (behavior == EnemyBehavior.HUNTER) 2 else 1,
    val maxHp: Int = if (behavior == EnemyBehavior.HUNTER) 2 else 1,
    var hitFlashTimer: Float = 0f,
    var defeated: Boolean = false
) {
    val startX: Float = x
    val centerX: Float get() = x + width * 0.5f
    val topY: Float get() = y - height
}

enum class SceneryType {
    DEAD_TREE,
    PINE_SILHOUETTE,
    TORII_GATE,
    BROKEN_COLUMN,
    STONE_STATUE,
    HANGING_VINES,
    CAVE_STALACTITE,
    RUINED_ARCH,
    LANTERN_POST,
    TEMPLE_BRAZIER,
    GRASS_TUFT,
    STONE_CAIRN,
    SANCTUARY_PILLAR
}

data class SceneryProp(
    val x: Float,
    val y: Float, // base Y (or top Y for hanging vines/stalactites)
    val scale: Float,
    val type: SceneryType,
    val flip: Boolean = false,
    val seed: Float = 0f
)

data class GoldenOrb(
    val x: Float,
    val y: Float,
    val radius: Float = 46f,
    var activated: Boolean = false,
    var expansionProgress: Float = 0f // 0..1 wave across entire world
)

data class ScarfNode(var x: Float, var y: Float)

class PlayerState(
    var x: Float = 140f,
    var y: Float = 464f,
    val width: Float = 32f,
    val height: Float = 56f
) {
    var vx: Float = 0f
    var vy: Float = 0f
    var facingRight: Boolean = true
    var grounded: Boolean = false
    var climbing: Boolean = false
    var hiding: Boolean = false
    var activeHidingSpotId: Int? = null
    var canHide: Boolean = false
    var canClimb: Boolean = false
    var jumpsRemaining: Int = 2
    var coyoteTimer: Float = 0f
    var jumpBufferTimer: Float = 0f
    var runAnimPhase: Float = 0f
    var footstepAccum: Float = 0f
    var invulnTimer: Float = 0f
    var hurtFlashTimer: Float = 0f
    var squashX: Float = 1f
    var squashY: Float = 1f
    var lives: Int = 3
    val maxLives: Int = 3
    var activeCheckpointIndex: Int = 0
    var spawnX: Float = 140f
    var spawnY: Float = 464f
    var detectedByShadow: Boolean = false
    var activeLadder: Ladder? = null
    var standingPlatform: Platform? = null
    var attackTimer: Float = 0f
    var attackCooldown: Float = 0f
    var attackHitIds: MutableSet<Int> = mutableSetOf()
    var specialEnergy: Float = 100f
    var specialTimer: Float = 0f
    var specialCooldown: Float = 0f
    var specialDir: Float = 1f
    var scarfNodes: MutableList<ScarfNode> = MutableList(9) { ScarfNode(x, y + 16f) }

    val centerX: Float get() = x + width * 0.5f
    val bottom: Float get() = y + height
    val centerY: Float get() = y + height * 0.5f

    fun resetScarf() {
        for (i in scarfNodes.indices) {
            scarfNodes[i].x = centerX - (if (facingRight) i * 6f else -i * 6f)
            scarfNodes[i].y = y + 16f + i * 1.5f
        }
    }

    fun getHitbox(out: RectF, shrinkX: Float = 6f, shrinkY: Float = 4f): RectF {
        out.set(x + shrinkX, y + shrinkY, x + width - shrinkX, y + height - shrinkY)
        return out
    }
}

data class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var size: Float,
    var life: Float,
    var maxLife: Float,
    var color: Int,
    var glow: Boolean = false,
    var gravity: Float = 0f
)

data class AmbientMote(
    var x: Float,
    var y: Float,
    var speedX: Float,
    var speedY: Float,
    var size: Float,
    var phase: Float,
    var depth: Float
)

data class ControlInput(
    @Volatile var left: Boolean = false,
    @Volatile var right: Boolean = false,
    @Volatile var up: Boolean = false,
    @Volatile var down: Boolean = false,
    @Volatile var axisX: Float = 0f,
    @Volatile var axisY: Float = 0f,
    @Volatile var jumpPressed: Boolean = false,
    @Volatile var jumpHeld: Boolean = false,
    @Volatile var hidePressed: Boolean = false,
    @Volatile var attackPressed: Boolean = false,
    @Volatile var specialPressed: Boolean = false
)

data class GameHudSnapshot(
    val phase: GamePhase = GamePhase.MAIN_MENU,
    val lives: Int = 3,
    val maxLives: Int = 3,
    val coins: Int = 0,
    val totalCoins: Int = 0,
    val relics: Int = 0,
    val totalRelics: Int = 3,
    val checkpointIndex: Int = 0,
    val totalCheckpoints: Int = 4,
    val progressRatio: Float = 0f,
    val specialEnergy: Float = 1f,
    val attackCooldownRatio: Float = 0f,
    val specialCooldownRatio: Float = 0f,
    val isHidden: Boolean = false,
    val canHide: Boolean = false,
    val canClimb: Boolean = false,
    val isDetected: Boolean = false,
    val biome: Biome = Biome.DARK_FOREST,
    val elapsedSeconds: Float = 0f,
    val endingTextAlpha1: Float = 0f,
    val endingTextAlpha2: Float = 0f,
    val endingButtonsAlpha: Float = 0f,
    val damageBannerText: String? = null,
    val checkpointBannerAlpha: Float = 0f,
    val secretBannerAlpha: Float = 0f,
    val hasSave: Boolean = false,
    val bestCoins: Int = 0,
    val bestRelics: Int = 0,
    val bestTimeSeconds: Float = 0f,
    val gameCompleted: Boolean = false
)

data class LevelData(
    val width: Float,
    val baseFloorY: Float,
    val killY: Float,
    val platforms: List<Platform>,
    val ladders: List<Ladder>,
    val hidingSpots: List<HidingSpot>,
    val traps: List<Trap>,
    val collectibles: List<Collectible>,
    val checkpoints: List<Checkpoint>,
    val secretPassages: List<SecretPassage>,
    val enemies: List<ShadowEnemy>,
    val scenery: List<SceneryProp>,
    val goldenOrb: GoldenOrb
)
