package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class QuickBillRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) { "User must be signed in with Google before accessing Firestore." }
        return uid
    }

    private fun profileDocRef(uid: String) =
        db.collection("users").document(uid).collection("profile").document("settings")

    private fun documentsCol(uid: String) =
        db.collection("users").document(uid).collection("documents")

    private fun leadsCol(uid: String) =
        db.collection("users").document(uid).collection("leads")

    private fun templatesCol(uid: String) =
        db.collection("users").document(uid).collection("templates")

    private fun expensesCol(uid: String) =
        db.collection("users").document(uid).collection("expenses")

    private fun mileageCol(uid: String) =
        db.collection("users").document(uid).collection("mileage")

    private fun <T> Flow<T>.logAndRethrow(uid: String, operation: OperationType, path: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, operation, path)
            }
            throw error
        }

    // ---- Profile ----
    fun observeProfile(userId: String): Flow<BusinessProfile?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/profile/settings"
        emitAll(
            profileDocRef(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        BusinessProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .logAndRethrow(userId, OperationType.GET, path)
        )
    }

    suspend fun saveProfile(profile: BusinessProfile, existsAlready: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/profile/settings"
        return try {
            val uid = requireUserId()
            val ref = profileDocRef(uid)
            docPath = ref.path
            val safeName = profile.businessName.trim().ifBlank { "My Service Studio" }.take(80)
            val safeOwner = profile.ownerName.trim().take(80)
            val safeSpecialty = profile.specialty.trim().take(60)
            val safeHandle = profile.paymentHandle.trim().take(120)
            val safePhone = profile.phone.trim().take(40)
            val safeEmail = profile.email.trim().take(120)
            val safeTax = profile.defaultTaxPercent.coerceIn(0.0, 35.0)
            val safeRate = profile.defaultHourlyRate.coerceIn(0.0, 2000.0)

            if (existsAlready) {
                val updates = mapOf<String, Any>(
                    "businessName" to safeName,
                    "ownerName" to safeOwner,
                    "specialty" to safeSpecialty,
                    "paymentHandle" to safeHandle,
                    "defaultTaxPercent" to safeTax,
                    "defaultHourlyRate" to safeRate,
                    "phone" to safePhone,
                    "email" to safeEmail,
                    "proPreviewEnabled" to profile.proPreviewEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.update(updates).await()
            } else {
                val payload = mapOf<String, Any>(
                    "userId" to uid,
                    "businessName" to safeName,
                    "ownerName" to safeOwner,
                    "specialty" to safeSpecialty,
                    "paymentHandle" to safeHandle,
                    "defaultTaxPercent" to safeTax,
                    "defaultHourlyRate" to safeRate,
                    "phone" to safePhone,
                    "email" to safeEmail,
                    "proPreviewEnabled" to profile.proPreviewEnabled,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // ---- Quotes & Invoices ----
    fun observeDocuments(userId: String): Flow<List<InvoiceDoc>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/documents"
        emitAll(
            documentsCol(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        InvoiceDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt }
                }
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    suspend fun saveDocument(doc: InvoiceDoc): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/documents"
        return try {
            val uid = requireUserId()
            val col = documentsCol(uid)
            val isUpdate = doc.id.isNotBlank()
            val ref = if (isUpdate) col.document(doc.id) else col.document()
            docPath = ref.path

            val safeClient = doc.clientName.trim().take(100)
            require(safeClient.isNotEmpty()) { "Client name is required." }
            val safeTitle = doc.serviceTitle.trim().take(120)
            require(safeTitle.isNotEmpty()) { "Service title is required." }
            val safeNumber = doc.docNumber.trim().ifBlank { "QB-1001" }.take(30)
            val safeItems = doc.lineItems.take(25).map { it.toMap() }
            val subtotal = doc.lineItems.take(25).sumOf { it.lineTotal }.coerceIn(0.0, 10000000.0)
            val taxPercent = doc.taxPercent.coerceIn(0.0, 35.0)
            val discount = doc.discountAmount.coerceIn(0.0, subtotal)
            val taxAmount = ((subtotal - discount) * taxPercent / 100.0).coerceIn(0.0, 10000000.0)
            val total = (subtotal - discount + taxAmount).coerceIn(0.0, 10000000.0)
            val estimatedCost = doc.estimatedCost.coerceIn(0.0, 10000000.0)
            val depositPercent = doc.depositPercent.coerceIn(0.0, 100.0)
            val dueDays = doc.dueDays.coerceIn(0L, 365L)

            if (isUpdate) {
                val updates = mapOf<String, Any>(
                    "docNumber" to safeNumber,
                    "docType" to DocType.fromRaw(doc.docType).name,
                    "status" to DocStatus.fromRaw(doc.status).name,
                    "clientName" to safeClient,
                    "clientEmail" to doc.clientEmail.trim().take(120),
                    "clientPhone" to doc.clientPhone.trim().take(40),
                    "serviceTitle" to safeTitle,
                    "lineItems" to safeItems,
                    "subtotal" to subtotal,
                    "taxPercent" to taxPercent,
                    "taxAmount" to taxAmount,
                    "discountAmount" to discount,
                    "total" to total,
                    "estimatedCost" to estimatedCost,
                    "depositPercent" to depositPercent,
                    "dueDays" to dueDays,
                    "notes" to doc.notes.trim().take(800),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.update(updates).await()
            } else {
                val payload = mapOf<String, Any>(
                    "userId" to uid,
                    "docNumber" to safeNumber,
                    "docType" to DocType.fromRaw(doc.docType).name,
                    "status" to DocStatus.fromRaw(doc.status).name,
                    "clientName" to safeClient,
                    "clientEmail" to doc.clientEmail.trim().take(120),
                    "clientPhone" to doc.clientPhone.trim().take(40),
                    "serviceTitle" to safeTitle,
                    "lineItems" to safeItems,
                    "subtotal" to subtotal,
                    "taxPercent" to taxPercent,
                    "taxAmount" to taxAmount,
                    "discountAmount" to discount,
                    "total" to total,
                    "estimatedCost" to estimatedCost,
                    "depositPercent" to depositPercent,
                    "dueDays" to dueDays,
                    "notes" to doc.notes.trim().take(800),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            }
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (doc.id.isNotBlank()) OperationType.UPDATE else OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateDocumentStatus(docId: String, newStatus: DocStatus, newType: DocType? = null): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/documents/$docId"
        return try {
            val uid = requireUserId()
            require(docId.isNotBlank()) { "Document ID must not be blank" }
            val ref = documentsCol(uid).document(docId)
            docPath = ref.path
            val updates = buildMap<String, Any> {
                put("status", newStatus.name)
                if (newType != null) put("docType", newType.name)
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteDocument(docId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/documents/$docId"
        return try {
            val uid = requireUserId()
            require(docId.isNotBlank()) { "Document ID must not be blank" }
            val ref = documentsCol(uid).document(docId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // ---- Client Leads ----
    fun observeLeads(userId: String): Flow<List<ClientLead>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/leads"
        emitAll(
            leadsCol(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ClientLead::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt }
                }
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    suspend fun saveLead(lead: ClientLead): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/leads"
        return try {
            val uid = requireUserId()
            val col = leadsCol(uid)
            val isUpdate = lead.id.isNotBlank()
            val ref = if (isUpdate) col.document(lead.id) else col.document()
            docPath = ref.path
            val safeName = lead.clientName.trim().take(100)
            require(safeName.isNotEmpty()) { "Client name is required." }
            val safeSummary = lead.jobSummary.trim().take(200)
            require(safeSummary.isNotEmpty()) { "Job summary is required." }

            if (isUpdate) {
                ref.update(
                    mapOf<String, Any>(
                        "clientName" to safeName,
                        "contactInfo" to lead.contactInfo.trim().take(120),
                        "jobSummary" to safeSummary,
                        "estimatedValue" to lead.estimatedValue.coerceIn(0.0, 10000000.0),
                        "stage" to LeadStage.fromRaw(lead.stage).name,
                        "followUpNote" to lead.followUpNote.trim().take(500),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf<String, Any>(
                        "userId" to uid,
                        "clientName" to safeName,
                        "contactInfo" to lead.contactInfo.trim().take(120),
                        "jobSummary" to safeSummary,
                        "estimatedValue" to lead.estimatedValue.coerceIn(0.0, 10000000.0),
                        "stage" to LeadStage.fromRaw(lead.stage).name,
                        "followUpNote" to lead.followUpNote.trim().take(500),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (lead.id.isNotBlank()) OperationType.UPDATE else OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun advanceLeadStage(leadId: String, stage: LeadStage): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/leads/$leadId"
        return try {
            val uid = requireUserId()
            val ref = leadsCol(uid).document(leadId)
            docPath = ref.path
            ref.update(
                mapOf<String, Any>(
                    "stage" to stage.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteLead(leadId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/leads/$leadId"
        return try {
            val uid = requireUserId()
            val ref = leadsCol(uid).document(leadId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // ---- Custom Service Templates ----
    fun observeTemplates(userId: String): Flow<List<ServiceTemplate>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/templates"
        emitAll(
            templatesCol(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ServiceTemplate::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt }
                }
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    suspend fun saveTemplate(template: ServiceTemplate): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/templates"
        return try {
            val uid = requireUserId()
            val col = templatesCol(uid)
            val isUpdate = template.id.isNotBlank() && !template.id.startsWith("starter_")
            val ref = if (isUpdate) col.document(template.id) else col.document()
            docPath = ref.path
            val safeTitle = template.title.trim().take(100)
            require(safeTitle.isNotEmpty()) { "Template title is required." }
            val safeCategory = template.category.trim().ifBlank { "Custom" }.take(50)

            if (isUpdate) {
                ref.update(
                    mapOf<String, Any>(
                        "title" to safeTitle,
                        "category" to safeCategory,
                        "description" to template.description.trim().take(300),
                        "basePrice" to template.basePrice.coerceIn(0.0, 1000000.0),
                        "materialCost" to template.materialCost.coerceIn(0.0, 1000000.0),
                        "estimatedHours" to template.estimatedHours.coerceIn(0.0, 500.0),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf<String, Any>(
                        "userId" to uid,
                        "title" to safeTitle,
                        "category" to safeCategory,
                        "description" to template.description.trim().take(300),
                        "basePrice" to template.basePrice.coerceIn(0.0, 1000000.0),
                        "materialCost" to template.materialCost.coerceIn(0.0, 1000000.0),
                        "estimatedHours" to template.estimatedHours.coerceIn(0.0, 500.0),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTemplate(templateId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/templates/$templateId"
        return try {
            val uid = requireUserId()
            val ref = templatesCol(uid).document(templateId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // ---- Job Expenses & Receipts ----
    fun observeExpenses(userId: String): Flow<List<JobExpense>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/expenses"
        emitAll(
            expensesCol(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        JobExpense::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt }
                }
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    suspend fun saveExpense(expense: JobExpense): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/expenses"
        return try {
            val uid = requireUserId()
            val col = expensesCol(uid)
            val isUpdate = expense.id.isNotBlank()
            val ref = if (isUpdate) col.document(expense.id) else col.document()
            docPath = ref.path
            val safeTitle = expense.title.trim().take(100)
            require(safeTitle.isNotEmpty()) { "Expense item name is required." }
            val safeAmount = expense.amount.coerceIn(0.01, 1000000.0)

            if (isUpdate) {
                ref.update(
                    mapOf<String, Any>(
                        "title" to safeTitle,
                        "vendor" to expense.vendor.trim().take(80),
                        "category" to ExpenseCategory.fromRaw(expense.category).name,
                        "amount" to safeAmount,
                        "jobRef" to expense.jobRef.trim().take(30),
                        "deductible" to expense.deductible,
                        "notes" to expense.notes.trim().take(300),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf<String, Any>(
                        "userId" to uid,
                        "title" to safeTitle,
                        "vendor" to expense.vendor.trim().take(80),
                        "category" to ExpenseCategory.fromRaw(expense.category).name,
                        "amount" to safeAmount,
                        "jobRef" to expense.jobRef.trim().take(30),
                        "deductible" to expense.deductible,
                        "notes" to expense.notes.trim().take(300),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (expense.id.isNotBlank()) OperationType.UPDATE else OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteExpense(expenseId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/expenses/$expenseId"
        return try {
            val uid = requireUserId()
            val ref = expensesCol(uid).document(expenseId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // ---- Business Mileage & Vehicle Log ----
    fun observeMileage(userId: String): Flow<List<MileageTrip>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/mileage"
        emitAll(
            mileageCol(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MileageTrip::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt }
                }
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    suspend fun saveMileageTrip(trip: MileageTrip): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/mileage"
        return try {
            val uid = requireUserId()
            val col = mileageCol(uid)
            val isUpdate = trip.id.isNotBlank()
            val ref = if (isUpdate) col.document(trip.id) else col.document()
            docPath = ref.path
            val safeDesc = trip.description.trim().take(120)
            require(safeDesc.isNotEmpty()) { "Trip description is required." }
            val safeMiles = trip.miles.coerceIn(0.1, 10000.0)
            val safeRate = trip.ratePerMile.coerceIn(0.0, 5.0)

            if (isUpdate) {
                ref.update(
                    mapOf<String, Any>(
                        "description" to safeDesc,
                        "purpose" to TripPurpose.fromRaw(trip.purpose).name,
                        "miles" to safeMiles,
                        "ratePerMile" to safeRate,
                        "jobRef" to trip.jobRef.trim().take(30),
                        "notes" to trip.notes.trim().take(300),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf<String, Any>(
                        "userId" to uid,
                        "description" to safeDesc,
                        "purpose" to TripPurpose.fromRaw(trip.purpose).name,
                        "miles" to safeMiles,
                        "ratePerMile" to safeRate,
                        "jobRef" to trip.jobRef.trim().take(30),
                        "notes" to trip.notes.trim().take(300),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (trip.id.isNotBlank()) OperationType.UPDATE else OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMileageTrip(tripId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/mileage/$tripId"
        return try {
            val uid = requireUserId()
            val ref = mileageCol(uid).document(tripId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Permanently deletes all Firestore documents across every user-scoped subcollection
     * in batches of at most 400 operations (safely under Firestore's 500-op limit).
     */
    suspend fun deleteAllUserData(): Result<Int> {
        var currentPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userDoc = db.collection("users").document(uid)
            val subcollections = listOf("documents", "leads", "templates", "expenses", "mileage", "profile")
            val refsToDelete = mutableListOf<com.google.firebase.firestore.DocumentReference>()

            for (name in subcollections) {
                currentPath = "users/$uid/$name"
                val snapshot = userDoc.collection(name).get().await()
                snapshot.documents.forEach { refsToDelete.add(it.reference) }
            }

            refsToDelete.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it) }
                batch.commit().await()
            }

            Result.success(refsToDelete.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, currentPath)
            Result.failure(e)
        }
    }
}
