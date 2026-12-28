package com.example.game

import kotlin.math.PI
import kotlin.random.Random

/**
 * Hand-crafted long atmospheric level featuring 5 distinct interconnected biomes:
 * 1. Dark Forest (0 - 2550)
 * 2. Ruined Bridges & Chasms (2550 - 4800)
 * 3. Underground Caves (4800 - 7350)
 * 4. Ancient Abandoned Temple (7350 - 9950)
 * 5. Sanctuary of the Golden Orb (9950 - 11350)
 *
 * Every jump gap, ledge height, ladder, and hiding spot is tuned against the ninja's
 * physics envelope (single jump ~114u high / ~249u wide; double jump ~200u high / ~420u wide).
 */
object LevelBuilder {

    const val WORLD_WIDTH = 11350f
    const val BASE_FLOOR_Y = 520f
    const val KILL_Y = 920f

    fun build(): LevelData {
        var nextPlatId = 1
        var nextHideId = 1
        var nextTrapId = 1
        var nextCollectId = 1
        var nextEnemyId = 1
        var nextSecretId = 1

        val platforms = mutableListOf<Platform>()
        val ladders = mutableListOf<Ladder>()
        val hidingSpots = mutableListOf<HidingSpot>()
        val traps = mutableListOf<Trap>()
        val collectibles = mutableListOf<Collectible>()
        val checkpoints = mutableListOf<Checkpoint>()
        val secrets = mutableListOf<SecretPassage>()
        val enemies = mutableListOf<ShadowEnemy>()
        val scenery = mutableListOf<SceneryProp>()

        fun addPlat(
            x: Float,
            y: Float,
            w: Float,
            h: Float = 260f,
            type: PlatformType = PlatformType.GROUND,
            oneWay: Boolean = false
        ): Platform {
            val p = Platform(nextPlatId++, x, y, w, h, type, oneWay)
            platforms.add(p)
            return p
        }

        fun addMovingPlat(
            x: Float,
            y: Float,
            w: Float,
            h: Float,
            type: PlatformType,
            rangeX: Float = 0f,
            rangeY: Float = 0f,
            speed: Float = 1.1f,
            phase: Float = 0f
        ) {
            platforms.add(
                Platform(
                    id = nextPlatId++,
                    x = x,
                    y = y,
                    width = w,
                    height = h,
                    type = type,
                    oneWay = false,
                    startX = x,
                    startY = y,
                    moveRangeX = rangeX,
                    moveRangeY = rangeY,
                    moveSpeed = speed,
                    movePhase = phase
                )
            )
        }

        fun addCoins(xs: List<Float>, y: Float) {
            xs.forEachIndexed { idx, cx ->
                collectibles.add(
                    Collectible(nextCollectId++, cx, y, CollectibleType.COIN, false, idx * 0.5f)
                )
            }
        }

        fun addCoinArc(startX: Float, endX: Float, baseY: Float, arcHeight: Float, count: Int) {
            for (i in 0 until count) {
                val t = if (count == 1) 0.5f else i.toFloat() / (count - 1)
                val cx = startX + (endX - startX) * t
                val cy = baseY - kotlin.math.sin(t * PI).toFloat() * arcHeight
                collectibles.add(
                    Collectible(nextCollectId++, cx, cy, CollectibleType.COIN, false, i * 0.45f)
                )
            }
        }

        fun addRelic(x: Float, y: Float) {
            collectibles.add(Collectible(nextCollectId++, x, y, CollectibleType.HIDDEN_RELIC, false, 0.2f))
        }

        fun addHide(x: Float, floorY: Float, w: Float, h: Float, type: HidingType) {
            hidingSpots.add(HidingSpot(nextHideId++, x, floorY - h, w, h, type))
        }

        fun addSpikes(x: Float, floorY: Float, w: Float) {
            traps.add(Trap(nextTrapId++, x, floorY - 26f, w, 26f, TrapType.SPIKES))
        }

        fun addPendulum(pivotX: Float, pivotY: Float, armLen: Float, maxAngle: Float, period: Float, offset: Float) {
            traps.add(
                Trap(
                    id = nextTrapId++,
                    x = pivotX,
                    y = pivotY,
                    width = 58f,
                    height = 24f,
                    type = TrapType.PENDULUM_SCYTHE,
                    period = period,
                    phaseOffset = offset,
                    armLength = armLen,
                    maxAngleRad = maxAngle
                )
            )
        }

        fun addFlame(x: Float, floorY: Float, period: Float, offset: Float) {
            traps.add(
                Trap(
                    id = nextTrapId++,
                    x = x,
                    y = floorY - 96f,
                    width = 34f,
                    height = 96f,
                    type = TrapType.SHADOW_FLAME,
                    period = period,
                    phaseOffset = offset
                )
            )
        }

        fun addStalactiteTrap(x: Float, ceilBottomY: Float) {
            traps.add(
                Trap(
                    id = nextTrapId++,
                    x = x,
                    y = ceilBottomY,
                    width = 28f,
                    height = 54f,
                    type = TrapType.FALLING_STALACTITE,
                    fallingY = ceilBottomY
                )
            )
        }

        fun addEnemy(
            startX: Float,
            floorY: Float,
            minX: Float,
            maxX: Float,
            behavior: EnemyBehavior,
            speed: Float,
            detectRange: Float
        ) {
            enemies.add(
                ShadowEnemy(
                    id = nextEnemyId++,
                    x = startX,
                    y = floorY,
                    patrolMinX = minX,
                    patrolMaxX = maxX,
                    behavior = behavior,
                    speed = speed,
                    detectRange = detectRange
                )
            )
        }

        // =========================================================================
        // ZONE 1: DARK FOREST (0 - 2550)
        // =========================================================================
        addPlat(-220f, BASE_FLOOR_Y, 1180f, 380f, PlatformType.GROUND) // -220..960
        // Left boundary cliff wall
        addPlat(-220f, -120f, 220f, 680f, PlatformType.CAVE_ROCK)

        // Starting forest atmosphere
        scenery.add(SceneryProp(85f, BASE_FLOOR_Y, 1.05f, SceneryType.TORII_GATE, seed = 1f))
        scenery.add(SceneryProp(210f, BASE_FLOOR_Y, 0.9f, SceneryType.LANTERN_POST, seed = 2f))
        scenery.add(SceneryProp(360f, BASE_FLOOR_Y, 1.25f, SceneryType.DEAD_TREE, seed = 3f))
        scenery.add(SceneryProp(610f, BASE_FLOOR_Y, 1.0f, SceneryType.PINE_SILHOUETTE, seed = 4f))
        scenery.add(SceneryProp(810f, BASE_FLOOR_Y, 1.15f, SceneryType.DEAD_TREE, flip = true, seed = 5f))

        // First hiding bush tutorial area
        addHide(420f, BASE_FLOOR_Y, 92f, 82f, HidingType.BUSH)
        addCoins(listOf(310f, 360f, 410f, 550f, 600f), BASE_FLOOR_Y - 46f)

        // Introductory raised stone ledge + wood perch
        addPlat(640f, BASE_FLOOR_Y - 90f, 160f, 24f, PlatformType.WOOD_PLATFORM, oneWay = true)
        addCoins(listOf(685f, 725f, 765f), BASE_FLOOR_Y - 135f)

        // Gap 1 (150u) with coin arc
        addCoinArc(960f, 1110f, BASE_FLOOR_Y - 50f, 95f, 4)

        // Second forest clearing with first Stalker shadow creature
        addPlat(1110f, BASE_FLOOR_Y, 820f, 380f, PlatformType.GROUND)
        addHide(1220f, BASE_FLOOR_Y, 96f, 86f, HidingType.BUSH)
        addHide(1640f, BASE_FLOOR_Y, 94f, 86f, HidingType.STONE_ARCH)
        addEnemy(1420f, BASE_FLOOR_Y, 1290f, 1790f, EnemyBehavior.STALKER, 118f, 310f)
        scenery.add(SceneryProp(1180f, BASE_FLOOR_Y, 1.2f, SceneryType.DEAD_TREE, seed = 6f))
        scenery.add(SceneryProp(1490f, BASE_FLOOR_Y, 0.95f, SceneryType.LANTERN_POST, seed = 7f))
        scenery.add(SceneryProp(1740f, BASE_FLOOR_Y, 1.3f, SceneryType.DEAD_TREE, flip = true, seed = 8f))
        addCoins(listOf(1370f, 1430f, 1490f, 1550f), BASE_FLOOR_Y - 44f)

        // Elevated forest branch + SECRET ROOM #1 behind dark foliage
        addPlat(1340f, BASE_FLOOR_Y - 125f, 180f, 24f, PlatformType.WOOD_PLATFORM, oneWay = true)
        addPlat(1580f, BASE_FLOOR_Y - 210f, 280f, 28f, PlatformType.SECRET_FLOOR, oneWay = true)
        // Concealed upper canopy facade that fades when ninja jumps in
        secrets.add(SecretPassage(nextSecretId++, 1620f, BASE_FLOOR_Y - 355f, 240f, 145f))
        addRelic(1795f, BASE_FLOOR_Y - 265f)
        addCoins(listOf(1665f, 1715f), BASE_FLOOR_Y - 255f)
        scenery.add(SceneryProp(1680f, BASE_FLOOR_Y - 210f, 0.85f, SceneryType.STONE_CAIRN, seed = 9f))

        // First spike trap teaching jump timing
        addSpikes(1980f, BASE_FLOOR_Y, 72f) // wait, put on bridge section
        addPlat(1930f, BASE_FLOOR_Y, 640f, 380f, PlatformType.GROUND)
        scenery.add(SceneryProp(2160f, BASE_FLOOR_Y, 1.15f, SceneryType.DEAD_TREE, seed = 10f))
        scenery.add(SceneryProp(2420f, BASE_FLOOR_Y, 1.0f, SceneryType.STONE_STATUE, seed = 11f))
        addCoins(listOf(2090f, 2140f, 2190f), BASE_FLOOR_Y - 110f)
        addHide(2270f, BASE_FLOOR_Y, 92f, 82f, HidingType.BUSH)

        // Checkpoint 1 (End of Dark Forest)
        checkpoints.add(Checkpoint(1, 2460f, BASE_FLOOR_Y))

        // =========================================================================
        // ZONE 2: RUINED BRIDGES & CHASM (2550 - 4800)
        // =========================================================================
        // Gap into broken bridge section
        addCoinArc(2570f, 2730f, BASE_FLOOR_Y - 50f, 95f, 4)
        addPlat(2730f, BASE_FLOOR_Y, 370f, 46f, PlatformType.RUINED_BRIDGE)
        scenery.add(SceneryProp(2760f, BASE_FLOOR_Y, 1.0f, SceneryType.LANTERN_POST, seed = 12f))
        addEnemy(2960f, BASE_FLOOR_Y, 2790f, 3050f, EnemyBehavior.PATROL, 92f, 200f)

        // Moving horizontal stone slab across deep chasm
        addMovingPlat(
            x = 3230f,
            y = BASE_FLOOR_Y - 20f,
            w = 150f,
            h = 34f,
            type = PlatformType.MOVING_HORIZONTAL,
            rangeX = 180f,
            speed = 1.05f,
            phase = 0f
        )
        addCoins(listOf(3280f, 3360f, 3440f), BASE_FLOOR_Y - 82f)

        // Ruined stone watch-pillar with ladder climb
        addPlat(3620f, BASE_FLOOR_Y + 20f, 340f, 420f, PlatformType.TEMPLE_PILLAR)
        scenery.add(SceneryProp(3675f, BASE_FLOOR_Y + 20f, 1.05f, SceneryType.BROKEN_COLUMN, seed = 13f))
        addSpikes(3760f, BASE_FLOOR_Y + 20f, 70f)
        addLadder(ladders, 3910f, BASE_FLOOR_Y - 170f, BASE_FLOOR_Y + 20f)
        addPlat(3840f, BASE_FLOOR_Y - 170f, 360f, 34f, PlatformType.RUINED_BRIDGE, oneWay = false)
        addCoins(listOf(3960f, 4020f, 4080f, 4140f), BASE_FLOOR_Y - 216f)

        // Pendulum scythe guarding high bridge
        addPendulum(pivotX = 4035f, pivotY = BASE_FLOOR_Y - 355f, armLen = 155f, maxAngle = 0.78f, period = 2.7f, offset = 0.4f)
        scenery.add(SceneryProp(3985f, BASE_FLOOR_Y - 170f, 0.9f, SceneryType.RUINED_ARCH, seed = 14f))

        // Long ruined bridge descending back down
        addCoinArc(4200f, 4370f, BASE_FLOOR_Y - 205f, 80f, 4)
        addPlat(4370f, BASE_FLOOR_Y - 40f, 520f, 460f, PlatformType.GROUND)
        addHide(4440f, BASE_FLOOR_Y - 40f, 94f, 88f, HidingType.STONE_ARCH)
        addEnemy(4650f, BASE_FLOOR_Y - 40f, 4490f, 4830f, EnemyBehavior.HUNTER, 138f, 340f)
        scenery.add(SceneryProp(4720f, BASE_FLOOR_Y - 40f, 1.1f, SceneryType.LANTERN_POST, seed = 15f))

        // Checkpoint 2 (Bridge Gate to Underground Caves)
        checkpoints.add(Checkpoint(2, 4795f, BASE_FLOOR_Y - 40f))
        scenery.add(SceneryProp(4860f, BASE_FLOOR_Y - 40f, 1.15f, SceneryType.RUINED_ARCH, seed = 16f))

        // =========================================================================
        // ZONE 3: UNDERGROUND CAVES (4800 - 7350)
        // =========================================================================
        // Cave Ceiling blocks enclosing the cavern
        addPlat(4880f, -120f, 2480f, 235f, PlatformType.CEILING_ROCK) // ceiling bottom at Y=115
        for (cx in 4960..7260 step 190) {
            scenery.add(SceneryProp(cx.toFloat(), 115f, 0.8f + (cx % 3) * 0.18f, SceneryType.CAVE_STALACTITE, seed = cx.toFloat()))
        }

        // Cave entry ledge & descending cavern floor
        addPlat(4890f, BASE_FLOOR_Y - 40f, 430f, 460f, PlatformType.CAVE_ROCK)
        addStalactiteTrap(5150f, 115f)
        addCoins(listOf(5020f, 5080f, 5140f, 5200f), BASE_FLOOR_Y - 86f)

        // Cavern floor with flame trap and alcove hiding
        addPlat(5320f, BASE_FLOOR_Y + 40f, 660f, 380f, PlatformType.CAVE_ROCK)
        addFlame(5500f, BASE_FLOOR_Y + 40f, period = 2.5f, offset = 0.2f)
        addHide(5610f, BASE_FLOOR_Y + 40f, 92f, 92f, HidingType.TEMPLE_ALCOVE)
        addFlame(5790f, BASE_FLOOR_Y + 40f, period = 2.5f, offset = 1.4f)
        addEnemy(5690f, BASE_FLOOR_Y + 40f, 5400f, 5910f, EnemyBehavior.STALKER, 128f, 320f)
        addCoins(listOf(5420f, 5570f, 5710f, 5870f), BASE_FLOOR_Y - 8f)

        // Vertical lift inside cave shaft
        addMovingPlat(
            x = 6090f,
            y = BASE_FLOOR_Y - 110f,
            w = 135f,
            h = 34f,
            type = PlatformType.MOVING_VERTICAL,
            rangeY = 145f,
            speed = 1.15f,
            phase = 0f
        )

        // High secret ledge tucked near cavern roof -> HIDDEN RELIC #2
        addPlat(6020f, 230f, 240f, 28f, PlatformType.SECRET_FLOOR, oneWay = true)
        secrets.add(SecretPassage(nextSecretId++, 6010f, 115f, 260f, 115f))
        addRelic(6140f, 185f)
        addCoins(listOf(6080f, 6200f), 190f)

        // Deep underground bridge with spikes & hanging vines
        addPlat(6320f, BASE_FLOOR_Y + 10f, 320f, 410f, PlatformType.CAVE_ROCK)
        scenery.add(SceneryProp(6410f, 115f, 1.0f, SceneryType.HANGING_VINES, seed = 17f))
        addSpikes(6450f, BASE_FLOOR_Y + 10f, 68f)
        addStalactiteTrap(6580f, 115f)

        // Second cave gap
        addCoinArc(6640f, 6800f, BASE_FLOOR_Y - 40f, 90f, 4)

        // Final cave guardian chamber
        addPlat(6800f, BASE_FLOOR_Y - 10f, 560f, 440f, PlatformType.CAVE_ROCK)
        addHide(6870f, BASE_FLOOR_Y - 10f, 96f, 92f, HidingType.TEMPLE_ALCOVE)
        addEnemy(7080f, BASE_FLOOR_Y - 10f, 6920f, 7250f, EnemyBehavior.HUNTER, 142f, 340f)
        scenery.add(SceneryProp(7030f, 115f, 1.2f, SceneryType.HANGING_VINES, seed = 18f))
        scenery.add(SceneryProp(7270f, BASE_FLOOR_Y - 10f, 1.05f, SceneryType.LANTERN_POST, seed = 19f))
        addCoins(listOf(6980f, 7040f, 7100f, 7160f), BASE_FLOOR_Y - 56f)

        // Checkpoint 3 (Exit of Caves / Entrance to Ancient Temple)
        checkpoints.add(Checkpoint(3, 7275f, BASE_FLOOR_Y - 10f))

        // =========================================================================
        // ZONE 4: ABANDONED ANCIENT TEMPLE (7350 - 9950)
        // =========================================================================
        // Dramatic gap into temple courtyard
        addCoinArc(7360f, 7540f, BASE_FLOOR_Y - 60f, 100f, 4)
        addPlat(7540f, BASE_FLOOR_Y, 640f, 420f, PlatformType.TEMPLE_PILLAR)
        scenery.add(SceneryProp(7595f, BASE_FLOOR_Y, 1.25f, SceneryType.TORII_GATE, seed = 20f))
        scenery.add(SceneryProp(7760f, BASE_FLOOR_Y, 1.0f, SceneryType.TEMPLE_BRAZIER, seed = 21f))
        scenery.add(SceneryProp(8020f, BASE_FLOOR_Y, 1.15f, SceneryType.STONE_STATUE, flip = true, seed = 22f))
        addHide(7850f, BASE_FLOOR_Y, 96f, 110f, HidingType.PILLAR_SHADOW)
        addEnemy(7960f, BASE_FLOOR_Y, 7660f, 8110f, EnemyBehavior.HUNTER, 148f, 360f)
        addCoins(listOf(7680f, 7740f, 7800f, 7960f, 8020f), BASE_FLOOR_Y - 46f)

        // Temple stepped pillars + pendulum gauntlet
        addPlat(8300f, BASE_FLOOR_Y - 60f, 200f, 480f, PlatformType.TEMPLE_PILLAR)
        addPendulum(pivotX = 8400f, pivotY = BASE_FLOOR_Y - 265f, armLen = 165f, maxAngle = 0.85f, period = 2.35f, offset = 0f)
        addCoins(listOf(8360f, 8420f), BASE_FLOOR_Y - 108f)

        addMovingPlat(
            x = 8610f,
            y = BASE_FLOOR_Y - 80f,
            w = 140f,
            h = 34f,
            type = PlatformType.MOVING_HORIZONTAL,
            rangeX = 175f,
            speed = 1.25f,
            phase = 1.1f
        )

        // Multi-tier temple sanctum with ladder & SECRET WALL ALCOVE #3
        addPlat(9010f, BASE_FLOOR_Y - 30f, 520f, 450f, PlatformType.TEMPLE_PILLAR)
        addHide(9080f, BASE_FLOOR_Y - 30f, 94f, 110f, HidingType.PILLAR_SHADOW)
        addSpikes(9215f, BASE_FLOOR_Y - 30f, 74f)
        addLadder(ladders, 9470f, BASE_FLOOR_Y - 220f, BASE_FLOOR_Y - 30f)
        addPlat(9160f, BASE_FLOOR_Y - 220f, 360f, 32f, PlatformType.STONE_LEDGE, oneWay = true)
        addEnemy(9360f, BASE_FLOOR_Y - 30f, 9300f, 9480f, EnemyBehavior.STALKER, 125f, 260f)
        scenery.add(SceneryProp(9395f, BASE_FLOOR_Y - 220f, 1.0f, SceneryType.TEMPLE_BRAZIER, seed = 23f))

        // Secret alcove below main temple platform on left edge!
        addPlat(8960f, BASE_FLOOR_Y + 90f, 140f, 28f, PlatformType.SECRET_FLOOR, oneWay = true)
        // Actually put Relic #3 cleanly accessible on upper secret balcony (much fairer & less blind death)
        addPlat(9000f, BASE_FLOOR_Y - 320f, 230f, 28f, PlatformType.SECRET_FLOOR, oneWay = true)
        secrets.add(SecretPassage(nextSecretId++, 8990f, BASE_FLOOR_Y - 455f, 250f, 135f))
        addRelic(9085f, BASE_FLOOR_Y - 375f)
        addCoins(listOf(9145f, 9195f), BASE_FLOOR_Y - 365f)
        addCoins(listOf(9220f, 9280f, 9340f), BASE_FLOOR_Y - 266f)

        // Final Shadow Gauntlet Bridge
        addCoinArc(9530f, 9680f, BASE_FLOOR_Y - 50f, 88f, 3)
        addPlat(9680f, BASE_FLOOR_Y - 20f, 440f, 440f, PlatformType.TEMPLE_PILLAR)
        addFlame(9810f, BASE_FLOOR_Y - 20f, period = 2.1f, offset = 0.0f)
        addHide(9895f, BASE_FLOOR_Y - 20f, 94f, 110f, HidingType.PILLAR_SHADOW)
        scenery.add(SceneryProp(10025f, BASE_FLOOR_Y - 20f, 1.05f, SceneryType.TEMPLE_BRAZIER, seed = 24f))

        // Checkpoint 4 (Threshold of Dawn Sanctuary)
        checkpoints.add(Checkpoint(4, 10035f, BASE_FLOOR_Y - 20f))

        // =========================================================================
        // ZONE 5: SANCTUARY OF THE GOLDEN ORB (10120 - 11350)
        // =========================================================================
        addPlat(10120f, BASE_FLOOR_Y, 1250f, 400f, PlatformType.GROUND)
        // Grand stone altar steps ascending to the Orb
        addPlat(10420f, BASE_FLOOR_Y - 34f, 640f, 420f, PlatformType.TEMPLE_PILLAR)
        addPlat(10560f, BASE_FLOOR_Y - 68f, 460f, 420f, PlatformType.TEMPLE_PILLAR)
        addPlat(10690f, BASE_FLOOR_Y - 102f, 310f, 420f, PlatformType.TEMPLE_PILLAR)

        // Sacred sanctuary architecture framing the Golden Orb
        scenery.add(SceneryProp(10220f, BASE_FLOOR_Y, 1.1f, SceneryType.TORII_GATE, seed = 25f))
        scenery.add(SceneryProp(10360f, BASE_FLOOR_Y, 1.0f, SceneryType.LANTERN_POST, seed = 26f))
        scenery.add(SceneryProp(10490f, BASE_FLOOR_Y - 34f, 1.15f, SceneryType.SANCTUARY_PILLAR, seed = 27f))
        scenery.add(SceneryProp(10620f, BASE_FLOOR_Y - 68f, 1.25f, SceneryType.SANCTUARY_PILLAR, seed = 28f))
        scenery.add(SceneryProp(10990f, BASE_FLOOR_Y - 68f, 1.25f, SceneryType.SANCTUARY_PILLAR, seed = 29f))
        scenery.add(SceneryProp(11120f, BASE_FLOOR_Y, 1.1f, SceneryType.SANCTUARY_PILLAR, seed = 30f))
        // Right boundary cliff
        addPlat(11300f, -150f, 200f, 750f, PlatformType.CAVE_ROCK)

        // Gentle guiding trail of final coins leading right to the Golden Orb
        addCoins(listOf(10280f, 10340f, 10460f, 10520f, 10610f, 10660f), BASE_FLOOR_Y - 116f)

        // Distant grass tufts scattered organically on grounded zones
        val rng = Random(2026)
        for (gx in 120..2480 step 95) {
            if (gx in 930..1130) continue
            scenery.add(SceneryProp(gx.toFloat(), BASE_FLOOR_Y, 0.7f + rng.nextFloat() * 0.55f, SceneryType.GRASS_TUFT, seed = gx.toFloat()))
        }
        for (gx in 10150..10400 step 70) {
            scenery.add(SceneryProp(gx.toFloat(), BASE_FLOOR_Y, 0.75f + rng.nextFloat() * 0.45f, SceneryType.GRASS_TUFT, seed = gx.toFloat()))
        }

        val goldenOrb = GoldenOrb(x = 10845f, y = BASE_FLOOR_Y - 215f, radius = 48f)

        return LevelData(
            width = WORLD_WIDTH,
            baseFloorY = BASE_FLOOR_Y,
            killY = KILL_Y,
            platforms = platforms,
            ladders = ladders,
            hidingSpots = hidingSpots,
            traps = traps,
            collectibles = collectibles,
            checkpoints = checkpoints,
            secretPassages = secrets,
            enemies = enemies,
            scenery = scenery,
            goldenOrb = goldenOrb
        )
    }

    private fun addLadder(ladders: MutableList<Ladder>, x: Float, topY: Float, bottomY: Float) {
        ladders.add(Ladder(x = x, topY = topY, bottomY = bottomY, width = 38f))
    }

    fun biomeAt(x: Float): Biome = when {
        x < 2550f -> Biome.DARK_FOREST
        x < 4860f -> Biome.RUINED_BRIDGE
        x < 7360f -> Biome.UNDERGROUND_CAVE
        x < 10100f -> Biome.ANCIENT_TEMPLE
        else -> Biome.SANCTUARY
    }
}
