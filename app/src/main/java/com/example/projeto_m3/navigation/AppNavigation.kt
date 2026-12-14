package com.example.projeto_m3.navigation

import android.database.sqlite.SQLiteException
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.projeto_m3.R
import com.example.projeto_m3.data.auth.UserRole
import com.example.projeto_m3.data.auth.UserSession
import com.example.projeto_m3.data.orders.Order
import com.example.projeto_m3.data.orders.OrderStatus
import com.example.projeto_m3.data.orders.CloudOrders
import com.example.projeto_m3.ui.orders.PrepareOrderScreen
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import com.example.projeto_m3.data.orders.OrdersDatabase
import com.example.projeto_m3.ui.orders.NewOrderScreen
import com.example.projeto_m3.ui.orders.OrderCreatedScreen
import com.example.projeto_m3.ui.orders.OrderDetailsScreen
import com.example.projeto_m3.ui.orders.OrdersScreen
import com.example.projeto_m3.ui.profile.ProfileScreen
import com.example.projeto_m3.ui.profile.ProfileSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

private enum class Tab(val label: String, val icon: Int) {
    MAP("Mapa", R.drawable.nav_map),
    ORDERS("Pedidos", R.drawable.nav_orders),
    ROUTE("Rota", R.drawable.nav_route),
    NOTICES("Avisos", R.drawable.nav_notices),
    PROFILE("Perfil", R.drawable.nav_profile)
}

