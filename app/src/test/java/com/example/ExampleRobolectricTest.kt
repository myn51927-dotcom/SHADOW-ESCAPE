package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppLanguage
import com.example.data.GamePreferences
import com.example.data.GameSettings
import com.example.data.GraphicsQuality
import com.example.game.EnemyState
import com.example.game.GamePhase
import com.example.game.GameSimulation
import com.example.game.LevelBuilder
import com.example.ui.stringsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `persian defaults, developer credit and ending strings exist`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("Shadow Escape", context.getString(R.string.app_name))
    assertEquals("ساخته شده توسط معین", context.getString(R.string.developer_credit))
    assertEquals("«تاریکی به پایان رسید»", context.getString(R.string.ending_line_1))
    assertEquals("«تو آزاد شدی»", context.getString(R.string.ending_line_2))

    val fa = stringsFor(AppLanguage.PERSIAN)
    assertTrue(fa.isRtl)
    assertEquals("SHADOW ESCAPE", fa.titleEnglish)
    assertEquals("فرار از سایه‌ها", fa.titleSubtitle)
    assertEquals("۱۲۳", fa.formatNumber(123))
    assertEquals("شروع بازی", fa.btnStart)
    assertEquals("انتخاب مرحله", fa.btnStageSelect)
    assertEquals("تنظیمات", fa.btnSettings)
    assertEquals("دستاوردها", fa.btnAchievements)
    assertEquals("خروج", fa.btnExit)
  }

  @Test
  fun `virtual joystick moves ninja proportionally and double jump works`() {
    val sim = GameSimulation()
    sim.startNewGame()
    val startX = sim.player.x
    val startY = sim.player.y

    sim.input.axisX = 0.85f
    repeat(15) { sim.step(1f / 60f) }
    assertTrue("Player should move right with joystick", sim.player.x > startX + 28f)

    sim.input.jumpPressed = true
    sim.input.jumpHeld = true
    sim.step(1f / 60f)
    assertFalse("Player should be airborne after jump", sim.player.grounded)
    assertEquals(1, sim.player.jumpsRemaining)
    assertTrue("Player should ascend", sim.player.y < startY)

    repeat(8) { sim.step(1f / 60f) }
    sim.input.jumpPressed = true
    sim.step(1f / 60f)
    assertEquals(0, sim.player.jumpsRemaining)
  }

  @Test
  fun `ninja attack defeats shadow creature`() {
    val sim = GameSimulation()
    sim.startNewGame()
    val enemy = sim.level.enemies.first()
    enemy.hp = 1
    sim.player.x = enemy.x - 42f
    sim.player.y = enemy.y - sim.player.height
    sim.player.facingRight = true
    sim.input.attackPressed = true
    sim.step(1f / 60f)
    assertTrue("Enemy should be defeated by attack", enemy.defeated)
    assertEquals(EnemyState.VANISHING, enemy.state)
  }

  @Test
  fun `special ability consumes energy and dashes forward`() {
    val sim = GameSimulation()
    sim.startNewGame()
    val startX = sim.player.x
    val startEnergy = sim.player.specialEnergy
    sim.input.specialPressed = true
    sim.step(1f / 60f)
    assertTrue("Energy should be spent", sim.player.specialEnergy < startEnergy - 30f)
    repeat(10) { sim.step(1f / 60f) }
    assertTrue("Special dash should propel ninja forward quickly", sim.player.x > startX + 80f)
  }

  @Test
  fun `stage select jumps straight to chosen checkpoint`() {
    val sim = GameSimulation()
    sim.startAtStage(2)
    assertEquals(GamePhase.PLAYING, sim.phase)
    assertEquals(2, sim.player.activeCheckpointIndex)
    assertTrue("Player should spawn near bridge/cave gate", sim.player.x > 4000f)
  }

  @Test
  fun `settings persist graphics quality fps sensitivity button size and language`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefs = GamePreferences(context)
    val updated = GameSettings(
      musicVolume = 0.45f,
      sfxVolume = 0.65f,
      vibrationEnabled = false,
      showControlLabels = false,
      graphicsQuality = GraphicsQuality.MEDIUM,
      targetFps = 30,
      controlSensitivity = 1.25f,
      buttonScale = 1.15f,
      buttonPositionOffset = 10f,
      language = AppLanguage.PERSIAN
    )
    prefs.saveSettings(updated)
    val loaded = prefs.loadSettings()
    assertEquals(GraphicsQuality.MEDIUM, loaded.graphicsQuality)
    assertEquals(30, loaded.targetFps)
    assertEquals(1.25f, loaded.controlSensitivity, 0.01f)
    assertEquals(1.15f, loaded.buttonScale, 0.01f)
    assertEquals(10f, loaded.buttonPositionOffset, 0.01f)
    assertEquals(AppLanguage.PERSIAN, loaded.language)
  }

  @Test
  fun `hiding in bush sets hidden flag and protects from shadow detection`() {
    val sim = GameSimulation()
    sim.startNewGame()
    val firstBush = sim.level.hidingSpots.first()
    sim.player.x = firstBush.centerX - sim.player.width * 0.5f
    sim.player.y = firstBush.bottom - sim.player.height
    sim.input.hidePressed = true
    sim.step(1f / 60f)
    assertTrue("Player should be able to hide inside bush", sim.player.hiding)
    assertFalse("Hidden player should not be detected", sim.player.detectedByShadow)
  }

  @Test
  fun `touching golden orb triggers dawn transformation and victory`() {
    val sim = GameSimulation()
    sim.startNewGame()
    val orb = sim.level.goldenOrb
    sim.player.x = orb.x - sim.player.width * 0.5f
    sim.player.y = orb.y - sim.player.height * 0.5f
    sim.step(1f / 60f)

    assertEquals(GamePhase.ENDING, sim.phase)
    assertTrue(orb.activated)

    repeat(360) { sim.step(1f / 60f) }
    assertEquals(GamePhase.VICTORY, sim.phase)
    assertTrue("Dawn transformation should be complete", sim.dawnProgress > 0.95f)
    assertTrue("Ending lines should be visible", sim.endingTextAlpha1 > 0.95f && sim.endingTextAlpha2 > 0.95f)
    assertTrue(
      "All shadow enemies should be vanishing",
      sim.level.enemies.all { it.state == EnemyState.VANISHING }
    )
    assertTrue("Level retains checkpoints & relics", LevelBuilder.build().checkpoints.size >= 4)
  }
}
