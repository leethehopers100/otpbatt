package com.example.data

import android.content.Context
import com.example.util.BuyTransactionRecord
import com.example.util.BuyTransactionStore
import com.example.util.BuyTransactionType
import com.example.util.PayrollStore
import com.example.util.RiderAttendanceRecord
import com.example.util.RiderAttendanceStore
import com.example.util.ScrapClearStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Seeds and resets an isolated, realistic Demo Mode workspace inside the local Room database
 * and BuyTransactionStore so visitors can test the full app as if it's already in daily use.
 * All edits work normally during the session and wipe back to the original snapshot on exit.
 */
object DemoDataSeeder {
    const val DEMO_BRANCH_ID = "demo_branch_bangi"
    const val DEMO_BRANCH_NAME = "DEMO BRANCH"

    private fun clearUserTables(db: LocalBattOpsDatabase, userId: String) {
        val sql = db.openHelper.writableDatabase
        listOf(
            "local_branches",
            "local_jobs",
            "local_stock_items",
            "local_stock_movements",
            "local_second_hand_items",
            "local_scrap_items",
            "local_rider_profiles",
            "local_riders",
            "local_warranty_claims"
        ).forEach { table ->
            sql.execSQL("DELETE FROM $table WHERE userId = ?", arrayOf(userId))
        }
    }

    suspend fun wipeAllDemoRows(context: Context, db: LocalBattOpsDatabase, userId: String) {
        withContext(Dispatchers.IO) {
            clearUserTables(db, userId)
            BuyTransactionStore.deleteForBranch(context, DEMO_BRANCH_ID)
            PayrollStore.deleteForBranch(context, DEMO_BRANCH_ID)
            ScrapClearStore.deleteForBranch(context, DEMO_BRANCH_ID)
            RiderAttendanceStore.deleteForBranch(context, DEMO_BRANCH_ID)
        }
    }

    suspend fun seedFreshDemo(context: Context, db: LocalBattOpsDatabase, userId: String) {
        withContext(Dispatchers.IO) {
            clearUserTables(db, userId)
            BuyTransactionStore.deleteForBranch(context, DEMO_BRANCH_ID)
            PayrollStore.deleteForBranch(context, DEMO_BRANCH_ID)
            ScrapClearStore.deleteForBranch(context, DEMO_BRANCH_ID)
            RiderAttendanceStore.deleteForBranch(context, DEMO_BRANCH_ID)
            seedDemoSnapshot(context, db, userId)
        }
    }

    suspend fun ensureDemoReady(context: Context, db: LocalBattOpsDatabase, userId: String) {
        withContext(Dispatchers.IO) {
            val existing = db.dao().getBranchById(DEMO_BRANCH_ID)
            if (existing == null || existing.userId != userId) {
                clearUserTables(db, userId)
                BuyTransactionStore.deleteForBranch(context, DEMO_BRANCH_ID)
                PayrollStore.deleteForBranch(context, DEMO_BRANCH_ID)
                ScrapClearStore.deleteForBranch(context, DEMO_BRANCH_ID)
                RiderAttendanceStore.deleteForBranch(context, DEMO_BRANCH_ID)
                seedDemoSnapshot(context, db, userId)
            }
        }
    }

