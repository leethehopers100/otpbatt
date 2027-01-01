package com.example.util

import android.content.Context
import com.example.data.DailyJob
import com.example.data.JobType
import com.example.data.ReportFormatter
import com.example.data.RiderDailySales
import com.example.data.RiderProfile
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToLong

enum class EpfWageBase(val label: String) {
    GROSS_WITHOUT_OT("Gross (no OT)"),
    BASIC_ONLY("Basic only")
}

data class EmployeePayrollProfile(
    val employeeKey: String,
    val displayName: String,
    val basicSalaryRm: Double = 0.0,
    val customBatteryRateRm: Double? = null,
    val commissionRm: Double = 0.0,
    val otHours: Double = 0.0,
    val otRatePerHourRm: Double = 10.0,
    val overrideBatteryQty: Long? = null,
    val overrideExtraRm: Double? = null,
    val overrideOtherExtraRm: Double? = null,
    val overrideAdvanceRm: Double? = null,
    val overrideMedicalRm: Double? = null,
    val epfEnabled: Boolean = true,
    val epfWageBase: EpfWageBase = EpfWageBase.GROSS_WITHOUT_OT,
    val epfEmployeePercent: Double = 11.0,
    val epfEmployerPercent: Double = 13.0,
    val socsoEnabled: Boolean = true,
    val socsoAutoEstimate: Boolean = true,
    val manualSocsoEmployeeRm: Double = 0.0,
    val manualSocsoEmployerRm: Double = 0.0
)

data class EmployeeMonthlyAutoData(
    val displayName: String,
    val employeeKey: String,
    val batteryUnits: Long,
    val totalSalesRm: Double,
    val extraRm: Double,
    val otherExtraRm: Double,
    val advanceRm: Double,
    val medicalRm: Double,
    val leaveDays: Long,
    val isLinkedRider: Boolean = false,
    val riderProfileId: String = ""
)

data class CalculatedPayslip(
    val displayName: String,
    val employeeKey: String,
    val monthKey: String,
    val monthLabel: String,
    val auto: EmployeeMonthlyAutoData,
    val profile: EmployeePayrollProfile,
    val effectiveBatteryRateRm: Double,
    val batteryUnits: Long,
    val batteryPayRm: Double,
    val basicSalaryRm: Double,
    val commissionRm: Double,
    val otHours: Double,
    val otRatePerHourRm: Double,
    val otPayRm: Double,
    val extraRm: Double,
    val otherExtraRm: Double,
    val medicalRm: Double,
    val advanceRm: Double,
    val grossPayRm: Double,
    val epfWageBaseRm: Double,
    val epfEmployeeRm: Double,
    val epfEmployerRm: Double,
    val socsoEmployeeRm: Double,
    val socsoEmployerRm: Double,
    val totalDeductionsRm: Double,
    val netPayRm: Double,
    val totalEmployerCostRm: Double
)

object PayrollStore {
    private const val PREFS_NAME = "battops_payroll_store"
    private const val KEY_DEFAULT_BATTERY_RATE = "battery_rate_branch_"
    private const val KEY_CUSTOM_STAFF = "custom_staff_branch_"
    private const val KEY_EMPLOYEE_BASE = "emp_base_"
    private const val KEY_EMPLOYEE_MONTH = "emp_month_"
    const val DEFAULT_BATTERY_RATE_RM = 5.0

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun normalizeKey(name: String): String =
        name.trim().uppercase().replace(Regex("\\s+"), " ")

    fun getBatteryRate(context: Context, branchId: String): Double {
        val raw = prefs(context).getString("$KEY_DEFAULT_BATTERY_RATE$branchId", null)
        return raw?.toDoubleOrNull()?.takeIf { it >= 0.0 } ?: DEFAULT_BATTERY_RATE_RM
    }

    fun setBatteryRate(context: Context, branchId: String, rateRm: Double) {
        prefs(context).edit()
            .putString("$KEY_DEFAULT_BATTERY_RATE$branchId", rateRm.coerceAtLeast(0.0).toString())
            .apply()
    }

