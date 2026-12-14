package com.example.projeto_m3

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.projeto_m3.data.auth.UserRole
import com.example.projeto_m3.data.auth.UserSession
import com.example.projeto_m3.data.orders.OrdersDatabase
import com.example.projeto_m3.data.orders.OrderStatus
import com.example.projeto_m3.navigation.AppNavigation
import com.example.projeto_m3.ui.theme.ProjetoM3Theme
import java.util.UUID
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OrdersFlowTest {
    @get:Rule val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val owner = "test-${UUID.randomUUID()}"

    @After
    fun removeTestOrder() {
        OrdersDatabase(context).use {
            it.writableDatabase.delete("orders", "owner_uid = ?", arrayOf(owner))
        }
    }

    @Test
    fun createsAndOpensAnOrderAndPersistsItForTheCurrentAccount() {
        compose.setContent {
            ProjetoM3Theme(darkTheme = true, dynamicColor = false) {
                AppNavigation(UserSession(owner, null, UserRole.WORKER), onSignOut = {})
            }
        }
        try {
            compose.waitUntil(8_000) {
                compose.onAllNodesWithText("Novo pedido", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
            }
        } catch (timeout: ComposeTimeoutException) {
            throw AssertionError(compose.onRoot(useUnmergedTree = true).printToString(), timeout)
        }
        compose.onNodeWithText("Novo pedido", useUnmergedTree = true).performClick()
        compose.onNode(hasSetTextAction() and hasText("Material")).performTextInput("Cimento cola")
        compose.onNode(hasSetTextAction() and hasText("Quantidade e unidade")).performTextInput("25 kg")
        compose.onNode(hasSetTextAction() and hasText("Destino da entrega")).performTextInput("Obra da Maia")
        compose.onNodeWithText("Criar pedido").performScrollTo().performClick()
        compose.waitUntil(8_000) {
            compose.onAllNodesWithText("Pedido criado com sucesso").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Ver detalhes").performClick()
        compose.onNodeWithText("Detalhes do pedido").assertExists()
        compose.onNodeWithText("Destino · Obra da Maia").assertExists()
        compose.onNodeWithContentDescription("Voltar").performClick()
        compose.onNodeWithText("Prontos").performClick()
        compose.onNodeWithText("25 kg · Cimento cola").assertDoesNotExist()
        compose.onNodeWithText("Pendentes").performClick()
        compose.onNodeWithText("25 kg · Cimento cola").assertExists()

        OrdersDatabase(context).use {
            val order = it.list(owner).single()
            assertEquals("Cimento cola", order.draft.material)
            assertEquals(OrderStatus.PENDING, order.status)
            assertTrue(it.list("another-$owner").isEmpty())
            val first = it.create("another-$owner", "same-request", order.draft)
            try {
                val retried = it.create("another-$owner", "same-request", order.draft)
                assertEquals(first, retried)
                assertEquals(1, it.list("another-$owner").size)
            } finally {
                it.writableDatabase.delete("orders", "owner_uid = ?", arrayOf("another-$owner"))
            }
        }
    }
}