private enum class Page(val label: String) {
    NEW_ORDER("Novo pedido"), CREATED("Pedido criado"), DETAILS("Detalhes do pedido"),
    HISTORY("Histórico"), PREPARE("Preparar pedido")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppNavigation(
    session: UserSession,
    onSignOut: () -> Unit,
    profileSettings: ProfileSettings = ProfileSettings(),
    cloud: CloudOrders? = null,
    onProfileSettingsChange: (ProfileSettings) -> Unit = {}
) {
    val appContext = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val stateHolder = rememberSaveableStateHolder()
    var tab by rememberSaveable { mutableStateOf(if (session.role == UserRole.DRIVER) Tab.MAP else Tab.ORDERS) }
    var page by rememberSaveable { mutableStateOf<Page?>(null) }
    var requestId by rememberSaveable { mutableStateOf("") }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var detailsFromHistory by rememberSaveable { mutableStateOf(false) }
    var localOrders by remember { mutableStateOf<List<Order>>(emptyList()) }
    var sharedOrders by remember { mutableStateOf<List<Order>>(emptyList()) }
    val orders = (sharedOrders + localOrders).sortedByDescending { it.createdAt }
    var loading by remember { mutableStateOf(true) }
    var loadFailed by remember { mutableStateOf(false) }
    var retry by remember { mutableIntStateOf(0) }
    var saving by remember { mutableStateOf(false) }
    var saveFailed by remember { mutableStateOf(false) }

    LaunchedEffect(session.uid, retry) {
        if (cloud == null) {
            loading = true
            loadFailed = false
        }
        try {
            if (session.role == UserRole.WORKER || cloud == null) {
                localOrders = withContext(Dispatchers.IO) {
                    OrdersDatabase(appContext).use { it.list(session.uid) }
                }
            }
        } catch (_: SQLiteException) {
            if (cloud == null) loadFailed = true
        } finally {
            if (cloud == null) loading = false
        }
    }

    DisposableEffect(cloud, retry) {
        if (cloud != null) {
            loading = true
            loadFailed = false
        }
        val listener = cloud?.listen(
            onOrders = {
                sharedOrders = it
                loading = false
                loadFailed = false
            },
            onError = {
                sharedOrders = emptyList()
                loading = false
                loadFailed = true
            }
        )
        onDispose { listener?.remove() }
    }

    LaunchedEffect(cloud, retry) {
        if (cloud != null) {
            delay(18_000)
            if (loading) {
                loading = false
                loadFailed = true
            }
        }
    }

    fun mutate(action: suspend () -> Unit) {
        if (saving) return
        saving = true
        saveFailed = false
        scope.launch {
            try {
                action()
            } catch (_: FirebaseFirestoreException) {
                saveFailed = true
            } catch (_: TimeoutCancellationException) {
                saveFailed = true
            } catch (_: SQLiteException) {
                saveFailed = true
            } catch (_: IllegalStateException) {
                saveFailed = true
            } finally {
                saving = false
            }
        }
    }

    fun back() {
        if (!saving) {
            page = when (page) {
                Page.DETAILS -> if (detailsFromHistory) Page.HISTORY else null
                Page.PREPARE -> Page.DETAILS
                else -> null
            }
        }
    }

    fun open(order: Order, fromHistory: Boolean = false) {
        selectedId = order.key
        saveFailed = false
        detailsFromHistory = fromHistory
        page = Page.DETAILS
    }

    BackHandler(page != null) { back() }

    val selectedOrder = orders.firstOrNull { it.key == selectedId }
    val scheme = MaterialTheme.colorScheme
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(page?.label ?: if (tab == Tab.PROFILE) "Perfil e Definições" else tab.label) },
                navigationIcon = {
                    if (page != null) {
                        IconButton(onClick = ::back, enabled = !saving) {
                            Icon(painterResource(R.drawable.nav_back), contentDescription = "Voltar")
                        }
                    }
                },
                actions = {
                    if (page == null && tab == Tab.ORDERS) {
                        Surface(color = scheme.primary.copy(alpha = .16f), shape = RoundedCornerShape(50)) {
                            Text(
                                session.role.label.uppercase(),
                                color = scheme.primary,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                        Spacer(Modifier.width(16.dp))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = scheme.background)
            )
        },
        bottomBar = {
            if (page == null) {
                NavigationBar(containerColor = scheme.surface) {
                    Tab.entries.forEach { destination ->
                        NavigationBarItem(
                            selected = tab == destination,
                            onClick = { tab = destination },
                            icon = { Icon(painterResource(destination.icon), contentDescription = null) },
                            label = { Text(destination.label) },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = scheme.primary.copy(alpha = .14f),
                                selectedIconColor = scheme.primary,
                                selectedTextColor = scheme.primary
                            )
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (page == null && tab == Tab.ORDERS && session.role == UserRole.WORKER && !loading && !loadFailed) {
                ExtendedFloatingActionButton(
                    text = { Text("Novo pedido") },
                    icon = { Icon(painterResource(R.drawable.nav_add), contentDescription = null) },
                    containerColor = scheme.primary,
                    contentColor = scheme.onPrimary,
                    onClick = {
                        saveFailed = false
                        requestId = UUID.randomUUID().toString()
                        page = Page.NEW_ORDER
                    }
                )
            }
        }
    ) { padding ->
        val content = Modifier.padding(padding)
        when (page) {
            Page.NEW_ORDER -> NewOrderScreen(saving || loading, saveFailed, modifier = content, onSave = { draft ->
                if (!loading && !loadFailed && session.role == UserRole.WORKER) {
                    mutate {
                        val created = if (cloud != null) {
                            cloud.create(requestId, draft).also { item ->
                                sharedOrders = listOf(item) + sharedOrders.filterNot { it.key == item.key }
                            }
                        } else {
                            withContext(Dispatchers.IO) {
                                OrdersDatabase(appContext).use { it.create(session.uid, requestId, draft) }
                            }.also { item ->
                                localOrders = listOf(item) + localOrders.filterNot { it.key == item.key }
                            }
                        }
                        selectedId = created.key
                        page = Page.CREATED
                    }
                }
            })
            Page.CREATED, Page.DETAILS, Page.PREPARE -> when {
                loading -> LinearProgressIndicator(content.fillMaxWidth())
                loadFailed && selectedOrder == null -> DestinationMessage(
                    "Não foi possível carregar o pedido.", content, "Tentar novamente"
                ) { retry++ }
                selectedOrder == null -> DestinationMessage("Pedido indisponível.", content)
                page == Page.CREATED -> OrderCreatedScreen(
                    selectedOrder, { open(selectedOrder) }, { page = null }, content
                )
                page == Page.PREPARE && cloud != null && selectedOrder.cloudId != null ->
                    PrepareOrderScreen(selectedOrder, cloud, saving, saveFailed, content) { origin, driver, priority ->
                        mutate {
                            cloud.prepare(selectedOrder.cloudId, origin, driver, priority)
                            page = Page.DETAILS
                        }
                    }
                else -> OrderDetailsScreen(
                    selectedOrder,
                    content,
                    onPrepare = if (cloud != null && selectedOrder.cloudId != null &&
                        session.role == UserRole.MANAGER && selectedOrder.status == OrderStatus.PENDING
                    ) {
                        { page = Page.PREPARE }
                    } else null,
                    onAdvance = if (cloud != null && selectedOrder.cloudId != null && session.role == UserRole.DRIVER) {
                        { next -> mutate { cloud.advance(selectedOrder.cloudId, selectedOrder.status, next) } }
                    } else null,
                    saving = saving,
                    saveFailed = saveFailed
                )
            }
            Page.HISTORY -> stateHolder.SaveableStateProvider("history") {
                OrdersScreen(
                    orders.filter { it.status == OrderStatus.DELIVERED || it.status == OrderStatus.CANCELLED },
                    loading, loadFailed, { retry++ }, { open(it, fromHistory = true) }, content, history = true
                )
            }
            null -> when (tab) {
                Tab.ORDERS -> stateHolder.SaveableStateProvider("orders") {
                    OrdersScreen(
                        orders, loading, loadFailed, { retry++ }, { open(it) }, content,
                        pendingFirst = session.role == UserRole.MANAGER
                    )
                }
                Tab.MAP -> if (session.role == UserRole.DRIVER && sharedOrders.isNotEmpty()) {
                    DestinationMessage("Consulta os pedidos que te foram atribuídos.", content, "Ver pedidos") {
                        tab = Tab.ORDERS
                    }
                } else {
                    DestinationMessage("Ainda não há um percurso para mostrar.", content, "Ver rota") {
                        tab = Tab.ROUTE
                    }
                }
                Tab.ROUTE -> DestinationMessage("Ainda não há paragens atribuídas.", content, "Ver pedidos") {
                    tab = Tab.ORDERS
                }
                Tab.NOTICES -> DestinationMessage("Ainda não há avisos.", content)
                Tab.PROFILE -> ProfileScreen(
                    session = session,
                    settings = profileSettings,
                    onSettingsChange = onProfileSettingsChange,
                    onHistory = { page = Page.HISTORY },
                    onSignOut = onSignOut,
                    modifier = content
                )
            }
        }
    }
}

@Composable
private fun DestinationMessage(message: String, modifier: Modifier, action: String? = null, onAction: () -> Unit = {}) {
    Column(modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (action != null) TextButton(onClick = onAction) { Text(action) }
    }
}
