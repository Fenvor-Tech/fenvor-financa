package fenvor.financa.navigation

import fenvor.financa.FenvorApp
import fenvor.financa.core.data.NotificationAppEntity
import fenvor.financa.core.designsystem.component.AppBackground
import fenvor.financa.core.designsystem.component.LocalHideValues
import fenvor.financa.core.designsystem.component.label
import fenvor.financa.core.designsystem.theme.FenvorTheme
import fenvor.financa.core.model.Institution
import fenvor.financa.core.notification.searchKey
import fenvor.financa.feature.categories.CategoriesScreen
import fenvor.financa.feature.categories.CategoryFormScreen
import fenvor.financa.feature.categories.CategoryFormUiState
import fenvor.financa.feature.categories.reduce
import fenvor.financa.feature.commitments.CommitmentsScreen
import fenvor.financa.feature.commitments.CommitmentsUiState
import fenvor.financa.feature.commitments.anticipate
import fenvor.financa.feature.home.HomeScreen
import fenvor.financa.feature.home.HomeUiState
import fenvor.financa.feature.reports.ReportsScreen
import fenvor.financa.feature.reports.ReportsUiState
import fenvor.financa.feature.settings.NotificationAppScreen
import fenvor.financa.feature.settings.NotificationSettingsScreen
import fenvor.financa.feature.settings.SettingsScreen
import fenvor.financa.feature.settings.StorageScreen
import fenvor.financa.feature.settings.StorageSummary
import fenvor.financa.feature.transactions.MoneySource
import fenvor.financa.feature.transactions.TransactionFilter
import fenvor.financa.feature.transactions.TransactionFormAction
import fenvor.financa.feature.transactions.TransactionFormScreen
import fenvor.financa.feature.transactions.TransactionFormUiState
import fenvor.financa.feature.transactions.TransactionsScreen
import fenvor.financa.feature.transactions.TransactionsUiState
import fenvor.financa.feature.transactions.reduce
import fenvor.financa.feature.transactions.toSave
import fenvor.financa.feature.wallet.AccountFormScreen
import fenvor.financa.feature.wallet.AccountFormUiState
import fenvor.financa.feature.wallet.CardFormAction
import fenvor.financa.feature.wallet.CardFormScreen
import fenvor.financa.feature.wallet.CardFormUiState
import fenvor.financa.feature.wallet.WalletScreen
import fenvor.financa.feature.wallet.WalletUiState
import fenvor.financa.feature.wallet.reduce
import fenvor.financa.notification.BankNotificationListener
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.animation.scaleIn
import androidx.navigation3.scene.Scene
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.Duration
import java.time.YearMonth

/**
 * App shell: one back stack (Navigation 3) and the bottom bar, which stays on every screen. The
 * main tabs scroll under it; the other screens end above it and the + button's overhang.
 *
 * Back stack shape: [Home] or [Home, <tab>] plus any detail screens. So back from a tab goes to
 * Início, and back from Início leaves the app.
 *
 * Data: the screens derive their state from [FinanceData], which [FinanceViewModel] reads from the
 * database and refreshes after every save. The screens wait for its first answer (a few ms), so an
 * edit form restored after the app was killed opens filled.
 */
