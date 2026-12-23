package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.util.Locale

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class DocType(val label: String) {
    QUOTE("Quote"),
    INVOICE("Invoice");

    companion object {
        fun fromRaw(raw: String): DocType =
            entries.firstOrNull { it.name == raw } ?: QUOTE
    }
}

enum class DocStatus(val label: String) {
    DRAFT("Draft"),
    SENT("Sent"),
    ACCEPTED("Accepted"),
    PAID("Paid"),
    OVERDUE("Overdue");

    companion object {
        fun fromRaw(raw: String): DocStatus =
            entries.firstOrNull { it.name == raw } ?: DRAFT
    }
}

enum class LeadStage(val label: String) {
    NEW("New"),
    QUOTED("Quoted"),
    WON("Won"),
    LOST("Lost");

    companion object {
        fun fromRaw(raw: String): LeadStage =
            entries.firstOrNull { it.name == raw } ?: NEW
    }
}

@Keep
@IgnoreExtraProperties
data class LineItem(
    val description: String = "",
    val quantity: Double = 1.0,
    val unitPrice: Double = 0.0
) {
    val lineTotal: Double get() = quantity * unitPrice

    fun toMap(): Map<String, Any> = mapOf(
        "description" to description.trim().take(120),
        "quantity" to quantity.coerceIn(0.0, 10000.0),
        "unitPrice" to unitPrice.coerceIn(0.0, 1000000.0)
    )
}

@Keep
@IgnoreExtraProperties
data class BusinessProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val businessName: String = "My Handyman & Reno Co.",
    val ownerName: String = "",
    val specialty: String = "Handyman & Small Home Renos",
    val paymentHandle: String = "",
    val defaultTaxPercent: Double = 0.0,
    val defaultHourlyRate: Double = 95.0,
    val phone: String = "",
    val email: String = "",
    val proPreviewEnabled: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InvoiceDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val docNumber: String = "",
    val docType: String = DocType.QUOTE.name,
    val status: String = DocStatus.DRAFT.name,
    val clientName: String = "",
    val clientEmail: String = "",
    val clientPhone: String = "",
    val serviceTitle: String = "",
    val lineItems: List<LineItem> = emptyList(),
    val subtotal: Double = 0.0,
    val taxPercent: Double = 0.0,
    val taxAmount: Double = 0.0,
    val discountAmount: Double = 0.0,
    val total: Double = 0.0,
    val estimatedCost: Double = 0.0,
    val depositPercent: Double = 0.0,
    val dueDays: Long = 7L,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedType: DocType get() = DocType.fromRaw(docType)
    val parsedStatus: DocStatus get() = DocStatus.fromRaw(status)
    val depositAmount: Double get() = (total * depositPercent.coerceIn(0.0, 100.0) / 100.0)
    val balanceDue: Double get() = (total - depositAmount).coerceAtLeast(0.0)
    val netProfit: Double get() = (subtotal - discountAmount - estimatedCost).coerceAtLeast(0.0)
    val marginPercent: Double
        get() {
            val netRevenue = subtotal - discountAmount
            return if (netRevenue > 0.0) ((netRevenue - estimatedCost) / netRevenue * 100.0).coerceIn(0.0, 100.0)
            else 0.0
        }
}

@Keep
@IgnoreExtraProperties
data class ClientLead(
    @DocumentId val id: String = "",
    val userId: String = "",
    val clientName: String = "",
    val contactInfo: String = "",
    val jobSummary: String = "",
    val estimatedValue: Double = 0.0,
    val stage: String = LeadStage.NEW.name,
    val followUpNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStage: LeadStage get() = LeadStage.fromRaw(stage)
}

@Keep
@IgnoreExtraProperties
data class ServiceTemplate(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = "",
    val description: String = "",
    val basePrice: Double = 0.0,
    val materialCost: Double = 0.0,
    val estimatedHours: Double = 1.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val estimatedProfit: Double get() = (basePrice - materialCost).coerceAtLeast(0.0)
    val effectiveHourly: Double
        get() = if (estimatedHours > 0.0) estimatedProfit / estimatedHours else estimatedProfit
}

enum class ExpenseCategory(val label: String) {
    MATERIALS("Materials"),
    HARDWARE("Hardware"),
    PAINT("Paint"),
    PLUMBING("Plumbing"),
    FUEL("Fuel / Travel"),
    TOOLS("Tools"),
    DISPOSAL("Disposal"),
    SUBCONTRACTOR("Subcontractor"),
    OTHER("Other");

