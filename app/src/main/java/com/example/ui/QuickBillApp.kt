package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.deleteAccountWithReauth
import com.example.auth.signOutUser
import com.example.billing.PlayBillingManager
import com.example.data.BusinessProfile
import com.example.data.ClientLead
import com.example.data.DocStatus
import com.example.data.DocType
import com.example.data.InvoiceDoc
import com.example.data.JobExpense
import com.example.data.LeadStage
import com.example.data.LineItem
import com.example.data.MileageTrip
import com.example.data.ServiceTemplate
import com.example.data.UiState
import com.example.ui.components.DeleteAccountDialog
import com.example.ui.components.DocumentDetailSheet
import com.example.ui.components.DocumentEditorSheet
import com.example.ui.components.ExpenseEditorSheet
import com.example.ui.components.LeadEditorSheet
import com.example.ui.components.LeadScriptsSheet
import com.example.ui.components.LegalDocType
import com.example.ui.components.LegalInfoSheet
import com.example.ui.components.MileageEditorSheet
import com.example.ui.components.ProUpgradeSheet
import com.example.ui.components.ProfileSettingsSheet
import com.example.ui.components.TemplateEditorSheet
import com.example.ui.screens.CostsViewMode
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DocumentsScreen
import com.example.ui.screens.ExpensesScreen
import com.example.ui.screens.LeadsScreen
import com.example.ui.screens.ToolboxScreen
import com.example.ui.theme.EmeraldHeroEnd
import com.example.ui.theme.EmeraldHeroStart
import com.example.util.LocalDataCleaner
import com.example.util.PdfInvoiceGenerator
import com.example.util.TaxCsvExporter
import com.example.viewmodel.QuickBillViewModel
import java.util.Calendar