    private suspend fun seedDemoSnapshot(
        context: Context,
        db: LocalBattOpsDatabase,
        userId: String
    ) {
        val dao = db.dao()
        val now = System.currentTimeMillis()
        val today = ReportFormatter.todayIsoDate()
        val yesterday = ReportFormatter.shiftIsoDate(today, -1)
        val twoDaysAgo = ReportFormatter.shiftIsoDate(today, -2)
        val monthLabel = ReportFormatter.isoDateToMonthLabel(today)
        val periodLabel = ReportFormatter.monthPeriodLabel(today)

        // 1. Branch
        dao.upsertBranch(
            LocalBranchEntity(
                id = DEMO_BRANCH_ID,
                userId = userId,
                branchName = DEMO_BRANCH_NAME,
                branchAddress = "Jalan Medan Bangi, Bandar Baru Bangi",
                branchPhone = "012-345 6789",
                reportDate = today,
                reportMonthLabel = monthLabel,
                batteriesSold = 18L,
                warrantyCount = 4L,
                freeWarrantyCount = 2L,
                jumpstartCount = 5L,
                troubleshootCount = 6L,
                chargingCount = 3L,
                secondHandCount = 4L,
                totalBatterySalesNote = 22L,
                createdAtMs = now - 86_400_000L * 10,
                updatedAtMs = now
            )
        )

        // 2. Rider Profiles
        dao.upsertRiderProfile(
            LocalRiderProfileEntity("demo_rider_ali", userId, DEMO_BRANCH_ID, "ALI", isWorking = true, createdAtMs = now, updatedAtMs = now)
        )
        dao.upsertRiderProfile(
            LocalRiderProfileEntity("demo_rider_hafiz", userId, DEMO_BRANCH_ID, "HAFIZ", isWorking = true, createdAtMs = now, updatedAtMs = now)
        )
        dao.upsertRiderProfile(
            LocalRiderProfileEntity("demo_rider_amir", userId, DEMO_BRANCH_ID, "AMIR", isWorking = false, createdAtMs = now, updatedAtMs = now)
        )

        // 3. Stock Items (NS40ZL AMARON GO has qty 1 + 1 Warranty Claim New = 2 in Share Closing Note)
        val stocks = listOf(
            LocalStockItemEntity("demo_stock_ns40zl_amaron", userId, DEMO_BRANCH_ID, "NS40ZL", 1L, "AMARON GO", 1L, 0L, 240.0, "", 2L, now, now),
            LocalStockItemEntity("demo_stock_ns40zl_camel", userId, DEMO_BRANCH_ID, "NS40ZL", 1L, "CAMEL", 4L, 0L, 195.0, "", 2L, now, now),
            LocalStockItemEntity("demo_stock_ns40zl_century", userId, DEMO_BRANCH_ID, "NS40ZL", 1L, "CENTURY", 3L, 0L, 215.0, "", 2L, now, now),
            LocalStockItemEntity("demo_stock_ns60_amaron", userId, DEMO_BRANCH_ID, "NS60", 2L, "AMARON HI-LIFE", 5L, 0L, 285.0, "", 2L, now, now),
            LocalStockItemEntity("demo_stock_ns60_century", userId, DEMO_BRANCH_ID, "NS60", 2L, "CENTURY MARATHONER", 2L, 1L, 250.0, "", 2L, now, now),
            LocalStockItemEntity("demo_stock_din55_amaron", userId, DEMO_BRANCH_ID, "DIN55", 3L, "AMARON PRO", 3L, 0L, 360.0, "", 2L, now, now),
            LocalStockItemEntity("demo_stock_din55_varta", userId, DEMO_BRANCH_ID, "DIN55", 3L, "VARTA", 1L, 0L, 390.0, "", 2L, now, now),
            LocalStockItemEntity("demo_stock_ns70_century", userId, DEMO_BRANCH_ID, "NS70", 4L, "CENTURY", 2L, 0L, 310.0, "", 2L, now, now)
        )
        stocks.forEach { dao.upsertStockItem(it) }

        // 4. 2nd-Hand Battery Stock
        listOf(
            LocalSecondHandEntity("demo_2h_ns40zl", userId, DEMO_BRANCH_ID, "NS40ZL", 3L, 1L, "3", "1 Floating", 1L, now, now),
            LocalSecondHandEntity("demo_2h_ns60", userId, DEMO_BRANCH_ID, "NS60", 2L, 0L, "2", "", 2L, now, now),
            LocalSecondHandEntity("demo_2h_din55", userId, DEMO_BRANCH_ID, "DIN55", 1L, 1L, "1", "1 Floating", 3L, now, now)
        ).forEach { dao.upsertSecondHand(it) }

        // 5. Scrap Inventory
        listOf(
            LocalScrapEntity("demo_scrap_ns40", userId, DEMO_BRANCH_ID, "NS40", 6L, monthLabel, 1L, now, now),
            LocalScrapEntity("demo_scrap_ns60", userId, DEMO_BRANCH_ID, "NS60", 5L, monthLabel, 2L, now, now),
            LocalScrapEntity("demo_scrap_din55", userId, DEMO_BRANCH_ID, "DIN55", 2L, monthLabel, 3L, now, now),
            LocalScrapEntity("demo_scrap_ns70", userId, DEMO_BRANCH_ID, "NS70", 1L, monthLabel, 4L, now, now)
        ).forEach { dao.upsertScrap(it) }

        // 6. Stock Movements
        listOf(
            LocalStockMovementEntity("demo_mov_1", userId, DEMO_BRANCH_ID, "demo_stock_ns60_amaron", "NS60", "AMARON HI-LIFE", MovementType.STOCK_IN.name, 5L, "AMARON MY", "INV-2601", "Restock batch", twoDaysAgo, now - 172_800_000L, now),
            LocalStockMovementEntity("demo_mov_2", userId, DEMO_BRANCH_ID, "demo_stock_ns40zl_amaron", "NS40ZL", "AMARON GO", MovementType.STOCK_OUT.name, -1L, "", "JOB", "Sold to WXY 4821", today, now - 3_600_000L, now),
            LocalStockMovementEntity("demo_mov_3", userId, DEMO_BRANCH_ID, "demo_stock_ns60_century", "NS60", "CENTURY MARATHONER", MovementType.WARRANTY_IN.name, 1L, "CENTURY BAT", "WR-441", "Warranty return hold", yesterday, now - 86_400_000L, now),
            LocalStockMovementEntity("demo_mov_4", userId, DEMO_BRANCH_ID, "demo_stock_din55_varta", "DIN55", "VARTA", MovementType.STOCK_OUT.name, -1L, "", "JOB", "Sold to BQP 1189", today, now - 1_800_000L, now)
        ).forEach { dao.insertStockMovement(it) }

        // 7. Jobs across today, yesterday & 2 days ago
        val jobs = listOf(
            // Today
            LocalJobEntity("demo_job_1", userId, DEMO_BRANCH_ID, today, "NS40ZL", "AMARON GO", JobType.BATTERY.name, 1L, "ALI", "demo_rider_ali", "demo_stock_ns40zl_amaron", 240.0, 0.0, 15.0, 0.0, "WXY 4821", "", "012-778 4412", "Trade-in NS40", PaymentMethod.CASH.name, "NS40", 1L, now - 10_800_000L, now),
            LocalJobEntity("demo_job_2", userId, DEMO_BRANCH_ID, today, "NS60", "AMARON HI-LIFE", JobType.BATTERY.name, 1L, "HAFIZ", "demo_rider_hafiz", "demo_stock_ns60_amaron", 285.0, 0.0, 20.0, 0.0, "VAB 9023", "", "019-334 5510", "Trade-in NS60", PaymentMethod.QR.name, "NS60", 1L, now - 7_200_000L, now),
            LocalJobEntity("demo_job_3", userId, DEMO_BRANCH_ID, today, "DIN55", "VARTA", JobType.BATTERY.name, 1L, "ALI", "demo_rider_ali", "demo_stock_din55_varta", 390.0, 0.0, 15.0, 0.0, "BQP 1189", "", "011-223 9981", "Delivery Seksyen 9", PaymentMethod.BANK.name, "", 0L, now - 5_400_000L, now),
            LocalJobEntity("demo_job_4", userId, DEMO_BRANCH_ID, today, "SERVICE", "TROUBLESHOOT", JobType.TROUBLESHOOT.name, 1L, "HAFIZ", "demo_rider_hafiz", "", 50.0, 0.0, 0.0, 0.0, "JRT 3310", "", "013-665 1204", "Alternator check OK", PaymentMethod.CASH.name, "", 0L, now - 3_600_000L, now),
            LocalJobEntity("demo_job_5", userId, DEMO_BRANCH_ID, today, "SERVICE", "JUMPSTART", JobType.JUMPSTART.name, 1L, "ALI", "demo_rider_ali", "", 60.0, 0.0, 0.0, 0.0, "VCH 7742", "", "016-210 8832", "Kajang town", PaymentMethod.QR.name, "", 0L, now - 1_800_000L, now),
            // Yesterday
            LocalJobEntity("demo_job_6", userId, DEMO_BRANCH_ID, yesterday, "NS60", "CENTURY MARATHONER", JobType.BATTERY.name, 1L, "ALI", "demo_rider_ali", "demo_stock_ns60_century", 250.0, 0.0, 10.0, 0.0, "PKL 2044", "", "012-409 1122", "Trade-in NS60", PaymentMethod.CASH.name, "NS60", 1L, now - 86_400_000L, now),
            LocalJobEntity("demo_job_7", userId, DEMO_BRANCH_ID, yesterday, "DIN55", "AMARON PRO", JobType.BATTERY.name, 1L, "HAFIZ", "demo_rider_hafiz", "demo_stock_din55_amaron", 360.0, 10.0, 15.0, 0.0, "WTR 6671", "", "017-512 9087", "Promo RM10 off", PaymentMethod.BANK.name, "", 0L, now - 82_800_000L, now),
            LocalJobEntity("demo_job_8", userId, DEMO_BRANCH_ID, yesterday, "SERVICE", "CHARGING", JobType.CHARGING.name, 1L, "HAFIZ", "demo_rider_hafiz", "", 30.0, 0.0, 0.0, 0.0, "BNA 5512", "", "018-331 4401", "Overnight charge", PaymentMethod.CASH.name, "", 0L, now - 79_200_000L, now),
            // Two days ago
            LocalJobEntity("demo_job_9", userId, DEMO_BRANCH_ID, twoDaysAgo, "NS40ZL", "CAMEL", JobType.BATTERY.name, 1L, "ALI", "demo_rider_ali", "demo_stock_ns40zl_camel", 195.0, 0.0, 10.0, 0.0, "VAA 7180", "", "014-882 3109", "Walk-out install", PaymentMethod.QR.name, "NS40", 1L, now - 172_800_000L, now),
            LocalJobEntity("demo_job_10", userId, DEMO_BRANCH_ID, twoDaysAgo, "NS40ZL", "2ND HAND", JobType.SECOND_HAND.name, 1L, "HAFIZ", "demo_rider_hafiz", "", 120.0, 0.0, 0.0, 0.0, "JQQ 1902", "", "011-776 5402", "1 month warranty", PaymentMethod.CASH.name, "", 0L, now - 169_200_000L, now)
        )
        jobs.forEach { dao.upsertJob(it) }

        // 8. Rider Daily Sales (aligned with jobs above)
        listOf(
            LocalRiderDailyEntity("demo_rd_ali_today", userId, DEMO_BRANCH_ID, "demo_rider_ali", "ALI", today, 690.0, 30.0, 0.0, 0.0, 0.0, 0L, 2L, 8L, periodLabel, now, now),
            LocalRiderDailyEntity("demo_rd_hafiz_today", userId, DEMO_BRANCH_ID, "demo_rider_hafiz", "HAFIZ", today, 335.0, 20.0, 0.0, 50.0, 0.0, 0L, 1L, 6L, periodLabel, now, now),
            LocalRiderDailyEntity("demo_rd_ali_yest", userId, DEMO_BRANCH_ID, "demo_rider_ali", "ALI", yesterday, 250.0, 10.0, 0.0, 0.0, 0.0, 0L, 1L, 2L, periodLabel, now - 86_400_000L, now),
            LocalRiderDailyEntity("demo_rd_hafiz_yest", userId, DEMO_BRANCH_ID, "demo_rider_hafiz", "HAFIZ", yesterday, 380.0, 15.0, 0.0, 0.0, 0.0, 0L, 1L, 2L, periodLabel, now - 86_400_000L, now),
            LocalRiderDailyEntity("demo_rd_ali_2d", userId, DEMO_BRANCH_ID, "demo_rider_ali", "ALI", twoDaysAgo, 195.0, 10.0, 0.0, 0.0, 0.0, 0L, 1L, 2L, periodLabel, now - 172_800_000L, now),
            LocalRiderDailyEntity("demo_rd_hafiz_2d", userId, DEMO_BRANCH_ID, "demo_rider_hafiz", "HAFIZ", twoDaysAgo, 120.0, 0.0, 0.0, 0.0, 0.0, 0L, 1L, 1L, periodLabel, now - 172_800_000L, now)
        ).forEach { dao.upsertRiderDaily(it) }

        // 9. Warranty Claims (including completed NEW_BATTERY for NS40ZL AMARON GO)
        listOf(
            LocalWarrantyClaimEntity(
                id = "demo_wc_1",
                userId = userId,
                branchId = DEMO_BRANCH_ID,
                date = today,
                batterySize = "NS40ZL",
                brandModel = "AMARON GO",
                claimType = WarrantyClaimType.NEW_BATTERY.name,
                deductedStockId = "demo_stock_ns40zl_amaron",
                status = WarrantyClaimStatus.REPLACED.name,
                customerPlate = "WKL 5521",
                customerName = "Azman",
                customerPhone = "017-882 3411",
                supplier = "AMARON MY",
                serialNo = "AM2604119",
                note = "Weak cranking — replaced new unit",
                createdAtMs = now - 6_000_000L,
                updatedAtMs = now
            ),
            LocalWarrantyClaimEntity(
                id = "demo_wc_2",
                userId = userId,
                branchId = DEMO_BRANCH_ID,
                date = yesterday,
                batterySize = "NS60",
                brandModel = "CENTURY MARATHONER",
                claimType = WarrantyClaimType.SUPPLIER_CLAIM.name,
                deductedStockId = "",
                status = WarrantyClaimStatus.PROGRESS_SUPPLIER.name,
                customerPlate = "BMM 8091",
                customerName = "Farah",
                customerPhone = "016-441 7823",
                supplier = "CENTURY BAT",
                serialNo = "CT2511882",
                note = "Sent to supplier for testing",
                createdAtMs = now - 86_400_000L,
                updatedAtMs = now
            ),
            LocalWarrantyClaimEntity(
                id = "demo_wc_3",
                userId = userId,
                branchId = DEMO_BRANCH_ID,
                date = today,
                batterySize = "DIN55",
                brandModel = "AMARON PRO",
                claimType = WarrantyClaimType.NEW_BATTERY.name,
                deductedStockId = "",
                status = WarrantyClaimStatus.PENDING.name,
                customerPlate = "VDE 2309",
                customerName = "Haziq",
                customerPhone = "012-901 6674",
                supplier = "AMARON MY",
                serialNo = "AM2605012",
                note = "Waiting customer drop-off",
                createdAtMs = now - 2_400_000L,
                updatedAtMs = now
            )
        ).forEach { dao.upsertWarrantyClaim(it) }

        // 10. Sample Buy / Expense records for Daily Cashflow & Scrap History
        BuyTransactionStore.add(
            context,
            BuyTransactionRecord(
                id = "demo_tx_scrap_1",
                branchId = DEMO_BRANCH_ID,
                date = today,
                type = BuyTransactionType.BUY_SCRAP,
                itemLabel = "NS60",
                quantity = 1L,
                amountRm = 35.0,
                paymentMethod = PaymentMethod.CASH.name,
                destinationLabel = "Scrap List",
                customerName = "Walk-in",
                note = "Demo scrap purchase"
            )
        )
        BuyTransactionStore.add(
            context,
            BuyTransactionRecord(
                id = "demo_tx_exp_1",
                branchId = DEMO_BRANCH_ID,
                date = today,
                type = BuyTransactionType.EXPENSE,
                itemLabel = "Topup",
                quantity = 1L,
                amountRm = 20.0,
                paymentMethod = PaymentMethod.CASH.name,
                destinationLabel = "Shop Expense",
                note = "Shop phone topup"
            )
        )
        BuyTransactionStore.add(
            context,
            BuyTransactionRecord(
                id = "demo_tx_exp_2",
                branchId = DEMO_BRANCH_ID,
                date = yesterday,
                type = BuyTransactionType.EXPENSE,
                itemLabel = "Petrol",
                quantity = 1L,
                amountRm = 30.0,
                paymentMethod = PaymentMethod.CASH.name,
                destinationLabel = "Shop Expense",
                note = "Rider petrol refill"
            )
        )

        // 11. Sample Rider Attendance records (Employer Panel -> Hours)
        RiderAttendanceStore.saveRecord(
            context,
            RiderAttendanceRecord(
                id = "demo_att_ali_today",
                branchId = DEMO_BRANCH_ID,
                riderProfileId = "demo_rider_ali",
                riderName = "ALI",
                date = today,
                clockInTime = "09:00",
                clockOutTime = "",
                note = "Morning shift"
            )
        )
        RiderAttendanceStore.saveRecord(
            context,
            RiderAttendanceRecord(
                id = "demo_att_hafiz_today",
                branchId = DEMO_BRANCH_ID,
                riderProfileId = "demo_rider_hafiz",
                riderName = "HAFIZ",
                date = today,
                clockInTime = "09:30",
                clockOutTime = "",
                note = "Morning shift"
            )
        )
        RiderAttendanceStore.saveRecord(
            context,
            RiderAttendanceRecord(
                id = "demo_att_ali_yest",
                branchId = DEMO_BRANCH_ID,
                riderProfileId = "demo_rider_ali",
                riderName = "ALI",
                date = yesterday,
                clockInTime = "09:00",
                clockOutTime = "18:15",
                note = "Completed shift"
            )
        )
        RiderAttendanceStore.saveRecord(
            context,
            RiderAttendanceRecord(
                id = "demo_att_hafiz_yest",
                branchId = DEMO_BRANCH_ID,
                riderProfileId = "demo_rider_hafiz",
                riderName = "HAFIZ",
                date = yesterday,
                clockInTime = "09:15",
                clockOutTime = "18:00",
                note = "Completed shift"
            )
        )
    }
}
