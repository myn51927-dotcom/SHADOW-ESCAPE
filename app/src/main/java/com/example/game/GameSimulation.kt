package com.example.game

import android.graphics.Color
import android.graphics.RectF
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

interface GameEventListener {
    fun onFootstep()
    fun onJump(isDouble: Boolean)
    fun onLand(intensity: Float)
    fun onCoinCollected(totalCoins: Int)
    fun onRelicCollected(totalRelics: Int)
    fun onCheckpointActivated(index: Int, lives: Int, elapsedSeconds: Float, coinIds: Set<Int>, relicIds: Set<Int>)
    fun onHideChanged(hiding: Boolean)
    fun onShadowGrowl()
    fun onShadowDetect()
    fun onPlayerDamaged(remainingLives: Int)
    fun onGameOver()
    fun onGoldenOrbActivated()
    fun onVictoryCompleted(coinCount: Int, relicCount: Int, elapsedSeconds: Float)
    fun onNearShadowIntensity(intensity: Float)
    fun onSlash() {}
    fun onSpecialDash() {}
    fun onEnemyDefeated() {}
    fun onSecretDiscovered() {}
}

/**
 * Deterministic fixed-timestep physics, stealth, shadow AI, trap simulation,
 * particle system, camera choreography, and Golden Orb transformation state machine.
 */
