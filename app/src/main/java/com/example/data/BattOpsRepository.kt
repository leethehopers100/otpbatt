package com.example.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.Firebase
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

class BattOpsRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) : BattOpsDataSource {
    private val est = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun requireUid(expectedUid: String): String {
        val current = auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before accessing data.")
        check(current == expectedUid) { "Active account changed. Please try again." }
        return current
    }

    private fun userRoot(uid: String) = db.collection("users").document(uid)

    private fun <T> Flow<T>.logAndRethrow(uid: String, path: String, op: OperationType): Flow<T> =
        catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val toLog = fsError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    override fun observeBranches(userId: String): Flow<List<BranchSettings>> = flow {
        val path = "users/$userId/branches"
        emitAll(
            userRoot(userId).collection("branches")
                .snapshots()
                .map { snap ->
                    snap.toObjects(BranchSettings::class.java, est)
                        .sortedBy { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(userId, path, OperationType.LIST)
        )
    }

    override fun observeJobs(userId: String): Flow<List<DailyJob>> = flow {
        val path = "users/$userId/jobs"
        emitAll(
            userRoot(userId).collection("jobs")
                .snapshots()
                .map { snap ->
                    snap.toObjects(DailyJob::class.java, est)
                        .sortedWith(compareByDescending<DailyJob> { it.date }.thenByDescending { it.createdAt?.seconds ?: 0L })
                }
                .logAndRethrow(userId, path, OperationType.LIST)
        )
    }

    override fun observeStockItems(userId: String): Flow<List<StockItem>> = flow {
        val path = "users/$userId/stockItems"
        emitAll(
            userRoot(userId).collection("stockItems")
                .snapshots()
                .map { snap ->
                    snap.toObjects(StockItem::class.java, est)
                        .sortedWith(compareBy<StockItem> { it.groupOrder }.thenBy { it.variantName })
                }
                .logAndRethrow(userId, path, OperationType.LIST)
        )
    }

    override fun observeStockMovements(userId: String): Flow<List<StockMovement>> = flow {
        val path = "users/$userId/stockMovements"
        emitAll(
            userRoot(userId).collection("stockMovements")
                .snapshots()
                .map { snap ->
                    snap.toObjects(StockMovement::class.java, est)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(userId, path, OperationType.LIST)
        )
    }

    override fun observeSecondHandItems(userId: String): Flow<List<SecondHandItem>> = flow {
        val path = "users/$userId/secondHandItems"
        emitAll(
            userRoot(userId).collection("secondHandItems")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SecondHandItem::class.java, est)
                        .sortedBy { it.groupOrder }
                }
                .logAndRethrow(userId, path, OperationType.LIST)
        )
    }

    override fun observeScrapItems(userId: String): Flow<List<ScrapItem>> = flow {
        val path = "users/$userId/scrapItems"
        emitAll(
            userRoot(userId).collection("scrapItems")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ScrapItem::class.java, est)
                        .sortedBy { it.groupOrder }
                }
                .logAndRethrow(userId, path, OperationType.LIST)
        )
    }

    override fun observeRiderProfiles(userId: String): Flow<List<RiderProfile>> = flow {
        val path = "users/$userId/riderProfiles"
        emitAll(
            userRoot(userId).collection("riderProfiles")
                .snapshots()
                .map { snap ->
                    snap.documents.map { doc ->
                        RiderProfile(
                            id = doc.id,
                            userId = doc.getString("userId").orEmpty(),
                            branchId = doc.getString("branchId").orEmpty(),
                            name = doc.getString("name").orEmpty(),
                            isWorking = (doc.getBoolean("isWorking") == true) ||
                                (doc.getBoolean("working") == true),
                            createdAt = doc.getTimestamp("createdAt", est),
                            updatedAt = doc.getTimestamp("updatedAt", est)
                        )
                    }.sortedBy { it.name }
                }
                .logAndRethrow(userId, path, OperationType.LIST)
        )
    }

    override fun observeRiders(userId: String): Flow<List<RiderDailySales>> = flow {
        val path = "users/$userId/riders"
        emitAll(
            userRoot(userId).collection("riders")
                .snapshots()
                .map { snap ->
                    snap.toObjects(RiderDailySales::class.java, est)
                        .sortedByDescending { it.dailySalesRm }
                }
                .logAndRethrow(userId, path, OperationType.LIST)
        )
    }

    override fun observeWarrantyClaims(userId: String): Flow<List<WarrantyClaim>> = flow {
        val path = "users/$userId/warrantyClaims"
        emitAll(
            userRoot(userId).collection("warrantyClaims")
                .snapshots()
                .map { snap ->
                    snap.toObjects(WarrantyClaim::class.java, est)
                        .sortedWith(
                            compareByDescending<WarrantyClaim> { it.date }
                                .thenByDescending { it.createdAt?.seconds ?: 0L }
                        )
                }
                .logAndRethrow(userId, path, OperationType.LIST)
        )
    }

    private fun monthlyCounterField(jobType: JobType): String = when (jobType) {
        JobType.BATTERY -> "batteriesSold"
        JobType.WARRANTY -> "warrantyCount"
        JobType.FREE_WARRANTY -> "freeWarrantyCount"
        JobType.JUMPSTART -> "jumpstartCount"
        JobType.TROUBLESHOOT -> "troubleshootCount"
        JobType.CHARGING -> "chargingCount"
        JobType.SECOND_HAND -> "secondHandCount"
    }

    private fun monthlyCounterValue(branch: BranchSettings, jobType: JobType): Long = when (jobType) {
        JobType.BATTERY -> branch.batteriesSold
        JobType.WARRANTY -> branch.warrantyCount
        JobType.FREE_WARRANTY -> branch.freeWarrantyCount
        JobType.JUMPSTART -> branch.jumpstartCount
        JobType.TROUBLESHOOT -> branch.troubleshootCount
        JobType.CHARGING -> branch.chargingCount
        JobType.SECOND_HAND -> branch.secondHandCount
    }

    private fun sanitizeBranchDocId(name: String): String {
        val clean = name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').take(40)
        return "branch_${clean.ifEmpty { "main" }}_${System.currentTimeMillis() % 10000}"
    }

    override suspend fun saveBranch(
        userId: String,
        branch: BranchSettings,
        existingId: String?
    ): Result<String> {
        val path = "users/$userId/branches"
        return try {
            val uid = requireUid(userId)
            val name = branch.branchName.trim().uppercase().take(60)
            require(name.isNotEmpty()) { "Branch name is required." }

            val col = userRoot(uid).collection("branches")
            val targetId = if (existingId.isNullOrBlank()) sanitizeBranchDocId(name) else existingId
            val docRef = col.document(targetId)
            val payload = mutableMapOf<String, Any>(
                "branchName" to name,
                "branchAddress" to branch.branchAddress.trim().take(200),
                "branchPhone" to branch.branchPhone.trim().take(40),
                "reportDate" to branch.reportDate.trim().take(20).ifEmpty { BangiSeedData.REPORT_DATE },
                "reportMonthLabel" to branch.reportMonthLabel.trim().take(30).ifEmpty { ReportFormatter.isoDateToMonthLabel(branch.reportDate) },
                "batteriesSold" to branch.batteriesSold.coerceIn(0L, 100000L),
                "warrantyCount" to branch.warrantyCount.coerceIn(0L, 100000L),
                "freeWarrantyCount" to branch.freeWarrantyCount.coerceIn(0L, 100000L),
                "jumpstartCount" to branch.jumpstartCount.coerceIn(0L, 100000L),
                "troubleshootCount" to branch.troubleshootCount.coerceIn(0L, 100000L),
                "chargingCount" to branch.chargingCount.coerceIn(0L, 100000L),
                "secondHandCount" to branch.secondHandCount.coerceIn(0L, 100000L),
                "totalBatterySalesNote" to branch.totalBatterySalesNote.coerceIn(0L, 100000L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(payload).await()
            } else {
                payload["userId"] = uid
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            }
            Result.success(targetId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (existingId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteBranch(userId: String, branchId: String): Result<Unit> {
        val path = "users/$userId/branches/$branchId"
        return try {
            val uid = requireUid(userId)
            userRoot(uid).collection("branches").document(branchId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun saveRiderProfile(
        userId: String,
        branchId: String,
        name: String,
        existingProfileId: String?
    ): Result<String> {
        val path = "users/$userId/riderProfiles"
        return try {
            val uid = requireUid(userId)
            val cleanName = name.trim().uppercase().take(50)
            require(cleanName.isNotEmpty()) { "Rider name is required." }

            val col = userRoot(uid).collection("riderProfiles")
            val docRef = if (existingProfileId.isNullOrBlank()) col.document() else col.document(existingProfileId)
            val batch = db.batch()

            if (existingProfileId.isNullOrBlank()) {
                batch.set(
                    docRef,
                    mapOf(
                        "userId" to uid,
                        "branchId" to branchId,
                        "name" to cleanName,
                        "isWorking" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                val oldSnap = docRef.get().await()
                val oldName = oldSnap.getString("name").orEmpty()
                batch.update(
                    docRef,
                    mapOf(
                        "name" to cleanName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                // Propagate rename to matching daily rider records and jobs
                val riderDocs = userRoot(uid).collection("riders").get().await().documents
                riderDocs.forEach { d ->
                    val pId = d.getString("riderProfileId").orEmpty()
                    val rName = d.getString("riderName").orEmpty()
                    val bId = d.getString("branchId").orEmpty()
                    val sameBranch = bId == branchId || (bId.isEmpty() && branchId == BangiSeedData.DEFAULT_BRANCH_ID)
                    if (sameBranch && (pId == existingProfileId || (oldName.isNotBlank() && rName.equals(oldName, ignoreCase = true)))) {
                        batch.update(
                            d.reference,
                            mapOf(
                                "riderName" to cleanName,
                                "riderProfileId" to existingProfileId,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
                val jobDocs = userRoot(uid).collection("jobs").get().await().documents
                jobDocs.forEach { d ->
                    val pId = d.getString("riderProfileId").orEmpty()
                    val rName = d.getString("riderName").orEmpty()
                    val bId = d.getString("branchId").orEmpty()
                    val sameBranch = bId == branchId || (bId.isEmpty() && branchId == BangiSeedData.DEFAULT_BRANCH_ID)
                    if (sameBranch && (pId == existingProfileId || (oldName.isNotBlank() && rName.equals(oldName, ignoreCase = true)))) {
                        batch.update(
                            d.reference,
                            mapOf(
                                "riderName" to cleanName,
                                "riderProfileId" to existingProfileId,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
            }
            batch.commit().await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (existingProfileId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteRiderProfile(
        userId: String,
        profileId: String,
        riderName: String,
        branchId: String
    ): Result<Unit> {
        val path = "users/$userId/riderProfiles/$profileId"
        return try {
            val uid = requireUid(userId)
            val batch = db.batch()
            batch.delete(userRoot(uid).collection("riderProfiles").document(profileId))
            val riderDocs = userRoot(uid).collection("riders").get().await().documents
            riderDocs.forEach { d ->
                val pId = d.getString("riderProfileId").orEmpty()
                val rName = d.getString("riderName").orEmpty()
                val bId = d.getString("branchId").orEmpty()
                val sameBranch = bId == branchId || (bId.isEmpty() && branchId == BangiSeedData.DEFAULT_BRANCH_ID)
                if (sameBranch && (pId == profileId || rName.equals(riderName, ignoreCase = true))) {
                    batch.delete(d.reference)
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun saveJobSynced(
        userId: String,
        branch: BranchSettings,
        job: DailyJob,
        existingJob: DailyJob?,
        deductStockItem: StockItem?,
        syncToRider: Boolean,
        syncMonthly: Boolean,
        currentRidersForBranch: List<RiderDailySales>
    ): Result<Unit> {
        val path = "users/$userId/jobs"
        return try {
            val uid = requireUid(userId)
            val branchId = branch.id.ifBlank { BangiSeedData.DEFAULT_BRANCH_ID }
            val size = job.batterySize.trim().take(40)
            val brand = job.brandModel.trim().take(60)
            val riderName = job.riderName.trim().uppercase().take(50).ifEmpty { "WALK-IN" }
            val qty = job.quantity.coerceIn(1L, 1000L)
            val amount = job.amountRm.coerceIn(0.0, 1000000.0)
            val discount = job.discountRm.coerceIn(0.0, 1000000.0)
            val extra = job.extraRm.coerceIn(0.0, 100000.0)
            val otherExtra = job.otherExtraRm.coerceIn(0.0, 100000.0)
            val netAmount = (amount - discount).coerceAtLeast(0.0)
            val date = job.date.trim().take(20).ifEmpty { BangiSeedData.REPORT_DATE }

            require(size.isNotEmpty()) { "Battery size is required." }
            require(brand.isNotEmpty()) { "Brand / model is required." }

            val col = userRoot(uid).collection("jobs")
            val docRef = if (existingJob == null || existingJob.id.isBlank()) col.document() else col.document(existingJob.id)
            val linkedStockId = if (existingJob == null) {
                deductStockItem?.id.orEmpty()
            } else {
                existingJob.stockItemId
            }

            val scrapCat = job.scrapCategory.trim().uppercase().take(50)
            val scrapQtyVal = if (scrapCat.isNotEmpty()) job.scrapQty.coerceIn(0L, 1000L) else 0L
            val paymentVal = job.paymentMethod.trim().take(30)

            val payload = mutableMapOf<String, Any>(
                "branchId" to branchId,
                "date" to date,
                "batterySize" to size,
                "brandModel" to brand,
                "jobType" to job.parsedJobType.name,
                "quantity" to qty,
                "riderName" to riderName,
                "riderProfileId" to job.riderProfileId.take(128),
                "stockItemId" to linkedStockId.take(128),
                "amountRm" to amount,
                "discountRm" to discount,
                "extraRm" to extra,
                "otherExtraRm" to otherExtra,
                "customerPlate" to job.customerPlate.trim().uppercase().take(30),
                "customerName" to job.customerName.trim().take(80),
                "customerPhone" to job.customerPhone.trim().take(30),
                "note" to job.note.trim().take(400),
                "paymentMethod" to paymentVal,
                "scrapCategory" to if (scrapQtyVal > 0L) scrapCat else "",
                "scrapQty" to scrapQtyVal,
                "warrantyMonths" to job.warrantyMonths.coerceIn(0L, 120L),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val scrapCol = userRoot(uid).collection("scrapItems")
            val oldScrapCat = existingJob?.scrapCategory?.trim()?.uppercase()?.take(50).orEmpty()
            val oldScrapQty = if (oldScrapCat.isNotEmpty()) existingJob?.scrapQty?.coerceIn(0L, 1000L) ?: 0L else 0L
            val needsScrapSync = (scrapQtyVal > 0L && scrapCat.isNotEmpty()) || (oldScrapQty > 0L && oldScrapCat.isNotEmpty())
            val scrapDocs = if (needsScrapSync) {
                scrapCol.get().await().documents.filter { d ->
                    val b = d.getString("branchId").orEmpty()
                    b == branchId || (branchId == BangiSeedData.DEFAULT_BRANCH_ID && b.isBlank())
                }
            } else emptyList()

            val batch = db.batch()
            if (existingJob == null) {
                payload["userId"] = uid
                payload["createdAt"] = FieldValue.serverTimestamp()
                batch.set(docRef, payload)

                // 1. Atomic stock deduction + movement log (read fresh snapshot to avoid stale overwrites)
                if (deductStockItem != null && deductStockItem.id.isNotBlank()) {
                    val stockRef = userRoot(uid).collection("stockItems").document(deductStockItem.id)
                    val stockSnap = stockRef.get().await()
                    val currentQty = if (stockSnap.exists()) (stockSnap.getLong("quantity") ?: deductStockItem.quantity) else deductStockItem.quantity
                    val newQty = (currentQty - qty).coerceIn(0L, 10000L)
                    val curDetail = if (stockSnap.exists()) stockSnap.getString("displayDetail").orEmpty() else deductStockItem.displayDetail
                    val stockUpdate = mutableMapOf<String, Any>(
                        "quantity" to newQty,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (curDetail.any(Char::isDigit)) {
                        stockUpdate["displayDetail"] = ""
                    }
                    batch.update(stockRef, stockUpdate)
                    val movRef = userRoot(uid).collection("stockMovements").document()
                    batch.set(
                        movRef,
                        mapOf(
                            "userId" to uid,
                            "branchId" to branchId,
                            "stockItemId" to deductStockItem.id,
                            "groupName" to (if (stockSnap.exists()) stockSnap.getString("groupName") ?: deductStockItem.groupName else deductStockItem.groupName).take(50),
                            "variantName" to (if (stockSnap.exists()) stockSnap.getString("variantName") ?: deductStockItem.variantName else deductStockItem.variantName).take(80),
                            "movementType" to MovementType.STOCK_OUT.name,
                            "quantityDelta" to (-qty),
                            "supplier" to "",
                            "referenceNo" to "JOB",
                            "note" to "${job.parsedJobType.shortLabel} by $riderName",
                            "date" to date,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                // 1b. Auto-add Scrap trade-in to branch Scrap inventory
                if (scrapCat.isNotEmpty() && scrapQtyVal > 0L) {
                    val matchedScrap = scrapDocs.firstOrNull {
                        it.getString("categoryName").orEmpty().trim().equals(scrapCat, ignoreCase = true)
                    }
                    if (matchedScrap != null) {
                        val curScrap = matchedScrap.getLong("quantity") ?: 0L
                        batch.update(
                            scrapCol.document(matchedScrap.id),
                            mapOf(
                                "quantity" to (curScrap + scrapQtyVal).coerceIn(0L, 100000L),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    } else {
                        val maxOrder = scrapDocs.maxOfOrNull { it.getLong("groupOrder") ?: 0L } ?: 0L
                        batch.set(
                            scrapCol.document(),
                            mapOf(
                                "userId" to uid,
                                "branchId" to branchId,
                                "categoryName" to scrapCat,
                                "quantity" to scrapQtyVal.coerceIn(0L, 100000L),
                                "monthLabel" to branch.reportMonthLabel.ifBlank { ReportFormatter.isoDateToMonthLabel(date) }.take(30),
                                "groupOrder" to (maxOrder + 1L).coerceIn(0L, 500L),
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }

                // 2. Atomic Rider daily sales, jobs & extras sync
                // Only Cash, QR Pay, and Bank Transfer count toward rider dailySalesRm.
                val riderNetAmount = if (PaymentMethod.countsForRiderSales(job.paymentMethod)) netAmount else 0.0
                if (syncToRider && riderName != "WALK-IN") {
                    val existingRider = currentRidersForBranch.firstOrNull {
                        it.reportDate == date &&
                            ((job.riderProfileId.isNotBlank() && it.riderProfileId == job.riderProfileId) ||
                                it.riderName.equals(riderName, ignoreCase = true))
                    }
                    val countsAsBatteryJob = job.parsedJobType.deductsNewStockByDefault || job.parsedJobType == JobType.SECOND_HAND
                    val jobDelta = if (countsAsBatteryJob) qty else 0L
                    if (existingRider != null && existingRider.id.isNotBlank()) {
                        batch.update(
                            userRoot(uid).collection("riders").document(existingRider.id),
                            mapOf(
                                "dailySalesRm" to (existingRider.dailySalesRm + riderNetAmount).coerceIn(0.0, 1000000.0),
                                "extraRm" to (existingRider.extraRm + extra).coerceIn(0.0, 100000.0),
                                "otherExtraRm" to (existingRider.otherExtraRm + otherExtra).coerceIn(0.0, 100000.0),
                                "dailyBatteryJobs" to (existingRider.dailyBatteryJobs + jobDelta).coerceIn(0L, 500L),
                                "monthlyJobs" to (existingRider.monthlyJobs + jobDelta).coerceIn(0L, 5000L),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    } else {
                        // Store only this day's increment in monthlyJobs; cumulative monthly totals sum across the month.
                        val newRiderRef = userRoot(uid).collection("riders").document()
                        batch.set(
                            newRiderRef,
                            mapOf(
                                "userId" to uid,
                                "branchId" to branchId,
                                "riderProfileId" to job.riderProfileId.take(128),
                                "riderName" to riderName,
                                "reportDate" to date,
                                "dailySalesRm" to riderNetAmount,
                                "extraRm" to extra,
                                "otherExtraRm" to otherExtra,
                                "advanceRm" to 0.0,
                                "medicalRm" to 0.0,
                                "leaveDays" to 0L,
                                "dailyBatteryJobs" to jobDelta,
                                "monthlyJobs" to jobDelta.coerceIn(0L, 5000L),
                                "monthlyPeriodLabel" to ReportFormatter.monthPeriodLabel(date),
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }

                // 3. Atomic Branch monthly report sync (auto-rollover cleanly when entering a newer month)
                if (syncMonthly && branch.id.isNotBlank()) {
                    val branchRef = userRoot(uid).collection("branches").document(branch.id)
                    val branchSnap = branchRef.get().await()
                    if (branchSnap.exists()) {
                        val storedMonthLabel = branchSnap.getString("reportMonthLabel").orEmpty().ifBlank { branch.reportMonthLabel }
                        val field = monthlyCounterField(job.parsedJobType)
                        val jobYearMonth = date.take(7)
                        val storedYearMonth = ReportFormatter.monthLabelToYearMonth(storedMonthLabel)
                        val jobMonthLabel = ReportFormatter.isoDateToMonthLabel(date)
                        val countsAsBatteryJob = job.parsedJobType.deductsNewStockByDefault || job.parsedJobType == JobType.SECOND_HAND

                        val isForwardNewMonth = jobYearMonth.length == 7 &&
                            storedYearMonth.length == 7 &&
                            jobYearMonth > storedYearMonth
                        val isPastOlderMonth = jobYearMonth.length == 7 &&
                            storedYearMonth.length == 7 &&
                            jobYearMonth < storedYearMonth

                        if (isForwardNewMonth) {
                            val updates = mutableMapOf<String, Any>(
                                "reportDate" to date,
                                "reportMonthLabel" to jobMonthLabel.take(30),
                                "batteriesSold" to 0L,
                                "warrantyCount" to 0L,
                                "freeWarrantyCount" to 0L,
                                "jumpstartCount" to 0L,
                                "troubleshootCount" to 0L,
                                "chargingCount" to 0L,
                                "secondHandCount" to 0L,
                                "totalBatterySalesNote" to if (countsAsBatteryJob) qty.coerceIn(0L, 100000L) else 0L,
                                field to qty.coerceIn(0L, 100000L),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                            batch.update(branchRef, updates)
                        } else if (!isPastOlderMonth) {
                            val curCount = branchSnap.getLong(field) ?: monthlyCounterValue(branch, job.parsedJobType)
                            val curTotalNote = branchSnap.getLong("totalBatterySalesNote") ?: branch.totalBatterySalesNote
                            val newCount = (curCount + qty).coerceIn(0L, 100000L)
                            val updates = mutableMapOf<String, Any>(
                                field to newCount,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                            if (countsAsBatteryJob) {
                                updates["totalBatterySalesNote"] = (curTotalNote + qty).coerceIn(0L, 100000L)
                            }
                            batch.update(branchRef, updates)
                        }
                    }
                }
            } else {
                batch.update(docRef, payload)
                // Adjust rider delta if same rider & date on edit (Cash/QR/Bank only for dailySalesRm)
                val riderNetAmount = if (PaymentMethod.countsForRiderSales(job.paymentMethod)) netAmount else 0.0
                val oldRiderNetAmount = if (PaymentMethod.countsForRiderSales(existingJob.paymentMethod)) existingJob.netAmountRm else 0.0
                val qtyDiff = qty - existingJob.quantity
                val rmDiff = riderNetAmount - oldRiderNetAmount
                val extraDiff = extra - existingJob.extraRm
                val otherExtraDiff = otherExtra - existingJob.otherExtraRm
                val oldCountsAsBatteryJob = existingJob.parsedJobType.deductsNewStockByDefault || existingJob.parsedJobType == JobType.SECOND_HAND
                val newCountsAsBatteryJob = job.parsedJobType.deductsNewStockByDefault || job.parsedJobType == JobType.SECOND_HAND
                val oldJobDelta = if (oldCountsAsBatteryJob) existingJob.quantity else 0L
                val newJobDelta = if (newCountsAsBatteryJob) qty else 0L
                val jobDeltaDiff = newJobDelta - oldJobDelta
                val typeChanged = existingJob.parsedJobType != job.parsedJobType
                val sameRiderAndDate = existingJob.date == date &&
                    existingJob.riderName.equals(riderName, ignoreCase = true)

                if (syncToRider) {
                    if (sameRiderAndDate) {
                        if (jobDeltaDiff != 0L || rmDiff != 0.0 || extraDiff != 0.0 || otherExtraDiff != 0.0) {
                            val matchedRider = currentRidersForBranch.firstOrNull {
                                it.reportDate == date &&
                                    ((job.riderProfileId.isNotBlank() && it.riderProfileId == job.riderProfileId) ||
                                        it.riderName.equals(riderName, ignoreCase = true))
                            }
                            if (matchedRider != null && matchedRider.id.isNotBlank()) {
                                batch.update(
                                    userRoot(uid).collection("riders").document(matchedRider.id),
                                    mapOf(
                                        "dailySalesRm" to (matchedRider.dailySalesRm + rmDiff).coerceIn(0.0, 1000000.0),
                                        "extraRm" to (matchedRider.extraRm + extraDiff).coerceIn(0.0, 100000.0),
                                        "otherExtraRm" to (matchedRider.otherExtraRm + otherExtraDiff).coerceIn(0.0, 100000.0),
                                        "dailyBatteryJobs" to (matchedRider.dailyBatteryJobs + jobDeltaDiff).coerceIn(0L, 500L),
                                        "monthlyJobs" to (matchedRider.monthlyJobs + jobDeltaDiff).coerceIn(0L, 5000L),
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                )
                            }
                        }
                    } else {
                        // Rider or date changed: reverse from old rider, apply to new rider
                        if (existingJob.riderName.isNotBlank() && !existingJob.riderName.equals("WALK-IN", ignoreCase = true)) {
                            val oldRider = currentRidersForBranch.firstOrNull {
                                it.reportDate == existingJob.date &&
                                    ((existingJob.riderProfileId.isNotBlank() && it.riderProfileId == existingJob.riderProfileId) ||
                                        it.riderName.equals(existingJob.riderName, ignoreCase = true))
                            }
                            if (oldRider != null && oldRider.id.isNotBlank()) {
                                batch.update(
                                    userRoot(uid).collection("riders").document(oldRider.id),
                                    mapOf(
                                        "dailySalesRm" to (oldRider.dailySalesRm - oldRiderNetAmount).coerceIn(0.0, 1000000.0),
                                        "extraRm" to (oldRider.extraRm - existingJob.extraRm).coerceIn(0.0, 100000.0),
                                        "otherExtraRm" to (oldRider.otherExtraRm - existingJob.otherExtraRm).coerceIn(0.0, 100000.0),
                                        "dailyBatteryJobs" to (oldRider.dailyBatteryJobs - oldJobDelta).coerceIn(0L, 500L),
                                        "monthlyJobs" to (oldRider.monthlyJobs - oldJobDelta).coerceIn(0L, 5000L),
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                )
                            }
                        }
                        if (riderName != "WALK-IN") {
                            val newRider = currentRidersForBranch.firstOrNull {
                                it.reportDate == date &&
                                    ((job.riderProfileId.isNotBlank() && it.riderProfileId == job.riderProfileId) ||
                                        it.riderName.equals(riderName, ignoreCase = true))
                            }
                            if (newRider != null && newRider.id.isNotBlank()) {
                                batch.update(
                                    userRoot(uid).collection("riders").document(newRider.id),
                                    mapOf(
                                        "dailySalesRm" to (newRider.dailySalesRm + riderNetAmount).coerceIn(0.0, 1000000.0),
                                        "extraRm" to (newRider.extraRm + extra).coerceIn(0.0, 100000.0),
                                        "otherExtraRm" to (newRider.otherExtraRm + otherExtra).coerceIn(0.0, 100000.0),
                                        "dailyBatteryJobs" to (newRider.dailyBatteryJobs + newJobDelta).coerceIn(0L, 500L),
                                        "monthlyJobs" to (newRider.monthlyJobs + newJobDelta).coerceIn(0L, 5000L),
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                )
                            } else {
                                val newRiderRef = userRoot(uid).collection("riders").document()
                                batch.set(
                                    newRiderRef,
                                    mapOf(
                                        "userId" to uid,
                                        "branchId" to branchId,
                                        "riderProfileId" to job.riderProfileId.take(128),
                                        "riderName" to riderName,
                                        "reportDate" to date,
                                        "dailySalesRm" to riderNetAmount,
                                        "extraRm" to extra,
                                        "otherExtraRm" to otherExtra,
                                        "advanceRm" to 0.0,
                                        "medicalRm" to 0.0,
                                        "leaveDays" to 0L,
                                        "dailyBatteryJobs" to newJobDelta,
                                        "monthlyJobs" to newJobDelta.coerceIn(0L, 5000L),
                                        "monthlyPeriodLabel" to ReportFormatter.monthPeriodLabel(date),
                                        "createdAt" to FieldValue.serverTimestamp(),
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                )
                            }
                        }
                    }
                }
                // Keep branch monthly counters & totalBatterySalesNote in sync on edit (respecting month boundaries)
                val monthChangedOnEdit = existingJob.date.take(7) != date.take(7)
                if (syncMonthly && branch.id.isNotBlank() && (qtyDiff != 0L || typeChanged || monthChangedOnEdit)) {
                    val branchRef = userRoot(uid).collection("branches").document(branch.id)
                    val branchSnap = branchRef.get().await()
                    if (branchSnap.exists()) {
                        val storedMonthLabel = branchSnap.getString("reportMonthLabel").orEmpty().ifBlank { branch.reportMonthLabel }
                        val storedYearMonth = ReportFormatter.monthLabelToYearMonth(storedMonthLabel)
                        val oldYearMonth = existingJob.date.take(7)
                        val newYearMonth = date.take(7)
                        val newMonthLabel = ReportFormatter.isoDateToMonthLabel(date)
                        val unknownMonth = storedYearMonth.isBlank()
                        val oldMatchesStored = oldYearMonth.length == 7 && storedYearMonth.length == 7 && oldYearMonth == storedYearMonth
                        val newMatchesStored = newYearMonth.length == 7 && storedYearMonth.length == 7 && newYearMonth == storedYearMonth
                        val isForwardNewMonth = newYearMonth.length == 7 && storedYearMonth.length == 7 && newYearMonth > storedYearMonth

                        fun curCounter(type: JobType): Long {
                            val f = monthlyCounterField(type)
                            return branchSnap.getLong(f) ?: monthlyCounterValue(branch, type)
                        }
                        val curTotalNote = branchSnap.getLong("totalBatterySalesNote") ?: branch.totalBatterySalesNote

                        when {
                            isForwardNewMonth -> {
                                val field = monthlyCounterField(job.parsedJobType)
                                val updates = mutableMapOf<String, Any>(
                                    "reportDate" to date,
                                    "reportMonthLabel" to newMonthLabel.take(30),
                                    "batteriesSold" to 0L,
                                    "warrantyCount" to 0L,
                                    "freeWarrantyCount" to 0L,
                                    "jumpstartCount" to 0L,
                                    "troubleshootCount" to 0L,
                                    "chargingCount" to 0L,
                                    "secondHandCount" to 0L,
                                    "totalBatterySalesNote" to if (newCountsAsBatteryJob) qty.coerceIn(0L, 100000L) else 0L,
                                    field to qty.coerceIn(0L, 100000L),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                                batch.update(branchRef, updates)
                            }
                            unknownMonth || (oldMatchesStored && newMatchesStored) -> {
                                if (qtyDiff != 0L || typeChanged) {
                                    val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
                                    if (!typeChanged) {
                                        val field = monthlyCounterField(job.parsedJobType)
                                        updates[field] = (curCounter(job.parsedJobType) + qtyDiff).coerceIn(0L, 100000L)
                                    } else {
                                        val oldField = monthlyCounterField(existingJob.parsedJobType)
                                        val newField = monthlyCounterField(job.parsedJobType)
                                        updates[oldField] = (curCounter(existingJob.parsedJobType) - existingJob.quantity).coerceIn(0L, 100000L)
                                        updates[newField] = (curCounter(job.parsedJobType) + qty).coerceIn(0L, 100000L)
                                    }
                                    if (jobDeltaDiff != 0L) {
                                        updates["totalBatterySalesNote"] = (curTotalNote + jobDeltaDiff).coerceIn(0L, 100000L)
                                    }
                                    batch.update(branchRef, updates)
                                }
                            }
                            oldMatchesStored && !newMatchesStored -> {
                                val oldField = monthlyCounterField(existingJob.parsedJobType)
                                val updates = mutableMapOf<String, Any>(
                                    oldField to (curCounter(existingJob.parsedJobType) - existingJob.quantity).coerceIn(0L, 100000L),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                                if (oldCountsAsBatteryJob) {
                                    updates["totalBatterySalesNote"] = (curTotalNote - existingJob.quantity).coerceIn(0L, 100000L)
                                }
                                batch.update(branchRef, updates)
                            }
                            !oldMatchesStored && newMatchesStored -> {
                                val newField = monthlyCounterField(job.parsedJobType)
                                val updates = mutableMapOf<String, Any>(
                                    newField to (curCounter(job.parsedJobType) + qty).coerceIn(0L, 100000L),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                                if (newCountsAsBatteryJob) {
                                    updates["totalBatterySalesNote"] = (curTotalNote + qty).coerceIn(0L, 100000L)
                                }
                                batch.update(branchRef, updates)
                            }
                        }
                    }
                }
                // Adjust stock diff if linked stock item exists
                if (qtyDiff != 0L && existingJob.stockItemId.isNotBlank()) {
                    val stockRef = userRoot(uid).collection("stockItems").document(existingJob.stockItemId)
                    val stockSnap = stockRef.get().await()
                    if (stockSnap.exists()) {
                        val cur = stockSnap.getLong("quantity") ?: 0L
                        val curDetail = stockSnap.getString("displayDetail").orEmpty()
                        val updatedQty = (cur - qtyDiff).coerceIn(0L, 10000L)
                        val stockUpdate = mutableMapOf<String, Any>(
                            "quantity" to updatedQty,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        if (curDetail.any(Char::isDigit)) {
                            stockUpdate["displayDetail"] = ""
                        }
                        batch.update(stockRef, stockUpdate)
                        val movRef = userRoot(uid).collection("stockMovements").document()
                        batch.set(
                            movRef,
                            mapOf(
                                "userId" to uid,
                                "branchId" to branchId,
                                "stockItemId" to existingJob.stockItemId,
                                "groupName" to (stockSnap.getString("groupName") ?: size).take(50),
                                "variantName" to (stockSnap.getString("variantName") ?: brand).take(80),
                                "movementType" to if (qtyDiff > 0) MovementType.STOCK_OUT.name else MovementType.STOCK_IN.name,
                                "quantityDelta" to (-qtyDiff),
                                "supplier" to "",
                                "referenceNo" to "JOB-EDIT",
                                "note" to "Job qty updated ($riderName)",
                                "date" to date,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
                // Sync Scrap diff on edit
                val newScrapCat = if (scrapQtyVal > 0L) scrapCat else ""
                if (oldScrapCat.equals(newScrapCat, ignoreCase = true)) {
                    val scrapDiff = scrapQtyVal - oldScrapQty
                    if (scrapDiff != 0L && newScrapCat.isNotEmpty()) {
                        val matchedScrap = scrapDocs.firstOrNull {
                            it.getString("categoryName").orEmpty().trim().equals(newScrapCat, ignoreCase = true)
                        }
                        if (matchedScrap != null) {
                            val curScrap = matchedScrap.getLong("quantity") ?: 0L
                            batch.update(
                                scrapCol.document(matchedScrap.id),
                                mapOf(
                                    "quantity" to (curScrap + scrapDiff).coerceIn(0L, 100000L),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        } else if (scrapDiff > 0L) {
                            val maxOrder = scrapDocs.maxOfOrNull { it.getLong("groupOrder") ?: 0L } ?: 0L
                            batch.set(
                                scrapCol.document(),
                                mapOf(
                                    "userId" to uid,
                                    "branchId" to branchId,
                                    "categoryName" to newScrapCat,
                                    "quantity" to scrapDiff.coerceIn(0L, 100000L),
                                    "monthLabel" to branch.reportMonthLabel.ifBlank { ReportFormatter.isoDateToMonthLabel(date) }.take(30),
                                    "groupOrder" to (maxOrder + 1L).coerceIn(0L, 500L),
                                    "createdAt" to FieldValue.serverTimestamp(),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                    }
                } else {
                    if (oldScrapCat.isNotEmpty() && oldScrapQty > 0L) {
                        val oldDoc = scrapDocs.firstOrNull {
                            it.getString("categoryName").orEmpty().trim().equals(oldScrapCat, ignoreCase = true)
                        }
                        if (oldDoc != null) {
                            val curScrap = oldDoc.getLong("quantity") ?: 0L
                            batch.update(
                                scrapCol.document(oldDoc.id),
                                mapOf(
                                    "quantity" to (curScrap - oldScrapQty).coerceIn(0L, 100000L),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                    }
                    if (newScrapCat.isNotEmpty() && scrapQtyVal > 0L) {
                        val newDoc = scrapDocs.firstOrNull {
                            it.getString("categoryName").orEmpty().trim().equals(newScrapCat, ignoreCase = true)
                        }
                        if (newDoc != null) {
                            val curScrap = newDoc.getLong("quantity") ?: 0L
                            batch.update(
                                scrapCol.document(newDoc.id),
                                mapOf(
                                    "quantity" to (curScrap + scrapQtyVal).coerceIn(0L, 100000L),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        } else {
                            val maxOrder = scrapDocs.maxOfOrNull { it.getLong("groupOrder") ?: 0L } ?: 0L
                            batch.set(
                                scrapCol.document(),
                                mapOf(
                                    "userId" to uid,
                                    "branchId" to branchId,
                                    "categoryName" to newScrapCat,
                                    "quantity" to scrapQtyVal.coerceIn(0L, 100000L),
                                    "monthLabel" to branch.reportMonthLabel.ifBlank { ReportFormatter.isoDateToMonthLabel(date) }.take(30),
                                    "groupOrder" to (maxOrder + 1L).coerceIn(0L, 500L),
                                    "createdAt" to FieldValue.serverTimestamp(),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                    }
                }
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (existingJob == null) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteJobSynced(
        userId: String,
        branch: BranchSettings,
        job: DailyJob,
        currentRidersForBranch: List<RiderDailySales>
    ): Result<Unit> {
        val path = "users/$userId/jobs/${job.id}"
        return try {
            val uid = requireUid(userId)
            val branchId = branch.id.ifBlank { BangiSeedData.DEFAULT_BRANCH_ID }
            require(job.id.isNotBlank()) { "Job ID cannot be blank." }
            val batch = db.batch()
            batch.delete(userRoot(uid).collection("jobs").document(job.id))

            // Restore stock if this job was linked to a stock item
            if (job.stockItemId.isNotBlank()) {
                val stockRef = userRoot(uid).collection("stockItems").document(job.stockItemId)
                val snap = stockRef.get().await()
                if (snap.exists()) {
                    val cur = snap.getLong("quantity") ?: 0L
                    val curDetail = snap.getString("displayDetail").orEmpty()
                    val stockUpdate = mutableMapOf<String, Any>(
                        "quantity" to (cur + job.quantity).coerceIn(0L, 10000L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (curDetail.any(Char::isDigit)) {
                        stockUpdate["displayDetail"] = ""
                    }
                    batch.update(stockRef, stockUpdate)
                    val movRef = userRoot(uid).collection("stockMovements").document()
                    batch.set(
                        movRef,
                        mapOf(
                            "userId" to uid,
                            "branchId" to branchId,
                            "stockItemId" to job.stockItemId,
                            "groupName" to (snap.getString("groupName") ?: job.batterySize).take(50),
                            "variantName" to (snap.getString("variantName") ?: job.brandModel).take(80),
                            "movementType" to MovementType.STOCK_IN.name,
                            "quantityDelta" to job.quantity,
                            "supplier" to "",
                            "referenceNo" to "JOB-DEL",
                            "note" to "Restored from deleted job (${job.riderName})",
                            "date" to job.date,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            // Reverse rider job count, sales & extras
            val matchedRider = currentRidersForBranch.firstOrNull {
                it.reportDate == job.date &&
                    ((job.riderProfileId.isNotBlank() && it.riderProfileId == job.riderProfileId) ||
                        it.riderName.equals(job.riderName, ignoreCase = true))
            }
            if (matchedRider != null && matchedRider.id.isNotBlank()) {
                val countsAsBatteryJob = job.parsedJobType.deductsNewStockByDefault || job.parsedJobType == JobType.SECOND_HAND
                val delta = if (countsAsBatteryJob) job.quantity else 0L
                val riderRmDelta = if (PaymentMethod.countsForRiderSales(job.paymentMethod)) job.netAmountRm else 0.0
                batch.update(
                    userRoot(uid).collection("riders").document(matchedRider.id),
                    mapOf(
                        "dailySalesRm" to (matchedRider.dailySalesRm - riderRmDelta).coerceIn(0.0, 1000000.0),
                        "extraRm" to (matchedRider.extraRm - job.extraRm).coerceIn(0.0, 100000.0),
                        "otherExtraRm" to (matchedRider.otherExtraRm - job.otherExtraRm).coerceIn(0.0, 100000.0),
                        "dailyBatteryJobs" to (matchedRider.dailyBatteryJobs - delta).coerceIn(0L, 500L),
                        "monthlyJobs" to (matchedRider.monthlyJobs - delta).coerceIn(0L, 5000L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            // Reverse branch monthly counter only if deleted job belongs to the stored report month
            if (branch.id.isNotBlank()) {
                val branchRef = userRoot(uid).collection("branches").document(branch.id)
                val branchSnap = branchRef.get().await()
                if (branchSnap.exists()) {
                    val storedMonthLabel = branchSnap.getString("reportMonthLabel").orEmpty().ifBlank { branch.reportMonthLabel }
                    val storedYearMonth = ReportFormatter.monthLabelToYearMonth(storedMonthLabel)
                    val jobYearMonth = job.date.take(7)
                    val matchesStoredMonth = storedYearMonth.isBlank() ||
                        (jobYearMonth.length == 7 && jobYearMonth == storedYearMonth)
                    if (matchesStoredMonth) {
                        val field = monthlyCounterField(job.parsedJobType)
                        val curCount = branchSnap.getLong(field) ?: monthlyCounterValue(branch, job.parsedJobType)
                        val curTotalNote = branchSnap.getLong("totalBatterySalesNote") ?: branch.totalBatterySalesNote
                        val newCount = (curCount - job.quantity).coerceIn(0L, 100000L)
                        val updates = mutableMapOf<String, Any>(
                            field to newCount,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        val countsAsBatteryJob = job.parsedJobType.deductsNewStockByDefault || job.parsedJobType == JobType.SECOND_HAND
                        if (countsAsBatteryJob) {
                            updates["totalBatterySalesNote"] = (curTotalNote - job.quantity).coerceIn(0L, 100000L)
                        }
                        batch.update(branchRef, updates)
                    }
                }
            }

            // Reverse auto-added Scrap if this job logged a scrap trade-in
            val scrapCat = job.scrapCategory.trim().uppercase()
            if (scrapCat.isNotEmpty() && job.scrapQty > 0L) {
                val scrapCol = userRoot(uid).collection("scrapItems")
                val matchedScrap = scrapCol.get().await().documents.firstOrNull { d ->
                    val b = d.getString("branchId").orEmpty()
                    val sameBranch = b == branchId || (branchId == BangiSeedData.DEFAULT_BRANCH_ID && b.isBlank())
                    sameBranch && d.getString("categoryName").orEmpty().trim().equals(scrapCat, ignoreCase = true)
                }
                if (matchedScrap != null) {
                    val curScrap = matchedScrap.getLong("quantity") ?: 0L
                    batch.update(
                        scrapCol.document(matchedScrap.id),
                        mapOf(
                            "quantity" to (curScrap - job.scrapQty).coerceIn(0L, 100000L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun saveStockItem(
        userId: String,
        branchId: String,
        activeDate: String,
        item: StockItem,
        existing: StockItem?
    ): Result<Unit> {
        val path = "users/$userId/stockItems"
        return try {
            val uid = requireUid(userId)
            val group = item.groupName.trim().take(50)
            val variant = item.variantName.trim().take(80)
            require(group.isNotEmpty()) { "Category group is required." }
            require(variant.isNotEmpty()) { "Brand / variant is required." }

            val col = userRoot(uid).collection("stockItems")
            val docRef = if (existing == null || existing.id.isBlank()) col.document() else col.document(existing.id)
            val newQty = item.quantity.coerceIn(0L, 10000L)
            val newWarranty = item.warrantyQty.coerceIn(0L, 10000L)

            val payload = mutableMapOf<String, Any>(
                "branchId" to branchId,
                "groupName" to group,
                "groupOrder" to item.groupOrder.coerceIn(0L, 500L),
                "variantName" to variant,
                "quantity" to newQty,
                "warrantyQty" to newWarranty,
                "displayDetail" to item.displayDetail.trim().take(120),
                "lowStockThreshold" to item.lowStockThreshold.coerceIn(0L, 100L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val price = item.unitPriceRm
            if (price != null && price >= 0.0) {
                payload["unitPriceRm"] = price.coerceIn(0.0, 100000.0)
            } else if (existing != null && existing.unitPriceRm != null) {
                payload["unitPriceRm"] = FieldValue.delete()
            }

            val batch = db.batch()
            if (existing == null) {
                payload["userId"] = uid
                payload["createdAt"] = FieldValue.serverTimestamp()
                batch.set(docRef, payload)
                if (newQty > 0L) {
                    val movRef = userRoot(uid).collection("stockMovements").document()
                    batch.set(
                        movRef,
                        mapOf(
                            "userId" to uid,
                            "branchId" to branchId,
                            "stockItemId" to docRef.id,
                            "groupName" to group,
                            "variantName" to variant,
                            "movementType" to MovementType.STOCK_IN.name,
                            "quantityDelta" to newQty,
                            "supplier" to "",
                            "referenceNo" to "OPENING",
                            "note" to "Initial SKU stock entry",
                            "date" to activeDate,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            } else {
                batch.update(docRef, payload)
                val diff = newQty - existing.quantity
                if (diff != 0L) {
                    val movRef = userRoot(uid).collection("stockMovements").document()
                    batch.set(
                        movRef,
                        mapOf(
                            "userId" to uid,
                            "branchId" to branchId,
                            "stockItemId" to existing.id,
                            "groupName" to group,
                            "variantName" to variant,
                            "movementType" to MovementType.ADJUST.name,
                            "quantityDelta" to diff,
                            "supplier" to "",
                            "referenceNo" to "EDIT",
                            "note" to "Manual edit (${existing.quantity} → $newQty)",
                            "date" to activeDate,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                val wDiff = newWarranty - existing.warrantyQty
                if (wDiff > 0L) {
                    val movRef = userRoot(uid).collection("stockMovements").document()
                    batch.set(
                        movRef,
                        mapOf(
                            "userId" to uid,
                            "branchId" to branchId,
                            "stockItemId" to existing.id,
                            "groupName" to group,
                            "variantName" to variant,
                            "movementType" to MovementType.WARRANTY_IN.name,
                            "quantityDelta" to wDiff,
                            "supplier" to "",
                            "referenceNo" to "WARR",
                            "note" to "Warranty stock updated",
                            "date" to activeDate,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (existing == null) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteStockItem(userId: String, stockItemId: String): Result<Unit> {
        val path = "users/$userId/stockItems/$stockItemId"
        return try {
            val uid = requireUid(userId)
            require(stockItemId.isNotBlank()) { "Stock item ID cannot be blank." }
            userRoot(uid).collection("stockItems").document(stockItemId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun reorderStockItems(
        userId: String,
        orderUpdates: List<Pair<String, Long>>
    ): Result<Unit> {
        val path = "users/$userId/stockItems"
        return try {
            val uid = requireUid(userId)
            if (orderUpdates.isEmpty()) return Result.success(Unit)
            val col = userRoot(uid).collection("stockItems")
            orderUpdates.chunked(350).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (itemId, newOrder) ->
                    if (itemId.isNotBlank()) {
                        batch.update(
                            col.document(itemId),
                            mapOf(
                                "groupOrder" to newOrder.coerceIn(0L, 500L),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun renameStockGroup(
        userId: String,
        branchId: String,
        oldGroupName: String,
        newGroupName: String,
        itemsInGroup: List<StockItem>
    ): Result<Int> {
        val path = "users/$userId/stockItems"
        return try {
            val uid = requireUid(userId)
            val cleanOld = oldGroupName.trim()
            val cleanNew = newGroupName.trim().take(50)
            require(cleanOld.isNotBlank() && cleanNew.isNotBlank()) { "Group name cannot be empty." }
            if (cleanOld == cleanNew || itemsInGroup.isEmpty()) return Result.success(0)
            val col = userRoot(uid).collection("stockItems")
            itemsInGroup.chunked(350).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { item ->
                    if (item.id.isNotBlank()) {
                        batch.update(
                            col.document(item.id),
                            mapOf(
                                "groupName" to cleanNew,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
                batch.commit().await()
            }
            Result.success(itemsInGroup.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun splitSlashStockItems(
        userId: String,
        branchId: String,
        allBranchItems: List<StockItem>
    ): Result<Int> {
        val path = "users/$userId/stockItems"
        return try {
            val uid = requireUid(userId)
            val col = userRoot(uid).collection("stockItems")
            val existingKeys = allBranchItems
                .map { "${it.groupName.trim().lowercase()}|${it.variantName.trim().lowercase()}" }
                .toMutableSet()

            val operations = mutableListOf<(com.google.firebase.firestore.WriteBatch) -> Unit>()
            var splitCount = 0

            allBranchItems.forEach { item ->
                if (item.id.isBlank()) return@forEach
                if (!StockNameHelper.needsSplit(item.groupName, item.variantName)) return@forEach
                val pairs = StockNameHelper.expandPairs(item.groupName, item.variantName)
                if (pairs.size < 2) return@forEach
                val (firstGroup, firstVariant) = pairs.first()
                operations.add { batch ->
                    batch.update(
                        col.document(item.id),
                        mapOf(
                            "groupName" to firstGroup,
                            "variantName" to firstVariant,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                existingKeys.add("${firstGroup.lowercase()}|${firstVariant.lowercase()}")

                pairs.drop(1).forEach { (g, v) ->
                    val key = "${g.lowercase()}|${v.lowercase()}"
                    if (existingKeys.add(key)) {
                        val newDoc = col.document()
                        val payload = mutableMapOf<String, Any>(
                            "userId" to uid,
                            "branchId" to branchId,
                            "groupName" to g,
                            "groupOrder" to item.groupOrder.coerceIn(0L, 500L),
                            "variantName" to v,
                            "quantity" to 0L,
                            "warrantyQty" to 0L,
                            "displayDetail" to "",
                            "lowStockThreshold" to item.lowStockThreshold.coerceIn(0L, 100L),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        val price = item.unitPriceRm
                        if (price != null && price >= 0.0) {
                            payload["unitPriceRm"] = price.coerceIn(0.0, 100000.0)
                        }
                        operations.add { batch ->
                            batch.set(newDoc, payload)
                        }
                    }
                }
                splitCount++
            }

            operations.chunked(350).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { op -> op(batch) }
                batch.commit().await()
            }
            Result.success(splitCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun adjustStockQuantitySynced(
        userId: String,
        branchId: String,
        activeDate: String,
        item: StockItem,
        delta: Long
    ): Result<Unit> {
        val path = "users/$userId/stockItems/${item.id}"
        return try {
            val uid = requireUid(userId)
            require(item.id.isNotBlank()) { "Stock item ID cannot be blank." }
            val stockRef = userRoot(uid).collection("stockItems").document(item.id)
            val snap = stockRef.get().await()
            val curQty = if (snap.exists()) (snap.getLong("quantity") ?: item.quantity) else item.quantity
            val curDetail = if (snap.exists()) snap.getString("displayDetail").orEmpty() else item.displayDetail
            val newQty = (curQty + delta).coerceIn(0L, 10000L)
            val actualDelta = newQty - curQty
            if (actualDelta == 0L) return Result.success(Unit)

            val stockUpdate = mutableMapOf<String, Any>(
                "quantity" to newQty,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (curDetail.any(Char::isDigit)) {
                stockUpdate["displayDetail"] = ""
            }
            val batch = db.batch()
            batch.update(stockRef, stockUpdate)
            val movRef = userRoot(uid).collection("stockMovements").document()
            batch.set(
                movRef,
                mapOf(
                    "userId" to uid,
                    "branchId" to branchId,
                    "stockItemId" to item.id,
                    "groupName" to item.groupName.take(50),
                    "variantName" to item.variantName.take(80),
                    "movementType" to if (actualDelta > 0) MovementType.STOCK_IN.name else MovementType.STOCK_OUT.name,
                    "quantityDelta" to actualDelta,
                    "supplier" to "",
                    "referenceNo" to "QUICK",
                    "note" to "Quick stock adjustment",
                    "date" to activeDate,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun recordStockMovement(
        userId: String,
        branchId: String,
        item: StockItem,
        type: MovementType,
        qtyAbs: Long,
        supplier: String,
        referenceNo: String,
        note: String,
        date: String
    ): Result<Unit> {
        val path = "users/$userId/stockMovements"
        return try {
            val uid = requireUid(userId)
            require(item.id.isNotBlank()) { "Please select a battery SKU." }
            val safeQty = qtyAbs.coerceIn(1L, 10000L)
            val delta = when (type) {
                MovementType.STOCK_OUT -> -safeQty
                MovementType.ADJUST -> 0L
                else -> safeQty
            }
            val loggedNote = if (type == MovementType.ADJUST) {
                val base = note.trim()
                listOf(
                    "Hold In Progress ($safeQty unit${if (safeQty == 1L) "" else "s"})",
                    base
                ).filter { it.isNotBlank() }.joinToString(" • ").take(200)
            } else {
                note.trim().take(200)
            }

            val batch = db.batch()
            if (type != MovementType.ADJUST) {
                val stockRef = userRoot(uid).collection("stockItems").document(item.id)
                val snap = stockRef.get().await()
                val curQty = if (snap.exists()) (snap.getLong("quantity") ?: item.quantity) else item.quantity
                val curWarr = if (snap.exists()) (snap.getLong("warrantyQty") ?: item.warrantyQty) else item.warrantyQty
                val curDetail = if (snap.exists()) snap.getString("displayDetail").orEmpty() else item.displayDetail
                val updateMap = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
                when (type) {
                    MovementType.WARRANTY_IN -> {
                        updateMap["warrantyQty"] = (curWarr + safeQty).coerceIn(0L, 10000L)
                    }
                    else -> {
                        updateMap["quantity"] = (curQty + delta).coerceIn(0L, 10000L)
                        if (curDetail.any(Char::isDigit)) {
                            updateMap["displayDetail"] = ""
                        }
                    }
                }
                batch.update(stockRef, updateMap)
            }

            val movRef = userRoot(uid).collection("stockMovements").document()
            batch.set(
                movRef,
                mapOf(
                    "userId" to uid,
                    "branchId" to branchId,
                    "stockItemId" to item.id,
                    "groupName" to item.groupName.take(50),
                    "variantName" to item.variantName.take(80),
                    "movementType" to type.name,
                    "quantityDelta" to delta,
                    "supplier" to supplier.trim().take(80),
                    "referenceNo" to referenceNo.trim().take(60),
                    "note" to loggedNote,
                    "date" to date.trim().take(20).ifEmpty { BangiSeedData.REPORT_DATE },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun importStockBatch(
        userId: String,
        branchId: String,
        activeDate: String,
        rows: List<ParsedStockRow>,
        existingBranchStock: List<StockItem>,
        mode: StockImportMode,
        sourceLabel: String
    ): Result<Int> {
        val path = "users/$userId/stockItems"
        return try {
            val uid = requireUid(userId)
            val validRows = rows.filter { it.groupName.isNotBlank() && it.variantName.isNotBlank() }
            require(validRows.isNotEmpty()) { "No valid stock items to import." }

            // Deduplicate in exact uploaded file order (latest duplicate wins value)
            val uploadedMap = LinkedHashMap<Pair<String, String>, ParsedStockRow>()
            validRows.forEach { row ->
                val group = row.groupName.trim().take(50)
                val variant = row.variantName.trim().take(80)
                uploadedMap[group.lowercase() to variant.lowercase()] = row.copy(
                    groupName = group,
                    variantName = variant
                )
            }

            // Track existing items in this branch by normalized (group, variant)
            val existingMap = mutableMapOf<Pair<String, String>, StockItem>()
            val existingById = mutableListOf<StockItem>()
            existingBranchStock.forEach { item ->
                if (item.id.isNotBlank()) {
                    existingById.add(item)
                    existingMap[item.groupName.trim().lowercase() to item.variantName.trim().lowercase()] = item
                }
            }

            val col = userRoot(uid).collection("stockItems")
            val movCol = userRoot(uid).collection("stockMovements")
            val safeSource = sourceLabel.take(40)
            val syncNote = "Synced from $safeSource"
            val removeNote = "Removed — not in $safeSource"

            var batch = db.batch()
            var ops = 0
            suspend fun flushIfNeeded(force: Boolean = false) {
                if (ops > 0 && (force || ops >= 350)) {
                    batch.commit().await()
                    batch = db.batch()
                    ops = 0
                }
            }

            var processedCount = 0
            val matchedExistingIds = mutableSetOf<String>()

            uploadedMap.entries.forEachIndexed { idx, (key, row) ->
                val group = row.groupName
                val variant = row.variantName
                val safeQty = row.quantity.coerceIn(0L, 10000L)
                val safeWarranty = row.warrantyQty.coerceIn(0L, 10000L)
                val fileOrder = (idx + 1L).coerceIn(0L, 500L)
                val existing = existingMap[key]

                if (existing != null && existing.id.isNotBlank() && matchedExistingIds.add(existing.id)) {
                    val delta = safeQty - existing.quantity
                    val updates = mutableMapOf<String, Any>(
                        "groupName" to group,
                        "variantName" to variant,
                        "groupOrder" to fileOrder,
                        "quantity" to safeQty,
                        "warrantyQty" to safeWarranty,
                        "displayDetail" to row.displayDetail.take(120),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    row.unitPriceRm?.let { p ->
                        if (p >= 0.0) updates["unitPriceRm"] = p.coerceIn(0.0, 100000.0)
                    }
                    batch.update(col.document(existing.id), updates)
                    ops++

                    if (delta != 0L) {
                        batch.set(
                            movCol.document(),
                            mapOf(
                                "userId" to uid,
                                "branchId" to branchId,
                                "stockItemId" to existing.id,
                                "groupName" to group,
                                "variantName" to variant,
                                "movementType" to MovementType.ADJUST.name,
                                "quantityDelta" to delta.coerceIn(-10000L, 10000L),
                                "supplier" to "",
                                "referenceNo" to "SYNC",
                                "note" to syncNote,
                                "date" to activeDate,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        ops++
                    }
                } else {
                    val docRef = col.document()
                    val payload = mutableMapOf<String, Any>(
                        "userId" to uid,
                        "branchId" to branchId,
                        "groupName" to group,
                        "groupOrder" to fileOrder,
                        "variantName" to variant,
                        "quantity" to safeQty,
                        "warrantyQty" to safeWarranty,
                        "displayDetail" to row.displayDetail.take(120),
                        "lowStockThreshold" to 1L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    row.unitPriceRm?.let { p ->
                        if (p >= 0.0) payload["unitPriceRm"] = p.coerceIn(0.0, 100000.0)
                    }
                    batch.set(docRef, payload)
                    ops++

                    if (safeQty > 0L) {
                        batch.set(
                            movCol.document(),
                            mapOf(
                                "userId" to uid,
                                "branchId" to branchId,
                                "stockItemId" to docRef.id,
                                "groupName" to group,
                                "variantName" to variant,
                                "movementType" to MovementType.ADJUST.name,
                                "quantityDelta" to safeQty,
                                "supplier" to "",
                                "referenceNo" to "SYNC",
                                "note" to syncNote,
                                "date" to activeDate,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        ops++
                    }
                }
                processedCount++
                flushIfNeeded()
            }

            // Delete existing stock items in this branch that are NOT in the uploaded file
            existingById.forEach { existing ->
                if (existing.id !in matchedExistingIds) {
                    batch.delete(col.document(existing.id))
                    ops++
                    if (existing.quantity > 0L) {
                        batch.set(
                            movCol.document(),
                            mapOf(
                                "userId" to uid,
                                "branchId" to branchId,
                                "stockItemId" to existing.id,
                                "groupName" to existing.groupName,
                                "variantName" to existing.variantName,
                                "movementType" to MovementType.ADJUST.name,
                                "quantityDelta" to (-existing.quantity).coerceIn(-10000L, 10000L),
                                "supplier" to "",
                                "referenceNo" to "SYNC",
                                "note" to removeNote,
                                "date" to activeDate,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        ops++
                    }
                    flushIfNeeded()
                }
            }

            flushIfNeeded(force = true)
            Result.success(processedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun importDailyReport(
        userId: String,
        branch: BranchSettings,
        targetDate: String,
        report: ParsedDailyReport,
        sourceLabel: String,
        existingBranchJobsForDate: List<DailyJob>,
        existingBranchStock: List<StockItem>,
        existingBranchSecondHand: List<SecondHandItem>,
        existingBranchScrap: List<ScrapItem>,
        existingBranchRiderProfiles: List<RiderProfile>,
        existingBranchRiderRecords: List<RiderDailySales>
    ): Result<String> {
        val path = "users/$userId"
        return try {
            val uid = requireUid(userId)
            val branchId = branch.id
            require(branchId.isNotBlank()) { "Please select a branch first." }
            val safeDate = targetDate.trim().take(20).ifEmpty { ReportFormatter.todayIsoDate() }
            val todayIso = ReportFormatter.todayIsoDate()
            val isPastDate = safeDate < todayIso
            val monthKey = safeDate.take(7)
            val monthLabel = report.reportMonthLabel?.takeIf { it.isNotBlank() }
                ?: ReportFormatter.isoDateToMonthLabel(safeDate).ifBlank { branch.reportMonthLabel }
            val defaultPeriodLabel = ReportFormatter.monthPeriodLabel(safeDate)

            val root = userRoot(uid)
            var batch = db.batch()
            var ops = 0
            suspend fun flushIfNeeded(force: Boolean = false) {
                if (ops > 0 && (force || ops >= 350)) {
                    batch.commit().await()
                    batch = db.batch()
                    ops = 0
                }
            }

            val summaryParts = mutableListOf<String>()

            // 1. Overall Sales Report & Branch Month Metadata
            if (report.monthlySummary != null || report.totalBatterySalesNote != null || !report.reportMonthLabel.isNullOrBlank()) {
                val updates = mutableMapOf<String, Any>(
                    "reportDate" to if (isPastDate && branch.reportDate > safeDate) branch.reportDate else safeDate,
                    "reportMonthLabel" to (if (isPastDate && branch.reportDate > safeDate) branch.reportMonthLabel else monthLabel).take(30),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                report.monthlySummary?.let { m ->
                    updates["batteriesSold"] = m.batteriesSold.coerceIn(0L, 100000L)
                    updates["warrantyCount"] = m.warrantyCount.coerceIn(0L, 100000L)
                    updates["freeWarrantyCount"] = m.freeWarrantyCount.coerceIn(0L, 100000L)
                    updates["jumpstartCount"] = m.jumpstartCount.coerceIn(0L, 100000L)
                    updates["troubleshootCount"] = m.troubleshootCount.coerceIn(0L, 100000L)
                    updates["chargingCount"] = m.chargingCount.coerceIn(0L, 100000L)
                    updates["secondHandCount"] = m.secondHandCount.coerceIn(0L, 100000L)
                }
                report.totalBatterySalesNote?.let { note ->
                    updates["totalBatterySalesNote"] = note.coerceIn(0L, 100000L)
                }
                batch.update(root.collection("branches").document(branchId), updates)
                ops++
                if (report.monthlySummary != null) {
                    summaryParts.add("Sales")
                }
            }

            // 2. Daily Job List (replace jobs on targetDate)
            if (report.hasJobsSection) {
                val jobsCol = root.collection("jobs")
                existingBranchJobsForDate
                    .filter { it.date == safeDate && it.id.isNotBlank() }
                    .forEach { oldJob ->
                        batch.delete(jobsCol.document(oldJob.id))
                        ops++
                        flushIfNeeded()
                    }
                report.jobs.forEach { j ->
                    val size = j.batterySize.trim().take(40).ifBlank { j.jobType.shortLabel }
                    val brand = j.brandModel.trim().take(80)
                    batch.set(
                        jobsCol.document(),
                        mapOf(
                            "userId" to uid,
                            "branchId" to branchId,
                            "date" to safeDate,
                            "batterySize" to size,
                            "brandModel" to brand,
                            "jobType" to j.jobType.name,
                            "quantity" to j.quantity.coerceIn(1L, 100L),
                            "riderName" to "WALK-IN",
                            "riderProfileId" to "",
                            "stockItemId" to "",
                            "amountRm" to 0.0,
                            "discountRm" to 0.0,
                            "extraRm" to 0.0,
                            "otherExtraRm" to 0.0,
                            "customerPlate" to "",
                            "customerName" to "",
                            "customerPhone" to "",
                            "note" to "Imported from ${sourceLabel.take(40)}",
                            "paymentMethod" to "",
                            "scrapCategory" to "",
                            "scrapQty" to 0L,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    ops++
                    flushIfNeeded()
                }
                summaryParts.add("${report.jobs.size} jobs")
            }

            // 3. Second-Hand Battery List (only update when report date is today/same day)
            if (!isPastDate && report.hasSecondHandSection) {
                val shCol = root.collection("secondHandItems")
                existingBranchSecondHand.forEach { old ->
                    if (old.id.isNotBlank()) {
                        batch.delete(shCol.document(old.id))
                        ops++
                        flushIfNeeded()
                    }
                }
                report.secondHandRows.forEachIndexed { idx, row ->
                    batch.set(
                        shCol.document(),
                        mapOf(
                            "userId" to uid,
                            "branchId" to branchId,
                            "sizeCode" to row.sizeCode.trim().take(40),
                            "quantity" to row.quantity.coerceIn(0L, 10000L),
                            "floatingQty" to row.floatingQty.coerceIn(0L, 10000L),
                            "detailText" to row.detailText.trim().take(120),
                            "floatingNote" to row.floatingNote.trim().take(80),
                            "groupOrder" to (idx + 1L),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    ops++
                    flushIfNeeded()
                }
                summaryParts.add("${report.secondHandRows.size} 2nd-hand")
            }

            // 4. Scrap Report (only update when report date is today/same day)
            if (!isPastDate && report.hasScrapSection) {
                val scrapCol = root.collection("scrapItems")
                existingBranchScrap.forEach { old ->
                    if (old.id.isNotBlank()) {
                        batch.delete(scrapCol.document(old.id))
                        ops++
                        flushIfNeeded()
                    }
                }
                report.scrapRows.forEachIndexed { idx, row ->
                    batch.set(
                        scrapCol.document(),
                        mapOf(
                            "userId" to uid,
                            "branchId" to branchId,
                            "categoryName" to row.categoryName.trim().take(50),
                            "quantity" to row.quantity.coerceIn(0L, 100000L),
                            "monthLabel" to monthLabel.take(40),
                            "groupOrder" to (idx + 1L),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    ops++
                    flushIfNeeded()
                }
                summaryParts.add("${report.scrapRows.size} scrap")
            }

            // 5. Daily Rider Sales (ensure rider profiles & replace same-month rows so totals match report)
            if (report.hasRiderSection && report.riderRows.isNotEmpty()) {
                val profCol = root.collection("riderProfiles")
                val riderCol = root.collection("riders")
                val profileByName = existingBranchRiderProfiles
                    .associateBy { it.name.trim().lowercase() }
                    .toMutableMap()

                report.riderRows.forEach { row ->
                    val normalizedName = row.riderName.trim().uppercase().take(50)
                    val key = normalizedName.lowercase()
                    val existingProf = profileByName[key]
                    val profileId = if (existingProf != null && existingProf.id.isNotBlank()) {
                        if (!existingProf.isWorking) {
                            batch.update(
                                profCol.document(existingProf.id),
                                mapOf(
                                    "isWorking" to true,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                            ops++
                            flushIfNeeded()
                        }
                        existingProf.id
                    } else {
                        val ref = profCol.document()
                        batch.set(
                            ref,
                            mapOf(
                                "userId" to uid,
                                "branchId" to branchId,
                                "name" to normalizedName,
                                "isWorking" to true,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        ops++
                        flushIfNeeded()
                        profileByName[key] = RiderProfile(
                            id = ref.id,
                            userId = uid,
                            branchId = branchId,
                            name = normalizedName,
                            isWorking = true
                        )
                        ref.id
                    }

                    // Remove prior records in the same month for this rider to prevent double-counting totals
                    existingBranchRiderRecords
                        .filter { rec ->
                            rec.reportDate.startsWith(monthKey) &&
                                ((rec.riderProfileId.isNotBlank() && rec.riderProfileId == profileId) ||
                                    rec.riderName.trim().equals(normalizedName, ignoreCase = true)) &&
                                rec.id.isNotBlank()
                        }
                        .forEach { oldRec ->
                            batch.delete(riderCol.document(oldRec.id))
                            ops++
                            flushIfNeeded()
                        }

                    batch.set(
                        riderCol.document(),
                        mapOf(
                            "userId" to uid,
                            "branchId" to branchId,
                            "riderProfileId" to profileId,
                            "riderName" to normalizedName,
                            "reportDate" to safeDate,
                            "dailySalesRm" to row.dailySalesRm.coerceIn(0.0, 1_000_000.0),
                            "extraRm" to row.extraRm.coerceIn(0.0, 100_000.0),
                            "otherExtraRm" to row.otherExtraRm.coerceIn(0.0, 100_000.0),
                            "advanceRm" to row.advanceRm.coerceIn(0.0, 100_000.0),
                            "medicalRm" to row.medicalRm.coerceIn(0.0, 100_000.0),
                            "leaveDays" to row.leaveDays.coerceIn(0L, 365L),
                            "dailyBatteryJobs" to row.dailyBatteryJobs.coerceIn(0L, 1000L),
                            "monthlyJobs" to row.monthlyJobs.coerceIn(0L, 100000L),
                            "monthlyPeriodLabel" to row.monthlyPeriodLabel.ifBlank { defaultPeriodLabel }.take(60),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    ops++
                    flushIfNeeded()
                }
                summaryParts.add("${report.riderRows.size} riders")
            }

            flushIfNeeded(force = true)

            // 6. Stock Closing (only update when report date is today/same day)
            if (!isPastDate && report.hasStockSection && report.stockRows.isNotEmpty()) {
                val stockRes = importStockBatch(
                    userId = uid,
                    branchId = branchId,
                    activeDate = safeDate,
                    rows = report.stockRows,
                    existingBranchStock = existingBranchStock,
                    mode = StockImportMode.SET_QTY,
                    sourceLabel = sourceLabel
                )
                stockRes.getOrThrow()
                summaryParts.add("${report.stockRows.size} SKUs")
            }

            val summary = buildString {
                if (summaryParts.isEmpty()) {
                    append("Daily report synced")
                } else {
                    append("Daily report synced (${summaryParts.joinToString(", ")})")
                }
                if (isPastDate) {
                    append(" • Past date: stock, 2nd-hand & scrap unchanged")
                }
            }
            Result.success(summary)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun saveSecondHandItem(userId: String, branchId: String, item: SecondHandItem, existingId: String?): Result<Unit> {
        val path = "users/$userId/secondHandItems"
        return try {
            val uid = requireUid(userId)
            val code = item.sizeCode.trim().take(40)
            require(code.isNotEmpty()) { "Size code is required." }
            val col = userRoot(uid).collection("secondHandItems")
            val docRef = if (existingId.isNullOrBlank()) col.document() else col.document(existingId)
            val payload = mutableMapOf<String, Any>(
                "branchId" to branchId,
                "sizeCode" to code,
                "quantity" to item.quantity.coerceIn(0L, 10000L),
                "floatingQty" to item.floatingQty.coerceIn(0L, 10000L),
                "detailText" to item.detailText.trim().take(120),
                "floatingNote" to item.floatingNote.trim().take(80),
                "groupOrder" to item.groupOrder.coerceIn(0L, 500L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existingId.isNullOrBlank()) {
                payload["userId"] = uid
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            } else {
                docRef.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun adjustSecondHandQuantity(userId: String, item: SecondHandItem, delta: Long): Result<Unit> {
        val path = "users/$userId/secondHandItems/${item.id}"
        return try {
            val uid = requireUid(userId)
            val newQty = (item.quantity + delta).coerceIn(0L, 10000L)
            userRoot(uid).collection("secondHandItems").document(item.id)
                .update(mapOf("quantity" to newQty, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun saveScrapItem(userId: String, branchId: String, item: ScrapItem, existingId: String?): Result<Unit> {
        val path = "users/$userId/scrapItems"
        return try {
            val uid = requireUid(userId)
            val cat = item.categoryName.trim().take(50)
            require(cat.isNotEmpty()) { "Category name is required." }
            val col = userRoot(uid).collection("scrapItems")
            val docRef = if (existingId.isNullOrBlank()) col.document() else col.document(existingId)
            val payload = mutableMapOf<String, Any>(
                "branchId" to branchId,
                "categoryName" to cat,
                "quantity" to item.quantity.coerceIn(0L, 100000L),
                "monthLabel" to item.monthLabel.trim().take(30).ifEmpty { BangiSeedData.REPORT_MONTH },
                "groupOrder" to item.groupOrder.coerceIn(0L, 500L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existingId.isNullOrBlank()) {
                payload["userId"] = uid
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            } else {
                docRef.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun adjustScrapQuantity(userId: String, item: ScrapItem, delta: Long): Result<Unit> {
        val path = "users/$userId/scrapItems/${item.id}"
        return try {
            val uid = requireUid(userId)
            val newQty = (item.quantity + delta).coerceIn(0L, 100000L)
            userRoot(uid).collection("scrapItems").document(item.id)
                .update(mapOf("quantity" to newQty, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun saveRiderDaily(
        userId: String,
        branchId: String,
        rider: RiderDailySales,
        existingId: String?
    ): Result<Unit> {
        val path = "users/$userId/riders"
        return try {
            val uid = requireUid(userId)
            val name = rider.riderName.trim().uppercase().take(50)
            require(name.isNotEmpty()) { "Rider name is required." }

            val batch = db.batch()
            var profileId = rider.riderProfileId
            if (profileId.isBlank()) {
                val profDocs = userRoot(uid).collection("riderProfiles").get().await().documents
                val matched = profDocs.firstOrNull {
                    it.getString("branchId") == branchId &&
                        it.getString("name").orEmpty().equals(name, ignoreCase = true)
                }
                if (matched != null) {
                    profileId = matched.id
                } else {
                    val newProf = userRoot(uid).collection("riderProfiles").document()
                    profileId = newProf.id
                    batch.set(
                        newProf,
                        mapOf(
                            "userId" to uid,
                            "branchId" to branchId,
                            "name" to name,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            val col = userRoot(uid).collection("riders")
            val docRef = if (existingId.isNullOrBlank()) col.document() else col.document(existingId)
            val payload = mutableMapOf<String, Any>(
                "branchId" to branchId,
                "riderProfileId" to profileId.take(128),
                "riderName" to name,
                "reportDate" to rider.reportDate.trim().take(20).ifEmpty { BangiSeedData.REPORT_DATE },
                "dailySalesRm" to rider.dailySalesRm.coerceIn(0.0, 1000000.0),
                "extraRm" to rider.extraRm.coerceIn(0.0, 100000.0),
                "otherExtraRm" to rider.otherExtraRm.coerceIn(0.0, 100000.0),
                "advanceRm" to rider.advanceRm.coerceIn(0.0, 100000.0),
                "medicalRm" to rider.medicalRm.coerceIn(0.0, 100000.0),
                "leaveDays" to rider.leaveDays.coerceIn(0L, 31L),
                "dailyBatteryJobs" to rider.dailyBatteryJobs.coerceIn(0L, 500L),
                "monthlyJobs" to rider.monthlyJobs.coerceIn(0L, 5000L),
                "monthlyPeriodLabel" to rider.monthlyPeriodLabel.trim().take(40).ifEmpty { BangiSeedData.PERIOD_LABEL },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existingId.isNullOrBlank()) {
                payload["userId"] = uid
                payload["createdAt"] = FieldValue.serverTimestamp()
                batch.set(docRef, payload)
            } else {
                batch.update(docRef, payload)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteRiderDaily(userId: String, riderId: String): Result<Unit> {
        val path = "users/$userId/riders/$riderId"
        return try {
            val uid = requireUid(userId)
            userRoot(uid).collection("riders").document(riderId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun setRiderWorking(
        userId: String,
        branchId: String,
        profile: RiderProfile,
        isWorking: Boolean,
        activeDate: String
    ): Result<Unit> {
        val path = "users/$userId/riderProfiles/${profile.id}"
        return try {
            val uid = requireUid(userId)
            val root = userRoot(uid)
            val cleanDate = activeDate.trim().take(20).ifEmpty { ReportFormatter.todayIsoDate() }
            val batch = db.batch()
            val profileRef = root.collection("riderProfiles").document(profile.id)
            if (profileRef.get().await().exists()) {
                batch.update(
                    profileRef,
                    mapOf(
                        "isWorking" to isWorking,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    profileRef,
                    mapOf(
                        "userId" to uid,
                        "branchId" to branchId,
                        "name" to profile.name.trim().uppercase().take(50).ifEmpty { "RIDER" },
                        "isWorking" to isWorking,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            if (isWorking) {
                val riderDocs = root.collection("riders").get().await().documents
                val alreadyExists = riderDocs.any { d ->
                    val bId = d.getString("branchId").orEmpty()
                    val sameBranch = bId == branchId || (bId.isEmpty() && branchId == BangiSeedData.DEFAULT_BRANCH_ID)
                    val dateMatch = d.getString("reportDate").orEmpty() == cleanDate
                    val pId = d.getString("riderProfileId").orEmpty()
                    val rName = d.getString("riderName").orEmpty()
                    val riderMatch = (pId.isNotBlank() && pId == profile.id) ||
                        rName.equals(profile.name, ignoreCase = true)
                    sameBranch && dateMatch && riderMatch
                }
                if (!alreadyExists) {
                    val newRiderDoc = root.collection("riders").document()
                    batch.set(
                        newRiderDoc,
                        mapOf(
                            "userId" to uid,
                            "branchId" to branchId,
                            "riderProfileId" to profile.id,
                            "riderName" to profile.name.trim().uppercase().take(50),
                            "reportDate" to cleanDate,
                            "dailySalesRm" to 0.0,
                            "extraRm" to 0.0,
                            "otherExtraRm" to 0.0,
                            "advanceRm" to 0.0,
                            "medicalRm" to 0.0,
                            "leaveDays" to 0L,
                            "dailyBatteryJobs" to 0L,
                            "monthlyJobs" to 0L,
                            "monthlyPeriodLabel" to ReportFormatter.monthPeriodLabel(cleanDate),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun saveWarrantyClaim(
        userId: String,
        branchId: String,
        claim: WarrantyClaim,
        existingId: String?
    ): Result<Unit> {
        val path = "users/$userId/warrantyClaims"
        return try {
            val uid = requireUid(userId)
            val root = userRoot(uid)
            val col = root.collection("warrantyClaims")
            val docRef = if (existingId.isNullOrBlank()) col.document() else col.document(existingId)
            val cleanDate = claim.date.trim().take(20).ifEmpty { ReportFormatter.todayIsoDate() }
            val cleanSize = claim.batterySize.trim().uppercase().take(50)
            val cleanBrand = claim.brandModel.trim().uppercase().take(60)
            require(cleanSize.isNotEmpty() || cleanBrand.isNotEmpty()) { "Battery size or brand is required." }

            val claimTypeEnum = claim.parsedClaimType
            val requestedStockId = if (claimTypeEnum.deductsStock && claim.parsedStatus.isCompleted) {
                claim.deductedStockId.trim().take(128)
            } else {
                ""
            }

            val existingSnap = if (!existingId.isNullOrBlank()) docRef.get().await() else null
            val previousDeductedStockId = existingSnap?.getString("deductedStockId")?.trim().orEmpty()

            // Verify target stock doc exists if we need to deduct
            val needRestore = previousDeductedStockId.isNotEmpty() && previousDeductedStockId != requestedStockId
            val needDeduct = requestedStockId.isNotEmpty() && requestedStockId != previousDeductedStockId

            val restoreSnap = if (needRestore) {
                root.collection("stockItems").document(previousDeductedStockId).get().await()
            } else null
            val deductSnap = if (needDeduct) {
                root.collection("stockItems").document(requestedStockId).get().await()
            } else null

            val finalDeductedStockId = when {
                !claimTypeEnum.deductsStock -> ""
                requestedStockId.isEmpty() -> ""
                requestedStockId == previousDeductedStockId -> previousDeductedStockId
                deductSnap != null && deductSnap.exists() -> requestedStockId
                else -> ""
            }

            val batch = db.batch()
            val payload = mutableMapOf<String, Any>(
                "branchId" to branchId,
                "date" to cleanDate,
                "batterySize" to cleanSize.ifEmpty { cleanBrand.take(50) },
                "brandModel" to cleanBrand.ifEmpty { cleanSize.take(60) },
                "claimType" to claimTypeEnum.name,
                "deductedStockId" to finalDeductedStockId,
                "status" to claim.parsedStatus.name,
                "customerPlate" to claim.customerPlate.trim().uppercase().take(24),
                "customerName" to claim.customerName.trim().take(60),
                "customerPhone" to claim.customerPhone.trim().take(24),
                "supplier" to claim.supplier.trim().take(60),
                "serialNo" to claim.serialNo.trim().uppercase().take(60),
                "note" to claim.note.trim().take(400),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existingId.isNullOrBlank()) {
                payload["userId"] = uid
                payload["createdAt"] = FieldValue.serverTimestamp()
                batch.set(docRef, payload)
            } else {
                batch.update(docRef, payload)
            }

            if (restoreSnap != null && restoreSnap.exists()) {
                val prevQty = restoreSnap.getLong("quantity") ?: 0L
                val prevGroup = restoreSnap.getString("groupName").orEmpty()
                val prevVariant = restoreSnap.getString("variantName").orEmpty()
                val prevBranch = restoreSnap.getString("branchId").orEmpty().ifBlank { branchId }
                batch.update(
                    restoreSnap.reference,
                    mapOf("quantity" to (prevQty + 1L), "updatedAt" to FieldValue.serverTimestamp())
                )
                val movRef = root.collection("stockMovements").document()
                batch.set(
                    movRef,
                    mapOf(
                        "userId" to uid,
                        "branchId" to prevBranch,
                        "stockItemId" to previousDeductedStockId,
                        "groupName" to prevGroup,
                        "variantName" to prevVariant,
                        "movementType" to MovementType.ADJUST.name,
                        "quantityDelta" to 1L,
                        "supplier" to claim.supplier.trim().take(60),
                        "referenceNo" to claim.serialNo.trim().uppercase().take(60),
                        "note" to "Warranty claim updated — stock restored",
                        "date" to cleanDate,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            if (deductSnap != null && deductSnap.exists() && finalDeductedStockId == requestedStockId) {
                val curQty = deductSnap.getLong("quantity") ?: 0L
                val newQty = (curQty - 1L).coerceAtLeast(0L)
                val grp = deductSnap.getString("groupName").orEmpty()
                val varName = deductSnap.getString("variantName").orEmpty()
                val sBranch = deductSnap.getString("branchId").orEmpty().ifBlank { branchId }
                batch.update(
                    deductSnap.reference,
                    mapOf("quantity" to newQty, "updatedAt" to FieldValue.serverTimestamp())
                )
                val movRef = root.collection("stockMovements").document()
                batch.set(
                    movRef,
                    mapOf(
                        "userId" to uid,
                        "branchId" to sBranch,
                        "stockItemId" to requestedStockId,
                        "groupName" to grp,
                        "variantName" to varName,
                        "movementType" to MovementType.STOCK_OUT.name,
                        "quantityDelta" to -1L,
                        "supplier" to claim.supplier.trim().take(60),
                        "referenceNo" to claim.serialNo.trim().uppercase().take(60),
                        "note" to "Warranty claim: New Battery",
                        "date" to cleanDate,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (existingId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE,
                path
            )
            Result.failure(e)
        }
    }

    override suspend fun deleteWarrantyClaim(userId: String, claimId: String): Result<Unit> {
        val path = "users/$userId/warrantyClaims/$claimId"
        return try {
            val uid = requireUid(userId)
            val root = userRoot(uid)
            val claimRef = root.collection("warrantyClaims").document(claimId)
            val claimSnap = claimRef.get().await()
            val deductedId = claimSnap.getString("deductedStockId")?.trim().orEmpty()
            val stockSnap = if (deductedId.isNotEmpty()) {
                root.collection("stockItems").document(deductedId).get().await()
            } else null

            val batch = db.batch()
            batch.delete(claimRef)
            if (stockSnap != null && stockSnap.exists()) {
                val curQty = stockSnap.getLong("quantity") ?: 0L
                val grp = stockSnap.getString("groupName").orEmpty()
                val varName = stockSnap.getString("variantName").orEmpty()
                val sBranch = stockSnap.getString("branchId").orEmpty()
                batch.update(
                    stockSnap.reference,
                    mapOf("quantity" to (curQty + 1L), "updatedAt" to FieldValue.serverTimestamp())
                )
                val movRef = root.collection("stockMovements").document()
                batch.set(
                    movRef,
                    mapOf(
                        "userId" to uid,
                        "branchId" to sBranch,
                        "stockItemId" to deductedId,
                        "groupName" to grp,
                        "variantName" to varName,
                        "movementType" to MovementType.ADJUST.name,
                        "quantityDelta" to 1L,
                        "supplier" to claimSnap.getString("supplier").orEmpty().take(60),
                        "referenceNo" to claimSnap.getString("serialNo").orEmpty().take(60),
                        "note" to "Warranty claim deleted — stock restored",
                        "date" to claimSnap.getString("date").orEmpty().ifBlank { ReportFormatter.todayIsoDate() },
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    /**
     * Resets all numeric data to 0 across branches, stock, 2nd-hand, and scrap,
     * and deletes all jobs, stock movement logs, and rider daily records.
     * Keeps branch names, rider profiles, and SKU/category structures intact.
     */
    private suspend fun commitBatchOps(opsList: List<(com.google.firebase.firestore.WriteBatch) -> Unit>) {
        opsList.chunked(350).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { op -> op(batch) }
            batch.commit().await()
        }
    }

    override suspend fun resetBranchClosingData(userId: String, branchId: String): Result<Unit> {
        val path = "users/$userId/branches/$branchId"
        return try {
            val uid = requireUid(userId)
            val root = userRoot(uid)
            val opsList = mutableListOf<(com.google.firebase.firestore.WriteBatch) -> Unit>()

            if (branchId.isNotBlank()) {
                opsList.add { b ->
                    b.update(
                        root.collection("branches").document(branchId),
                        mapOf(
                            "batteriesSold" to 0L,
                            "warrantyCount" to 0L,
                            "freeWarrantyCount" to 0L,
                            "jumpstartCount" to 0L,
                            "troubleshootCount" to 0L,
                            "chargingCount" to 0L,
                            "secondHandCount" to 0L,
                            "totalBatterySalesNote" to 0L,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            val jobDocs = root.collection("jobs")
                .whereEqualTo("branchId", branchId)
                .get()
                .await()
                .documents
            jobDocs.forEach { d -> opsList.add { b -> b.delete(d.reference) } }
            commitBatchOps(opsList)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun resetBranchStockData(userId: String, branchId: String): Result<Unit> {
        val path = "users/$userId/stockItems"
        return try {
            val uid = requireUid(userId)
            val root = userRoot(uid)
            val opsList = mutableListOf<(com.google.firebase.firestore.WriteBatch) -> Unit>()

            val stockDocs = root.collection("stockItems").whereEqualTo("branchId", branchId).get().await().documents
            val shDocs = root.collection("secondHandItems").whereEqualTo("branchId", branchId).get().await().documents
            val scrapDocs = root.collection("scrapItems").whereEqualTo("branchId", branchId).get().await().documents
            val movDocs = root.collection("stockMovements").whereEqualTo("branchId", branchId).get().await().documents

            stockDocs.forEach { d ->
                opsList.add { b ->
                    b.update(
                        d.reference,
                        mapOf(
                            "quantity" to 0L,
                            "warrantyQty" to 0L,
                            "displayDetail" to "",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            shDocs.forEach { d ->
                opsList.add { b ->
                    b.update(
                        d.reference,
                        mapOf(
                            "quantity" to 0L,
                            "floatingQty" to 0L,
                            "detailText" to "",
                            "floatingNote" to "",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            scrapDocs.forEach { d ->
                opsList.add { b ->
                    b.update(
                        d.reference,
                        mapOf(
                            "quantity" to 0L,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            movDocs.forEach { d -> opsList.add { b -> b.delete(d.reference) } }
            commitBatchOps(opsList)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun resetBranchRidersData(userId: String, branchId: String): Result<Unit> {
        val path = "users/$userId/riders"
        return try {
            val uid = requireUid(userId)
            val root = userRoot(uid)
            val riderDocs = root.collection("riders").whereEqualTo("branchId", branchId).get().await().documents
            val opsList = riderDocs.map { d -> { b: com.google.firebase.firestore.WriteBatch -> b.delete(d.reference); Unit } }
            commitBatchOps(opsList)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun resetBranchWarrantyData(userId: String, branchId: String): Result<Unit> {
        val path = "users/$userId/warrantyClaims"
        return try {
            val uid = requireUid(userId)
            val root = userRoot(uid)
            val claimDocs = root.collection("warrantyClaims").whereEqualTo("branchId", branchId).get().await().documents
            val opsList = claimDocs.map { d -> { b: com.google.firebase.firestore.WriteBatch -> b.delete(d.reference); Unit } }
            commitBatchOps(opsList)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun resetAllDataToZero(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUid(userId)
            val root = userRoot(uid)

            val branchDocs = root.collection("branches").get().await().documents
            val stockDocs = root.collection("stockItems").get().await().documents
            val shDocs = root.collection("secondHandItems").get().await().documents
            val scrapDocs = root.collection("scrapItems").get().await().documents
            val jobDocs = root.collection("jobs").get().await().documents
            val movDocs = root.collection("stockMovements").get().await().documents
            val riderDocs = root.collection("riders").get().await().documents
            val claimDocs = root.collection("warrantyClaims").get().await().documents

            val opsList = mutableListOf<(com.google.firebase.firestore.WriteBatch) -> Unit>()

            branchDocs.forEach { d ->
                opsList.add { b ->
                    b.update(
                        d.reference,
                        mapOf(
                            "batteriesSold" to 0L,
                            "warrantyCount" to 0L,
                            "freeWarrantyCount" to 0L,
                            "jumpstartCount" to 0L,
                            "troubleshootCount" to 0L,
                            "chargingCount" to 0L,
                            "secondHandCount" to 0L,
                            "totalBatterySalesNote" to 0L,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            stockDocs.forEach { d ->
                opsList.add { b ->
                    b.update(
                        d.reference,
                        mapOf(
                            "quantity" to 0L,
                            "warrantyQty" to 0L,
                            "displayDetail" to "",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            shDocs.forEach { d ->
                opsList.add { b ->
                    b.update(
                        d.reference,
                        mapOf(
                            "quantity" to 0L,
                            "floatingQty" to 0L,
                            "detailText" to "",
                            "floatingNote" to "",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            scrapDocs.forEach { d ->
                opsList.add { b ->
                    b.update(
                        d.reference,
                        mapOf(
                            "quantity" to 0L,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            jobDocs.forEach { d -> opsList.add { b -> b.delete(d.reference) } }
            movDocs.forEach { d -> opsList.add { b -> b.delete(d.reference) } }
            riderDocs.forEach { d -> opsList.add { b -> b.delete(d.reference) } }
            claimDocs.forEach { d -> opsList.add { b -> b.delete(d.reference) } }

            opsList.chunked(350).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { applyOp -> applyOp(batch) }
                batch.commit().await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