private enum class QuickBillTab(
    val label: String,
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DASHBOARD("Home", "QuickBill", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    DOCUMENTS("Bids", "Quotes & Invoices", Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong),
    LEADS("Leads", "Client Pipeline", Icons.Filled.People, Icons.Outlined.People),
    EXPENSES("Costs", "Expenses & Tax", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    TOOLBOX("Tools", "Profit & Packs", Icons.Filled.Build, Icons.Outlined.Build)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickBillApp(
    viewModel: QuickBillViewModel,
    userDisplayName: String,
    userEmail: String
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val billingManager = remember(context) {
        PlayBillingManager(context) { isSubscribed ->
            if (isSubscribed) viewModel.showMessage("QuickBill Pro subscription active via Google Play")
        }
    }
    DisposableEffect(billingManager) {
        billingManager.startConnection()
        onDispose { billingManager.endConnection() }
    }
    val billingState by billingManager.state.collectAsStateWithLifecycle()

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val documentsState by viewModel.documentsState.collectAsStateWithLifecycle()
    val leadsState by viewModel.leadsState.collectAsStateWithLifecycle()
    val templatesState by viewModel.templatesState.collectAsStateWithLifecycle()
    val expensesState by viewModel.expensesState.collectAsStateWithLifecycle()
    val mileageState by viewModel.mileageState.collectAsStateWithLifecycle()
    val metrics by viewModel.metrics.collectAsStateWithLifecycle()
    val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    val rawProfile = (profileState as? UiState.Success)?.data
        ?: BusinessProfile(
            ownerName = userDisplayName,
            email = userEmail
        )
    val profile = if (billingState.isProSubscribed) rawProfile.copy(proPreviewEnabled = true) else rawProfile
    val allDocs = (documentsState as? UiState.Success)?.data.orEmpty()
    val allExpenses = (expensesState as? UiState.Success)?.data.orEmpty()
    val allTrips = (mileageState as? UiState.Success)?.data.orEmpty()
    val activeLeadsCount = (leadsState as? UiState.Success)?.data
        ?.count { it.parsedStage != LeadStage.LOST && it.parsedStage != LeadStage.WON } ?: 0
    val recentJobRefs = remember(allDocs) {
        allDocs.map { it.docNumber }.filter { it.isNotBlank() }.distinct().take(6)
    }

    var currentTab by remember { mutableStateOf(QuickBillTab.DASHBOARD) }
    var costsMode by remember { mutableStateOf(CostsViewMode.RECEIPTS) }
    var editingDoc by remember { mutableStateOf<InvoiceDoc?>(null) }
    var viewingDocId by remember { mutableStateOf<String?>(null) }
    var editingLead by remember { mutableStateOf<ClientLead?>(null) }
    var editingExpense by remember { mutableStateOf<JobExpense?>(null) }
    var editingTrip by remember { mutableStateOf<MileageTrip?>(null) }
    var scriptsLead by remember { mutableStateOf<ClientLead?>(null) }
    var showTemplateEditor by remember { mutableStateOf(false) }
    var showProfileEditor by remember { mutableStateOf(false) }
    var showProSheet by remember { mutableStateOf(false) }
    var activeLegalDoc by remember { mutableStateOf<LegalDocType?>(null) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var isDeletingAccount by remember { mutableStateOf(false) }
    var deleteAccountError by remember { mutableStateOf<String?>(null) }

    val viewingDoc = allDocs.firstOrNull { it.id == viewingDocId }

    fun openManageSubscriptions() {
        LocalDataCleaner.openPlaySubscriptions(context)
            .onFailure { viewModel.showMessage("Open Google Play Store → Payments & subscriptions to manage your plan.") }
    }

    fun shareTaxCsv(yearFilter: Int?) {
        TaxCsvExporter.exportAndShareCsv(context, profile, allDocs, allExpenses, allTrips, yearFilter)
            .onSuccess { viewModel.showMessage(it) }
            .onFailure { viewModel.showMessage("Couldn't export CSV: ${it.localizedMessage}") }
    }

    LaunchedEffect(feedback) {
        val msg = feedback ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeFeedback()
    }

    if (currentTab != QuickBillTab.DASHBOARD) {
        BackHandler { currentTab = QuickBillTab.DASHBOARD }
    }

    fun startNewDocument(prefill: InvoiceDoc? = null) {
        if (!viewModel.canCreateMoreActiveDocs(billingState.isProSubscribed)) {
            showProSheet = true
            viewModel.showMessage("Free plan limit reached (3 active docs). Upgrade to QuickBill Pro to continue.")
            return
        }
        editingDoc = prefill ?: InvoiceDoc(
            docNumber = viewModel.nextDocNumber(),
            docType = DocType.QUOTE.name,
            status = DocStatus.DRAFT.name,
            taxPercent = profile.defaultTaxPercent,
            dueDays = 7L,
            notes = if (profile.paymentHandle.isNotBlank()) "Pay via ${profile.paymentHandle}" else "Thank you for your business!"
        )
    }

    fun startFromTemplate(tpl: ServiceTemplate, defaultDepositPercent: Double = 30.0) {
        startNewDocument(
            InvoiceDoc(
                docNumber = viewModel.nextDocNumber(),
                docType = DocType.QUOTE.name,
                status = DocStatus.DRAFT.name,
                serviceTitle = tpl.title,
                lineItems = listOf(
                    LineItem(
                        description = tpl.description.ifBlank { tpl.title },
                        quantity = 1.0,
                        unitPrice = tpl.basePrice
                    )
                ),
                subtotal = tpl.basePrice,
                taxPercent = profile.defaultTaxPercent,
                estimatedCost = tpl.materialCost,
                depositPercent = defaultDepositPercent,
                dueDays = 7L,
                notes = if (profile.paymentHandle.isNotBlank()) "Pay via ${profile.paymentHandle}. Materials deposit holds your schedule date." else "Materials deposit holds your schedule date. Thank you!"
            )
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (currentTab == QuickBillTab.DASHBOARD) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Brush.linearGradient(listOf(EmeraldHeroStart, EmeraldHeroEnd))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Bolt,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                            Text(
                                text = currentTab.title,
                                style = MaterialTheme.typography.headlineMedium
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { showProSheet = true },
                            modifier = Modifier.testTag("topbar_pro_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WorkspacePremium,
                                contentDescription = "QuickBill Pro Plan",
                                tint = if (profile.proPreviewEnabled) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = { showProfileEditor = true },
                            modifier = Modifier.testTag("topbar_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = "Business Profile Settings"
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    Column {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp
                        ) {
                            QuickBillTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label, maxLines = 1) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    ),
                                    modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            },
            floatingActionButton = {
                when (currentTab) {
                    QuickBillTab.DASHBOARD, QuickBillTab.DOCUMENTS -> {
                        ExtendedFloatingActionButton(
                            onClick = { startNewDocument() },
                            icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                            text = { Text("New Bid") },
                            shape = RoundedCornerShape(18.dp),
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_new_document")
                        )
                    }
                    QuickBillTab.LEADS -> {
                        ExtendedFloatingActionButton(
                            onClick = { editingLead = ClientLead() },
                            icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                            text = { Text("Add Lead") },
                            shape = RoundedCornerShape(18.dp),
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_new_lead")
                        )
                    }
                    QuickBillTab.EXPENSES -> {
                        val isReceipts = costsMode == CostsViewMode.RECEIPTS
                        ExtendedFloatingActionButton(
                            onClick = {
                                if (isReceipts) editingExpense = JobExpense() else editingTrip = MileageTrip()
                            },
                            icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                            text = { Text(if (isReceipts) "Log Receipt" else "Log Trip") },
                            shape = RoundedCornerShape(18.dp),
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag(if (isReceipts) "fab_new_expense" else "fab_new_trip")
                        )
                    }
                    QuickBillTab.TOOLBOX -> Unit
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        QuickBillTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = Modifier.widthIn(max = 780.dp)
                    AnimatedContent(
                        targetState = currentTab,
                        transitionSpec = {
                            (fadeIn(tween(180)) + slideInVertically(tween(200)) { it / 28 }) togetherWith fadeOut(tween(120))
                        },
                        label = "tab_content"
                    ) { tab ->
                        when (tab) {
                            QuickBillTab.DASHBOARD -> DashboardScreen(
                                profile = profile,
                                metrics = metrics,
                                documentsState = documentsState,
                                activeLeadsCount = activeLeadsCount,
                                onNewQuote = { startNewDocument() },
                                onOpenCalculator = { currentTab = QuickBillTab.TOOLBOX },
                                onNewLead = { editingLead = ClientLead() },
                                onOpenCosts = { currentTab = QuickBillTab.EXPENSES },
                                onOpenPro = { showProSheet = true },
                                onOpenDocument = { viewingDocId = it.id },
                                onSeeAllDocuments = { currentTab = QuickBillTab.DOCUMENTS },
                                modifier = contentModifier
                            )
                            QuickBillTab.DOCUMENTS -> DocumentsScreen(
                                documentsState = documentsState,
                                onOpenDocument = { viewingDocId = it.id },
                                onCreateNew = { startNewDocument() },
                                modifier = contentModifier
                            )
                            QuickBillTab.LEADS -> LeadsScreen(
                                leadsState = leadsState,
                                onAddLead = { editingLead = ClientLead() },
                                onEditLead = { editingLead = it },
                                onOpenScripts = { scriptsLead = it },
                                onConvertToQuote = { lead ->
                                    startNewDocument(
                                        InvoiceDoc(
                                            docNumber = viewModel.nextDocNumber(),
                                            docType = DocType.QUOTE.name,
                                            status = DocStatus.DRAFT.name,
                                            clientName = lead.clientName,
                                            clientPhone = lead.contactInfo,
                                            serviceTitle = lead.jobSummary.take(100),
                                            lineItems = listOf(
                                                LineItem(
                                                    description = lead.jobSummary.take(100),
                                                    quantity = 1.0,
                                                    unitPrice = lead.estimatedValue
                                                )
                                            ),
                                            subtotal = lead.estimatedValue,
                                            taxPercent = profile.defaultTaxPercent,
                                            dueDays = 7L,
                                            notes = lead.followUpNote
                                        )
                                    )
                                },
                                onAdvanceStage = { id, stage -> viewModel.advanceLeadStage(id, stage) },
                                onDeleteLead = { id -> viewModel.deleteLead(id) },
                                modifier = contentModifier
                            )
                            QuickBillTab.EXPENSES -> ExpensesScreen(
                                mode = costsMode,
                                onModeChange = { costsMode = it },
                                metrics = metrics,
                                expensesState = expensesState,
                                mileageState = mileageState,
                                onAddExpense = { editingExpense = JobExpense() },
                                onEditExpense = { editingExpense = it },
                                onDeleteExpense = { viewModel.deleteExpense(it) },
                                onAddTrip = { editingTrip = MileageTrip() },
                                onEditTrip = { editingTrip = it },
                                onDeleteTrip = { viewModel.deleteMileageTrip(it) },
                                onExportCsv = { shareTaxCsv(it) },
                                modifier = contentModifier
                            )
                            QuickBillTab.TOOLBOX -> ToolboxScreen(
                                profile = profile,
                                templatesState = templatesState,
                                userEmail = userEmail,
                                onCreateQuoteFromCalculator = { tpl, depositPct -> startFromTemplate(tpl, depositPct) },
                                onUseTemplate = { startFromTemplate(it, 30.0) },
                                onAddCustomTemplate = { showTemplateEditor = true },
                                onDeleteCustomTemplate = { viewModel.deleteTemplate(it) },
                                onOpenProfileSettings = { showProfileEditor = true },
                                onExportTaxCsv = { shareTaxCsv(Calendar.getInstance().get(Calendar.YEAR)) },
                                onOpenPro = { showProSheet = true },
                                onManageSubscription = { openManageSubscriptions() },
                                onOpenPrivacyPolicy = { activeLegalDoc = LegalDocType.PRIVACY_POLICY },
                                onOpenTerms = { activeLegalDoc = LegalDocType.TERMS_OF_SERVICE },
                                onSignOut = { signOutUser(credentialManager, scope) },
                                onDeleteAccount = {
                                    deleteAccountError = null
                                    showDeleteAccountDialog = true
                                },
                                modifier = contentModifier
                            )
                        }
                    }
                }
            }
        }
    }

    // ---- Modal Sheets ----
    editingDoc?.let { doc ->
        DocumentEditorSheet(
            initialDoc = doc,
            isSaving = isSaving,
            onDismiss = { editingDoc = null },
            onSave = { updated ->
                viewModel.saveDocument(updated) { savedId ->
                    editingDoc = null
                    viewingDocId = savedId
                }
            }
        )
    }

    viewingDoc?.let { doc ->
        DocumentDetailSheet(
            doc = doc,
            profile = profile,
            onFeedback = { viewModel.showMessage(it) },
            onDismiss = { viewingDocId = null },
            onSharePdf = {
                PdfInvoiceGenerator.generateAndSharePdf(context, doc, profile)
                    .onFailure { viewModel.showMessage("Couldn't share PDF: ${it.localizedMessage}") }
            },
            onShareText = { PdfInvoiceGenerator.shareTextSummary(context, doc, profile) },
            onEdit = {
                viewingDocId = null
                editingDoc = doc
            },
            onConvertToInvoice = {
                viewModel.updateDocumentStatus(doc.id, DocStatus.SENT, DocType.INVOICE)
            },
            onMarkPaid = {
                viewModel.updateDocumentStatus(doc.id, DocStatus.PAID)
            },
            onDuplicate = {
                viewingDocId = null
                startNewDocument(
                    doc.copy(
                        id = "",
                        docNumber = viewModel.nextDocNumber(),
                        docType = DocType.QUOTE.name,
                        status = DocStatus.DRAFT.name,
                        createdAt = null,
                        updatedAt = null
                    )
                )
            },
            onDelete = {
                viewModel.deleteDocument(doc.id) {
                    viewingDocId = null
                }
            }
        )
    }

    editingLead?.let { lead ->
        LeadEditorSheet(
            initialLead = lead,
            isSaving = isSaving,
            onDismiss = { editingLead = null },
            onSave = { updated ->
                viewModel.saveLead(updated) { editingLead = null }
            }
        )
    }

    scriptsLead?.let { lead ->
        LeadScriptsSheet(
            lead = lead,
            scripts = PdfInvoiceGenerator.leadScripts(lead, profile),
            onDismiss = { scriptsLead = null },
            onSendScript = { body ->
                PdfInvoiceGenerator.shareLeadFollowUp(context, lead, profile, body)
                scriptsLead = null
            }
        )
    }

    if (showTemplateEditor) {
        TemplateEditorSheet(
            isSaving = isSaving,
            onDismiss = { showTemplateEditor = false },
            onSave = { tpl ->
                viewModel.saveTemplate(tpl) { showTemplateEditor = false }
            }
        )
    }

    editingExpense?.let { exp ->
        ExpenseEditorSheet(
            initialExpense = exp,
            recentJobRefs = recentJobRefs,
            isSaving = isSaving,
            onDismiss = { editingExpense = null },
            onSave = { updated ->
                viewModel.saveExpense(updated) { editingExpense = null }
            }
        )
    }

    editingTrip?.let { trip ->
        MileageEditorSheet(
            initialTrip = trip,
            recentJobRefs = recentJobRefs,
            isSaving = isSaving,
            onDismiss = { editingTrip = null },
            onSave = { updated ->
                viewModel.saveMileageTrip(updated) { editingTrip = null }
            }
        )
    }

    if (showProfileEditor) {
        ProfileSettingsSheet(
            profile = profile,
            isSaving = isSaving,
            onLogoMessage = { viewModel.showMessage(it) },
            onDismiss = { showProfileEditor = false },
            onSave = { updated ->
                viewModel.saveProfile(updated) { showProfileEditor = false }
            }
        )
    }

    if (showProSheet) {
        ProUpgradeSheet(
            proPreviewEnabled = rawProfile.proPreviewEnabled,
            billingState = billingState,
            activeDocsCount = metrics.activeDocsCount,
            onDismiss = { showProSheet = false },
            onSubscribe = { annual ->
                if (activity != null) {
                    billingManager.launchPurchase(activity, annual)
                } else {
                    viewModel.showMessage("Unable to open Google Play checkout right now")
                }
            },
            onRestorePurchases = { billingManager.restorePurchases(silent = false) },
            onToggleProPreview = { viewModel.setProPreviewEnabled(it) },
            onManageSubscription = { openManageSubscriptions() },
            onOpenLegal = { docType ->
                showProSheet = false
                activeLegalDoc = docType
            }
        )
    }

    activeLegalDoc?.let { docType ->
        LegalInfoSheet(
            docType = docType,
            onDismiss = { activeLegalDoc = null },
            onExternalUrlError = { viewModel.showMessage(it) }
        )
    }

    if (showDeleteAccountDialog) {
        DeleteAccountDialog(
            userEmail = userEmail,
            isDeleting = isDeletingAccount,
            errorMessage = deleteAccountError,
            onManageSubscription = { openManageSubscriptions() },
            onDismiss = {
                if (!isDeletingAccount) {
                    showDeleteAccountDialog = false
                    deleteAccountError = null
                }
            },
            onConfirmDelete = {
                deleteAccountError = null
                isDeletingAccount = true
                deleteAccountWithReauth(
                    context = context,
                    credentialManager = credentialManager,
                    scope = scope,
                    purgeData = {
                        val cloudResult = viewModel.purgeUserCloudData()
                        if (cloudResult.isFailure) {
                            Result.failure(cloudResult.exceptionOrNull() ?: IllegalStateException("Cloud data deletion failed."))
                        } else {
                            LocalDataCleaner.clearAllLocalUserData(context)
                            Result.success(Unit)
                        }
                    },
                    onSuccess = {
                        isDeletingAccount = false
                        showDeleteAccountDialog = false
                    },
                    onCancelled = {
                        isDeletingAccount = false
                        viewModel.showMessage("Account deletion cancelled — your data is safe.")
                    },
                    onError = { msg ->
                        isDeletingAccount = false
                        deleteAccountError = msg
                    }
                )
            }
        )
    }
}