class GameSimulation(
    private val listener: GameEventListener? = null
) {
    var level: LevelData = LevelBuilder.build()
        private set

    val player = PlayerState()
    val input = ControlInput()

    var phase: GamePhase = GamePhase.MAIN_MENU
        private set

    var worldTime: Float = 0f
        private set
    var elapsedSeconds: Float = 0f
        private set

    // Camera state in virtual world units
    var cameraX: Float = 360f
        private set
    var cameraY: Float = 350f
        private set
    var cameraZoom: Float = 1f
        private set
    var screenShake: Float = 0f
        private set

    // Transformation ending values
    var dawnProgress: Float = 0f // 0 = deepest darkness, 1 = bright sunlit transformed world
        private set
    var endingTimer: Float = 0f
        private set
    var endingTextAlpha1: Float = 0f
        private set
    var endingTextAlpha2: Float = 0f
        private set
    var endingButtonsAlpha: Float = 0f
        private set

    // Transient UI feedback banners
    var checkpointBannerTimer: Float = 0f
        private set
    var secretBannerTimer: Float = 0f
        private set
    private val discoveredSecrets = mutableSetOf<Int>()

    // Tracked collectible sets
    val collectedCoinIds = mutableSetOf<Int>()
    val collectedRelicIds = mutableSetOf<Int>()
    val totalCoins: Int get() = level.collectibles.count { it.type == CollectibleType.COIN }
    val totalRelics: Int get() = level.collectibles.count { it.type == CollectibleType.HIDDEN_RELIC }

    // FX particles and drifting atmospheric motes
    val particles = ArrayList<Particle>(180)
    val ambientMotes = ArrayList<AmbientMote>(65)
    private val rng = Random(1337)
    private val playerRect = RectF()
    private val tempRect = RectF()

    // Cached menu camera glide
    private var menuPanTime = 0f

    init {
        seedAmbientMotes()
        resetToStart()
    }

    private fun seedAmbientMotes() {
        ambientMotes.clear()
        repeat(65) { i ->
            ambientMotes.add(
                AmbientMote(
                    x = rng.nextFloat() * 1600f,
                    y = rng.nextFloat() * 720f,
                    speedX = -10f - rng.nextFloat() * 22f,
                    speedY = -6f + rng.nextFloat() * 14f,
                    size = 1.6f + rng.nextFloat() * 2.8f,
                    phase = i * 0.7f,
                    depth = 0.25f + rng.nextFloat() * 0.8f
                )
            )
        }
    }

    fun startNewGame() {
        level = LevelBuilder.build()
        collectedCoinIds.clear()
        collectedRelicIds.clear()
        discoveredSecrets.clear()
        particles.clear()
        elapsedSeconds = 0f
        dawnProgress = 0f
        endingTimer = 0f
        endingTextAlpha1 = 0f
        endingTextAlpha2 = 0f
        endingButtonsAlpha = 0f
        checkpointBannerTimer = 0f
        secretBannerTimer = 0f
        screenShake = 0f
        resetPlayerAt(140f, level.baseFloorY - player.height, 0, 3)
        clearTransientInputs()
        phase = GamePhase.PLAYING
    }

    fun continueFromSave(
        checkpointIndex: Int,
        savedCoinIds: Set<Int>,
        savedRelicIds: Set<Int>,
        savedLives: Int,
        savedElapsed: Float
    ) {
        level = LevelBuilder.build()
        collectedCoinIds.clear()
        collectedCoinIds.addAll(savedCoinIds)
        collectedRelicIds.clear()
        collectedRelicIds.addAll(savedRelicIds)
        discoveredSecrets.clear()
        particles.clear()

        level.collectibles.forEach { c ->
            if ((c.type == CollectibleType.COIN && c.id in collectedCoinIds) ||
                (c.type == CollectibleType.HIDDEN_RELIC && c.id in collectedRelicIds)
            ) {
                c.collected = true
            }
        }

        var spawnX = 140f
        var spawnY = level.baseFloorY - player.height
        level.checkpoints.forEach { cp ->
            if (cp.index <= checkpointIndex) {
                cp.activated = true
                cp.glowProgress = 1f
            }
            if (cp.index == checkpointIndex) {
                spawnX = cp.x
                spawnY = cp.y - player.height
            }
        }

        elapsedSeconds = savedElapsed
        dawnProgress = 0f
        endingTimer = 0f
        endingTextAlpha1 = 0f
        endingTextAlpha2 = 0f
        endingButtonsAlpha = 0f
        checkpointBannerTimer = 0f
        secretBannerTimer = 0f
        screenShake = 0f
        resetPlayerAt(spawnX, spawnY, checkpointIndex, savedLives.coerceIn(1, 3))
        clearTransientInputs()
        phase = GamePhase.PLAYING
    }

    fun startAtStage(stageIndex: Int) {
        val clamped = stageIndex.coerceIn(0, 4)
        level = LevelBuilder.build()
        collectedCoinIds.clear()
        collectedRelicIds.clear()
        discoveredSecrets.clear()
        particles.clear()
        elapsedSeconds = 0f
        dawnProgress = 0f
        endingTimer = 0f
        endingTextAlpha1 = 0f
        endingTextAlpha2 = 0f
        endingButtonsAlpha = 0f
        checkpointBannerTimer = 0f
        secretBannerTimer = 0f
        screenShake = 0f
        var sx = 140f
        var sy = level.baseFloorY - player.height
        if (clamped > 0) {
            val cp = level.checkpoints.find { it.index == clamped }
            if (cp != null) {
                sx = cp.x
                sy = cp.y - player.height
                level.checkpoints.forEach { if (it.index <= clamped) { it.activated = true; it.glowProgress = 1f } }
            }
        }
        resetPlayerAt(sx, sy, clamped, 3)
        clearTransientInputs()
        phase = GamePhase.PLAYING
    }

    fun respawnAtCheckpoint() {
        val cp = level.checkpoints.find { it.index == player.activeCheckpointIndex }
        val sx = cp?.x ?: 140f
        val sy = (cp?.y ?: level.baseFloorY) - player.height
        resetPlayerAt(sx, sy, player.activeCheckpointIndex, player.maxLives)
        resetEnemiesToPatrol()
        dawnProgress = 0f
        screenShake = 0f
        clearTransientInputs()
        phase = GamePhase.PLAYING
    }

    fun returnToMainMenu() {
        clearTransientInputs()
        phase = GamePhase.MAIN_MENU
        dawnProgress = 0f
        cameraZoom = 1f
        listener?.onNearShadowIntensity(0f)
    }

    fun setPaused(paused: Boolean) {
        if (paused && phase == GamePhase.PLAYING) {
            clearTransientInputs()
            phase = GamePhase.PAUSED
        } else if (!paused && phase == GamePhase.PAUSED) {
            clearTransientInputs()
            phase = GamePhase.PLAYING
        }
    }

    private fun resetToStart() {
        level = LevelBuilder.build()
        resetPlayerAt(140f, level.baseFloorY - player.height, 0, 3)
        cameraX = 560f
        cameraY = 340f
        cameraZoom = 1f
        phase = GamePhase.MAIN_MENU
    }

    private fun resetPlayerAt(sx: Float, sy: Float, cpIndex: Int, lives: Int) {
        player.x = sx
        player.y = sy
        player.spawnX = sx
        player.spawnY = sy
        player.vx = 0f
        player.vy = 0f
        player.facingRight = true
        player.grounded = true
        player.climbing = false
        player.hiding = false
        player.activeHidingSpotId = null
        player.canHide = false
        player.canClimb = false
        player.jumpsRemaining = 2
        player.coyoteTimer = 0f
        player.jumpBufferTimer = 0f
        player.invulnTimer = 0.6f
        player.hurtFlashTimer = 0f
        player.squashX = 1f
        player.squashY = 1f
        player.lives = lives
        player.activeCheckpointIndex = cpIndex
        player.detectedByShadow = false
        player.activeLadder = null
        player.standingPlatform = null
        player.attackTimer = 0f
        player.attackCooldown = 0f
        player.attackHitIds.clear()
        player.specialEnergy = 100f
        player.specialTimer = 0f
        player.specialCooldown = 0f
        player.resetScarf()
        cameraX = (sx + 180f).coerceAtLeast(360f)
        cameraY = (sy - 70f).coerceIn(220f, 400f)
        cameraZoom = 1f
    }

    private fun resetEnemiesToPatrol() {
        level.enemies.forEach { e ->
            e.x = e.startX
            e.state = EnemyState.PATROLLING
            e.alertTimer = 0f
            e.searchTimer = 0f
            e.vx = e.speed
            e.vanishAlpha = 1f
            e.hp = e.maxHp
            e.defeated = false
            e.hitFlashTimer = 0f
        }
    }

    private fun clearTransientInputs() {
        input.left = false
        input.right = false
        input.up = false
        input.down = false
        input.axisX = 0f
        input.axisY = 0f
        input.jumpPressed = false
        input.jumpHeld = false
        input.hidePressed = false
        input.attackPressed = false
        input.specialPressed = false
    }

    fun step(rawDt: Float) {
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        worldTime += dt

        // Update drifting ambient motes in all states except pause
        if (phase != GamePhase.PAUSED) {
            updateAmbientMotes(dt)
        }

        when (phase) {
            GamePhase.MAIN_MENU -> {
                menuPanTime += dt
                updateMovingPlatforms(dt)
                updateEnemies(dt, allowDetect = false)
                updateParticles(dt)
                // Atmospheric gentle camera drift showcasing the forest & ancient lanterns
                cameraX = 650f + sin(menuPanTime * 0.14f) * 340f
                cameraY = 335f + sin(menuPanTime * 0.22f) * 16f
                cameraZoom = 1.0f
                // Idle ninja scarf in the breeze
                player.facingRight = true
                updateScarf(dt)
            }

            GamePhase.PLAYING -> {
                elapsedSeconds += dt
                checkpointBannerTimer = max(0f, checkpointBannerTimer - dt)
                secretBannerTimer = max(0f, secretBannerTimer - dt)
                screenShake = max(0f, screenShake - dt * 28f)

                updateMovingPlatforms(dt)
                updateTraps(dt)
                updatePlayer(dt)
                updateSecretPassages(dt)
                updateCollectiblesAndCheckpoints(dt)
                updateEnemies(dt, allowDetect = true)
                checkTrapAndHazardCollisions()
                checkGoldenOrbCollision()
                updateParticles(dt)
                updateScarf(dt)
                updateGameplayCamera(dt)
            }

            GamePhase.PAUSED -> {
                // Freeze simulation cleanly
            }

            GamePhase.GAME_OVER -> {
                screenShake = max(0f, screenShake - dt * 22f)
                updateParticles(dt)
                updateEnemies(dt, allowDetect = false)
            }

            GamePhase.ENDING, GamePhase.VICTORY -> {
                endingTimer += dt
                val orb = level.goldenOrb
                orb.expansionProgress = (endingTimer / 4.2f).coerceIn(0f, 1f)
                dawnProgress = smoothStep(0f, 1f, (endingTimer / 4.8f).coerceIn(0f, 1f))
                screenShake = max(0f, screenShake - dt * 18f)

                // Disintegrate all shadow creatures into golden embers
                level.enemies.forEach { e ->
                    e.state = EnemyState.VANISHING
                    e.vanishAlpha = (e.vanishAlpha - dt * 0.9f).coerceAtLeast(0f)
                    if (e.vanishAlpha > 0.1f && rng.nextFloat() < 0.35f) {
                        spawnParticle(
                            x = e.centerX + (rng.nextFloat() - 0.5f) * 32f,
                            y = e.topY + rng.nextFloat() * e.height,
                            vx = (rng.nextFloat() - 0.5f) * 80f,
                            vy = -90f - rng.nextFloat() * 140f,
                            size = 3f + rng.nextFloat() * 4f,
                            life = 0.8f + rng.nextFloat() * 0.6f,
                            color = Color.rgb(255, 224, 128),
                            glow = true
                        )
                    }
                }

                // Radiant golden sparks billowing from the orb
                if (rng.nextFloat() < 0.65f) {
                    val angle = rng.nextFloat() * (2f * PI.toFloat())
                    val spd = 65f + rng.nextFloat() * 210f
                    spawnParticle(
                        x = orb.x + cos(angle) * 20f,
                        y = orb.y + sin(angle) * 20f,
                        vx = cos(angle) * spd,
                        vy = sin(angle) * spd - 35f,
                        size = 3f + rng.nextFloat() * 5f,
                        life = 1.0f + rng.nextFloat() * 1.1f,
                        color = if (rng.nextBoolean()) Color.rgb(255, 232, 148) else Color.rgb(255, 196, 68),
                        glow = true
                    )
                }

                // Gentle triumphant zoom out to reveal the illuminated world!
                val zoomT = smoothStep(0f, 1f, ((endingTimer - 0.5f) / 4.8f).coerceIn(0f, 1f))
                cameraZoom = 1.0f - 0.38f * zoomT
                val targetX = orb.x - 120f
                val targetY = level.baseFloorY - 210f
                cameraX += (targetX - cameraX) * (dt * 1.6f)
                cameraY += (targetY - cameraY) * (dt * 1.4f)

                // Staggered ending typography fade-in
                endingTextAlpha1 = smoothStep(0f, 1f, ((endingTimer - 2.6f) / 1.4f).coerceIn(0f, 1f))
                endingTextAlpha2 = smoothStep(0f, 1f, ((endingTimer - 4.0f) / 1.3f).coerceIn(0f, 1f))
                endingButtonsAlpha = smoothStep(0f, 1f, ((endingTimer - 5.4f) / 1.1f).coerceIn(0f, 1f))

                if (phase == GamePhase.ENDING && endingTimer >= 5.2f) {
                    phase = GamePhase.VICTORY
                    listener?.onVictoryCompleted(
                        collectedCoinIds.size,
                        collectedRelicIds.size,
                        elapsedSeconds
                    )
                }

                updateParticles(dt)
                updateScarf(dt)
            }
        }
    }

    private fun updateMovingPlatforms(dt: Float) {
        level.platforms.forEach { p ->
            p.prevX = p.x
            p.prevY = p.y
            if (p.moveSpeed > 0f) {
                p.movePhase += dt * p.moveSpeed
                val wave = sin(p.movePhase)
                p.x = p.startX + wave * p.moveRangeX * 0.5f + p.moveRangeX * 0.5f
                p.y = p.startY + wave * p.moveRangeY
            }
        }
    }

    private fun updateTraps(dt: Float) {
        level.traps.forEach { trap ->
            when (trap.type) {
                TrapType.PENDULUM_SCYTHE -> {
                    val t = worldTime * (2f * PI.toFloat() / trap.period) + trap.phaseOffset
                    trap.currentAngle = sin(t) * trap.maxAngleRad
                }

                TrapType.SHADOW_FLAME -> {
                    val cycle = ((worldTime + trap.phaseOffset) % trap.period) / trap.period
                    // 0..0.45 dormant, 0.45..0.60 telegraph flicker, 0.60..0.90 erupting, 0.90..1 fading
                    trap.activeRatio = when {
                        cycle < 0.45f -> 0.08f
                        cycle < 0.60f -> 0.25f + 0.15f * sin(worldTime * 40f)
                        cycle < 0.90f -> 1.0f
                        else -> (1f - (cycle - 0.90f) / 0.10f).coerceAtLeast(0.08f)
                    }
                }

                TrapType.FALLING_STALACTITE -> {
                    if (!trap.triggered) {
                        val dx = abs(player.centerX - (trap.x + trap.width * 0.5f))
                        if (dx < 85f && player.y > trap.y && player.y < trap.y + 420f) {
                            trap.triggered = true
                            trap.fallingVy = 40f
                        }
                    } else if (trap.resetTimer <= 0f) {
                        trap.fallingVy += 980f * dt
                        trap.fallingY += trap.fallingVy * dt
                        if (trap.fallingY > level.baseFloorY + 60f) {
                            trap.resetTimer = 3.6f
                            repeat(10) {
                                spawnParticle(
                                    x = trap.x + trap.width * 0.5f + (rng.nextFloat() - 0.5f) * 20f,
                                    y = level.baseFloorY - 8f,
                                    vx = (rng.nextFloat() - 0.5f) * 140f,
                                    vy = -80f - rng.nextFloat() * 140f,
                                    size = 3f + rng.nextFloat() * 4f,
                                    life = 0.5f,
                                    color = Color.rgb(110, 120, 140),
                                    gravity = 480f
                                )
                            }
                        }
                    } else {
                        trap.resetTimer -= dt
                        if (trap.resetTimer <= 0f) {
                            trap.triggered = false
                            trap.fallingY = trap.y
                            trap.fallingVy = 0f
                        }
                    }
                }

                TrapType.SPIKES -> Unit
            }
        }
    }

    private fun updatePlayer(dt: Float) {
        val jumpPressed = input.jumpPressed
        val hidePressed = input.hidePressed
        val attackPressed = input.attackPressed
        val specialPressed = input.specialPressed
        input.jumpPressed = false
        input.hidePressed = false
        input.attackPressed = false
        input.specialPressed = false

        player.invulnTimer = max(0f, player.invulnTimer - dt)
        player.hurtFlashTimer = max(0f, player.hurtFlashTimer - dt)
        player.attackTimer = max(0f, player.attackTimer - dt)
        player.attackCooldown = max(0f, player.attackCooldown - dt)
        player.specialTimer = max(0f, player.specialTimer - dt)
        player.specialCooldown = max(0f, player.specialCooldown - dt)
        player.specialEnergy = (player.specialEnergy + dt * 9.5f).coerceAtMost(100f)

        // Ease squash & stretch back to normal
        player.squashX += (1f - player.squashX) * (dt * 12f)
        player.squashY += (1f - player.squashY) * (dt * 12f)

        // Carry player with moving platform
        val sp = player.standingPlatform
        if (player.grounded && sp != null && sp.moveSpeed > 0f) {
            player.x += sp.deltaX
            player.y += sp.deltaY
        }

        // Trigger Ninja Attack (حمله)
        if (attackPressed && player.attackCooldown <= 0f && !player.climbing) {
            player.hiding = false
            player.activeHidingSpotId = null
            player.attackTimer = 0.24f
            player.attackCooldown = 0.36f
            player.attackHitIds.clear()
            listener?.onSlash()
            val dir = if (player.facingRight) 1f else -1f
            repeat(8) {
                spawnParticle(
                    x = player.centerX + dir * (28f + rng.nextFloat() * 32f),
                    y = player.centerY + (rng.nextFloat() - 0.5f) * 30f,
                    vx = dir * (90f + rng.nextFloat() * 140f),
                    vy = (rng.nextFloat() - 0.5f) * 80f,
                    size = 2.6f + rng.nextFloat() * 2.2f,
                    life = 0.24f,
                    color = Color.rgb(255, 226, 138),
                    glow = true
                )
            }
        }

        // Trigger Special Ability (قدرت ویژه - طوفان سایه)
        if (specialPressed && player.specialEnergy >= 50f && player.specialCooldown <= 0f) {
            player.hiding = false
            player.activeHidingSpotId = null
            player.climbing = false
            player.specialEnergy -= 50f
            player.specialTimer = 0.32f
            player.specialCooldown = 0.65f
            player.invulnTimer = max(player.invulnTimer, 0.45f)
            player.specialDir = if (player.facingRight) 1f else -1f
            screenShake = 8f
            listener?.onSpecialDash()
            repeat(24) {
                val a = rng.nextFloat() * 2f * PI.toFloat()
                val spd = 80f + rng.nextFloat() * 240f
                spawnParticle(
                    x = player.centerX,
                    y = player.centerY,
                    vx = cos(a) * spd,
                    vy = sin(a) * spd,
                    size = 3.8f + rng.nextFloat() * 3.5f,
                    life = 0.46f,
                    color = if (rng.nextBoolean()) Color.rgb(92, 228, 255) else Color.rgb(255, 214, 96),
                    glow = true
                )
            }
        }

        // Resolve active attack & special hitboxes against shadow creatures
        if (player.attackTimer > 0f || player.specialTimer > 0f) {
            val isSpecial = player.specialTimer > 0f
            val dir = if (player.facingRight) 1f else -1f
            val ax1 = if (isSpecial) player.centerX - 96f else if (dir > 0f) player.centerX - 8f else player.centerX - 88f
            val ax2 = if (isSpecial) player.centerX + 96f else if (dir > 0f) player.centerX + 88f else player.centerX + 8f
            tempRect.set(ax1, player.y - 26f, ax2, player.bottom + 14f)
            level.enemies.forEach { e ->
                if (e.defeated || e.state == EnemyState.VANISHING) return@forEach
                if (!isSpecial && e.id in player.attackHitIds) return@forEach
                if (overlaps(tempRect.left, tempRect.top, tempRect.width(), tempRect.height(), e.x, e.topY, e.width, e.height)) {
                    player.attackHitIds.add(e.id)
                    hitShadowEnemy(e, damage = if (isSpecial) 2 else 1, knockDir = dir)
                }
            }
        }

        // Detect overlapping hiding spot
        val overlappingHide = findOverlappingHidingSpot()
        player.canHide = overlappingHide != null

        // Detect overlapping ladder
        val overlappingLadder = findOverlappingLadder()
        player.canClimb = overlappingLadder != null

        // Toggle hiding cleanly
        if (hidePressed && overlappingHide != null && !player.climbing) {
            player.hiding = !player.hiding
            player.activeHidingSpotId = if (player.hiding) overlappingHide.id else null
            listener?.onHideChanged(player.hiding)
            spawnHidingBurst(player.centerX, player.centerY)
            if (player.hiding) {
                player.vx = 0f
                player.squashX = 1.12f
                player.squashY = 0.86f
            }
        }

        // Determine unified keyboard + analog joystick movement axes
        val keyX = (if (input.right) 1f else 0f) - (if (input.left) 1f else 0f)
        val moveDir = if (abs(input.axisX) > 0.08f) input.axisX.coerceIn(-1f, 1f) else keyX
        val pressUp = input.up || input.axisY < -0.45f
        val pressDown = input.down || input.axisY > 0.45f

        // Allow down input inside hiding spot to slip into stealth quickly
        if (!player.hiding && pressDown && overlappingHide != null && player.grounded && !player.canClimb) {
            player.hiding = true
            player.activeHidingSpotId = overlappingHide.id
            player.vx = 0f
            listener?.onHideChanged(true)
            spawnHidingBurst(player.centerX, player.centerY)
        }

        // Break stealth if player leaves the hiding spot or jumps
        if (player.hiding) {
            if (overlappingHide == null || jumpPressed || abs(moveDir) > 0.25f) {
                player.hiding = false
                player.activeHidingSpotId = null
                listener?.onHideChanged(false)
            }
        }

        // Jump buffer + coyote time
        if (jumpPressed) {
            player.jumpBufferTimer = 0.14f
        } else {
            player.jumpBufferTimer = max(0f, player.jumpBufferTimer - dt)
        }
        if (player.grounded || player.climbing) {
            player.coyoteTimer = 0.12f
        } else {
            player.coyoteTimer = max(0f, player.coyoteTimer - dt)
        }

        // Enter climbing state when pressing up/down near a ladder
        if (overlappingLadder != null && (pressUp || (pressDown && !player.grounded)) && !player.hiding) {
            player.climbing = true
            player.activeLadder = overlappingLadder
            player.jumpsRemaining = 2
            player.grounded = false
            player.standingPlatform = null
        }

        if (player.climbing) {
            val ladder = overlappingLadder
            if (ladder == null) {
                player.climbing = false
                player.activeLadder = null
            } else {
                player.x += (ladder.x - player.width * 0.5f - player.x) * (dt * 12f)
                val climbSpeed = 235f
                player.vy = when {
                    pressUp -> -climbSpeed
                    pressDown -> climbSpeed
                    else -> 0f
                }
                player.vx = 0f
                if (abs(moveDir) > 0.55f) {
                    player.facingRight = moveDir > 0f
                    player.vx = (if (moveDir > 0f) 1f else -1f) * 240f
                    player.climbing = false
                    player.activeLadder = null
                }
                player.y += player.vy * dt
                if (player.y + player.height <= ladder.topY + 4f && pressUp) {
                    player.y = ladder.topY - player.height
                    player.vy = 0f
                    player.climbing = false
                    player.activeLadder = null
                    player.grounded = true
                }
                if (player.bottom >= ladder.bottomY && pressDown) {
                    player.y = ladder.bottomY - player.height
                    player.climbing = false
                    player.activeLadder = null
                }
                if (player.jumpBufferTimer > 0f) {
                    player.climbing = false
                    player.activeLadder = null
                    executeJump(isDouble = false)
                    player.jumpBufferTimer = 0f
                }
                if (abs(player.vy) > 10f) {
                    player.runAnimPhase += dt * 10f
                    player.footstepAccum += dt
                    if (player.footstepAccum > 0.28f) {
                        player.footstepAccum = 0f
                        listener?.onFootstep()
                    }
                }
                return
            }
        }

        // Standard horizontal ninja locomotion (boosted during Shadow Dash special!)
        val maxSpeed = 325f
        val accel = if (player.grounded) 2450f else 1750f
        val decel = if (player.grounded) 2800f else 620f

        if (player.specialTimer > 0f) {
            player.vx = player.specialDir * 720f
            player.vy = 0f
            if (rng.nextFloat() < 0.7f) {
                spawnParticle(
                    x = player.centerX,
                    y = player.centerY + (rng.nextFloat() - 0.5f) * 32f,
                    vx = -player.specialDir * 120f,
                    vy = (rng.nextFloat() - 0.5f) * 30f,
                    size = 4f + rng.nextFloat() * 3f,
                    life = 0.28f,
                    color = Color.rgb(92, 224, 255),
                    glow = true
                )
            }
        } else if (abs(moveDir) > 0.08f && !player.hiding) {
            val targetVx = moveDir * maxSpeed
            val step = accel * dt
            player.vx = when {
                player.vx < targetVx - step -> player.vx + step
                player.vx > targetVx + step -> player.vx - step
                else -> targetVx
            }
            player.facingRight = moveDir > 0f
        } else {
            val drop = decel * dt
            player.vx = when {
                player.vx > drop -> player.vx - drop
                player.vx < -drop -> player.vx + drop
                else -> 0f
            }
        }

        // Execute jump / double jump
        if (player.jumpBufferTimer > 0f) {
            if (player.coyoteTimer > 0f) {
                executeJump(isDouble = false)
                player.jumpBufferTimer = 0f
                player.coyoteTimer = 0f
            } else if (player.jumpsRemaining > 0) {
                executeJump(isDouble = true)
                player.jumpBufferTimer = 0f
            }
        }

        // Variable jump height cut when player releases Jump early
        if (!input.jumpHeld && player.vy < -260f) {
            player.vy *= 0.90f
        }

        // Gravity
        val gravity = 1450f
        player.vy = (player.vy + gravity * dt).coerceAtMost(920f)

        // Move & resolve horizontal collisions
        val prevY = player.y
        player.x += player.vx * dt
        player.x = player.x.coerceIn(0f, level.width - player.width)

        for (p in level.platforms) {
            if (p.oneWay) continue
            if (overlaps(player.x, player.y, player.width, player.height, p.x, p.y, p.width, p.height)) {
                if (player.vx > 0f) {
                    player.x = p.x - player.width
                    player.vx = 0f
                } else if (player.vx < 0f) {
                    player.x = p.right
                    player.vx = 0f
                }
            }
        }

        // Move & resolve vertical collisions
        val wasGrounded = player.grounded
        val impactVy = player.vy
        player.grounded = false
        player.standingPlatform = null
        player.y += player.vy * dt

        for (p in level.platforms) {
            val horizOverlap = player.x + player.width > p.x + 2f && player.x < p.right - 2f
            if (!horizOverlap) continue

            if (p.oneWay) {
                // Land on top only while falling from above
                val prevBottom = prevY + player.height
                val currBottom = player.y + player.height
                if (player.vy >= 0f && prevBottom <= p.y + 14f && currBottom >= p.y) {
                    player.y = p.y - player.height
                    player.vy = 0f
                    player.grounded = true
                    player.standingPlatform = p
                    player.jumpsRemaining = 2
                }
            } else {
                if (overlaps(player.x, player.y, player.width, player.height, p.x, p.y, p.width, p.height)) {
                    if (player.vy >= 0f && prevY + player.height <= p.y + 22f) {
                        player.y = p.y - player.height
                        player.vy = 0f
                        player.grounded = true
                        player.standingPlatform = p
                        player.jumpsRemaining = 2
                    } else if (player.vy < 0f && prevY >= p.bottom - 22f) {
                        player.y = p.bottom
                        player.vy = 0f
                    }
                }
            }
        }

        // Landing polish & dust puff
        if (!wasGrounded && player.grounded && impactVy > 150f) {
            val strength = ((impactVy - 150f) / 650f).coerceIn(0f, 1f)
            listener?.onLand(strength)
            player.squashX = 1f + strength * 0.24f
            player.squashY = 1f - strength * 0.20f
            repeat(5 + (strength * 5).toInt()) {
                spawnParticle(
                    x = player.centerX + (rng.nextFloat() - 0.5f) * 26f,
                    y = player.bottom - 2f,
                    vx = (rng.nextFloat() - 0.5f) * 140f,
                    vy = -25f - rng.nextFloat() * 75f,
                    size = 2.5f + rng.nextFloat() * 3.5f,
                    life = 0.35f + rng.nextFloat() * 0.25f,
                    color = Color.argb(170, 145, 160, 180)
                )
            }
        }

        // Running animation & footsteps
        if (player.grounded && abs(player.vx) > 30f) {
            val speedRatio = abs(player.vx) / maxSpeed
            player.runAnimPhase += dt * (8f + speedRatio * 7f)
            player.footstepAccum += dt * (0.6f + speedRatio * 0.65f)
            if (player.footstepAccum >= 0.30f) {
                player.footstepAccum = 0f
                listener?.onFootstep()
                spawnParticle(
                    x = player.centerX + (if (player.facingRight) -10f else 10f),
                    y = player.bottom - 2f,
                    vx = -player.vx * 0.12f + (rng.nextFloat() - 0.5f) * 24f,
                    vy = -18f - rng.nextFloat() * 25f,
                    size = 2.2f + rng.nextFloat() * 2.2f,
                    life = 0.28f,
                    color = Color.argb(110, 130, 145, 168)
                )
            }
        } else {
            player.footstepAccum = 0.18f
        }

        // Pit fall hazard
        if (player.y > level.killY) {
            damagePlayer(fallReset = true)
        }
    }

    private fun executeJump(isDouble: Boolean) {
        if (isDouble) {
            player.vy = -535f
            player.jumpsRemaining = max(0, player.jumpsRemaining - 1)
            player.squashX = 0.80f
            player.squashY = 1.24f
            // Crisp cyan-gold double jump air ring burst
            repeat(12) { i ->
                val a = (i / 12f) * 2f * PI.toFloat()
                spawnParticle(
                    x = player.centerX + cos(a) * 14f,
                    y = player.bottom - 6f,
                    vx = cos(a) * 115f,
                    vy = sin(a) * 28f + 35f,
                    size = 3.2f,
                    life = 0.36f,
                    color = Color.rgb(185, 222, 245),
                    glow = true
                )
            }
            listener?.onJump(isDouble = true)
        } else {
            player.vy = -575f
            player.grounded = false
            player.standingPlatform = null
            player.jumpsRemaining = 1
            player.squashX = 0.84f
            player.squashY = 1.20f
            repeat(6) {
                spawnParticle(
                    x = player.centerX + (rng.nextFloat() - 0.5f) * 20f,
                    y = player.bottom - 2f,
                    vx = (rng.nextFloat() - 0.5f) * 90f,
                    vy = -15f - rng.nextFloat() * 40f,
                    size = 2.8f,
                    life = 0.30f,
                    color = Color.argb(150, 175, 190, 210)
                )
            }
            listener?.onJump(isDouble = false)
        }
    }

    private fun updateSecretPassages(dt: Float) {
        level.secretPassages.forEach { sp ->
            val inside = overlaps(player.x, player.y, player.width, player.height, sp.x, sp.y, sp.width, sp.height)
            val targetAlpha = if (inside) 0.10f else 1.0f
            sp.revealAlpha += (targetAlpha - sp.revealAlpha) * (dt * 6f)
            if (inside && sp.id !in discoveredSecrets) {
                discoveredSecrets.add(sp.id)
                secretBannerTimer = 2.6f
                spawnHidingBurst(player.centerX, player.centerY)
                listener?.onSecretDiscovered()
            }
        }
    }

    private fun updateCollectiblesAndCheckpoints(dt: Float) {
        val pcx = player.centerX
        val pcy = player.centerY

        level.collectibles.forEach { c ->
            if (c.collected) return@forEach
            val dist = hypot(pcx - c.x, pcy - c.y)
            val pickupRadius = if (c.type == CollectibleType.HIDDEN_RELIC) 44f else 36f
            if (dist <= pickupRadius) {
                c.collected = true
                if (c.type == CollectibleType.COIN) {
                    collectedCoinIds.add(c.id)
                    listener?.onCoinCollected(collectedCoinIds.size)
                    repeat(9) {
                        val a = rng.nextFloat() * 2f * PI.toFloat()
                        val spd = 60f + rng.nextFloat() * 110f
                        spawnParticle(
                            c.x, c.y,
                            cos(a) * spd, sin(a) * spd - 30f,
                            size = 3f, life = 0.45f,
                            color = Color.rgb(255, 216, 94), glow = true
                        )
                    }
                } else {
                    collectedRelicIds.add(c.id)
                    listener?.onRelicCollected(collectedRelicIds.size)
                    secretBannerTimer = 2.8f
                    repeat(22) {
                        val a = rng.nextFloat() * 2f * PI.toFloat()
                        val spd = 70f + rng.nextFloat() * 180f
                        spawnParticle(
                            c.x, c.y,
                            cos(a) * spd, sin(a) * spd - 40f,
                            size = 4f, life = 0.78f,
                            color = Color.rgb(122, 236, 248), glow = true
                        )
                    }
                }
            }
        }

        level.checkpoints.forEach { cp ->
            if (cp.activated) {
                cp.glowProgress = (cp.glowProgress + dt * 2.2f).coerceAtMost(1f)
            } else if (abs(pcx - cp.x) < 48f && abs(player.bottom - cp.y) < 95f) {
                cp.activated = true
                player.activeCheckpointIndex = cp.index
                player.spawnX = cp.x
                player.spawnY = cp.y - player.height
                // Restore 1 life when lighting a sanctuary checkpoint lantern
                if (player.lives < player.maxLives) {
                    player.lives += 1
                }
                checkpointBannerTimer = 2.4f
                listener?.onCheckpointActivated(
                    cp.index,
                    player.lives,
                    elapsedSeconds,
                    collectedCoinIds.toSet(),
                    collectedRelicIds.toSet()
                )
                repeat(20) {
                    spawnParticle(
                        x = cp.x + (rng.nextFloat() - 0.5f) * 28f,
                        y = cp.y - 42f,
                        vx = (rng.nextFloat() - 0.5f) * 140f,
                        vy = -80f - rng.nextFloat() * 160f,
                        size = 3.5f + rng.nextFloat() * 2.5f,
                        life = 0.75f + rng.nextFloat() * 0.45f,
                        color = Color.rgb(255, 206, 86),
                        glow = true
                    )
                }
            }
        }
    }

    private fun updateEnemies(dt: Float, allowDetect: Boolean) {
        var anyDetected = false
        var closestThreatDist = 9999f

        level.enemies.forEach { e ->
            e.hitFlashTimer = max(0f, e.hitFlashTimer - dt)
            e.animPhase += dt * (if (e.state == EnemyState.CHASING) 8.5f else 4.2f)
            if (e.defeated) {
                e.vanishAlpha = (e.vanishAlpha - dt * 2.4f).coerceAtLeast(0f)
                return@forEach
            }
            if (e.state == EnemyState.VANISHING) return@forEach

            val dx = player.centerX - e.centerX
            val dy = abs(player.centerY - (e.y - e.height * 0.5f))
            val dist = hypot(dx, dy)
            closestThreatDist = min(closestThreatDist, dist)

            val canSeePlayer = allowDetect &&
                !player.hiding &&
                phase == GamePhase.PLAYING &&
                e.behavior != EnemyBehavior.PATROL &&
                dist < e.detectRange &&
                dy < 120f &&
                (dx > -e.detectRange && dx < e.detectRange)

            when (e.state) {
                EnemyState.PATROLLING -> {
                    val patrolSpeed = e.speed
                    e.x += (if (e.facingRight) patrolSpeed else -patrolSpeed) * dt
                    if (e.x <= e.patrolMinX) {
                        e.x = e.patrolMinX
                        e.facingRight = true
                    } else if (e.x >= e.patrolMaxX) {
                        e.x = e.patrolMaxX
                        e.facingRight = false
                    }
                    if (canSeePlayer) {
                        e.state = EnemyState.ALERTED
                        e.alertTimer = 0.36f
                        e.facingRight = dx >= 0f
                        e.lastSeenPlayerX = player.centerX
                        listener?.onShadowDetect()
                    } else if (allowDetect && dist < 240f && rng.nextFloat() < 0.01f) {
                        listener?.onShadowGrowl()
                    }
                }

                EnemyState.ALERTED -> {
                    anyDetected = true
                    e.alertTimer -= dt
                    e.facingRight = dx >= 0f
                    if (player.hiding) {
                        e.state = EnemyState.SEARCHING
                        e.searchTimer = 1.6f
                    } else if (e.alertTimer <= 0f) {
                        e.state = EnemyState.CHASING
                    }
                }

                EnemyState.CHASING -> {
                    anyDetected = true
                    val chaseMult = if (e.behavior == EnemyBehavior.HUNTER) 1.68f else 1.45f
                    val chaseSpeed = e.speed * chaseMult
                    if (player.hiding || dist > e.detectRange * 1.45f || dy > 165f) {
                        e.state = EnemyState.SEARCHING
                        e.searchTimer = 2.0f
                        e.lastSeenPlayerX = player.centerX
                    } else {
                        val dir = if (dx >= 0f) 1f else -1f
                        e.facingRight = dir > 0f
                        e.x += dir * chaseSpeed * dt
                        e.x = e.x.coerceIn(e.patrolMinX - 80f, e.patrolMaxX + 80f)
                        e.lastSeenPlayerX = player.centerX

                        // Smoky shadow trail while chasing
                        if (rng.nextFloat() < 0.45f) {
                            spawnParticle(
                                x = e.centerX + (rng.nextFloat() - 0.5f) * 28f,
                                y = e.topY + 18f + rng.nextFloat() * 44f,
                                vx = -dir * 45f,
                                vy = -20f - rng.nextFloat() * 35f,
                                size = 4f + rng.nextFloat() * 4f,
                                life = 0.42f,
                                color = Color.argb(145, 22, 8, 28)
                            )
                        }
                    }
                }

                EnemyState.SEARCHING -> {
                    e.searchTimer -= dt
                    // Eerily look left & right searching for the hidden ninja
                    e.facingRight = sin(worldTime * 3.8f + e.wispSeed) >= 0f
                    if (canSeePlayer) {
                        e.state = EnemyState.ALERTED
                        e.alertTimer = 0.25f
                        listener?.onShadowDetect()
                    } else if (e.searchTimer <= 0f) {
                        e.state = EnemyState.PATROLLING
                    }
                }

                EnemyState.VANISHING -> Unit
            }

            // Shadow creature contact damage (skipped while ninja is safely hidden!)
            if (allowDetect && !player.hiding && player.invulnTimer <= 0f && e.vanishAlpha > 0.4f) {
                player.getHitbox(playerRect, shrinkX = 7f, shrinkY = 6f)
                tempRect.set(e.x + 8f, e.topY + 12f, e.x + e.width - 8f, e.y - 4f)
                if (RectF.intersects(playerRect, tempRect)) {
                    val pushDir = if (player.centerX >= e.centerX) 1f else -1f
                    damagePlayer(fallReset = false, knockDir = pushDir)
                }
            }
        }

        player.detectedByShadow = anyDetected
        val intensity = ((480f - closestThreatDist) / 400f).coerceIn(0f, 1f)
        listener?.onNearShadowIntensity(if (anyDetected) 1f else intensity * 0.7f)
    }

    private fun hitShadowEnemy(e: ShadowEnemy, damage: Int, knockDir: Float) {
        e.hp -= damage
        e.hitFlashTimer = 0.2f
        e.x = (e.x + knockDir * 28f).coerceIn(e.patrolMinX - 40f, e.patrolMaxX + 40f)
        screenShake = max(screenShake, 5f)
        if (e.hp <= 0) {
            e.defeated = true
            e.state = EnemyState.VANISHING
            player.specialEnergy = (player.specialEnergy + 22f).coerceAtMost(100f)
            listener?.onEnemyDefeated()
            repeat(22) {
                val a = rng.nextFloat() * 2f * PI.toFloat()
                val spd = 70f + rng.nextFloat() * 190f
                spawnParticle(
                    x = e.centerX,
                    y = e.topY + e.height * 0.5f,
                    vx = cos(a) * spd,
                    vy = sin(a) * spd - 35f,
                    size = 3.5f + rng.nextFloat() * 3.5f,
                    life = 0.65f,
                    color = if (rng.nextBoolean()) Color.rgb(198, 128, 255) else Color.rgb(255, 224, 138),
                    glow = true
                )
            }
        } else {
            e.state = EnemyState.ALERTED
            e.alertTimer = 0.28f
            repeat(10) {
                val a = rng.nextFloat() * 2f * PI.toFloat()
                spawnParticle(
                    x = e.centerX,
                    y = e.topY + e.height * 0.5f,
                    vx = cos(a) * 120f + knockDir * 70f,
                    vy = sin(a) * 90f,
                    size = 3f,
                    life = 0.35f,
                    color = Color.rgb(255, 198, 92),
                    glow = true
                )
            }
        }
    }

    private fun checkTrapAndHazardCollisions() {
        if (player.invulnTimer > 0f || phase != GamePhase.PLAYING) return
        player.getHitbox(playerRect, shrinkX = 7f, shrinkY = 5f)

        for (trap in level.traps) {
            when (trap.type) {
                TrapType.SPIKES -> {
                    tempRect.set(trap.x + 6f, trap.y + 8f, trap.x + trap.width - 6f, trap.y + trap.height)
                    if (RectF.intersects(playerRect, tempRect)) {
                        damagePlayer(fallReset = false, knockDir = if (player.vx >= 0) -1f else 1f)
                        return
                    }
                }

                TrapType.PENDULUM_SCYTHE -> {
                    val bladeX = trap.x + sin(trap.currentAngle) * trap.armLength
                    val bladeY = trap.y + cos(trap.currentAngle) * trap.armLength
                    if (hypot(player.centerX - bladeX, player.centerY - bladeY) < 34f) {
                        damagePlayer(fallReset = false, knockDir = if (player.centerX >= bladeX) 1f else -1f)
                        return
                    }
                }

                TrapType.SHADOW_FLAME -> {
                    if (trap.activeRatio > 0.72f) {
                        tempRect.set(trap.x + 6f, trap.y + 10f, trap.x + trap.width - 6f, trap.y + trap.height)
                        if (RectF.intersects(playerRect, tempRect)) {
                            damagePlayer(fallReset = false, knockDir = if (player.centerX >= trap.x + trap.width * 0.5f) 1f else -1f)
                            return
                        }
                    }
                }

                TrapType.FALLING_STALACTITE -> {
                    if (trap.triggered && trap.resetTimer <= 0f) {
                        tempRect.set(trap.x + 5f, trap.fallingY + 6f, trap.x + trap.width - 5f, trap.fallingY + trap.height - 4f)
                        if (RectF.intersects(playerRect, tempRect)) {
                            damagePlayer(fallReset = false, knockDir = if (player.facingRight) -1f else 1f)
                            return
                        }
                    }
                }
            }
        }
    }

    private fun checkGoldenOrbCollision() {
        val orb = level.goldenOrb
        if (orb.activated || phase != GamePhase.PLAYING) return
        val dist = hypot(player.centerX - orb.x, player.centerY - orb.y)
        if (dist <= orb.radius + 26f) {
            orb.activated = true
            phase = GamePhase.ENDING
            endingTimer = 0f
            player.vx = 0f
            player.vy = 0f
            player.hiding = false
            player.detectedByShadow = false
            screenShake = 14f
            clearTransientInputs()
            listener?.onNearShadowIntensity(0f)
            listener?.onGoldenOrbActivated()

            // Initial massive golden sunburst particles
            repeat(55) {
                val a = rng.nextFloat() * 2f * PI.toFloat()
                val spd = 90f + rng.nextFloat() * 380f
                spawnParticle(
                    orb.x, orb.y,
                    cos(a) * spd, sin(a) * spd,
                    size = 4f + rng.nextFloat() * 6f,
                    life = 1.4f + rng.nextFloat() * 1.2f,
                    color = if (rng.nextBoolean()) Color.rgb(255, 240, 175) else Color.rgb(255, 198, 66),
                    glow = true
                )
            }
        }
    }

    private fun damagePlayer(fallReset: Boolean, knockDir: Float = -1f) {
        player.lives = max(0, player.lives - 1)
        player.hurtFlashTimer = 0.45f
        player.invulnTimer = 1.45f
        player.hiding = false
        player.climbing = false
        screenShake = 12f
        listener?.onPlayerDamaged(player.lives)

        repeat(16) {
            val a = rng.nextFloat() * 2f * PI.toFloat()
            val spd = 80f + rng.nextFloat() * 190f
            spawnParticle(
                player.centerX, player.centerY,
                cos(a) * spd, sin(a) * spd - 40f,
                size = 3.5f + rng.nextFloat() * 3f,
                life = 0.48f,
                color = Color.rgb(215, 58, 72),
                glow = true
            )
        }

        if (player.lives <= 0) {
            phase = GamePhase.GAME_OVER
            clearTransientInputs()
            listener?.onGameOver()
        } else if (fallReset) {
            // Gently respawn at last checkpoint without losing collected coins/relics
            player.x = player.spawnX
            player.y = player.spawnY
            player.vx = 0f
            player.vy = 0f
            player.resetScarf()
        } else {
            player.vx = knockDir * 290f
            player.vy = -360f
            player.grounded = false
            player.jumpsRemaining = 1
        }
    }

    private fun updateScarf(dt: Float) {
        val anchorX = player.centerX + (if (player.facingRight) -5f else 5f)
        val anchorY = player.y + 18f
        val nodes = player.scarfNodes
        if (nodes.isEmpty()) return
        nodes[0].x = anchorX
        nodes[0].y = anchorY

        val windX = (if (player.facingRight) -48f else 48f) - player.vx * 0.25f
        val segLen = 6.2f
        for (i in 1 until nodes.size) {
            val prev = nodes[i - 1]
            val curr = nodes[i]
            val flutter = sin(worldTime * 11f - i * 0.9f) * (16f + abs(player.vx) * 0.08f)
            curr.x += windX * dt
            curr.y += (flutter + 20f) * dt
            val dx = curr.x - prev.x
            val dy = curr.y - prev.y
            val dist = hypot(dx, dy).coerceAtLeast(0.01f)
            if (dist > segLen) {
                curr.x = prev.x + (dx / dist) * segLen
                curr.y = prev.y + (dy / dist) * segLen
            }
        }
    }

    private fun updateGameplayCamera(dt: Float) {
        val lookAhead = if (player.facingRight) 125f else -95f
        val targetX = (player.centerX + lookAhead).coerceIn(480f, level.width - 480f)
        val targetY = (player.y - 68f).coerceIn(220f, 385f)
        cameraX += (targetX - cameraX) * (dt * 5.2f)
        cameraY += (targetY - cameraY) * (dt * 4.4f)
        cameraZoom += (1.0f - cameraZoom) * (dt * 4.0f)
    }

    private fun updateParticles(dt: Float) {
        val iter = particles.iterator()
        while (iter.hasNext()) {
            val p = iter.next()
            p.life -= dt
            if (p.life <= 0f) {
                iter.remove()
                continue
            }
            p.vy += p.gravity * dt
            p.x += p.vx * dt
            p.y += p.vy * dt
        }
    }

    private fun updateAmbientMotes(dt: Float) {
        for (m in ambientMotes) {
            m.x += m.speedX * m.depth * dt
            m.y += (m.speedY + sin(worldTime * 1.4f + m.phase) * 8f) * dt
            if (m.x < -40f) m.x += 1680f
            if (m.y < -40f) m.y += 780f
            if (m.y > 760f) m.y -= 780f
        }
    }

    private fun spawnHidingBurst(x: Float, y: Float) {
        repeat(10) {
            val a = rng.nextFloat() * 2f * PI.toFloat()
            val spd = 35f + rng.nextFloat() * 75f
            spawnParticle(
                x, y, cos(a) * spd, sin(a) * spd - 20f,
                size = 3.5f + rng.nextFloat() * 3.5f,
                life = 0.42f,
                color = Color.argb(175, 70, 180, 175)
            )
        }
    }

    private fun spawnParticle(
        x: Float,
        y: Float,
        vx: Float,
        vy: Float,
        size: Float,
        life: Float,
        color: Int,
        glow: Boolean = false,
        gravity: Float = 0f
    ) {
        if (particles.size >= 180) return
        particles.add(Particle(x, y, vx, vy, size, life, life, color, glow, gravity))
    }

    private fun findOverlappingHidingSpot(): HidingSpot? {
        for (h in level.hidingSpots) {
            if (overlaps(player.x, player.y, player.width, player.height, h.x - 10f, h.y, h.width + 20f, h.height + 12f)) {
                return h
            }
        }
        return null
    }

    private fun findOverlappingLadder(): Ladder? {
        for (l in level.ladders) {
            if (abs(player.centerX - l.x) < 28f && player.bottom >= l.topY - 8f && player.y <= l.bottomY + 8f) {
                return l
            }
        }
        return null
    }

    private fun overlaps(
        ax: Float, ay: Float, aw: Float, ah: Float,
        bx: Float, by: Float, bw: Float, bh: Float
    ): Boolean = ax < bx + bw && ax + aw > bx && ay < by + bh && ay + ah > by

    private fun smoothStep(edge0: Float, edge1: Float, x: Float): Float {
        val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    fun buildSnapshot(
        hasSave: Boolean,
        bestCoins: Int,
        bestRelics: Int,
        bestTimeSeconds: Float,
        completed: Boolean
    ): GameHudSnapshot = GameHudSnapshot(
        phase = phase,
        lives = player.lives,
        maxLives = player.maxLives,
        coins = collectedCoinIds.size,
        totalCoins = totalCoins,
        relics = collectedRelicIds.size,
        totalRelics = totalRelics,
        checkpointIndex = player.activeCheckpointIndex,
        totalCheckpoints = level.checkpoints.size,
        progressRatio = (player.centerX / level.goldenOrb.x).coerceIn(0f, 1f),
        specialEnergy = (player.specialEnergy / 100f).coerceIn(0f, 1f),
        attackCooldownRatio = (player.attackCooldown / 0.36f).coerceIn(0f, 1f),
        specialCooldownRatio = (player.specialCooldown / 0.65f).coerceIn(0f, 1f),
        isHidden = player.hiding,
        canHide = player.canHide,
        canClimb = player.canClimb,
        isDetected = player.detectedByShadow,
        biome = LevelBuilder.biomeAt(player.centerX),
        elapsedSeconds = elapsedSeconds,
        endingTextAlpha1 = endingTextAlpha1,
        endingTextAlpha2 = endingTextAlpha2,
        endingButtonsAlpha = endingButtonsAlpha,
        checkpointBannerAlpha = (checkpointBannerTimer / 0.8f).coerceIn(0f, 1f),
        secretBannerAlpha = (secretBannerTimer / 0.8f).coerceIn(0f, 1f),
        hasSave = hasSave,
        bestCoins = bestCoins,
        bestRelics = bestRelics,
        bestTimeSeconds = bestTimeSeconds,
        gameCompleted = completed
    )
}
