package com.lvl3234.material4.ui

import androidx.compose.ui.unit.Density
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.addOutline
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertRangeInfoEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h740dp-xhdpi")
class ComponentsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var apps by mutableStateOf(List(12) { DockAppItem("app.$it", "App $it") })
    private var visible by mutableStateOf(true)
    private val selected = mutableListOf<String>()

    private fun showDock(lowSpec: Boolean = false) = compose.setContent {
        Material4Theme {
            RotaryAppDockSheet(
                visible = visible,
                apps = apps,
                enteringFromBottom = true,
                tierConfig = DeviceTierConfig.of(if (lowSpec) 2048 else 8192, 35),
                onSelectApp = { selected += it.label },
                onDismiss = { visible = false },
                icon = {}
            )
        }
    }

    /** Arrasta em arco, no sentido anti-horário, em volta do centro da roda. */
    private fun rotate(degrees: Int) = compose.onRoot().performTouchInput {
        val center = Offset(width / 2f, height - 16.dp.toPx() - (328.dp.toPx() / 2f))
        val radius = 100.dp.toPx()
        fun at(angle: Int): Offset {
            val rad = Math.toRadians(angle.toDouble())
            return center + Offset((cos(rad) * radius).toFloat(), (sin(rad) * radius).toFloat())
        }
        down(at(0))
        for (angle in 0..degrees step 4) moveTo(at(-angle), delayMillis = 16)
        repeat(4) { advanceEventTime(100); moveTo(at(-degrees)) }
        up()
    }

    @Test
    fun `girar mais de meia volta troca o app em foco e nao fecha o dock`() {
        showDock()
        compose.onNode(hasText("App 0")).assertIsDisplayed()
        rotate(180)
        compose.waitForIdle()
        assertTrue(visible)
        compose.onNodeWithText("App 0").assertDoesNotExist()
        compose.onNodeWithText("App 5").assertIsDisplayed()
    }

    @Test
    fun `toque abre o app`() {
        showDock(lowSpec = true)
        compose.onNodeWithContentDescription("App 1").performClick()
        assertEquals(listOf("App 1"), selected)
    }

    @Test
    fun `tocar fora e voltar fecham o dock`() {
        showDock()
        compose.onRoot().performTouchInput { click(Offset(width / 2f, 40f)) }
        compose.waitForIdle()
        assertEquals(false, visible)

        visible = true
        compose.waitForIdle()
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        assertEquals(false, visible)
    }

    @Test
    fun `capsula abre ao tocar e o x so dispensa`() {
        val opened = mutableListOf<String>()
        val dismissed = mutableListOf<String>()
        compose.setContent {
            Material4Theme {
                NotificationCapsule(
                    item = M4NotificationItem("42", "Backup", "Concluído"),
                    tierConfig = DeviceTierConfig.of(8192, 35),
                    onOpen = { opened += it.id },
                    onDismiss = { dismissed += it }
                )
            }
        }
        compose.onNodeWithContentDescription("Dispensar: Backup").performClick()
        assertEquals(listOf("42"), dismissed)
        assertTrue(opened.isEmpty())

        compose.onNodeWithText("Backup").performClick()
        assertEquals(listOf("42"), opened)
        assertEquals(1, dismissed.size)
    }

    @Test
    fun `progresso informa a porcentagem e o erro`() {
        var progress by mutableStateOf(0.29f)
        var error by mutableStateOf(false)
        compose.setContent {
            Material4Theme { AndroidHeadProgress(progress, DeviceTierConfig.of(8192, 35), isError = error) }
        }
        compose.onNodeWithContentDescription("Progresso: 29%").assertIsDisplayed()
        progress = 0.999f
        compose.onNodeWithContentDescription("Progresso: 99%").assertIsDisplayed()
        progress = 7f
        compose.onNodeWithContentDescription("Progresso: 100%").assertIsDisplayed()
        progress = Float.NaN
        error = true
        compose.onNodeWithContentDescription("Erro em 0%").assertIsDisplayed()
    }

    @Test
    fun `progresso do upgrade some quando ocioso e aceita porcentagem desconhecida`() {
        var upgrading by mutableStateOf(false)
        var progress by mutableStateOf<Float?>(null)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            Material4Theme { Material4UpgradeProgress(upgrading, progress, Modifier.testTag("bar")) }
        }
        compose.onNodeWithTag("bar").assertDoesNotExist()

        upgrading = true
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithTag("bar").assertRangeInfoEquals(ProgressBarRangeInfo.Indeterminate)

        progress = 0.65f
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithTag("bar").assertRangeInfoEquals(ProgressBarRangeInfo(0.65f, 0f..1f))
    }

    @Test
    fun `botao carregando mantem a largura e ignora toques`() {
        var loading by mutableStateOf(false)
        var clicks = 0
        compose.setContent {
            Material4Theme { M4Button("Salvar alterações", { clicks++ }, Modifier.testTag("button"), loading = loading) }
        }
        val width = compose.onNodeWithTag("button").fetchSemanticsNode().size.width
        compose.onNodeWithTag("button").performClick()

        compose.mainClock.autoAdvance = false
        loading = true
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithTag("button").assertIsNotEnabled().performClick()
        assertEquals(1, clicks)
        assertEquals(width, compose.onNodeWithTag("button").fetchSemanticsNode().size.width)
        compose.onNodeWithText("Salvar alterações").assertIsDisplayed()
    }

    @Test
    fun `contorno acende a partir do meio da base`() {
        val square = Path().apply { addRect(Rect(0f, 0f, 100f, 100f)) }
        val contour = Contour(square)
        val quarter = contour.trace(-0.125f, 0.125f, Path()).getBounds()
        assertEquals(100f, quarter.top, 1f)
        assertEquals(0f, quarter.left, 2f)
        assertEquals(100f, quarter.right, 2f)
        assertEquals(50f, contour.trace(-0.25f, 0.25f, Path()).getBounds().top, 2f)
        assertTrue(contour.trace(0f, 0f, Path()).isEmpty)
        assertTrue(contour.progress(0f, Path()).isEmpty)
        assertTrue("com 10% já passa da base", contour.progress(0.1f, Path()).getBounds().top < 95f)
        assertEquals(0f, contour.progress(1f, Path()).getBounds().top, 0.1f)
        assertEquals(0f, contour.trace(-0.5f, 0.5f, Path()).getBounds().top, 0.1f)
    }

    @Test
    fun `desinstalacao esvazia de 100 a 0`() {
        val tier = DeviceTierConfig.of(8192, 35)
        var progress by mutableStateOf(0f)
        compose.setContent {
            Material4Theme {
                Column {
                    AndroidHeadProgress(progress, tier, isUninstalling = true)
                    Material4UpgradeProgress(false, progress, Modifier.testTag("bar"), isUninstalling = true)
                }
            }
        }
        compose.onNodeWithContentDescription("Desinstalando: restam 100%").assertIsDisplayed()
        progress = 0.75f
        compose.onNodeWithContentDescription("Desinstalando: restam 25%").assertIsDisplayed()
        compose.onNodeWithTag("bar").assertRangeInfoEquals(ProgressBarRangeInfo(0.25f, 0f..1f))
        progress = 1f
        compose.onNodeWithContentDescription("Desinstalando: restam 0%").assertIsDisplayed()
    }

    @Test
    fun `icone do app informa o progresso do download`() {
        var uninstalling by mutableStateOf(false)
        compose.setContent {
            Material4Theme { AppIconProgress(0.4f, "Agenda", isUninstalling = uninstalling) { Box(Modifier.testTag("icon")) } }
        }
        compose.onNodeWithContentDescription("Agenda").assertRangeInfoEquals(ProgressBarRangeInfo(0.4f, 0f..1f))
        uninstalling = true
        compose.onNodeWithContentDescription("Agenda").assertRangeInfoEquals(ProgressBarRangeInfo(0.6f, 0f..1f))
    }

    @Test
    fun `dock aguenta lista vazia, um app so e lista que encolhe`() {
        showDock()
        rotate(180)
        compose.waitForIdle()
        apps = apps.take(1)
        compose.onNode(hasText("App 0")).assertIsDisplayed()
        rotate(180)
        compose.waitForIdle()
        compose.onNodeWithContentDescription("App 0").performClick()
        assertEquals(listOf("App 0"), selected)

        apps = emptyList()
        compose.onNodeWithText("App 0").assertDoesNotExist()
        compose.onRoot().performTouchInput { click(Offset(width / 2f, 40f)) }
        compose.waitForIdle()
        assertEquals(false, visible)
    }

    @Test
    fun `dock com mais apps que lugares mostra so o limite do perfil`() {
        showDock(lowSpec = true)
        val shown = apps.count { compose.onAllNodesWithContentDescription(it.label).fetchSemanticsNodes().isNotEmpty() }
        assertEquals(6, shown)
    }

    @Test
    fun `progresso NaN aparece como desconhecido ou zero`() {
        val tier = DeviceTierConfig.of(2048, 35)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            Material4Theme {
                Column {
                    AppIconProgress(Float.NaN, "Agenda") { Box(Modifier) }
                    AndroidHeadProgress(Float.NaN, tier, isUninstalling = true)
                }
            }
        }
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithContentDescription("Agenda").assertRangeInfoEquals(ProgressBarRangeInfo.Indeterminate)
        compose.onNodeWithContentDescription("Desinstalando: restam 100%").assertExists()
    }

    @Test
    fun `segurar um app do dock mostra o cartao com as opcoes sem abrir o app`() {
        val chosen = mutableListOf<String>()
        compose.setContent {
            Material4Theme {
                RotaryAppDockSheet(
                    visible = true,
                    apps = apps,
                    enteringFromBottom = true,
                    tierConfig = DeviceTierConfig.of(8192, 35),
                    onSelectApp = { selected += it.label },
                    onDismiss = {},
                    actions = { app -> listOf(M4IconAction("Informações") { chosen += app.label }) }
                )
            }
        }
        compose.onNodeWithContentDescription("App 1").performTouchInput { longClick() }
        compose.onNodeWithText("App 1").assertIsDisplayed()
        assertTrue(selected.isEmpty())

        compose.onNodeWithText("Informações").performClick()
        compose.waitForIdle()
        assertEquals(listOf("App 1"), chosen)
        compose.onNodeWithText("Informações").assertDoesNotExist()
    }

    @Test
    fun `cartao fica acima do icone, ou abaixo quando nao cabe, sem sair da tela`() {
        var origin = TransformOrigin.Center
        val provider = AboveAnchor(margin = 10) { origin = it }
        fun place(left: Int, top: Int) = provider.calculatePosition(
            IntRect(left, top, left + 60, top + 60), IntSize(400, 800), LayoutDirection.Ltr, IntSize(200, 180)
        )
        assertEquals(IntOffset(100, 220), place(170, 400))
        assertEquals(TransformOrigin(0.5f, 1f), origin)
        assertEquals(IntOffset(0, 220), place(0, 400))
        assertEquals("cresce a partir do ícone", TransformOrigin(0.15f, 1f), origin)
        assertEquals(IntOffset(200, 110), place(340, 50))
        assertEquals(0f, origin.pivotFractionY)
    }

    @Test
    fun `grupo de botoes escolhe uma opcao por vez`() {
        var index by mutableStateOf(0)
        compose.setContent { Material4Theme { M4ButtonGroup(listOf("Dia", "Semana"), index, { index = it }) } }
        compose.onNodeWithText("Dia").assertIsSelected()
        compose.onNodeWithText("Semana").performClick()
        compose.onNodeWithText("Semana").assertIsSelected()
        compose.onNodeWithText("Dia").assertIsNotSelected()
    }

    @Test
    fun `botao dividido separa a acao principal do menu`() {
        val done = mutableListOf<String>()
        compose.setContent {
            Material4Theme { M4SplitButton("Enviar", { done += "enviar" }, listOf(M4IconAction("Rascunho") { done += "rascunho" })) }
        }
        compose.onNodeWithText("Enviar").performClick()
        compose.onNodeWithText("Rascunho").assertDoesNotExist()
        compose.onNodeWithContentDescription("Mais opções").performClick()
        compose.onNodeWithText("Rascunho").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Rascunho").assertDoesNotExist()
        assertEquals(listOf("enviar", "rascunho"), done)
    }

    @Test
    fun `menu flutuante abre, escolhe e fecha com voltar`() {
        val chosen = mutableListOf<Int>()
        compose.setContent {
            Material4Theme { M4FabMenu("Criar", listOf(M4Item("Nota") {}, M4Item("Foto") {}), { chosen += it }) }
        }
        compose.onNodeWithText("Foto").assertDoesNotExist()
        compose.onNodeWithContentDescription("Criar").performClick()
        compose.onNodeWithText("Foto").performClick()
        compose.waitForIdle()
        assertEquals(listOf(1), chosen)
        compose.onNodeWithText("Foto").assertDoesNotExist()

        compose.onNodeWithContentDescription("Criar").performClick()
        compose.onNodeWithText("Nota").assertIsDisplayed()
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        compose.onNodeWithText("Nota").assertDoesNotExist()
    }

    @Test
    fun `controle deslizante segue o toque, o arraste e o leitor de tela`() {
        var value by mutableStateOf(0f)
        compose.setContent { Material4Theme { M4Slider("Volume", value, { value = it }) } }
        val slider = compose.onNodeWithContentDescription("Volume")
        slider.performTouchInput { click(Offset(width * 0.25f, height / 2f)) }
        assertEquals(0.25f, value, 0.02f)
        slider.performTouchInput { swipe(Offset(width * 0.25f, height / 2f), Offset(width * 2f, height / 2f)) }
        assertEquals(1f, value, 0f)
        slider.performSemanticsAction(SemanticsActions.SetProgress) { it(0.5f) }
        slider.assertRangeInfoEquals(ProgressBarRangeInfo(0.5f, 0f..1f))
    }

    @Test
    fun `barras marcam o item atual`() {
        var index by mutableStateOf(0)
        val items = listOf(M4Item("Início") {}, M4Item("Peças") {})
        compose.setContent {
            Material4Theme {
                Column {
                    M4NavigationBar(items, index, { index = it })
                    M4FloatingToolbar(items, index, { index = it })
                }
            }
        }
        compose.onNodeWithText("Peças").performClick()
        compose.onAllNodesWithContentDescription("Peças").assertCountEquals(1)
        compose.onNodeWithContentDescription("Peças").assertIsSelected()
        compose.onNodeWithContentDescription("Início").performClick()
        assertEquals(0, index)
    }

    @Test
    fun `formas ficam dentro do espaco e se transformam por inteiro`() {
        val size = Size(100f, 100f)
        for (shape in M4MorphShape.entries) {
            val bounds = Path().setMorph(size, M4MorphShape.Circle, shape, 1f).getBounds()
            assertTrue("$shape", bounds.left >= -0.1f && bounds.top >= -0.1f && bounds.right <= 100.1f && bounds.bottom <= 100.1f)
            assertEquals(bounds, Path().setMorph(size, shape, shape, 0f).getBounds())
        }
    }

    @Test
    fun `mensagem curta aparece e some`() {
        var message by mutableStateOf<String?>(null)
        compose.setContent { Material4Theme { NotificationCapsule(message) } }
        compose.onNodeWithText("Pronto").assertDoesNotExist()
        message = "Pronto"
        compose.onNodeWithText("Pronto").assertIsDisplayed()
        message = null
        compose.onNodeWithText("Pronto").assertDoesNotExist()
    }

    @Test
    fun `chave liga e desliga`() {
        var on by mutableStateOf(false)
        compose.setContent { Material4Theme { M4Switch(on, { on = it }, Modifier.testTag("switch")) } }
        compose.onNodeWithTag("switch").assertIsOff().performClick().assertIsOn().performClick().assertIsOff()
    }

    @Test
    fun `dialogo separa confirmar de cancelar`() {
        val events = mutableListOf<String>()
        compose.setContent {
            Material4Theme {
                M4ConfirmDialog(
                    visible = true, title = "Excluir item?", message = "Sem volta.", confirmText = "Excluir",
                    destructive = true, onConfirm = { events += "sim" }, onDismiss = { events += "não" }
                )
            }
        }
        compose.onNodeWithText("Excluir").performClick()
        compose.onNodeWithText("Cancelar").performClick()
        assertEquals(listOf("sim", "não"), events)
    }

    @Test
    fun `gaveta fecha ao tocar fora ou voltar, mas nao ao tocar nela`() {
        var open by mutableStateOf(true)
        compose.setContent {
            Material4Theme { M4GhostDrawer(open, { open = false }) { M4GhostButton("Item", {}) } }
        }
        compose.onRoot().performTouchInput { click(Offset(100.dp.toPx(), height / 2f)) }
        compose.waitForIdle()
        compose.onNodeWithText("Item").assertIsDisplayed()

        compose.onRoot().performTouchInput { click(Offset(width - 20f, height / 2f)) }
        compose.waitForIdle()
        compose.onNodeWithText("Item").assertDoesNotExist()

        open = true
        compose.waitForIdle()
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        compose.onNodeWithText("Item").assertDoesNotExist()
    }

    @Test
    fun `forma tem cantos iguais, ocupa todo o espaco e vira pilula`() {
        val size = Size(200f, 100f)
        fun path(radius: Int) = Path().apply { addOutline(m4Shape(radius.dp).createOutline(size, LayoutDirection.Ltr, Density(1f))) }
        for (radius in listOf(0, 20, 50, 999)) assertEquals(Rect(Offset.Zero, size), path(radius).getBounds())
        fun inside(radius: Int, x: Float, y: Float) = path(radius).asAndroidPath().let { shape ->
            val region = android.graphics.Region()
            region.setPath(shape, android.graphics.Region(0, 0, 200, 100))
            region.contains(x.toInt(), y.toInt())
        }
        for ((x, y) in listOf(4f to 4f, 195f to 4f, 4f to 95f, 195f to 95f)) {
            assertEquals("canto reto", true, inside(0, x, y))
            assertEquals("canto redondo", false, inside(999, x, y))
        }
    }

    @Test
    fun `anel de hora comeca em cima e gira no sentido do relogio`() {
        assertEquals(0, dialValue(0f, -10f, 24))
        assertEquals(6, dialValue(10f, 0f, 24))
        assertEquals(30, dialValue(0f, 10f, 60))
        assertEquals(18, dialValue(-10f, 0f, 24))
        assertEquals("um pouco antes do topo volta ao zero", 0, dialValue(-0.1f, -10f, 24))
    }

    @Test
    fun `hora muda pelo anel, e tocar nos minutos troca o que ele muda`() {
        var time by mutableStateOf(7 to 0)
        compose.setContent {
            Material4Theme { M4TimePicker(time.first, time.second, { hour, minute -> time = hour to minute }, Modifier.testTag("hora")) }
        }
        compose.onNodeWithTag("hora").performTouchInput { click(Offset(width - 20.dp.toPx(), height / 2f)) }
        assertEquals(6 to 0, time)
        compose.onNodeWithContentDescription("Minuto: 00").performClick().assertIsSelected()
        compose.onNodeWithTag("hora").performTouchInput { click(Offset(width / 2f, height - 20.dp.toPx())) }
        assertEquals(6 to 30, time)
    }

    @Test
    fun `calendario troca de mes, de ano e escolhe o dia`() {
        var day by mutableStateOf(M4Date(2026, 12, 28))
        compose.setContent { Material4Theme { M4DatePicker(day, { day = it }) } }
        compose.onNodeWithContentDescription("Próximo mês").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("2027", substring = true).assertIsDisplayed()
        compose.onNode(androidx.compose.ui.test.hasContentDescription("31", substring = true)).performClick()
        assertEquals(M4Date(2027, 1, 31), day)
        assertEquals(day, M4Date.of(day.toMillis()))
    }

    @Test
    fun `abas e escolhas marcam uma so, e filtros marcam varios`() {
        var tab by mutableStateOf(0)
        var filters by mutableStateOf(setOf<Int>())
        compose.setContent {
            Material4Theme {
                Column {
                    M4Tabs(listOf("Um", "Dois"), tab, { tab = it })
                    M4FilterChips(listOf("Fotos", "Notas"), filters, { filters = if (it in filters) filters - it else filters + it })
                }
            }
        }
        compose.onNodeWithText("Dois").performClick().assertIsSelected()
        compose.onNodeWithText("Um").assertIsNotSelected()
        compose.onNodeWithText("Fotos").performClick().assertIsOn()
        compose.onNodeWithText("Notas").performClick().assertIsOn()
        compose.onNodeWithText("Fotos").performClick().assertIsOff()
        assertEquals(setOf(1), filters)
    }

    @Test
    fun `painel de baixo fecha ao tocar fora ou arrastar, mas nao ao tocar nele`() {
        var closed = 0
        compose.setContent { Material4Theme { M4Sheet("Opções", { closed++ }) { Box(Modifier.testTag("dentro")) { M4Button("Ok", {}) } } } }
        compose.onNodeWithText("Opções").performTouchInput { click() }
        assertEquals(0, closed)
        compose.onRoot().performTouchInput { click(Offset(width / 2f, 80f)) }
        assertEquals(1, closed)
    }

    @Test
    fun `campo de texto conta o erro ao leitor de tela`() {
        compose.setContent { Material4Theme { M4TextField("", {}, "Nome", error = "Falta o nome") } }
        compose.onNodeWithContentDescription("Nome").assert(androidx.compose.ui.test.SemanticsMatcher.expectValue(androidx.compose.ui.semantics.SemanticsProperties.Error, "Falta o nome"))
        compose.onNodeWithText("Falta o nome").assertIsDisplayed()
    }
}