@Composable
fun FenvorNavHost(darkTheme: Boolean, onToggleTheme: () -> Unit) {
    val vm: FinanceViewModel = viewModel(factory = FinanceViewModel.Factory)
    val notifications: NotificationSettingsViewModel = viewModel(factory = NotificationSettingsViewModel.Factory)
    val loaded by vm.data.collectAsStateWithLifecycle()
    val backStack = rememberNavBackStack(HomeKey)
    var hideValues by rememberSaveable { mutableStateOf(false) }
    // One "today" for every screen: refreshed when the app comes back and at midnight while it is open.
    var today by remember { mutableStateOf(LocalDate.now()) }
    LifecycleResumeEffect(Unit) {
        today = LocalDate.now()
        onPauseOrDispose {}
    }
    LaunchedEffect(today) {
        delay(Duration.between(LocalDateTime.now(), today.plusDays(1).atStartOfDay()).toMillis().coerceAtLeast(0) + 1_000)
        today = LocalDate.now()
    }
    val selectedTab = backStack.lastOrNull { TopLevelDestination.of(it) != null }
        ?.let(TopLevelDestination::of) ?: TopLevelDestination.HOME

    fun openTab(tab: TopLevelDestination) = backStack.resetTo(tab)
    fun pop() {
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }

    /**
     * Runs [save] and closes [key]'s screen, once: a second tap during the closing animation finds
     * another screen on top and does nothing.
     */
    fun saveAndClose(key: NavKey, save: () -> Unit) {
        if (backStack.lastOrNull() != key) return
        save()
        pop()
    }

    CompositionLocalProvider(LocalHideValues provides hideValues) {
        Box(Modifier.fillMaxSize()) {
            AppBackground(Modifier.fillMaxSize())
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0),
                bottomBar = {
                    val adding = backStack.lastOrNull() is AddKey
                    FenvorBottomBar(
                        selected = selectedTab.takeIf { !adding },
                        onSelect = ::openTab,
                        onAddClick = { if (adding) pop() else backStack.add(AddKey()) },
                        adding = adding,
                    )
                },
            ) { padding ->
                // Non-tab screens stop above the bar. The insets it covers (gesture area, and the
                // part of the keyboard behind it) are consumed, so the screens don't add them again.
                val detailBottom = PaddingValues(bottom = padding.calculateBottomPadding() + AddButtonOverhang)
                val detail = Modifier
                    .background(FenvorTheme.colors.bg)
                    .padding(detailBottom)
                    .consumeWindowInsets(detailBottom)
                val data = loaded ?: return@Scaffold
                NavDisplay(
                    backStack = backStack,
                    onBack = ::pop,
                    transitionSpec = { if (initialState.isTab() && targetState.isTab()) tabTransition() else forwardTransition() },
                    popTransitionSpec = { if (initialState.isTab() && targetState.isTab()) tabTransition() else popTransition() },
                    predictivePopTransitionSpec = { popTransition(predictive = true) },
                    entryProvider = entryProvider {
                        entry<HomeKey>(metadata = TabEntry) {
                            HomeScreen(
                                state = remember(data, today) { HomeUiState.from(data, today, LocalTime.now().hour) },
                                onToggleHideValues = { hideValues = !hideValues },
                                darkTheme = darkTheme,
                                onToggleTheme = onToggleTheme,
                                onOpenSettings = { backStack.add(SettingsKey) },
                                onOpenWallet = { openTab(TopLevelDestination.WALLET) },
                                onAddAccount = { backStack.add(AddKey(AddTab.ACCOUNT)) },
                                onAddCard = { backStack.add(AddKey(AddTab.CARD)) },
                                onCardClick = { backStack.add(CardFormKey(it)) },
                                onPayCard = { backStack.add(AddKey(payCardId = it)) },
                                onOpenCategories = { backStack.add(CategoriesKey) },
                                onOpenCommitments = { backStack.add(CommitmentsKey) },
                                onOpenReports = { openTab(TopLevelDestination.REPORTS) },
                                onSeeAllTransactions = { openTab(TopLevelDestination.TRANSACTIONS) },
                                onTransactionClick = { backStack.add(TransactionFormKey(it)) },
                                contentPadding = padding,
                            )
                        }
                        entry<TransactionsKey>(metadata = TabEntry) {
                            var month by rememberSaveable { mutableStateOf(YearMonth.from(today)) }
                            var filter by rememberSaveable { mutableStateOf(TransactionFilter.ALL) }
                            TransactionsScreen(
                                state = remember(data, month, filter, today) { TransactionsUiState.from(data, month, filter, today) },
                                onMonthChange = { month = it },
                                onFilterChange = { filter = it },
                                onTransactionClick = { backStack.add(TransactionFormKey(it)) },
                                onPlannedClick = { backStack.add(AddKey(fixedId = it.fixedId, fixedDay = it.date.toEpochDay())) },
                                onLinkPlanned = { transactionId, fixedId ->
                                    data.transactions.firstOrNull { it.id == transactionId }
                                        ?.let { vm.saveTransactions(listOf(it.copy(commitmentId = fixedId))) }
                                },
                                contentPadding = padding,
                            )
                        }
                        entry<WalletKey>(metadata = TabEntry) {
                            WalletScreen(
                                state = remember(data, today) { WalletUiState.from(data, today) },
                                onAccountClick = { backStack.add(AccountFormKey(it)) },
                                onCardClick = { backStack.add(CardFormKey(it)) },
                                onPayCard = { backStack.add(AddKey(payCardId = it)) },
                                onAddAccount = { backStack.add(AddKey(AddTab.ACCOUNT)) },
                                onAddCard = { backStack.add(AddKey(AddTab.CARD)) },
                                contentPadding = padding,
                            )
                        }
                        entry<ReportsKey>(metadata = TabEntry) {
                            var month by rememberSaveable { mutableStateOf(YearMonth.from(today)) }
                            ReportsScreen(
                                state = remember(data, month) { ReportsUiState.from(data, month) },
                                onMonthChange = { month = it },
                                contentPadding = padding,
                            )
                        }
                        // Form input lives in memory while the screen is open. The lists a form picks
                        // from (accounts, cards, categories) are always today's data, so an account
                        // created in another tab shows up right away.
                        entry<AddKey> { key ->
                            var tab by rememberSaveable { mutableStateOf(key.tab) }
                            // Tab that sent the user to create an account ("Cadastrar conta"): after
                            // saving, it is reopened with the new account picked.
                            var returnTab by rememberSaveable { mutableStateOf<AddTab?>(null) }
                            // One state per tab, so switching tabs keeps what was typed.
                            var transaction by remember {
                                val form = key.payCardId?.let { TransactionFormUiState.forInvoice(data, it, today) }
                                    ?: key.fixedId?.let { id ->
                                        val day = key.fixedDay?.let(LocalDate::ofEpochDay) ?: today
                                        TransactionFormUiState.forFixed(data, id, day, today)
                                    }
                                mutableStateOf(form ?: TransactionFormUiState.from(data, null, today))
                            }
                            var account by remember { mutableStateOf(AccountFormUiState()) }
                            var card by remember { mutableStateOf(CardFormUiState()) }
                            fun createAccountFrom(from: AddTab) {
                                returnTab = from
                                tab = AddTab.ACCOUNT
                            }
                            fun saveAccount() {
                                val back = returnTab ?: return saveAndClose(key) { vm.saveAccount(account.toAccount()) }
                                vm.saveAccount(account.toAccount()) { id ->
                                    when (back) {
                                        AddTab.CARD -> card = card.reduce(CardFormAction.SetPaymentAccount(id))
                                        AddTab.TRANSACTION -> transaction = transaction.reduce(TransactionFormAction.SelectSource(MoneySource.OfAccount(id)))
                                        AddTab.ACCOUNT -> Unit
                                    }
                                }
                                account = AccountFormUiState()
                                returnTab = null
                                tab = back
                            }
                            AddScreen(
                                tab,
                                onTabChange = {
                                    tab = it
                                    returnTab = null
                                },
                                onClose = ::pop,
                                modifier = detail,
                            ) { shown ->
                                when (shown) {
                                    AddTab.TRANSACTION -> {
                                        val state = transaction.copy(categories = data.categories, accounts = data.accounts, cards = data.cards)
                                        TransactionFormScreen(
                                            state = state,
                                            today = today,
                                            onAction = { transaction = state.reduce(it) },
                                            onAddAccount = { createAccountFrom(AddTab.TRANSACTION) },
                                            onAddCategory = { backStack.add(CategoryFormKey(type = it)) },
                                            onSave = { saveAndClose(key) { vm.save(state.toSave(System.currentTimeMillis())) } },
                                            onClose = ::pop,
                                            showTopBar = false,
                                        )
                                    }
                                    AddTab.ACCOUNT -> AccountFormScreen(
                                        account,
                                        { account = account.reduce(it) },
                                        onSave = ::saveAccount,
                                        onClose = ::pop,
                                        showTopBar = false,
                                    )
                                    AddTab.CARD -> {
                                        val state = card.copy(accounts = data.accounts)
                                        CardFormScreen(
                                            state,
                                            { card = state.reduce(it) },
                                            onAddAccount = { createAccountFrom(AddTab.CARD) },
                                            onSave = { saveAndClose(key) { vm.saveCard(state.toCard()) } },
                                            onClose = ::pop,
                                            showTopBar = false,
                                        )
                                    }
                                }
                            }
                        }
                        entry<TransactionFormKey> { key ->
                            var form by remember(key) { mutableStateOf(TransactionFormUiState.from(data, key.transactionId, today)) }
                            val state = form.copy(categories = data.categories, accounts = data.accounts, cards = data.cards)
                            TransactionFormScreen(
                                state = state,
                                today = today,
                                onAction = { form = state.reduce(it) },
                                onAddAccount = { backStack.add(AddKey(AddTab.ACCOUNT)) },
                                onAddCategory = { backStack.add(CategoryFormKey(type = it)) },
                                onSave = { saveAndClose(key) { vm.save(state.toSave(System.currentTimeMillis())) } },
                                onClose = ::pop,
                                modifier = detail,
                                onDelete = { saveAndClose(key) { vm.deleteTransaction(key.transactionId) } },
                            )
                        }
                        entry<AccountFormKey> { key ->
                            var state by remember(key) { mutableStateOf(AccountFormUiState.from(data, key.accountId)) }
                            val id = key.accountId
                            AccountFormScreen(
                                state,
                                onAction = { state = state.reduce(it) },
                                onSave = { saveAndClose(key) { vm.saveAccount(state.toAccount()) } },
                                onClose = ::pop,
                                modifier = detail,
                                onDelete = data.account(id)?.let { { saveAndClose(key) { vm.deleteAccount(it.id) } } },
                                linkedTransactions = data.transactions.count { it.accountId == id || it.destinationAccountId == id },
                            )
                        }
                        entry<CardFormKey> { key ->
                            var form by remember(key) { mutableStateOf(CardFormUiState.from(data, key.cardId)) }
                            val state = form.copy(accounts = data.accounts)
                            val id = key.cardId
                            CardFormScreen(
                                state,
                                onAction = { form = state.reduce(it) },
                                onAddAccount = { backStack.add(AddKey(AddTab.ACCOUNT)) },
                                onSave = { saveAndClose(key) { vm.saveCard(state.toCard()) } },
                                onClose = ::pop,
                                modifier = detail,
                                onDelete = data.card(id)?.let { { saveAndClose(key) { vm.deleteCard(it.id) } } },
                                linkedTransactions = data.transactions.count { it.cardId == id || it.destinationCardId == id },
                            )
                        }
                        entry<SettingsKey> {
                            val context = LocalContext.current
                            val version = remember(context) {
                                context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
                            }
                            val updater = (context.applicationContext as FenvorApp).updater
                            val update by updater.state.collectAsStateWithLifecycle()
                            SettingsScreen(
                                version,
                                update = update,
                                onUpdate = updater::advance,
                                onBack = ::pop,
                                onOpenCategories = { backStack.add(CategoriesKey) },
                                onOpenNotifications = { backStack.add(NotificationSettingsKey) },
                                onOpenStorage = { backStack.add(StorageKey) },
                                modifier = detail,
                            )
                        }
                        entry<StorageKey> {
                            val context = LocalContext.current
                            // Counted only while this screen is open: the ledger is already in memory; recounted after a delete.
                            val summary by produceState<StorageSummary?>(null, data) {
                                value = withContext(Dispatchers.IO) {
                                    StorageSummary(
                                        accounts = data.accounts.size,
                                        cards = data.cards.size,
                                        categories = data.categories.size,
                                        transactions = data.transactions.size,
                                        // The cache (where a downloaded update waits) isn't the user's data.
                                        bytes = context.dataDir.walkTopDown()
                                            .onEnter { it != context.cacheDir && it != context.codeCacheDir }
                                            .filter { it.isFile }.sumOf { it.length() },
                                    )
                                }
                            }
                            StorageScreen(
                                summary,
                                onBack = ::pop,
                                onDeleteAllData = vm::deleteAllFinanceData,
                                modifier = detail,
                            )
                        }
                        entry<NotificationSettingsKey> {
                            val context = LocalContext.current
                            var granted by remember { mutableStateOf(BankNotificationListener.isEnabled(context)) }
                            // Back from the phone's settings: show whether access was granted.
                            LifecycleResumeEffect(Unit) {
                                granted = BankNotificationListener.isEnabled(context)
                                onPauseOrDispose {}
                            }
                            val apps by notifications.apps.collectAsStateWithLifecycle()
                            val rules by notifications.rules.collectAsStateWithLifecycle()
                            NotificationSettingsScreen(
                                accessGranted = granted,
                                onGrantAccess = { context.openNotificationAccessSettings() },
                                apps = apps.orEmpty(),
                                accounts = data.activeAccounts,
                                cards = data.activeCards,
                                rules = rules.orEmpty(),
                                onAddApp = { picked ->
                                    // Start linked to the account and card of the same bank, if any.
                                    val bank = Institution.entries.firstOrNull { it != Institution.GENERIC && picked.label.searchKey().contains(it.label().searchKey()) }
                                    notifications.saveApp(
                                        NotificationAppEntity(
                                            packageName = picked.packageName,
                                            label = picked.label,
                                            accountId = data.activeAccounts.firstOrNull { it.institution == bank }?.id,
                                            cardId = data.activeCards.firstOrNull { it.issuer == bank }?.id,
                                        ),
                                    )
                                    backStack.add(NotificationAppKey(picked.packageName))
                                },
                                onAppClick = { backStack.add(NotificationAppKey(it)) },
                                onAddRule = notifications::addRule,
                                onDeleteRule = notifications::deleteRule,
                                onRestoreRules = notifications::restoreDefaultRules,
                                onBack = ::pop,
                                modifier = detail,
                            )
                        }
                        entry<NotificationAppKey> { key ->
                            val apps by notifications.apps.collectAsStateWithLifecycle()
                            val channels by notifications.channels.collectAsStateWithLifecycle()
                            val app = apps?.firstOrNull { it.packageName == key.packageName }
                            if (app != null) {
                                NotificationAppScreen(
                                    app = app,
                                    channels = channels.orEmpty().filter { it.packageName == key.packageName },
                                    accounts = data.activeAccounts,
                                    cards = data.activeCards,
                                    onChange = notifications::saveApp,
                                    onChannelToggle = { channel, on -> notifications.setChannelEnabled(key.packageName, channel, on) },
                                    onRemove = { saveAndClose(key) { notifications.removeApp(key.packageName) } },
                                    onBack = ::pop,
                                    modifier = detail,
                                )
                            }
                        }
                        entry<CommitmentsKey> {
                            CommitmentsScreen(
                                state = remember(data, today) { CommitmentsUiState.from(data, today) },
                                onBack = ::pop,
                                onAdd = { backStack.add(AddKey()) },
                                onAnticipate = { vm.saveTransactions(listOf(data.anticipate(it, today))) },
                                onDelete = vm::deleteCommitment,
                                modifier = detail,
                            )
                        }
                        entry<CategoriesKey> {
                            CategoriesScreen(
                                categories = data.categories,
                                onBack = ::pop,
                                onAdd = { backStack.add(CategoryFormKey(type = it)) },
                                onEdit = { backStack.add(CategoryFormKey(categoryId = it)) },
                                modifier = detail,
                            )
                        }
                        entry<CategoryFormKey> { key ->
                            var state by remember(key) { mutableStateOf(CategoryFormUiState.from(data, key.categoryId, key.type)) }
                            val id = key.categoryId
                            CategoryFormScreen(
                                state,
                                onAction = { state = state.reduce(it) },
                                onSave = { saveAndClose(key) { vm.saveCategory(state.toCategory()) } },
                                onClose = ::pop,
                                modifier = detail,
                                onDelete = data.category(id)?.let { { saveAndClose(key) { vm.deleteCategory(it.id) } } },
                                linkedTransactions = data.transactions.count { it.categoryId == id },
                            )
                        }
                    },
                )
            }
        }
    }
}

