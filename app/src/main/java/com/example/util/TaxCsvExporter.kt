package com.example.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.BusinessProfile
import com.example.data.DocStatus
import com.example.data.InvoiceDoc
import com.example.data.JobExpense
import com.example.data.MileageTrip
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object TaxCsvExporter {

    fun exportAndShareCsv(
        context: Context,
        profile: BusinessProfile,
        documents: List<InvoiceDoc>,
        expenses: List<JobExpense>,
        trips: List<MileageTrip> = emptyList(),
        yearFilter: Int?
    ): Result<String> = runCatching {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val suffix = yearFilter?.toString() ?: "all_years"
        val csvFile = File(dir, "quickbill_tax_export_$suffix.csv")
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

        fun matchesYear(date: Date?): Boolean {
            if (yearFilter == null || date == null) return yearFilter == null
            val cal = Calendar.getInstance().apply { time = date }
            return cal.get(Calendar.YEAR) == yearFilter
        }

        val filteredDocs = documents.filter { matchesYear(it.createdAt?.toDate()) }
        val filteredExpenses = expenses.filter { matchesYear(it.createdAt?.toDate()) }
        val filteredTrips = trips.filter { matchesYear(it.createdAt?.toDate()) }

        val paidRevenue = filteredDocs.filter { it.parsedStatus == DocStatus.PAID }.sumOf { it.total }
        val taxCollected = filteredDocs.filter { it.parsedStatus == DocStatus.PAID }.sumOf { it.taxAmount }
        val totalExpenses = filteredExpenses.sumOf { it.amount }
        val deductibleReceipts = filteredExpenses.filter { it.deductible }.sumOf { it.amount }
        val totalMiles = filteredTrips.sumOf { it.miles }
        val mileageDeduction = filteredTrips.sumOf { it.deductionAmount }
        val totalDeductions = deductibleReceipts + mileageDeduction
        val netIncome = paidRevenue - totalExpenses

        val csv = buildString {
            appendLine("QUICKBILL TAX SUMMARY")
            appendLine("Business,${esc(profile.businessName)}")
            appendLine("Period,${esc(yearFilter?.toString() ?: "All Recorded Dates")}")
            appendLine("Collected Revenue,${fmtNum(paidRevenue)}")
            appendLine("Sales Tax Collected,${fmtNum(taxCollected)}")
            appendLine("Total Tracked Expenses,${fmtNum(totalExpenses)}")
            appendLine("Deductible Receipts,${fmtNum(deductibleReceipts)}")
            appendLine("Total Business Miles,${fmtNum(totalMiles)}")
            appendLine("Standard Mileage Deduction,${fmtNum(mileageDeduction)}")
            appendLine("Total Tax Deductions (Receipts + Mileage),${fmtNum(totalDeductions)}")
            appendLine("Net Profit (Collected - Expenses),${fmtNum(netIncome)}")
            appendLine()

            appendLine("QUOTES & INVOICES")
            appendLine("Date,Ref #,Type,Status,Client,Job Title,Subtotal,Discount,Tax,Total,Deposit %,Est. Materials,Notes")
            filteredDocs.forEach { doc ->
                val dateStr = doc.createdAt?.toDate()?.let(dateFmt::format) ?: ""
                appendLine(
                    listOf(
                        dateStr,
                        doc.docNumber,
                        doc.parsedType.label,
                        doc.parsedStatus.label,
                        doc.clientName,
                        doc.serviceTitle,
                        fmtNum(doc.subtotal),
                        fmtNum(doc.discountAmount),
                        fmtNum(doc.taxAmount),
                        fmtNum(doc.total),
                        fmtNum(doc.depositPercent),
                        fmtNum(doc.estimatedCost),
                        doc.notes
                    ).joinToString(",") { esc(it) }
                )
            }

            appendLine()
            appendLine("JOB EXPENSES & RECEIPTS")
            appendLine("Date,Category,Item,Vendor,Job Ref #,Amount,Tax Deductible,Notes")
            filteredExpenses.forEach { exp ->
                val dateStr = exp.createdAt?.toDate()?.let(dateFmt::format) ?: ""
                appendLine(
                    listOf(
                        dateStr,
                        exp.parsedCategory.label,
                        exp.title,
                        exp.vendor,
                        exp.jobRef,
                        fmtNum(exp.amount),
                        if (exp.deductible) "YES" else "NO",
                        exp.notes
                    ).joinToString(",") { esc(it) }
                )
            }

            appendLine()
            appendLine("MILEAGE & VEHICLE LOG")
            appendLine("Date,Purpose,Route / Description,Job Ref #,Miles,Rate ($/mi),Deduction ($),Notes")
            filteredTrips.forEach { trip ->
                val dateStr = trip.createdAt?.toDate()?.let(dateFmt::format) ?: ""
                appendLine(
                    listOf(
                        dateStr,
                        trip.parsedPurpose.label,
                        trip.description,
                        trip.jobRef,
                        fmtNum(trip.miles),
                        fmtNum(trip.ratePerMile),
                        fmtNum(trip.deductionAmount),
                        trip.notes
                    ).joinToString(",") { esc(it) }
                )
            }
        }

        csvFile.writeText(csv)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            csvFile
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_SUBJECT,
                "QuickBill Tax Export (${yearFilter?.toString() ?: "All Years"}) - ${profile.businessName}"
            )
            putExtra(
                Intent.EXTRA_TEXT,
                "Attached is your QuickBill CSV tax summary with ${filteredDocs.size} docs, ${filteredExpenses.size} expenses, and ${filteredTrips.size} mileage trips."
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Tax CSV Export"))
        "Exported ${filteredDocs.size} docs, ${filteredExpenses.size} receipts & ${filteredTrips.size} trips"
    }

    private fun fmtNum(value: Double): String =
        String.format(Locale.US, "%.2f", value)

    private fun esc(raw: String): String {
        val cleaned = raw.replace("\r", " ").replace("\n", " ")
        return if (cleaned.contains(",") || cleaned.contains("\"")) {
            "\"${cleaned.replace("\"", "\"\"")}\""
        } else {
            cleaned
        }
    }
}
