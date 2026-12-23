package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BusinessProfile
import com.example.data.ClientLead
import com.example.data.DocStatus
import com.example.data.DocType
import com.example.data.InvoiceDoc
import com.example.data.JobExpense
import com.example.data.LeadStage
import com.example.data.MileageTrip
import com.example.data.QuickBillRepository
import com.example.data.ServiceTemplate
import com.example.data.StarterCatalog
import com.example.data.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardMetrics(
    val collectedTotal: Double = 0.0,
    val pendingTotal: Double = 0.0,
    val totalExpenses: Double = 0.0,
    val deductibleExpenses: Double = 0.0,
    val totalMiles: Double = 0.0,
    val mileageDeduction: Double = 0.0,
    val estimatedProfit: Double = 0.0,
    val avgMarginPercent: Double = 0.0,
    val activeDocsCount: Int = 0,
    val paidCount: Int = 0,
    val openQuotesCount: Int = 0,
    val activeLeadsCount: Int = 0,
    val pipelineValue: Double = 0.0
)

class QuickBillViewModel(
    private val repository: QuickBillRepository,
    private val currentUserId: String
) : ViewModel() {

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val profileState: StateFlow<UiState<BusinessProfile?>> =
        repository.observeProfile(currentUserId).toUiState("profile")

    val documentsState: StateFlow<UiState<List<InvoiceDoc>>> =
        repository.observeDocuments(currentUserId).toUiState("documents")

    val leadsState: StateFlow<UiState<List<ClientLead>>> =
        repository.observeLeads(currentUserId).toUiState("leads")

    val templatesState: StateFlow<UiState<List<ServiceTemplate>>> =
        repository.observeTemplates(currentUserId).toUiState("templates")

    val expensesState: StateFlow<UiState<List<JobExpense>>> =
        repository.observeExpenses(currentUserId).toUiState("expenses")

    val mileageState: StateFlow<UiState<List<MileageTrip>>> =
        repository.observeMileage(currentUserId).toUiState("mileage")

    val metrics: StateFlow<DashboardMetrics> = combine(documentsState, expensesState, mileageState) { docState, expState, mileState ->
        val docs = (docState as? UiState.Success)?.data.orEmpty()
        val expenses = (expState as? UiState.Success)?.data.orEmpty()
        val trips = (mileState as? UiState.Success)?.data.orEmpty()
        val paid = docs.filter { it.parsedStatus == DocStatus.PAID }
        val pending = docs.filter {
            it.parsedType == DocType.INVOICE && it.parsedStatus != DocStatus.PAID
        }
        val openQuotes = docs.filter {
            it.parsedType == DocType.QUOTE && it.parsedStatus != DocStatus.PAID
        }
        val activeCount = docs.count { it.parsedStatus != DocStatus.PAID }
        val totalExpenses = expenses.sumOf { it.amount }
        val totalMiles = trips.sumOf { it.miles }
        val mileageDeduction = trips.sumOf { it.deductionAmount }
        val deductibleTotal = expenses.filter { it.deductible }.sumOf { it.amount } + mileageDeduction
        val collected = paid.sumOf { it.total }
        val realProfit = if (expenses.isNotEmpty()) {
            (collected - totalExpenses).coerceAtLeast(0.0)
        } else {
            paid.sumOf { it.netProfit }
        }
        val marginSource = if (paid.isNotEmpty()) paid else docs
        val avgMargin = if (marginSource.isNotEmpty()) {
            marginSource.map { it.marginPercent }.average()
        } else 0.0
        DashboardMetrics(
            collectedTotal = collected,
            pendingTotal = pending.sumOf { it.total },
            totalExpenses = totalExpenses,
            deductibleExpenses = deductibleTotal,
            totalMiles = totalMiles,
            mileageDeduction = mileageDeduction,
            estimatedProfit = realProfit,
            avgMarginPercent = avgMargin,
            activeDocsCount = activeCount,
            paidCount = paid.size,
            openQuotesCount = openQuotes.size
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = DashboardMetrics()
    )

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    fun consumeFeedback() {
        _feedbackMessage.value = null
    }

    fun showMessage(msg: String) {
        _feedbackMessage.value = msg
    }

    fun currentProfile(): BusinessProfile {
        val existing = (profileState.value as? UiState.Success)?.data
        return existing ?: BusinessProfile(userId = currentUserId)
    }

    fun hasProfileDoc(): Boolean =
        (profileState.value as? UiState.Success)?.data != null

    fun isProUnlocked(liveSubscribed: Boolean = false): Boolean =
        liveSubscribed || currentProfile().proPreviewEnabled

    fun canCreateMoreActiveDocs(liveSubscribed: Boolean = false): Boolean {
        if (isProUnlocked(liveSubscribed)) return true
        val activeCount = metrics.value.activeDocsCount
        return activeCount < StarterCatalog.FREE_TIER_ACTIVE_LIMIT
    }

    fun nextDocNumber(): String {
        val docs = (documentsState.value as? UiState.Success)?.data.orEmpty()
        val maxNum = docs.mapNotNull { doc ->
            Regex("(\\d+)$").find(doc.docNumber)?.groupValues?.getOrNull(1)?.toIntOrNull()
        }.maxOrNull() ?: 1000
        return "QB-${maxNum + 1}"
    }

    fun saveProfile(profile: BusinessProfile, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveProfile(profile, existsAlready = hasProfileDoc())
            _isSaving.value = false
            result.onSuccess {
                _feedbackMessage.value = "Business profile saved"
                onSuccess()
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Couldn't save profile"
            }
        }
    }

    fun setProPreviewEnabled(enabled: Boolean) {
        val base = currentProfile()
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveProfile(
                base.copy(proPreviewEnabled = enabled),
                existsAlready = hasProfileDoc()
            )
            _isSaving.value = false
            result.onSuccess {
                _feedbackMessage.value = if (enabled) {
                    "Pro Preview unlocked for testing"
                } else {
                    "Switched back to Free Tier view"
                }
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Couldn't update tier preview"
            }
        }
    }

    fun saveDocument(doc: InvoiceDoc, onSuccess: (String) -> Unit = {}) {
        if (doc.clientName.isBlank()) {
            _feedbackMessage.value = "Please enter a client name"
            return
        }
        if (doc.serviceTitle.isBlank()) {
            _feedbackMessage.value = "Please enter a service title"
            return
        }
        if (doc.lineItems.isEmpty()) {
            _feedbackMessage.value = "Add at least one line item"
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveDocument(doc)
            _isSaving.value = false
            result.onSuccess { id ->
                _feedbackMessage.value = if (doc.id.isBlank()) {
                    "${doc.parsedType.label} #${doc.docNumber} created"
                } else {
                    "${doc.parsedType.label} updated"
                }
                onSuccess(id)
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Couldn't save document"
            }
        }
    }

    fun updateDocumentStatus(docId: String, status: DocStatus, newType: DocType? = null) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.updateDocumentStatus(docId, status, newType)
            _isSaving.value = false
            result.onSuccess {
                _feedbackMessage.value = when {
                    newType == DocType.INVOICE -> "Converted to Invoice (${status.label})"
                    status == DocStatus.PAID -> "Marked Paid — receipt locked"
                    else -> "Status updated to ${status.label}"
                }
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Couldn't update status"
            }
        }
    }

    fun deleteDocument(docId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.deleteDocument(docId)
            _isSaving.value = false
            result.onSuccess {
                _feedbackMessage.value = "Document deleted"
                onSuccess()
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Couldn't delete document"
            }
        }
    }

    fun saveLead(lead: ClientLead, onSuccess: () -> Unit = {}) {
        if (lead.clientName.isBlank() || lead.jobSummary.isBlank()) {
            _feedbackMessage.value = "Client name and job scope are required"
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveLead(lead)
            _isSaving.value = false
            result.onSuccess {
                _feedbackMessage.value = if (lead.id.isBlank()) "Lead added to pipeline" else "Lead updated"
                onSuccess()
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Couldn't save lead"
            }
        }
    }

    fun advanceLeadStage(leadId: String, stage: LeadStage) {
        viewModelScope.launch {
            val result = repository.advanceLeadStage(leadId, stage)
            result.onSuccess {
                _feedbackMessage.value = "Lead moved to ${stage.label}"
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Couldn't move lead"
            }
        }
    }

    fun deleteLead(leadId: String) {
        viewModelScope.launch {
            val result = repository.deleteLead(leadId)
            result.onSuccess {
                _feedbackMessage.value = "Lead removed"
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Couldn't remove lead"
            }
        }
    }

    fun saveTemplate(template: ServiceTemplate, onSuccess: () -> Unit = {}) {
        if (template.title.isBlank()) {
            _feedbackMessage.value = "Template name is required"
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveTemplate(template)
            _isSaving.value = false
            result.onSuccess {
                _feedbackMessage.value = "Saved to your service templates"
                onSuccess()
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Couldn't save template"
            }
        }
    }

    fun deleteTemplate(templateId: String) {
        viewModelScope.launch {
            val result = repository.deleteTemplate(templateId)
            result.onSuccess {
                _feedbackMessage.value = "Template deleted"
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Couldn't delete template"
            }
        }
    }

    fun saveExpense(expense: JobExpense, onSuccess: () -> Unit = {}) {
        if (expense.title.isBlank()) {
            _feedbackMessage.value = "Enter an item or receipt description"
            return
        }
        if (expense.amount <= 0.0) {
            _feedbackMessage.value = "Amount must be greater than $0"
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveExpense(expense)
            _isSaving.value = false
            result.onSuccess {
                _feedbackMessage.value = if (expense.id.isBlank()) "Expense logged" else "Expense updated"
                onSuccess()
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Couldn't save expense"
            }
        }
    }

    fun deleteExpense(expenseId: String) {
        viewModelScope.launch {
            val result = repository.deleteExpense(expenseId)
            result.onSuccess {
                _feedbackMessage.value = "Expense deleted"
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Couldn't delete expense"
            }
        }
    }

    fun saveMileageTrip(trip: MileageTrip, onSuccess: () -> Unit = {}) {
        if (trip.description.isBlank()) {
            _feedbackMessage.value = "Enter a route or trip purpose"
            return
        }
        if (trip.miles <= 0.0) {
            _feedbackMessage.value = "Miles must be greater than 0"
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveMileageTrip(trip)
            _isSaving.value = false
            result.onSuccess {
                _feedbackMessage.value = if (trip.id.isBlank()) "Mileage trip logged" else "Mileage trip updated"
                onSuccess()
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Couldn't save mileage trip"
            }
        }
    }

    fun deleteMileageTrip(tripId: String) {
        viewModelScope.launch {
            val result = repository.deleteMileageTrip(tripId)
            result.onSuccess {
                _feedbackMessage.value = "Mileage trip deleted"
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Couldn't delete mileage trip"
            }
        }
    }

    suspend fun purgeUserCloudData(): Result<Int> = repository.deleteAllUserData()

    private companion object {
        const val TAG = "QuickBillVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