    companion object {
        fun fromRaw(raw: String): ExpenseCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

@Keep
@IgnoreExtraProperties
data class JobExpense(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val vendor: String = "",
    val category: String = ExpenseCategory.MATERIALS.name,
    val amount: Double = 0.0,
    val jobRef: String = "",
    val deductible: Boolean = true,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedCategory: ExpenseCategory get() = ExpenseCategory.fromRaw(category)
}

enum class TripPurpose(val label: String) {
    JOB_SITE("Job Site"),
    SUPPLY_RUN("Supply Run"),
    ESTIMATE_WALKTHROUGH("Walkthrough"),
    DISPOSAL_HAUL("Dump / Haul"),
    OTHER("Other");

    companion object {
        fun fromRaw(raw: String): TripPurpose =
            entries.firstOrNull { it.name == raw } ?: JOB_SITE
    }
}

@Keep
@IgnoreExtraProperties
data class MileageTrip(
    @DocumentId val id: String = "",
    val userId: String = "",
    val description: String = "",
    val purpose: String = TripPurpose.JOB_SITE.name,
    val miles: Double = 0.0,
    val ratePerMile: Double = DEFAULT_IRS_MILEAGE_RATE,
    val jobRef: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedPurpose: TripPurpose get() = TripPurpose.fromRaw(purpose)
    val deductionAmount: Double get() = (miles * ratePerMile).coerceAtLeast(0.0)

    companion object {
        const val DEFAULT_IRS_MILEAGE_RATE = 0.70
    }
}

object StarterCatalog {
    const val FREE_TIER_ACTIVE_LIMIT = 3

    val builtInTemplates: List<ServiceTemplate> = listOf(
        ServiceTemplate(
            id = "starter_drywall",
            title = "Drywall Patch, Mud & Paint",
            category = "Walls & Paint",
            description = "Repair hole up to 12\", tape, 2 mud coats, sand smooth, prime & color-match touchup.",
            basePrice = 285.0,
            materialCost = 35.0,
            estimatedHours = 2.5
        ),
        ServiceTemplate(
            id = "starter_vanity",
            title = "Bathroom Vanity & Faucet Swap",
            category = "Bath Reno",
            description = "Demo old vanity, set new cabinet & top, install faucet, P-trap hookup & silicone caulk.",
            basePrice = 540.0,
            materialCost = 45.0,
            estimatedHours = 4.0
        ),
        ServiceTemplate(
            id = "starter_tvmount",
            title = "TV Mount & In-Wall Cord Hide",
            category = "Install",
            description = "Stud-anchored bracket install up to 75\", brush plates & clean in-wall power/HDMI route.",
            basePrice = 195.0,
            materialCost = 18.0,
            estimatedHours = 1.5
        ),
        ServiceTemplate(
            id = "starter_toilet",
            title = "Toilet Replace & Wax Ring",
            category = "Plumbing",
            description = "Pull old unit, inspect flange, install new toilet, braided supply line & base caulk.",
            basePrice = 275.0,
            materialCost = 30.0,
            estimatedHours = 2.0
        ),
        ServiceTemplate(
            id = "starter_lvp",
            title = "LVP Flooring (150 sq ft Room)",
            category = "Flooring",
            description = "Subfloor prep, underlayment, click-lock LVP layout, transitions & shoe molding.",
            basePrice = 690.0,
            materialCost = 75.0,
            estimatedHours = 5.5
        ),
        ServiceTemplate(
            id = "starter_door",
            title = "Interior Door Hang & Trim",
            category = "Carpentry",
            description = "Remove old door, plumb pre-hung slab, shim frame, install casing & latch hardware.",
            basePrice = 360.0,
            materialCost = 30.0,
            estimatedHours = 2.75
        ),
        ServiceTemplate(
            id = "starter_backsplash",
            title = "Kitchen Backsplash (30 sq ft)",
            category = "Kitchen Reno",
            description = "Layout & wet-saw cut subway tile, thinset install, grout lines & perimeter sealant.",
            basePrice = 820.0,
            materialCost = 115.0,
            estimatedHours = 6.5
        ),
        ServiceTemplate(
            id = "starter_deck",
            title = "Deck Board Repair & Seal",
            category = "Exterior",
            description = "Swap up to 6 damaged boards, sink structural screws, clean & spot-seal wood.",
            basePrice = 440.0,
            materialCost = 95.0,
            estimatedHours = 3.5
        )
    )
}

fun formatCurrency(value: Double): String {
    val formatter = NumberFormat.getCurrencyInstance(Locale.US)
    return formatter.format(value)
}

fun formatCompactCurrency(value: Double): String {
    val formatter = NumberFormat.getCurrencyInstance(Locale.US)
    formatter.maximumFractionDigits = if (value % 1.0 == 0.0) 0 else 2
    return formatter.format(value)
}
