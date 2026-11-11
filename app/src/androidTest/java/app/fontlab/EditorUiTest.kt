package app.fontlab

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import app.fontlab.data.ThemeMode
import app.fontlab.design.*
import app.fontlab.ui.Container
import app.fontlab.ui.EditorState
import app.fontlab.ui.LocalContainer
import app.fontlab.ui.screens.EditorScreen
import app.fontlab.ui.theme.FontLabTheme
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import kotlin.math.cos
import kotlin.math.sin

/** Compose UI-flow tests: they drive the real EditorScreen with synthesized touch input. */
class EditorUiTest {
    @get:Rule val rule = createComposeRule()
    private lateinit var c: Container; private lateinit var s: EditorState
    private var closed = false

    @Before fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<Context>(); c = Container(ctx)
        s = EditorState(c, Design(name = "UiTest", layers = listOf(TextLayer(text = "Hello", sizePx = 150f, x = 540f, y = 540f))), isNew = true)
        rule.setContent { FontLabTheme(ThemeMode.DARK, false) { CompositionLocalProvider(LocalContainer provides c) { EditorScreen(s, onClose = { closed = true }, say = {}) } } }
        rule.waitForIdle()
    }
    private val layer get() = s.design.layers.first() as TextLayer

    @Test fun pinchOutEnlargesSelectedText() {
        val before = layer.sizePx
        rule.onNodeWithTag("canvas").performTouchInput {
            val c0 = center; val d0 = width * 0.10f; val d1 = width * 0.22f; val steps = 12
            down(0, Offset(c0.x - d0, c0.y)); down(1, Offset(c0.x + d0, c0.y))
            for (i in 1..steps) { val d = d0 + (d1 - d0) * i / steps; moveTo(0, Offset(c0.x - d, c0.y)); moveTo(1, Offset(c0.x + d, c0.y)) }
            up(0); up(1)
        }
        rule.waitForIdle(); assertTrue("size grew from $before to ${layer.sizePx}", layer.sizePx > before * 1.6f)
        assertTrue(s.canUndo); s.undo(); assertEquals(before, layer.sizePx, 0.01f)       // one gesture = one undo step
    }

    @Test fun pinchInShrinksSelectedText() {
        val before = layer.sizePx
        rule.onNodeWithTag("canvas").performTouchInput {
            val c0 = center; val d0 = width * 0.22f; val d1 = width * 0.11f; val steps = 12
            down(0, Offset(c0.x - d0, c0.y)); down(1, Offset(c0.x + d0, c0.y))
            for (i in 1..steps) { val d = d0 + (d1 - d0) * i / steps; moveTo(0, Offset(c0.x - d, c0.y)); moveTo(1, Offset(c0.x + d, c0.y)) }
            up(0); up(1)
        }
        rule.waitForIdle(); assertTrue("size shrank to ${layer.sizePx}", layer.sizePx < before * 0.7f)
    }

    @Test fun twoFingerRotateRotatesLayer() {
        rule.onNodeWithTag("canvas").performTouchInput {
            val c0 = center; val r = width * 0.18f; val steps = 15; val total = Math.toRadians(60.0)
            fun p(a: Double, sign: Int) = Offset(c0.x + sign * (r * cos(a)).toFloat(), c0.y + sign * (r * sin(a)).toFloat())
            down(0, p(0.0, -1)); down(1, p(0.0, 1))
            for (i in 1..steps) { val a = total * i / steps; moveTo(0, p(a, -1)); moveTo(1, p(a, 1)) }
            up(0); up(1)
        }
        rule.waitForIdle(); val r = layer.rotation
        assertTrue("rotated by $r", r in 40f..80f || r in 280f..320f)
    }

    @Test fun dragMovesLayerAndUndoRestores() {
        val x0 = layer.x
        rule.onNodeWithTag("canvas").performTouchInput { swipe(center, Offset(center.x - width * 0.25f, center.y), 300) }
        rule.waitForIdle(); assertTrue("moved left: ${layer.x}", layer.x < x0 - 100f)
        rule.onNodeWithContentDescription("Undo").performClick(); rule.waitForIdle(); assertEquals(x0, layer.x, 0.01f)
        rule.onNodeWithContentDescription("Redo").performClick(); rule.waitForIdle(); assertTrue(layer.x < x0 - 100f)
    }

    @Test fun tapOnEmptyCanvasDeselects() {
        rule.onNodeWithTag("canvas").performTouchInput { click(Offset(width * 0.08f, height * 0.08f)) }
        rule.waitForIdle(); assertNull(s.selectedId)
    }

    @Test fun typingChangesTextAsOneUndoStep() {
        rule.onNodeWithText("Hello", useUnmergedTree = true).performTextReplacement("Bonjour le monde")
        rule.waitForIdle(); assertEquals("Bonjour le monde", layer.text); s.undo(); assertEquals("Hello", layer.text)
    }

    @Test fun addPanelAddsTextAndShape() {
        rule.onNodeWithText("Add").performClick(); rule.onAllNodesWithText("Text").onLast().performClick(); rule.waitForIdle()
        assertEquals(2, s.design.layers.size); rule.onNodeWithText("Add").performClick(); rule.onAllNodesWithText("Star").onFirst().performClick(); rule.waitForIdle()
        assertEquals(3, s.design.layers.size); assertTrue(s.design.layers.last() is ShapeLayer)
    }

    @Test fun effectsChipsToggleShadowAndGlow() {
        rule.onNodeWithText("Effects").performClick(); rule.onAllNodesWithText("Shadow").onFirst().performClick(); rule.waitForIdle(); assertNotNull(layer.shadow)
        rule.onAllNodesWithText("Glow").onFirst().performClick(); rule.waitForIdle(); assertNotNull(layer.glow); rule.onAllNodesWithText("Shadow").onFirst().performClick(); rule.waitForIdle(); assertNull(layer.shadow)
    }

    @Test fun layersPanelLockAndHide() {
        rule.onNodeWithText("Layers").performClick(); rule.onNodeWithContentDescription("Toggle visibility").performClick(); rule.waitForIdle(); assertFalse(layer.visible)
        rule.onNodeWithContentDescription("Toggle lock").performClick(); rule.waitForIdle(); assertTrue(layer.locked)
    }

    @Test fun exportSheetShowsJpegQualityAndSize() {
        rule.onNodeWithText("Export").performClick(); rule.waitForIdle()
        rule.onNodeWithText("1080 × 1080 px").assertExists(); rule.onNodeWithText("JPEG").performClick(); rule.onNodeWithText("Quality 95", substring = true).assertExists()
        rule.onNodeWithText("2.0×").performClick(); rule.onNodeWithText("2160 × 2160 px").assertExists()
    }

    @Test fun backWithUnsavedChangesAsksBeforeLeaving() {
        rule.onNodeWithContentDescription("Back").performClick(); rule.waitForIdle()
        rule.onNodeWithText("Unsaved changes").assertExists(); assertFalse(closed); rule.onNodeWithText("Discard").performClick(); rule.waitForIdle(); assertTrue(closed)
    }
}