/**
 * Opens the phone's notification-access screen: straight on this app where Android allows it
 * (Android 11+), otherwise on the list of apps.
 */
private fun Context.openNotificationAccessSettings() {
    val direct = Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
        .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, BankNotificationListener.component(this).flattenToString())
    val list = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) direct else list
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        startActivity(list)
    }
}

/** Replaces the stack with the tab's root in one snapshot, so NavDisplay never sees it empty. */
private fun NavBackStack<NavKey>.resetTo(tab: TopLevelDestination) {
    Snapshot.withMutableSnapshot {
        clear()
        add(HomeKey)
        if (tab != TopLevelDestination.HOME) add(tab.key)
    }
}

/** Marks the four tab screens, so switching between them gets [tabTransition]. */
private val TabEntry = mapOf("fenvor.tab" to true)

private fun Scene<*>.isTab() = metadata["fenvor.tab"] == true

/** Between tabs, a fade-through: the old one fades out quickly, then the new one fades and scales in. */
private fun tabTransition(): ContentTransform =
    (fadeIn(tween(220, delayMillis = 90)) + scaleIn(tween(220, delayMillis = 90), initialScale = 0.97f)) togetherWith
        fadeOut(tween(90))

/** New screens fade in while rising slightly (web: `rise`). */
private fun forwardTransition(): ContentTransform =
    (fadeIn(tween(240)) + slideInVertically(tween(300)) { it / 24 }) togetherWith fadeOut(tween(120))

private fun popTransition(predictive: Boolean = false): ContentTransform =
    fadeIn(tween(220)) togetherWith if (predictive) {
        fadeOut(tween(220)) + scaleOut(tween(220), targetScale = 0.94f)
    } else {
        fadeOut(tween(160)) + slideOutVertically(tween(220)) { it / 24 }
    }