    fun getCustomStaff(context: Context, branchId: String): List<String> {
        return try {
            val raw = prefs(context).getString("$KEY_CUSTOM_STAFF$branchId", null) ?: return emptyList()
            val arr = JSONArray(raw)
            (0 until arr.length())
                .mapNotNull { arr.optString(it).trim().takeIf { s -> s.isNotEmpty() } }
                .distinctBy { normalizeKey(it) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveCustomStaff(context: Context, branchId: String, staffNames: List<String>) {
        val arr = JSONArray()
        staffNames.map { it.trim().uppercase() }
            .filter { it.isNotEmpty() }
            .distinctBy { normalizeKey(it) }
            .forEach { arr.put(it) }
        prefs(context).edit()
            .putString("$KEY_CUSTOM_STAFF$branchId", arr.toString())
            .apply()
    }

    fun deleteForBranch(context: Context, branchId: String) {
        val p = prefs(context)
        val prefixes = listOf(
            "$KEY_DEFAULT_BATTERY_RATE$branchId",
            "$KEY_CUSTOM_STAFF$branchId",
            "$KEY_EMPLOYEE_BASE${branchId}_",
            "$KEY_EMPLOYEE_MONTH${branchId}_"
        )
        val editor = p.edit()
        p.all.keys.forEach { key ->
            if (prefixes.any { key == it || key.startsWith(it) }) {
                editor.remove(key)
            }
        }
        editor.apply()
    }

    fun loadEmployeeProfile(
        context: Context,
        branchId: String,
        monthKey: String,
        displayName: String
    ): EmployeePayrollProfile {
        val key = normalizeKey(displayName)
        val p = prefs(context)
        val monthRaw = p.getString("$KEY_EMPLOYEE_MONTH${branchId}_${monthKey}_$key", null)
        val baseRaw = p.getString("$KEY_EMPLOYEE_BASE${branchId}_$key", null)
        val monthObj = monthRaw?.let { runCatching { JSONObject(it) }.getOrNull() }
        val baseObj = baseRaw?.let { runCatching { JSONObject(it) }.getOrNull() }
        val obj = monthObj ?: baseObj

        return if (obj == null) {
            EmployeePayrollProfile(employeeKey = key, displayName = displayName.trim().uppercase())
        } else {
            val baseSrc = baseObj ?: obj
            EmployeePayrollProfile(
                employeeKey = key,
                displayName = displayName.trim().uppercase(),
                basicSalaryRm = (if (monthObj?.has("basicSalaryRm") == true) monthObj else baseSrc)
                    .optDouble("basicSalaryRm", 0.0).coerceAtLeast(0.0),
                customBatteryRateRm = obj.takeIf { it.has("customBatteryRateRm") && !it.isNull("customBatteryRateRm") }
                    ?.optDouble("customBatteryRateRm")?.takeIf { it >= 0.0 },
                commissionRm = monthObj?.optDouble("commissionRm", 0.0)?.coerceAtLeast(0.0) ?: 0.0,
                otHours = monthObj?.optDouble("otHours", 0.0)?.coerceAtLeast(0.0) ?: 0.0,
                otRatePerHourRm = (if (monthObj?.has("otRatePerHourRm") == true) monthObj else baseSrc)
                    .optDouble("otRatePerHourRm", 10.0).coerceAtLeast(0.0),
                overrideBatteryQty = monthObj?.takeIf { it.has("overrideBatteryQty") && !it.isNull("overrideBatteryQty") }
                    ?.optLong("overrideBatteryQty")?.takeIf { it >= 0L },
                overrideExtraRm = monthObj?.takeIf { it.has("overrideExtraRm") && !it.isNull("overrideExtraRm") }
                    ?.optDouble("overrideExtraRm")?.takeIf { it >= 0.0 },
                overrideOtherExtraRm = monthObj?.takeIf { it.has("overrideOtherExtraRm") && !it.isNull("overrideOtherExtraRm") }
                    ?.optDouble("overrideOtherExtraRm")?.takeIf { it >= 0.0 },
                overrideAdvanceRm = monthObj?.takeIf { it.has("overrideAdvanceRm") && !it.isNull("overrideAdvanceRm") }
                    ?.optDouble("overrideAdvanceRm")?.takeIf { it >= 0.0 },
                overrideMedicalRm = monthObj?.takeIf { it.has("overrideMedicalRm") && !it.isNull("overrideMedicalRm") }
                    ?.optDouble("overrideMedicalRm")?.takeIf { it >= 0.0 },
                epfEnabled = obj.optBoolean("epfEnabled", true),
                epfWageBase = EpfWageBase.entries.firstOrNull { it.name == obj.optString("epfWageBase") }
                    ?: EpfWageBase.GROSS_WITHOUT_OT,
                epfEmployeePercent = obj.optDouble("epfEmployeePercent", 11.0).coerceIn(0.0, 50.0),
                epfEmployerPercent = obj.optDouble("epfEmployerPercent", 13.0).coerceIn(0.0, 50.0),
                socsoEnabled = obj.optBoolean("socsoEnabled", true),
                socsoAutoEstimate = obj.optBoolean("socsoAutoEstimate", true),
                manualSocsoEmployeeRm = obj.optDouble("manualSocsoEmployeeRm", 0.0).coerceAtLeast(0.0),
                manualSocsoEmployerRm = obj.optDouble("manualSocsoEmployerRm", 0.0).coerceAtLeast(0.0)
            )
        }
    }

    fun saveEmployeeProfile(
        context: Context,
        branchId: String,
        monthKey: String,
        profile: EmployeePayrollProfile
    ) {
        val monthJson = JSONObject().apply {
            put("basicSalaryRm", profile.basicSalaryRm)
            if (profile.customBatteryRateRm != null) put("customBatteryRateRm", profile.customBatteryRateRm)
            put("commissionRm", profile.commissionRm)
            put("otHours", profile.otHours)
            put("otRatePerHourRm", profile.otRatePerHourRm)
            if (profile.overrideBatteryQty != null) put("overrideBatteryQty", profile.overrideBatteryQty)
            if (profile.overrideExtraRm != null) put("overrideExtraRm", profile.overrideExtraRm)
            if (profile.overrideOtherExtraRm != null) put("overrideOtherExtraRm", profile.overrideOtherExtraRm)
            if (profile.overrideAdvanceRm != null) put("overrideAdvanceRm", profile.overrideAdvanceRm)
            if (profile.overrideMedicalRm != null) put("overrideMedicalRm", profile.overrideMedicalRm)
            put("epfEnabled", profile.epfEnabled)
            put("epfWageBase", profile.epfWageBase.name)
            put("epfEmployeePercent", profile.epfEmployeePercent)
            put("epfEmployerPercent", profile.epfEmployerPercent)
            put("socsoEnabled", profile.socsoEnabled)
            put("socsoAutoEstimate", profile.socsoAutoEstimate)
            put("manualSocsoEmployeeRm", profile.manualSocsoEmployeeRm)
            put("manualSocsoEmployerRm", profile.manualSocsoEmployerRm)
        }
        // Save reusable defaults (basic salary, OT rate, EPF/SOCSO settings) for upcoming months too
        val baseJson = JSONObject().apply {
            put("basicSalaryRm", profile.basicSalaryRm)
            if (profile.customBatteryRateRm != null) put("customBatteryRateRm", profile.customBatteryRateRm)
            put("otRatePerHourRm", profile.otRatePerHourRm)
            put("epfEnabled", profile.epfEnabled)
            put("epfWageBase", profile.epfWageBase.name)
            put("epfEmployeePercent", profile.epfEmployeePercent)
            put("epfEmployerPercent", profile.epfEmployerPercent)
            put("socsoEnabled", profile.socsoEnabled)
            put("socsoAutoEstimate", profile.socsoAutoEstimate)
            put("manualSocsoEmployeeRm", profile.manualSocsoEmployeeRm)
            put("manualSocsoEmployerRm", profile.manualSocsoEmployerRm)
        }
        prefs(context).edit()
            .putString("$KEY_EMPLOYEE_MONTH${branchId}_${monthKey}_${profile.employeeKey}", monthJson.toString())
            .putString("$KEY_EMPLOYEE_BASE${branchId}_${profile.employeeKey}", baseJson.toString())
            .apply()
    }

    /**
     * Approximate Malaysian PERKESO (SOCSO Category 1) monthly contribution capped at RM 6,000 wage ceiling.
     * Employee ~0.5% (max RM 29.75), Employer ~1.75% (max RM 104.15). Rounded to nearest 5 sen.
     * Employer can override with exact schedule figures anytime.
     */
    fun estimateSocso(wageRm: Double): Pair<Double, Double> {
        if (wageRm <= 0.0) return 0.0 to 0.0
        val capped = wageRm.coerceAtMost(6000.0)
        val empRaw = (capped * 0.004958).coerceAtMost(29.75)
        val erRaw = (capped * 0.017358).coerceAtMost(104.15)
        return roundTo5Sen(empRaw) to roundTo5Sen(erRaw)
    }

    private fun roundTo5Sen(value: Double): Double =
        (value * 20.0).roundToLong() / 20.0

    private fun round2(value: Double): Double =
        (value * 100.0).roundToLong() / 100.0

    fun computeAutoMonthlyData(
        monthKey: String,
        riderProfiles: List<RiderProfile>,
        customStaff: List<String>,
        riderRecords: List<RiderDailySales>,
        jobs: List<DailyJob>
    ): List<EmployeeMonthlyAutoData> {
        val monthEndDate = "$monthKey-31"
        val riderSummaries = ReportFormatter.computeRiderSummaries(
            branchId = "",
            branchRiders = riderRecords,
            branchProfiles = riderProfiles,
            activeDate = monthEndDate
        )
        val summaryByKey = riderSummaries.associateBy { normalizeKey(it.riderName) }
        val profileIdByKey = riderProfiles.associate { normalizeKey(it.name) to it.id }

        val monthRiders = riderRecords.filter { it.reportDate.startsWith(monthKey) }
        val monthJobs = jobs.filter {
            it.date.startsWith(monthKey) &&
                it.riderName.isNotBlank() &&
                !it.riderName.equals("WALK-IN", ignoreCase = true)
        }

        val nameByKey = linkedMapOf<String, String>()
        riderSummaries.forEach { s ->
            val k = normalizeKey(s.riderName)
            if (k.isNotEmpty()) nameByKey.putIfAbsent(k, s.riderName.trim().uppercase())
        }
        customStaff.forEach { s ->
            val k = normalizeKey(s)
            if (k.isNotEmpty()) nameByKey.putIfAbsent(k, s.trim().uppercase())
        }
        monthJobs.forEach { j ->
            val k = normalizeKey(j.riderName)
            if (k.isNotEmpty()) nameByKey.putIfAbsent(k, j.riderName.trim().uppercase())
        }

        return nameByKey.entries
            .sortedBy { it.value }
            .map { (key, displayName) ->
                val summary = summaryByKey[key]
                val profId = summary?.riderProfileId?.takeIf { it.isNotBlank() } ?: profileIdByKey[key].orEmpty()

                val rList = monthRiders.filter { r ->
                    (profId.isNotBlank() && r.riderProfileId == profId) ||
                        normalizeKey(r.riderName) == key
                }
                val jList = monthJobs.filter { j ->
                    (profId.isNotBlank() && j.riderProfileId == profId) ||
                        normalizeKey(j.riderName) == key
                }
                val dates = (rList.map { it.reportDate } + jList.map { it.date }).distinct()

                val monthlyJobsTotal = summary?.monthlyJobsTotal ?: rList.sumOf { it.monthlyJobs }
                var totalSalesRm = 0.0

                dates.forEach { d ->
                    val rDay = rList.filter { it.reportDate == d }
                    val jDay = jList.filter { it.date == d }

                    val rSales = rDay.sumOf { it.dailySalesRm }
                    val jSales = jDay.sumOf { it.netAmountRm }
                    totalSalesRm += maxOf(rSales, jSales)
                }

                val isLinkedRider = summary != null || rList.isNotEmpty() || jList.isNotEmpty()

                EmployeeMonthlyAutoData(
                    displayName = displayName,
                    employeeKey = key,
                    batteryUnits = monthlyJobsTotal,
                    totalSalesRm = round2(totalSalesRm),
                    extraRm = round2(summary?.extraTotalRm ?: rList.sumOf { it.extraRm }),
                    otherExtraRm = round2(summary?.otherExtraTotalRm ?: rList.sumOf { it.otherExtraRm }),
                    advanceRm = round2(summary?.advanceTotalRm ?: rList.sumOf { it.advanceRm }),
                    medicalRm = round2(summary?.medicalTotalRm ?: rList.sumOf { it.medicalRm }),
                    leaveDays = summary?.leaveTotalDays ?: rList.sumOf { it.leaveDays },
                    isLinkedRider = isLinkedRider,
                    riderProfileId = profId
                )
            }
    }

    fun calculatePayslip(
        monthKey: String,
        branchBatteryRateRm: Double,
        auto: EmployeeMonthlyAutoData,
        profile: EmployeePayrollProfile,
        applyOverrides: Boolean = true
    ): CalculatedPayslip {
        val monthLabel = ReportFormatter.isoDateToMonthLabel("$monthKey-01")
        val effRate = profile.customBatteryRateRm ?: branchBatteryRateRm
        val batteryUnits = if (applyOverrides) profile.overrideBatteryQty ?: auto.batteryUnits else auto.batteryUnits
        val batteryPay = round2(batteryUnits * effRate)
        val extra = round2(if (applyOverrides) profile.overrideExtraRm ?: auto.extraRm else auto.extraRm)
        val otherExtra = round2(if (applyOverrides) profile.overrideOtherExtraRm ?: auto.otherExtraRm else auto.otherExtraRm)
        val medical = round2(if (applyOverrides) profile.overrideMedicalRm ?: auto.medicalRm else auto.medicalRm)
        val advance = round2(if (applyOverrides) profile.overrideAdvanceRm ?: auto.advanceRm else auto.advanceRm)
        val otPay = round2(profile.otHours * profile.otRatePerHourRm)
        val gross = round2(profile.basicSalaryRm + batteryPay + profile.commissionRm + otPay + extra + otherExtra + medical)

        val epfBase = when (profile.epfWageBase) {
            EpfWageBase.BASIC_ONLY -> profile.basicSalaryRm
            EpfWageBase.GROSS_WITHOUT_OT -> round2(profile.basicSalaryRm + batteryPay + profile.commissionRm + extra + otherExtra)
        }
        val epfEmp = if (profile.epfEnabled) round2(epfBase * profile.epfEmployeePercent / 100.0) else 0.0
        val epfEr = if (profile.epfEnabled) round2(epfBase * profile.epfEmployerPercent / 100.0) else 0.0

        val (socsoEmp, socsoEr) = if (!profile.socsoEnabled) {
            0.0 to 0.0
        } else if (profile.socsoAutoEstimate) {
            estimateSocso(epfBase)
        } else {
            round2(profile.manualSocsoEmployeeRm) to round2(profile.manualSocsoEmployerRm)
        }

        val totalDeductions = round2(epfEmp + socsoEmp + advance)
        val netPay = (gross - totalDeductions).coerceAtLeast(0.0).let(::round2)
        val employerCost = round2(gross + epfEr + socsoEr)

        return CalculatedPayslip(
            displayName = auto.displayName,
            employeeKey = auto.employeeKey,
            monthKey = monthKey,
            monthLabel = monthLabel,
            auto = auto,
            profile = profile,
            effectiveBatteryRateRm = effRate,
            batteryUnits = batteryUnits,
            batteryPayRm = batteryPay,
            basicSalaryRm = round2(profile.basicSalaryRm),
            commissionRm = round2(profile.commissionRm),
            otHours = profile.otHours,
            otRatePerHourRm = round2(profile.otRatePerHourRm),
            otPayRm = otPay,
            extraRm = extra,
            otherExtraRm = otherExtra,
            medicalRm = medical,
            advanceRm = advance,
            grossPayRm = gross,
            epfWageBaseRm = epfBase,
            epfEmployeeRm = epfEmp,
            epfEmployerRm = epfEr,
            socsoEmployeeRm = socsoEmp,
            socsoEmployerRm = socsoEr,
            totalDeductionsRm = totalDeductions,
            netPayRm = netPay,
            totalEmployerCostRm = employerCost
        )
    }

    fun buildPayslipNote(branchName: String, p: CalculatedPayslip): String = buildString {
        appendLine("*PAYSLIP — $branchName*")
        appendLine("Month: ${p.monthLabel}")
        appendLine("Employee: *${p.displayName}*")
        appendLine()
        appendLine("*EARNINGS*")
        appendLine("• Basic Salary: ${ReportFormatter.formatRm(p.basicSalaryRm)}")
        appendLine("• Monthly Jobs (${p.batteryUnits} x ${ReportFormatter.formatRm(p.effectiveBatteryRateRm)}): ${ReportFormatter.formatRm(p.batteryPayRm)}")
        if (p.commissionRm > 0.0) appendLine("• Commission: ${ReportFormatter.formatRm(p.commissionRm)}")
        if (p.otPayRm > 0.0) appendLine("• OT (${formatHours(p.otHours)}h x ${ReportFormatter.formatRm(p.otRatePerHourRm)}): ${ReportFormatter.formatRm(p.otPayRm)}")
        if (p.extraRm > 0.0) appendLine("• Extra: ${ReportFormatter.formatRm(p.extraRm)}")
        if (p.otherExtraRm > 0.0) appendLine("• Other Extra: ${ReportFormatter.formatRm(p.otherExtraRm)}")
        if (p.medicalRm > 0.0) appendLine("• Medical Claim: ${ReportFormatter.formatRm(p.medicalRm)}")
        appendLine("*Gross Pay: ${ReportFormatter.formatRm(p.grossPayRm)}*")
        appendLine()
        appendLine("*DEDUCTIONS*")
        if (p.profile.epfEnabled) appendLine("• KWSP / EPF (${formatPct(p.profile.epfEmployeePercent)}%): -${ReportFormatter.formatRm(p.epfEmployeeRm)}")
        if (p.profile.socsoEnabled) appendLine("• SOCSO / PERKESO: -${ReportFormatter.formatRm(p.socsoEmployeeRm)}")
        if (p.advanceRm > 0.0) appendLine("• Advance: -${ReportFormatter.formatRm(p.advanceRm)}")
        appendLine("*Total Deductions: -${ReportFormatter.formatRm(p.totalDeductionsRm)}*")
        appendLine()
        appendLine("*NET TAKE-HOME PAY: ${ReportFormatter.formatRm(p.netPayRm)}*")
        if (p.epfEmployerRm > 0.0 || p.socsoEmployerRm > 0.0) {
            appendLine()
            appendLine("_Employer Contribution (not deducted):_")
            if (p.epfEmployerRm > 0.0) appendLine("• KWSP / EPF Er (${formatPct(p.profile.epfEmployerPercent)}%): ${ReportFormatter.formatRm(p.epfEmployerRm)}")
            if (p.socsoEmployerRm > 0.0) appendLine("• SOCSO Er: ${ReportFormatter.formatRm(p.socsoEmployerRm)}")
        }
    }.trim()

    fun buildSummaryNote(branchName: String, monthLabel: String, payslips: List<CalculatedPayslip>): String = buildString {
        appendLine("*PAYROLL SUMMARY — $branchName*")
        appendLine("Month: $monthLabel")
        appendLine("Employees: ${payslips.size}")
        appendLine()
        payslips.forEachIndexed { idx, p ->
            appendLine("${idx + 1}. *${p.displayName}* — Net: *${ReportFormatter.formatRm(p.netPayRm)}*")
            appendLine("   Gross ${ReportFormatter.formatRm(p.grossPayRm)} | Jobs ${p.batteryUnits} (${ReportFormatter.formatRm(p.batteryPayRm)}) | Ded -${ReportFormatter.formatRm(p.totalDeductionsRm)}")
            appendLine()
        }
        val totalGross = payslips.sumOf { it.grossPayRm }
        val totalNet = payslips.sumOf { it.netPayRm }
        val totalEpfEmp = payslips.sumOf { it.epfEmployeeRm }
        val totalEpfEr = payslips.sumOf { it.epfEmployerRm }
        val totalSocsoEmp = payslips.sumOf { it.socsoEmployeeRm }
        val totalSocsoEr = payslips.sumOf { it.socsoEmployerRm }
        val totalErCost = payslips.sumOf { it.totalEmployerCostRm }
        appendLine("*TOTALS*")
        appendLine("• Total Gross Pay: ${ReportFormatter.formatRm(totalGross)}")
        appendLine("• Total KWSP/EPF (Emp + Er): ${ReportFormatter.formatRm(totalEpfEmp + totalEpfEr)}")
        appendLine("• Total SOCSO (Emp + Er): ${ReportFormatter.formatRm(totalSocsoEmp + totalSocsoEr)}")
        appendLine("• Total Net Payable: *${ReportFormatter.formatRm(totalNet)}*")
        appendLine("• Total Employer Cost: *${ReportFormatter.formatRm(totalErCost)}*")
    }.trim()

    fun shiftMonthKey(monthKey: String, deltaMonths: Int): String {
        val parts = monthKey.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 1
        val total = (y * 12 + (m - 1)) + deltaMonths
        val ny = total / 12
        val nm = (total % 12) + 1
        return String.format(java.util.Locale.US, "%04d-%02d", ny, nm)
    }

    private fun formatHours(h: Double): String =
        if (h % 1.0 == 0.0) h.toLong().toString() else String.format(java.util.Locale.US, "%.1f", h)

    private fun formatPct(p: Double): String =
        if (p % 1.0 == 0.0) p.toLong().toString() else String.format(java.util.Locale.US, "%.1f", p)
}
