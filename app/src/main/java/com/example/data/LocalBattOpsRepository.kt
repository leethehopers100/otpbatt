package com.example.data

import androidx.room.withTransaction
import com.google.firebase.Timestamp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Date
import java.util.UUID

class LocalBattOpsRepository(
    private val db: LocalBattOpsDatabase
) : BattOpsDataSource {

    private val dao = db.dao()

    private fun msToTimestamp(ms: Long): Timestamp = Timestamp(Date(ms))
    private fun newId(): String = UUID.randomUUID().toString()

    private fun sanitizeBranchDocId(name: String): String {
        val clean = name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').take(40)
        return "branch_${clean.ifEmpty { "main" }}_${System.currentTimeMillis() % 10000}"
    }

    private fun LocalBranchEntity.toModel() = BranchSettings(
        id = id,
        userId = userId,
        branchName = branchName,
        branchAddress = branchAddress,
        branchPhone = branchPhone,
        reportDate = reportDate,
        reportMonthLabel = reportMonthLabel,
        batteriesSold = batteriesSold,
        warrantyCount = warrantyCount,
        freeWarrantyCount = freeWarrantyCount,
        jumpstartCount = jumpstartCount,
        troubleshootCount = troubleshootCount,
        chargingCount = chargingCount,
        secondHandCount = secondHandCount,
        totalBatterySalesNote = totalBatterySalesNote,
        createdAt = msToTimestamp(createdAtMs),
        updatedAt = msToTimestamp(updatedAtMs)
    )

    private fun LocalJobEntity.toModel() = DailyJob(
        id = id,
        userId = userId,
        branchId = branchId,
        date = date,
        batterySize = batterySize,
        brandModel = brandModel,
        jobType = jobType,
        quantity = quantity,
        riderName = riderName,
        riderProfileId = riderProfileId,
        stockItemId = stockItemId,
        amountRm = amountRm,
        discountRm = discountRm,
        extraRm = extraRm,
        otherExtraRm = otherExtraRm,
        customerPlate = customerPlate,
        customerName = customerName,
        customerPhone = customerPhone,
        note = note,
        paymentMethod = paymentMethod,
        scrapCategory = scrapCategory,
        scrapQty = scrapQty,
        warrantyMonths = warrantyMonths,
        createdAt = msToTimestamp(createdAtMs),
        updatedAt = msToTimestamp(updatedAtMs)
    )

    private fun LocalStockItemEntity.toModel() = StockItem(
        id = id,
        userId = userId,
        branchId = branchId,
        groupName = groupName,
        groupOrder = groupOrder,
        variantName = variantName,
        quantity = quantity,
        warrantyQty = warrantyQty,
        unitPriceRm = unitPriceRm,
        displayDetail = displayDetail,
        lowStockThreshold = lowStockThreshold,
        createdAt = msToTimestamp(createdAtMs),
        updatedAt = msToTimestamp(updatedAtMs)
    )

    private fun LocalStockMovementEntity.toModel() = StockMovement(
        id = id,
        userId = userId,
        branchId = branchId,
        stockItemId = stockItemId,
        groupName = groupName,
        variantName = variantName,
        movementType = movementType,
        quantityDelta = quantityDelta,
        supplier = supplier,
        referenceNo = referenceNo,
        note = note,
        date = date,
        createdAt = msToTimestamp(createdAtMs),
        updatedAt = msToTimestamp(updatedAtMs)
    )

    private fun LocalSecondHandEntity.toModel() = SecondHandItem(
        id = id,
        userId = userId,
        branchId = branchId,
        sizeCode = sizeCode,
        quantity = quantity,
        floatingQty = floatingQty,
        detailText = detailText,
        floatingNote = floatingNote,
        groupOrder = groupOrder,
        createdAt = msToTimestamp(createdAtMs),
        updatedAt = msToTimestamp(updatedAtMs)
    )

    private fun LocalScrapEntity.toModel() = ScrapItem(
        id = id,
        userId = userId,
        branchId = branchId,
        categoryName = categoryName,
        quantity = quantity,
        monthLabel = monthLabel,
        groupOrder = groupOrder,
        createdAt = msToTimestamp(createdAtMs),
        updatedAt = msToTimestamp(updatedAtMs)
    )

    private fun LocalRiderProfileEntity.toModel() = RiderProfile(
        id = id,
        userId = userId,
        branchId = branchId,
        name = name,
        isWorking = isWorking,
        createdAt = msToTimestamp(createdAtMs),
        updatedAt = msToTimestamp(updatedAtMs)
    )

    private fun LocalWarrantyClaimEntity.toModel() = WarrantyClaim(
        id = id,
        userId = userId,
        branchId = branchId,
        date = date,
        batterySize = batterySize,
        brandModel = brandModel,
        claimType = claimType,
        deductedStockId = deductedStockId,
        status = status,
        customerPlate = customerPlate,
        customerName = customerName,
        customerPhone = customerPhone,
        supplier = supplier,
        serialNo = serialNo,
        note = note,
        createdAt = msToTimestamp(createdAtMs),
        updatedAt = msToTimestamp(updatedAtMs)
    )

    private fun LocalRiderDailyEntity.toModel() = RiderDailySales(
        id = id,
        userId = userId,
        branchId = branchId,
        riderProfileId = riderProfileId,
        riderName = riderName,
        reportDate = reportDate,
        dailySalesRm = dailySalesRm,
        extraRm = extraRm,
        otherExtraRm = otherExtraRm,
        advanceRm = advanceRm,
        medicalRm = medicalRm,
        leaveDays = leaveDays,
        dailyBatteryJobs = dailyBatteryJobs,
        monthlyJobs = monthlyJobs,
        monthlyPeriodLabel = monthlyPeriodLabel,
        createdAt = msToTimestamp(createdAtMs),
        updatedAt = msToTimestamp(updatedAtMs)
    )

    override fun observeBranches(userId: String): Flow<List<BranchSettings>> =
        dao.observeBranches(userId).map { list -> list.map { it.toModel() } }

    override fun observeJobs(userId: String): Flow<List<DailyJob>> =
        dao.observeJobs(userId).map { list -> list.map { it.toModel() } }

    override fun observeStockItems(userId: String): Flow<List<StockItem>> =
        dao.observeStockItems(userId).map { list -> list.map { it.toModel() } }

    override fun observeStockMovements(userId: String): Flow<List<StockMovement>> =
        dao.observeStockMovements(userId).map { list -> list.map { it.toModel() } }

    override fun observeSecondHandItems(userId: String): Flow<List<SecondHandItem>> =
        dao.observeSecondHandItems(userId).map { list -> list.map { it.toModel() } }

    override fun observeScrapItems(userId: String): Flow<List<ScrapItem>> =
        dao.observeScrapItems(userId).map { list -> list.map { it.toModel() } }

    override fun observeRiderProfiles(userId: String): Flow<List<RiderProfile>> =
        dao.observeRiderProfiles(userId).map { list -> list.map { it.toModel() } }

    override fun observeRiders(userId: String): Flow<List<RiderDailySales>> =
        dao.observeRiders(userId).map { list -> list.map { it.toModel() } }

    override fun observeWarrantyClaims(userId: String): Flow<List<WarrantyClaim>> =
        dao.observeWarrantyClaims(userId).map { list -> list.map { it.toModel() } }

    private fun applyMonthlyDelta(
        entity: LocalBranchEntity,
        jobType: JobType,
        delta: Long,
        now: Long
    ): LocalBranchEntity = when (jobType) {
        JobType.BATTERY -> entity.copy(
            batteriesSold = (entity.batteriesSold + delta).coerceIn(0L, 100000L),
            totalBatterySalesNote = (entity.totalBatterySalesNote + delta).coerceIn(0L, 100000L),
            updatedAtMs = now
        )
        JobType.WARRANTY -> entity.copy(
            warrantyCount = (entity.warrantyCount + delta).coerceIn(0L, 100000L),
            updatedAtMs = now
        )
        JobType.FREE_WARRANTY -> entity.copy(
            freeWarrantyCount = (entity.freeWarrantyCount + delta).coerceIn(0L, 100000L),
            updatedAtMs = now
        )
        JobType.JUMPSTART -> entity.copy(
            jumpstartCount = (entity.jumpstartCount + delta).coerceIn(0L, 100000L),
            updatedAtMs = now
        )
        JobType.TROUBLESHOOT -> entity.copy(
            troubleshootCount = (entity.troubleshootCount + delta).coerceIn(0L, 100000L),
            updatedAtMs = now
        )
        JobType.CHARGING -> entity.copy(
            chargingCount = (entity.chargingCount + delta).coerceIn(0L, 100000L),
            updatedAtMs = now
        )
        JobType.SECOND_HAND -> entity.copy(
            secondHandCount = (entity.secondHandCount + delta).coerceIn(0L, 100000L),
            totalBatterySalesNote = (entity.totalBatterySalesNote + delta).coerceIn(0L, 100000L),
            updatedAtMs = now
        )
    }

    private fun resetMonthlyForNewMonth(
        entity: LocalBranchEntity,
        newDate: String,
        newMonthLabel: String,
        jobType: JobType,
        qty: Long,
        now: Long
    ): LocalBranchEntity {
        val cleared = entity.copy(
            reportDate = newDate,
            reportMonthLabel = newMonthLabel.take(30),
            batteriesSold = 0L,
            warrantyCount = 0L,
            freeWarrantyCount = 0L,
            jumpstartCount = 0L,
            troubleshootCount = 0L,
            chargingCount = 0L,
            secondHandCount = 0L,
            totalBatterySalesNote = 0L,
            updatedAtMs = now
        )
        return applyMonthlyDelta(cleared, jobType, qty.coerceIn(0L, 100000L), now)
    }

    override suspend fun saveBranch(
        userId: String,
        branch: BranchSettings,
        existingId: String?
    ): Result<String> = runCatchingSafe {
        val name = branch.branchName.trim().uppercase().take(60)
        require(name.isNotEmpty()) { "Branch name is required." }
        val now = System.currentTimeMillis()
        val targetId = if (existingId.isNullOrBlank()) sanitizeBranchDocId(name) else existingId
        val existing = dao.getBranchById(targetId)
        val reportDate = branch.reportDate.trim().take(20).ifEmpty { ReportFormatter.todayIsoDate() }
        val entity = LocalBranchEntity(
            id = targetId,
            userId = userId,
            branchName = name,
            branchAddress = branch.branchAddress.trim().take(200),
            branchPhone = branch.branchPhone.trim().take(40),
            reportDate = reportDate,
            reportMonthLabel = branch.reportMonthLabel.trim().take(30)
                .ifEmpty { ReportFormatter.isoDateToMonthLabel(reportDate) },
            batteriesSold = branch.batteriesSold.coerceIn(0L, 100000L),
            warrantyCount = branch.warrantyCount.coerceIn(0L, 100000L),
            freeWarrantyCount = branch.freeWarrantyCount.coerceIn(0L, 100000L),
            jumpstartCount = branch.jumpstartCount.coerceIn(0L, 100000L),
            troubleshootCount = branch.troubleshootCount.coerceIn(0L, 100000L),
            chargingCount = branch.chargingCount.coerceIn(0L, 100000L),
            secondHandCount = branch.secondHandCount.coerceIn(0L, 100000L),
            totalBatterySalesNote = branch.totalBatterySalesNote.coerceIn(0L, 100000L),
            createdAtMs = existing?.createdAtMs ?: now,
            updatedAtMs = now
        )
        dao.upsertBranch(entity)
        targetId
    }

    override suspend fun deleteBranch(userId: String, branchId: String): Result<Unit> = runCatchingSafe {
        dao.deleteBranch(userId, branchId)
    }

    override suspend fun saveRiderProfile(
        userId: String,
        branchId: String,
        name: String,
        existingProfileId: String?
    ): Result<String> = runCatchingSafe {
        val cleanName = name.trim().uppercase().take(50)
        require(cleanName.isNotEmpty()) { "Rider name is required." }
        val now = System.currentTimeMillis()
        val id = if (existingProfileId.isNullOrBlank()) newId() else existingProfileId
        db.withTransaction {
            val existing = if (existingProfileId.isNullOrBlank()) null else dao.getRiderProfileById(userId, existingProfileId)
            val oldName = existing?.name.orEmpty()
            dao.upsertRiderProfile(
                LocalRiderProfileEntity(
                    id = id,
                    userId = userId,
                    branchId = existing?.branchId ?: branchId,
                    name = cleanName,
                    isWorking = existing?.isWorking ?: false,
                    createdAtMs = existing?.createdAtMs ?: now,
                    updatedAtMs = now
                )
            )
            if (existing != null) {
                dao.getAllRiders(userId).forEach { r ->
                    val sameBranch = r.branchId == branchId || (r.branchId.isEmpty() && branchId == BangiSeedData.DEFAULT_BRANCH_ID)
                    if (sameBranch && (r.riderProfileId == id || (oldName.isNotBlank() && r.riderName.equals(oldName, ignoreCase = true)))) {
                        dao.upsertRiderDaily(r.copy(riderName = cleanName, riderProfileId = id, updatedAtMs = now))
                    }
                }
                dao.getAllJobs(userId).forEach { j ->
                    val sameBranch = j.branchId == branchId || (j.branchId.isEmpty() && branchId == BangiSeedData.DEFAULT_BRANCH_ID)
                    if (sameBranch && (j.riderProfileId == id || (oldName.isNotBlank() && j.riderName.equals(oldName, ignoreCase = true)))) {
                        dao.upsertJob(j.copy(riderName = cleanName, riderProfileId = id, updatedAtMs = now))
                    }
                }
            }
        }
        id
    }

    override suspend fun deleteRiderProfile(
        userId: String,
        profileId: String,
        riderName: String,
        branchId: String
    ): Result<Unit> = runCatchingSafe {
        db.withTransaction {
            dao.deleteRiderProfile(userId, profileId)
            dao.getAllRiders(userId).forEach { r ->
                val sameBranch = r.branchId == branchId || (r.branchId.isEmpty() && branchId == BangiSeedData.DEFAULT_BRANCH_ID)
                if (sameBranch && (r.riderProfileId == profileId || r.riderName.equals(riderName, ignoreCase = true))) {
                    dao.deleteRiderDaily(userId, r.id)
                }
            }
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
    ): Result<Unit> = runCatchingSafe {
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
        val date = job.date.trim().take(20).ifEmpty { ReportFormatter.todayIsoDate() }

        require(size.isNotEmpty()) { "Battery size is required." }
        require(brand.isNotEmpty()) { "Brand / model is required." }

        val now = System.currentTimeMillis()
        val jobId = if (existingJob == null || existingJob.id.isBlank()) newId() else existingJob.id
        val linkedStockId = if (existingJob == null) deductStockItem?.id.orEmpty() else existingJob.stockItemId
        val paymentVal = job.paymentMethod.trim().take(30)
        val scrapCat = job.scrapCategory.trim().uppercase().take(50)
        val scrapQtyVal = if (scrapCat.isNotEmpty()) job.scrapQty.coerceIn(0L, 1000L) else 0L
        val oldScrapCat = existingJob?.scrapCategory?.trim()?.uppercase()?.take(50).orEmpty()
        val oldScrapQty = if (oldScrapCat.isNotEmpty()) existingJob?.scrapQty?.coerceIn(0L, 1000L) ?: 0L else 0L

        db.withTransaction {
            val createdMs = existingJob?.createdAt?.toDate()?.time ?: now
            dao.upsertJob(
                LocalJobEntity(
                    id = jobId,
                    userId = userId,
                    branchId = branchId,
                    date = date,
                    batterySize = size,
                    brandModel = brand,
                    jobType = job.parsedJobType.name,
                    quantity = qty,
                    riderName = riderName,
                    riderProfileId = job.riderProfileId.take(128),
                    stockItemId = linkedStockId.take(128),
                    amountRm = amount,
                    discountRm = discount,
                    extraRm = extra,
                    otherExtraRm = otherExtra,
                    customerPlate = job.customerPlate.trim().uppercase().take(30),
                    customerName = job.customerName.trim().take(80),
                    customerPhone = job.customerPhone.trim().take(30),
                    note = job.note.trim().take(400),
                    paymentMethod = paymentVal,
                    scrapCategory = if (scrapQtyVal > 0L) scrapCat else "",
                    scrapQty = scrapQtyVal,
                    warrantyMonths = job.warrantyMonths.coerceIn(0L, 120L),
                    createdAtMs = createdMs,
                    updatedAtMs = now
                )
            )

            suspend fun applyScrapDelta(cat: String, deltaQty: Long) {
                if (cat.isBlank() || deltaQty == 0L) return
                val branchScraps = dao.getAllScrapItems(userId).filter {
                    it.branchId == branchId || (branchId == BangiSeedData.DEFAULT_BRANCH_ID && it.branchId.isBlank())
                }
                val matched = branchScraps.firstOrNull { it.categoryName.trim().equals(cat, ignoreCase = true) }
                if (matched != null) {
                    dao.upsertScrap(
                        matched.copy(
                            quantity = (matched.quantity + deltaQty).coerceIn(0L, 100000L),
                            updatedAtMs = now
                        )
                    )
                } else if (deltaQty > 0L) {
                    val maxOrder = branchScraps.maxOfOrNull { it.groupOrder } ?: 0L
                    dao.upsertScrap(
                        LocalScrapEntity(
                            id = newId(),
                            userId = userId,
                            branchId = branchId,
                            categoryName = cat,
                            quantity = deltaQty.coerceIn(0L, 100000L),
                            monthLabel = branch.reportMonthLabel.ifBlank { ReportFormatter.isoDateToMonthLabel(date) }.take(30),
                            groupOrder = (maxOrder + 1L).coerceIn(0L, 500L),
                            createdAtMs = now,
                            updatedAtMs = now
                        )
                    )
                }
            }

            if (existingJob == null) {
                if (deductStockItem != null && deductStockItem.id.isNotBlank()) {
                    val stockEntity = dao.getStockItemById(userId, deductStockItem.id)
                    if (stockEntity != null) {
                        val newQty = (stockEntity.quantity - qty).coerceAtLeast(0L)
                        val cleanedDetail = if (stockEntity.displayDetail.any(Char::isDigit)) "" else stockEntity.displayDetail
                        dao.upsertStockItem(stockEntity.copy(quantity = newQty, displayDetail = cleanedDetail, updatedAtMs = now))
                        dao.insertStockMovement(
                            LocalStockMovementEntity(
                                id = newId(),
                                userId = userId,
                                branchId = branchId,
                                stockItemId = stockEntity.id,
                                groupName = stockEntity.groupName.take(50),
                                variantName = stockEntity.variantName.take(80),
                                movementType = MovementType.STOCK_OUT.name,
                                quantityDelta = -qty,
                                supplier = "",
                                referenceNo = "JOB",
                                note = "${job.parsedJobType.shortLabel} by $riderName",
                                date = date,
                                createdAtMs = now,
                                updatedAtMs = now
                            )
                        )
                    }
                }
                if (scrapCat.isNotEmpty() && scrapQtyVal > 0L) {
                    applyScrapDelta(scrapCat, scrapQtyVal)
                }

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
                        dao.upsertRiderDaily(
                            LocalRiderDailyEntity(
                                id = existingRider.id,
                                userId = userId,
                                branchId = existingRider.branchId.ifBlank { branchId },
                                riderProfileId = existingRider.riderProfileId,
                                riderName = existingRider.riderName,
                                reportDate = existingRider.reportDate,
                                dailySalesRm = (existingRider.dailySalesRm + riderNetAmount).coerceIn(0.0, 1000000.0),
                                extraRm = (existingRider.extraRm + extra).coerceIn(0.0, 100000.0),
                                otherExtraRm = (existingRider.otherExtraRm + otherExtra).coerceIn(0.0, 100000.0),
                                advanceRm = existingRider.advanceRm,
                                medicalRm = existingRider.medicalRm,
                                leaveDays = existingRider.leaveDays,
                                dailyBatteryJobs = (existingRider.dailyBatteryJobs + jobDelta).coerceIn(0L, 500L),
                                monthlyJobs = (existingRider.monthlyJobs + jobDelta).coerceIn(0L, 5000L),
                                monthlyPeriodLabel = existingRider.monthlyPeriodLabel,
                                createdAtMs = existingRider.createdAt?.toDate()?.time ?: now,
                                updatedAtMs = now
                            )
                        )
                    } else {
                        dao.upsertRiderDaily(
                            LocalRiderDailyEntity(
                                id = newId(),
                                userId = userId,
                                branchId = branchId,
                                riderProfileId = job.riderProfileId.take(128),
                                riderName = riderName,
                                reportDate = date,
                                dailySalesRm = riderNetAmount,
                                extraRm = extra,
                                otherExtraRm = otherExtra,
                                advanceRm = 0.0,
                                medicalRm = 0.0,
                                leaveDays = 0L,
                                dailyBatteryJobs = jobDelta,
                                monthlyJobs = jobDelta.coerceIn(0L, 5000L),
                                monthlyPeriodLabel = ReportFormatter.monthPeriodLabel(date),
                                createdAtMs = now,
                                updatedAtMs = now
                            )
                        )
                    }
                }

                if (syncMonthly && branch.id.isNotBlank()) {
                    val branchEntity = dao.getBranchById(branch.id)
                    if (branchEntity != null) {
                        val jobYearMonth = date.take(7)
                        val storedYearMonth = ReportFormatter.monthLabelToYearMonth(branchEntity.reportMonthLabel)
                        val isForwardNewMonth = jobYearMonth.length == 7 &&
                            storedYearMonth.length == 7 &&
                            jobYearMonth > storedYearMonth
                        val isPastOlderMonth = jobYearMonth.length == 7 &&
                            storedYearMonth.length == 7 &&
                            jobYearMonth < storedYearMonth
                        if (isForwardNewMonth) {
                            dao.upsertBranch(
                                resetMonthlyForNewMonth(
                                    branchEntity,
                                    date,
                                    ReportFormatter.isoDateToMonthLabel(date),
                                    job.parsedJobType,
                                    qty,
                                    now
                                )
                            )
                        } else if (!isPastOlderMonth) {
                            dao.upsertBranch(applyMonthlyDelta(branchEntity, job.parsedJobType, qty, now))
                        }
                    }
                }
            } else {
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
                                dao.upsertRiderDaily(
                                    LocalRiderDailyEntity(
                                        id = matchedRider.id,
                                        userId = userId,
                                        branchId = matchedRider.branchId.ifBlank { branchId },
                                        riderProfileId = matchedRider.riderProfileId,
                                        riderName = matchedRider.riderName,
                                        reportDate = matchedRider.reportDate,
                                        dailySalesRm = (matchedRider.dailySalesRm + rmDiff).coerceIn(0.0, 1000000.0),
                                        extraRm = (matchedRider.extraRm + extraDiff).coerceIn(0.0, 100000.0),
                                        otherExtraRm = (matchedRider.otherExtraRm + otherExtraDiff).coerceIn(0.0, 100000.0),
                                        advanceRm = matchedRider.advanceRm,
                                        medicalRm = matchedRider.medicalRm,
                                        leaveDays = matchedRider.leaveDays,
                                        dailyBatteryJobs = (matchedRider.dailyBatteryJobs + jobDeltaDiff).coerceIn(0L, 500L),
                                        monthlyJobs = (matchedRider.monthlyJobs + jobDeltaDiff).coerceIn(0L, 5000L),
                                        monthlyPeriodLabel = matchedRider.monthlyPeriodLabel,
                                        createdAtMs = matchedRider.createdAt?.toDate()?.time ?: now,
                                        updatedAtMs = now
                                    )
                                )
                            }
                        }
                    } else {
                        if (existingJob.riderName.isNotBlank() && !existingJob.riderName.equals("WALK-IN", ignoreCase = true)) {
                            val oldRider = currentRidersForBranch.firstOrNull {
                                it.reportDate == existingJob.date &&
                                    ((existingJob.riderProfileId.isNotBlank() && it.riderProfileId == existingJob.riderProfileId) ||
                                        it.riderName.equals(existingJob.riderName, ignoreCase = true))
                            }
                            if (oldRider != null && oldRider.id.isNotBlank()) {
                                dao.upsertRiderDaily(
                                    LocalRiderDailyEntity(
                                        id = oldRider.id,
                                        userId = userId,
                                        branchId = oldRider.branchId.ifBlank { branchId },
                                        riderProfileId = oldRider.riderProfileId,
                                        riderName = oldRider.riderName,
                                        reportDate = oldRider.reportDate,
                                        dailySalesRm = (oldRider.dailySalesRm - oldRiderNetAmount).coerceIn(0.0, 1000000.0),
                                        extraRm = (oldRider.extraRm - existingJob.extraRm).coerceIn(0.0, 100000.0),
                                        otherExtraRm = (oldRider.otherExtraRm - existingJob.otherExtraRm).coerceIn(0.0, 100000.0),
                                        advanceRm = oldRider.advanceRm,
                                        medicalRm = oldRider.medicalRm,
                                        leaveDays = oldRider.leaveDays,
                                        dailyBatteryJobs = (oldRider.dailyBatteryJobs - oldJobDelta).coerceIn(0L, 500L),
                                        monthlyJobs = (oldRider.monthlyJobs - oldJobDelta).coerceIn(0L, 5000L),
                                        monthlyPeriodLabel = oldRider.monthlyPeriodLabel,
                                        createdAtMs = oldRider.createdAt?.toDate()?.time ?: now,
                                        updatedAtMs = now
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
                                dao.upsertRiderDaily(
                                    LocalRiderDailyEntity(
                                        id = newRider.id,
                                        userId = userId,
                                        branchId = newRider.branchId.ifBlank { branchId },
                                        riderProfileId = newRider.riderProfileId,
                                        riderName = newRider.riderName,
                                        reportDate = newRider.reportDate,
                                        dailySalesRm = (newRider.dailySalesRm + riderNetAmount).coerceIn(0.0, 1000000.0),
                                        extraRm = (newRider.extraRm + extra).coerceIn(0.0, 100000.0),
                                        otherExtraRm = (newRider.otherExtraRm + otherExtra).coerceIn(0.0, 100000.0),
                                        advanceRm = newRider.advanceRm,
                                        medicalRm = newRider.medicalRm,
                                        leaveDays = newRider.leaveDays,
                                        dailyBatteryJobs = (newRider.dailyBatteryJobs + newJobDelta).coerceIn(0L, 500L),
                                        monthlyJobs = (newRider.monthlyJobs + newJobDelta).coerceIn(0L, 5000L),
                                        monthlyPeriodLabel = newRider.monthlyPeriodLabel,
                                        createdAtMs = newRider.createdAt?.toDate()?.time ?: now,
                                        updatedAtMs = now
                                    )
                                )
                            } else {
                                dao.upsertRiderDaily(
                                    LocalRiderDailyEntity(
                                        id = newId(),
                                        userId = userId,
                                        branchId = branchId,
                                        riderProfileId = job.riderProfileId.take(128),
                                        riderName = riderName,
                                        reportDate = date,
                                        dailySalesRm = riderNetAmount,
                                        extraRm = extra,
                                        otherExtraRm = otherExtra,
                                        advanceRm = 0.0,
                                        medicalRm = 0.0,
                                        leaveDays = 0L,
                                        dailyBatteryJobs = newJobDelta,
                                        monthlyJobs = newJobDelta.coerceIn(0L, 5000L),
                                        monthlyPeriodLabel = ReportFormatter.monthPeriodLabel(date),
                                        createdAtMs = now,
                                        updatedAtMs = now
                                    )
                                )
                            }
                        }
                    }
                }
                val monthChangedOnEdit = existingJob.date.take(7) != date.take(7)
                if (syncMonthly && branch.id.isNotBlank() && (qtyDiff != 0L || typeChanged || monthChangedOnEdit)) {
                    val branchEntity = dao.getBranchById(branch.id)
                    if (branchEntity != null) {
                        val storedYearMonth = ReportFormatter.monthLabelToYearMonth(branchEntity.reportMonthLabel)
                        val oldYearMonth = existingJob.date.take(7)
                        val newYearMonth = date.take(7)
                        val unknownMonth = storedYearMonth.isBlank()
                        val oldMatchesStored = oldYearMonth.length == 7 && storedYearMonth.length == 7 && oldYearMonth == storedYearMonth
                        val newMatchesStored = newYearMonth.length == 7 && storedYearMonth.length == 7 && newYearMonth == storedYearMonth
                        val isForwardNewMonth = newYearMonth.length == 7 && storedYearMonth.length == 7 && newYearMonth > storedYearMonth

                        val updatedBranch: LocalBranchEntity? = when {
                            isForwardNewMonth -> resetMonthlyForNewMonth(
                                branchEntity,
                                date,
                                ReportFormatter.isoDateToMonthLabel(date),
                                job.parsedJobType,
                                qty,
                                now
                            )
                            unknownMonth || (oldMatchesStored && newMatchesStored) -> {
                                if (qtyDiff != 0L || typeChanged) {
                                    if (!typeChanged) {
                                        applyMonthlyDelta(branchEntity, job.parsedJobType, qtyDiff, now)
                                    } else {
                                        val afterRemove = applyMonthlyDelta(branchEntity, existingJob.parsedJobType, -existingJob.quantity, now)
                                        applyMonthlyDelta(afterRemove, job.parsedJobType, qty, now)
                                    }
                                } else null
                            }
                            oldMatchesStored && !newMatchesStored ->
                                applyMonthlyDelta(branchEntity, existingJob.parsedJobType, -existingJob.quantity, now)
                            !oldMatchesStored && newMatchesStored ->
                                applyMonthlyDelta(branchEntity, job.parsedJobType, qty, now)
                            else -> null
                        }
                        if (updatedBranch != null) {
                            dao.upsertBranch(updatedBranch)
                        }
                    }
                }
                if (qtyDiff != 0L && existingJob.stockItemId.isNotBlank()) {
                    val stockEntity = dao.getStockItemById(userId, existingJob.stockItemId)
                    if (stockEntity != null) {
                        val updatedQty = (stockEntity.quantity - qtyDiff).coerceIn(0L, 10000L)
                        val cleanedDetail = if (stockEntity.displayDetail.any(Char::isDigit)) "" else stockEntity.displayDetail
                        dao.upsertStockItem(stockEntity.copy(quantity = updatedQty, displayDetail = cleanedDetail, updatedAtMs = now))
                        dao.insertStockMovement(
                            LocalStockMovementEntity(
                                id = newId(),
                                userId = userId,
                                branchId = branchId,
                                stockItemId = stockEntity.id,
                                groupName = stockEntity.groupName.take(50),
                                variantName = stockEntity.variantName.take(80),
                                movementType = if (qtyDiff > 0) MovementType.STOCK_OUT.name else MovementType.STOCK_IN.name,
                                quantityDelta = -qtyDiff,
                                supplier = "",
                                referenceNo = "JOB-EDIT",
                                note = "Job qty updated ($riderName)",
                                date = date,
                                createdAtMs = now,
                                updatedAtMs = now
                            )
                        )
                    }
                }
                val newScrapCat = if (scrapQtyVal > 0L) scrapCat else ""
                if (oldScrapCat.equals(newScrapCat, ignoreCase = true)) {
                    if (newScrapCat.isNotEmpty() && scrapQtyVal != oldScrapQty) {
                        applyScrapDelta(newScrapCat, scrapQtyVal - oldScrapQty)
                    }
                } else {
                    if (oldScrapCat.isNotEmpty() && oldScrapQty > 0L) {
                        applyScrapDelta(oldScrapCat, -oldScrapQty)
                    }
                    if (newScrapCat.isNotEmpty() && scrapQtyVal > 0L) {
                        applyScrapDelta(newScrapCat, scrapQtyVal)
                    }
                }
            }
        }
    }

    override suspend fun deleteJobSynced(
        userId: String,
        branch: BranchSettings,
        job: DailyJob,
        currentRidersForBranch: List<RiderDailySales>
    ): Result<Unit> = runCatchingSafe {
        val branchId = branch.id.ifBlank { BangiSeedData.DEFAULT_BRANCH_ID }
        require(job.id.isNotBlank()) { "Job ID cannot be blank." }
        val now = System.currentTimeMillis()
        db.withTransaction {
            dao.deleteJob(userId, job.id)
            if (job.stockItemId.isNotBlank()) {
                val stockEntity = dao.getStockItemById(userId, job.stockItemId)
                if (stockEntity != null) {
                    val cleanedDetail = if (stockEntity.displayDetail.any(Char::isDigit)) "" else stockEntity.displayDetail
                    dao.upsertStockItem(
                        stockEntity.copy(
                            quantity = (stockEntity.quantity + job.quantity).coerceIn(0L, 10000L),
                            displayDetail = cleanedDetail,
                            updatedAtMs = now
                        )
                    )
                    dao.insertStockMovement(
                        LocalStockMovementEntity(
                            id = newId(),
                            userId = userId,
                            branchId = branchId,
                            stockItemId = job.stockItemId,
                            groupName = stockEntity.groupName.take(50),
                            variantName = stockEntity.variantName.take(80),
                            movementType = MovementType.STOCK_IN.name,
                            quantityDelta = job.quantity,
                            supplier = "",
                            referenceNo = "JOB-DEL",
                            note = "Restored from deleted job (${job.riderName})",
                            date = job.date,
                            createdAtMs = now,
                            updatedAtMs = now
                        )
                    )
                }
            }
            val matchedRider = currentRidersForBranch.firstOrNull {
                it.reportDate == job.date &&
                    ((job.riderProfileId.isNotBlank() && it.riderProfileId == job.riderProfileId) ||
                        it.riderName.equals(job.riderName, ignoreCase = true))
            }
            if (matchedRider != null && matchedRider.id.isNotBlank()) {
                val countsAsBatteryJob = job.parsedJobType.deductsNewStockByDefault || job.parsedJobType == JobType.SECOND_HAND
                val delta = if (countsAsBatteryJob) job.quantity else 0L
                val riderRmDelta = if (PaymentMethod.countsForRiderSales(job.paymentMethod)) job.netAmountRm else 0.0
                dao.upsertRiderDaily(
                    LocalRiderDailyEntity(
                        id = matchedRider.id,
                        userId = userId,
                        branchId = matchedRider.branchId.ifBlank { branchId },
                        riderProfileId = matchedRider.riderProfileId,
                        riderName = matchedRider.riderName,
                        reportDate = matchedRider.reportDate,
                        dailySalesRm = (matchedRider.dailySalesRm - riderRmDelta).coerceIn(0.0, 1000000.0),
                        extraRm = (matchedRider.extraRm - job.extraRm).coerceIn(0.0, 100000.0),
                        otherExtraRm = (matchedRider.otherExtraRm - job.otherExtraRm).coerceIn(0.0, 100000.0),
                        advanceRm = matchedRider.advanceRm,
                        medicalRm = matchedRider.medicalRm,
                        leaveDays = matchedRider.leaveDays,
                        dailyBatteryJobs = (matchedRider.dailyBatteryJobs - delta).coerceIn(0L, 500L),
                        monthlyJobs = (matchedRider.monthlyJobs - delta).coerceIn(0L, 5000L),
                        monthlyPeriodLabel = matchedRider.monthlyPeriodLabel,
                        createdAtMs = matchedRider.createdAt?.toDate()?.time ?: now,
                        updatedAtMs = now
                    )
                )
            }
            if (branch.id.isNotBlank()) {
                val branchEntity = dao.getBranchById(branch.id)
                if (branchEntity != null) {
                    val storedYearMonth = ReportFormatter.monthLabelToYearMonth(branchEntity.reportMonthLabel)
                    val jobYearMonth = job.date.take(7)
                    val matchesStoredMonth = storedYearMonth.isBlank() ||
                        (jobYearMonth.length == 7 && jobYearMonth == storedYearMonth)
                    if (matchesStoredMonth) {
                        dao.upsertBranch(applyMonthlyDelta(branchEntity, job.parsedJobType, -job.quantity, now))
                    }
                }
            }
            val scrapCat = job.scrapCategory.trim().uppercase()
            if (scrapCat.isNotEmpty() && job.scrapQty > 0L) {
                val matchedScrap = dao.getAllScrapItems(userId).firstOrNull {
                    val sameBranch = it.branchId == branchId || (branchId == BangiSeedData.DEFAULT_BRANCH_ID && it.branchId.isBlank())
                    sameBranch && it.categoryName.trim().equals(scrapCat, ignoreCase = true)
                }
                if (matchedScrap != null) {
                    dao.upsertScrap(
                        matchedScrap.copy(
                            quantity = (matchedScrap.quantity - job.scrapQty).coerceIn(0L, 100000L),
                            updatedAtMs = now
                        )
                    )
                }
            }
        }
    }

    override suspend fun saveStockItem(
        userId: String,
        branchId: String,
        activeDate: String,
        item: StockItem,
        existing: StockItem?
    ): Result<Unit> = runCatchingSafe {
        val group = item.groupName.trim().take(50)
        val variant = item.variantName.trim().take(80)
        require(group.isNotEmpty()) { "Category group is required." }
        require(variant.isNotEmpty()) { "Brand / variant is required." }
        val now = System.currentTimeMillis()
        val id = if (existing == null || existing.id.isBlank()) newId() else existing.id
        val newQty = item.quantity.coerceIn(0L, 10000L)
        val newWarranty = item.warrantyQty.coerceIn(0L, 10000L)
        val price = item.unitPriceRm?.takeIf { it >= 0.0 }?.coerceIn(0.0, 100000.0)

        db.withTransaction {
            val prev = if (existing == null) null else dao.getStockItemById(userId, id)
            dao.upsertStockItem(
                LocalStockItemEntity(
                    id = id,
                    userId = userId,
                    branchId = branchId,
                    groupName = group,
                    groupOrder = item.groupOrder.coerceIn(0L, 500L),
                    variantName = variant,
                    quantity = newQty,
                    warrantyQty = newWarranty,
                    unitPriceRm = price,
                    displayDetail = item.displayDetail.trim().take(120),
                    lowStockThreshold = item.lowStockThreshold.coerceIn(0L, 100L),
                    createdAtMs = prev?.createdAtMs ?: now,
                    updatedAtMs = now
                )
            )
            if (existing == null) {
                if (newQty > 0L) {
                    dao.insertStockMovement(
                        LocalStockMovementEntity(
                            id = newId(),
                            userId = userId,
                            branchId = branchId,
                            stockItemId = id,
                            groupName = group,
                            variantName = variant,
                            movementType = MovementType.STOCK_IN.name,
                            quantityDelta = newQty,
                            supplier = "",
                            referenceNo = "OPENING",
                            note = "Initial SKU stock entry",
                            date = activeDate,
                            createdAtMs = now,
                            updatedAtMs = now
                        )
                    )
                }
            } else {
                val diff = newQty - existing.quantity
                if (diff != 0L) {
                    dao.insertStockMovement(
                        LocalStockMovementEntity(
                            id = newId(),
                            userId = userId,
                            branchId = branchId,
                            stockItemId = existing.id,
                            groupName = group,
                            variantName = variant,
                            movementType = MovementType.ADJUST.name,
                            quantityDelta = diff,
                            supplier = "",
                            referenceNo = "EDIT",
                            note = "Manual edit (${existing.quantity} → $newQty)",
                            date = activeDate,
                            createdAtMs = now,
                            updatedAtMs = now
                        )
                    )
                }
            }
        }
    }

    override suspend fun deleteStockItem(userId: String, stockItemId: String): Result<Unit> = runCatchingSafe {
        require(stockItemId.isNotBlank()) { "Stock item ID cannot be blank." }
        dao.deleteStockItem(userId, stockItemId)
    }

    override suspend fun reorderStockItems(
        userId: String,
        orderUpdates: List<Pair<String, Long>>
    ): Result<Unit> = runCatchingSafe {
        if (orderUpdates.isEmpty()) return@runCatchingSafe
        val now = System.currentTimeMillis()
        db.withTransaction {
            orderUpdates.forEach { (itemId, newOrder) ->
                if (itemId.isNotBlank()) {
                    dao.updateStockOrder(userId, itemId, newOrder.coerceIn(0L, 500L), now)
                }
            }
        }
    }

    override suspend fun renameStockGroup(
        userId: String,
        branchId: String,
        oldGroupName: String,
        newGroupName: String,
        itemsInGroup: List<StockItem>
    ): Result<Int> = runCatchingSafe {
        val cleanOld = oldGroupName.trim()
        val cleanNew = newGroupName.trim().take(50)
        require(cleanOld.isNotBlank() && cleanNew.isNotBlank()) { "Group name cannot be empty." }
        if (cleanOld == cleanNew) return@runCatchingSafe 0
        val now = System.currentTimeMillis()
        db.withTransaction {
            dao.renameStockGroup(userId, branchId, cleanOld, cleanNew, now)
        }
        itemsInGroup.size
    }

    override suspend fun splitSlashStockItems(
        userId: String,
        branchId: String,
        allBranchItems: List<StockItem>
    ): Result<Int> = runCatchingSafe {
        val existingKeys = allBranchItems
            .map { "${it.groupName.trim().lowercase()}|${it.variantName.trim().lowercase()}" }
            .toMutableSet()
        val now = System.currentTimeMillis()
        var splitCount = 0
        db.withTransaction {
            allBranchItems.forEach { item ->
                if (!StockNameHelper.needsSplit(item.groupName, item.variantName)) return@forEach
                val pairs = StockNameHelper.expandPairs(item.groupName, item.variantName)
                if (pairs.size < 2) return@forEach
                val entity = dao.getStockItemById(userId, item.id) ?: return@forEach
                val (firstGroup, firstVariant) = pairs.first()
                dao.upsertStockItem(
                    entity.copy(
                        groupName = firstGroup,
                        variantName = firstVariant,
                        updatedAtMs = now
                    )
                )
                existingKeys.add("${firstGroup.lowercase()}|${firstVariant.lowercase()}")
                pairs.drop(1).forEach { (g, v) ->
                    val key = "${g.lowercase()}|${v.lowercase()}"
                    if (existingKeys.add(key)) {
                        dao.upsertStockItem(
                            LocalStockItemEntity(
                                id = newId(),
                                userId = userId,
                                branchId = branchId,
                                groupName = g,
                                groupOrder = item.groupOrder.coerceIn(0L, 500L),
                                variantName = v,
                                quantity = 0L,
                                warrantyQty = 0L,
                                unitPriceRm = item.unitPriceRm,
                                displayDetail = "",
                                lowStockThreshold = item.lowStockThreshold.coerceIn(0L, 100L),
                                createdAtMs = now,
                                updatedAtMs = now
                            )
                        )
                    }
                }
                splitCount++
            }
        }
        splitCount
    }

    override suspend fun adjustStockQuantitySynced(
        userId: String,
        branchId: String,
        activeDate: String,
        item: StockItem,
        delta: Long
    ): Result<Unit> = runCatchingSafe {
        require(item.id.isNotBlank()) { "Stock item ID cannot be blank." }
        val newQty = (item.quantity + delta).coerceIn(0L, 10000L)
        val actualDelta = newQty - item.quantity
        if (actualDelta == 0L) return@runCatchingSafe
        val now = System.currentTimeMillis()
        db.withTransaction {
            val entity = dao.getStockItemById(userId, item.id) ?: return@withTransaction
            val freshNewQty = (entity.quantity + delta).coerceIn(0L, 10000L)
            val freshDelta = freshNewQty - entity.quantity
            if (freshDelta == 0L) return@withTransaction
            val cleanedDetail = if (entity.displayDetail.any(Char::isDigit)) "" else entity.displayDetail
            dao.upsertStockItem(entity.copy(quantity = freshNewQty, displayDetail = cleanedDetail, updatedAtMs = now))
            dao.insertStockMovement(
                LocalStockMovementEntity(
                    id = newId(),
                    userId = userId,
                    branchId = branchId,
                    stockItemId = item.id,
                    groupName = item.groupName.take(50),
                    variantName = item.variantName.take(80),
                    movementType = if (actualDelta > 0) MovementType.STOCK_IN.name else MovementType.STOCK_OUT.name,
                    quantityDelta = actualDelta,
                    supplier = "",
                    referenceNo = "QUICK",
                    note = "Quick stock adjustment",
                    date = activeDate,
                    createdAtMs = now,
                    updatedAtMs = now
                )
            )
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
    ): Result<Unit> = runCatchingSafe {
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
        val now = System.currentTimeMillis()
        db.withTransaction {
            val entity = dao.getStockItemById(userId, item.id) ?: return@withTransaction
            if (type != MovementType.ADJUST) {
                val updated = when (type) {
                    MovementType.WARRANTY_IN -> entity.copy(
                        warrantyQty = (entity.warrantyQty + safeQty).coerceIn(0L, 10000L),
                        updatedAtMs = now
                    )
                    else -> {
                        val cleanedDetail = if (entity.displayDetail.any(Char::isDigit)) "" else entity.displayDetail
                        entity.copy(
                            quantity = (entity.quantity + delta).coerceIn(0L, 10000L),
                            displayDetail = cleanedDetail,
                            updatedAtMs = now
                        )
                    }
                }
                dao.upsertStockItem(updated)
            }
            dao.insertStockMovement(
                LocalStockMovementEntity(
                    id = newId(),
                    userId = userId,
                    branchId = branchId,
                    stockItemId = item.id,
                    groupName = item.groupName.take(50),
                    variantName = item.variantName.take(80),
                    movementType = type.name,
                    quantityDelta = delta,
                    supplier = supplier.trim().take(80),
                    referenceNo = referenceNo.trim().take(60),
                    note = loggedNote,
                    date = date.trim().take(20).ifEmpty { ReportFormatter.todayIsoDate() },
                    createdAtMs = now,
                    updatedAtMs = now
                )
            )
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
    ): Result<Int> = runCatchingSafe {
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

        val existingMap = mutableMapOf<Pair<String, String>, StockItem>()
        val existingById = mutableListOf<StockItem>()
        existingBranchStock.forEach { item ->
            if (item.id.isNotBlank()) {
                existingById.add(item)
                existingMap[item.groupName.trim().lowercase() to item.variantName.trim().lowercase()] = item
            }
        }

        val safeSource = sourceLabel.take(40)
        val syncNote = "Synced from $safeSource"
        val removeNote = "Removed — not in $safeSource"
        val now = System.currentTimeMillis()
        var processedCount = 0
        val matchedExistingIds = mutableSetOf<String>()

        db.withTransaction {
            uploadedMap.entries.forEachIndexed { idx, (key, row) ->
                val group = row.groupName
                val variant = row.variantName
                val safeQty = row.quantity.coerceIn(0L, 10000L)
                val safeWarranty = row.warrantyQty.coerceIn(0L, 10000L)
                val fileOrder = (idx + 1L).coerceIn(0L, 500L)
                val existing = existingMap[key]

                if (existing != null && existing.id.isNotBlank() && matchedExistingIds.add(existing.id)) {
                    val delta = safeQty - existing.quantity
                    val prev = dao.getStockItemById(userId, existing.id)
                    dao.upsertStockItem(
                        LocalStockItemEntity(
                            id = existing.id,
                            userId = userId,
                            branchId = branchId,
                            groupName = group,
                            groupOrder = fileOrder,
                            variantName = variant,
                            quantity = safeQty,
                            warrantyQty = safeWarranty,
                            unitPriceRm = row.unitPriceRm?.takeIf { it >= 0.0 }?.coerceIn(0.0, 100000.0)
                                ?: existing.unitPriceRm,
                            displayDetail = row.displayDetail.take(120),
                            lowStockThreshold = existing.lowStockThreshold,
                            createdAtMs = prev?.createdAtMs ?: now,
                            updatedAtMs = now
                        )
                    )
                    if (delta != 0L) {
                        dao.insertStockMovement(
                            LocalStockMovementEntity(
                                id = newId(),
                                userId = userId,
                                branchId = branchId,
                                stockItemId = existing.id,
                                groupName = group,
                                variantName = variant,
                                movementType = MovementType.ADJUST.name,
                                quantityDelta = delta.coerceIn(-10000L, 10000L),
                                supplier = "",
                                referenceNo = "SYNC",
                                note = syncNote,
                                date = activeDate,
                                createdAtMs = now,
                                updatedAtMs = now
                            )
                        )
                    }
                } else {
                    val id = newId()
                    dao.upsertStockItem(
                        LocalStockItemEntity(
                            id = id,
                            userId = userId,
                            branchId = branchId,
                            groupName = group,
                            groupOrder = fileOrder,
                            variantName = variant,
                            quantity = safeQty,
                            warrantyQty = safeWarranty,
                            unitPriceRm = row.unitPriceRm?.takeIf { it >= 0.0 }?.coerceIn(0.0, 100000.0),
                            displayDetail = row.displayDetail.take(120),
                            lowStockThreshold = 1L,
                            createdAtMs = now,
                            updatedAtMs = now
                        )
                    )
                    if (safeQty > 0L) {
                        dao.insertStockMovement(
                            LocalStockMovementEntity(
                                id = newId(),
                                userId = userId,
                                branchId = branchId,
                                stockItemId = id,
                                groupName = group,
                                variantName = variant,
                                movementType = MovementType.ADJUST.name,
                                quantityDelta = safeQty,
                                supplier = "",
                                referenceNo = "SYNC",
                                note = syncNote,
                                date = activeDate,
                                createdAtMs = now,
                                updatedAtMs = now
                            )
                        )
                    }
                }
                processedCount++
            }

            // Delete existing stock items in this branch that are NOT in the uploaded file
            existingById.forEach { existing ->
                if (existing.id !in matchedExistingIds) {
                    dao.deleteStockItem(userId, existing.id)
                    if (existing.quantity > 0L) {
                        dao.insertStockMovement(
                            LocalStockMovementEntity(
                                id = newId(),
                                userId = userId,
                                branchId = branchId,
                                stockItemId = existing.id,
                                groupName = existing.groupName,
                                variantName = existing.variantName,
                                movementType = MovementType.ADJUST.name,
                                quantityDelta = (-existing.quantity).coerceIn(-10000L, 10000L),
                                supplier = "",
                                referenceNo = "SYNC",
                                note = removeNote,
                                date = activeDate,
                                createdAtMs = now,
                                updatedAtMs = now
                            )
                        )
                    }
                }
            }
        }
        processedCount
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
    ): Result<String> = runCatchingSafe {
        val branchId = branch.id
        require(branchId.isNotBlank()) { "Please select a branch first." }
        val safeDate = targetDate.trim().take(20).ifEmpty { ReportFormatter.todayIsoDate() }
        val todayIso = ReportFormatter.todayIsoDate()
        val isPastDate = safeDate < todayIso
        val monthKey = safeDate.take(7)
        val monthLabel = report.reportMonthLabel?.takeIf { it.isNotBlank() }
            ?: ReportFormatter.isoDateToMonthLabel(safeDate).ifBlank { branch.reportMonthLabel }
        val defaultPeriodLabel = ReportFormatter.monthPeriodLabel(safeDate)
        val now = System.currentTimeMillis()
        val summaryParts = mutableListOf<String>()

        db.withTransaction {
            // 1. Overall Sales Report & Branch Month Metadata
            if (report.monthlySummary != null || report.totalBatterySalesNote != null || !report.reportMonthLabel.isNullOrBlank()) {
                val existingBranch = dao.getBranchById(branchId)
                if (existingBranch != null) {
                    val m = report.monthlySummary
                    val keepCurrentDate = isPastDate && existingBranch.reportDate > safeDate
                    dao.upsertBranch(
                        existingBranch.copy(
                            reportDate = if (keepCurrentDate) existingBranch.reportDate else safeDate,
                            reportMonthLabel = (if (keepCurrentDate) existingBranch.reportMonthLabel else monthLabel).take(30),
                            batteriesSold = m?.batteriesSold?.coerceIn(0L, 100000L) ?: existingBranch.batteriesSold,
                            warrantyCount = m?.warrantyCount?.coerceIn(0L, 100000L) ?: existingBranch.warrantyCount,
                            freeWarrantyCount = m?.freeWarrantyCount?.coerceIn(0L, 100000L) ?: existingBranch.freeWarrantyCount,
                            jumpstartCount = m?.jumpstartCount?.coerceIn(0L, 100000L) ?: existingBranch.jumpstartCount,
                            troubleshootCount = m?.troubleshootCount?.coerceIn(0L, 100000L) ?: existingBranch.troubleshootCount,
                            chargingCount = m?.chargingCount?.coerceIn(0L, 100000L) ?: existingBranch.chargingCount,
                            secondHandCount = m?.secondHandCount?.coerceIn(0L, 100000L) ?: existingBranch.secondHandCount,
                            totalBatterySalesNote = report.totalBatterySalesNote?.coerceIn(0L, 100000L)
                                ?: existingBranch.totalBatterySalesNote,
                            updatedAtMs = now
                        )
                    )
                }
                if (report.monthlySummary != null) summaryParts.add("Sales")
            }

            // 2. Daily Job List (replace jobs on targetDate)
            if (report.hasJobsSection) {
                existingBranchJobsForDate
                    .filter { it.date == safeDate && it.id.isNotBlank() }
                    .forEach { oldJob -> dao.deleteJob(userId, oldJob.id) }

                report.jobs.forEach { j ->
                    val size = j.batterySize.trim().take(40).ifBlank { j.jobType.shortLabel }
                    val brand = j.brandModel.trim().take(80)
                    dao.upsertJob(
                        LocalJobEntity(
                            id = newId(),
                            userId = userId,
                            branchId = branchId,
                            date = safeDate,
                            batterySize = size,
                            brandModel = brand,
                            jobType = j.jobType.name,
                            quantity = j.quantity.coerceIn(1L, 100L),
                            riderName = "WALK-IN",
                            riderProfileId = "",
                            stockItemId = "",
                            amountRm = 0.0,
                            discountRm = 0.0,
                            extraRm = 0.0,
                            otherExtraRm = 0.0,
                            customerPlate = "",
                            customerName = "",
                            customerPhone = "",
                            note = "Imported from ${sourceLabel.take(40)}",
                            paymentMethod = "",
                            scrapCategory = "",
                            scrapQty = 0L,
                            createdAtMs = now,
                            updatedAtMs = now
                        )
                    )
                }
                summaryParts.add("${report.jobs.size} jobs")
            }

            // 3. Second-Hand Battery List (only update on today/same day)
            if (!isPastDate && report.hasSecondHandSection) {
                existingBranchSecondHand.forEach { old ->
                    if (old.id.isNotBlank()) dao.deleteSecondHandItem(userId, old.id)
                }
                report.secondHandRows.forEachIndexed { idx, row ->
                    dao.upsertSecondHand(
                        LocalSecondHandEntity(
                            id = newId(),
                            userId = userId,
                            branchId = branchId,
                            sizeCode = row.sizeCode.trim().take(40),
                            quantity = row.quantity.coerceIn(0L, 10000L),
                            floatingQty = row.floatingQty.coerceIn(0L, 10000L),
                            detailText = row.detailText.trim().take(120),
                            floatingNote = row.floatingNote.trim().take(80),
                            groupOrder = idx + 1L,
                            createdAtMs = now,
                            updatedAtMs = now
                        )
                    )
                }
                summaryParts.add("${report.secondHandRows.size} 2nd-hand")
            }

            // 4. Scrap Report (only update on today/same day)
            if (!isPastDate && report.hasScrapSection) {
                existingBranchScrap.forEach { old ->
                    if (old.id.isNotBlank()) dao.deleteScrapItem(userId, old.id)
                }
                report.scrapRows.forEachIndexed { idx, row ->
                    dao.upsertScrap(
                        LocalScrapEntity(
                            id = newId(),
                            userId = userId,
                            branchId = branchId,
                            categoryName = row.categoryName.trim().take(50),
                            quantity = row.quantity.coerceIn(0L, 100000L),
                            monthLabel = monthLabel.take(40),
                            groupOrder = idx + 1L,
                            createdAtMs = now,
                            updatedAtMs = now
                        )
                    )
                }
                summaryParts.add("${report.scrapRows.size} scrap")
            }

            // 5. Daily Rider Sales
            if (report.hasRiderSection && report.riderRows.isNotEmpty()) {
                val profileByName = existingBranchRiderProfiles
                    .associateBy { it.name.trim().lowercase() }
                    .toMutableMap()

                report.riderRows.forEach { row ->
                    val normalizedName = row.riderName.trim().uppercase().take(50)
                    val key = normalizedName.lowercase()
                    val existingProf = profileByName[key]
                    val profileId = if (existingProf != null && existingProf.id.isNotBlank()) {
                        if (!existingProf.isWorking) {
                            val prev = dao.getRiderProfileById(userId, existingProf.id)
                            dao.upsertRiderProfile(
                                LocalRiderProfileEntity(
                                    id = existingProf.id,
                                    userId = userId,
                                    branchId = branchId,
                                    name = normalizedName,
                                    isWorking = true,
                                    createdAtMs = prev?.createdAtMs ?: now,
                                    updatedAtMs = now
                                )
                            )
                        }
                        existingProf.id
                    } else {
                        val id = newId()
                        dao.upsertRiderProfile(
                            LocalRiderProfileEntity(
                                id = id,
                                userId = userId,
                                branchId = branchId,
                                name = normalizedName,
                                isWorking = true,
                                createdAtMs = now,
                                updatedAtMs = now
                            )
                        )
                        profileByName[key] = RiderProfile(
                            id = id,
                            userId = userId,
                            branchId = branchId,
                            name = normalizedName,
                            isWorking = true
                        )
                        id
                    }

                    existingBranchRiderRecords
                        .filter { rec ->
                            rec.reportDate.startsWith(monthKey) &&
                                ((rec.riderProfileId.isNotBlank() && rec.riderProfileId == profileId) ||
                                    rec.riderName.trim().equals(normalizedName, ignoreCase = true)) &&
                                rec.id.isNotBlank()
                        }
                        .forEach { oldRec -> dao.deleteRiderDaily(userId, oldRec.id) }

                    dao.upsertRiderDaily(
                        LocalRiderDailyEntity(
                            id = newId(),
                            userId = userId,
                            branchId = branchId,
                            riderProfileId = profileId,
                            riderName = normalizedName,
                            reportDate = safeDate,
                            dailySalesRm = row.dailySalesRm.coerceIn(0.0, 1_000_000.0),
                            extraRm = row.extraRm.coerceIn(0.0, 100_000.0),
                            otherExtraRm = row.otherExtraRm.coerceIn(0.0, 100_000.0),
                            advanceRm = row.advanceRm.coerceIn(0.0, 100_000.0),
                            medicalRm = row.medicalRm.coerceIn(0.0, 100_000.0),
                            leaveDays = row.leaveDays.coerceIn(0L, 365L),
                            dailyBatteryJobs = row.dailyBatteryJobs.coerceIn(0L, 1000L),
                            monthlyJobs = row.monthlyJobs.coerceIn(0L, 100000L),
                            monthlyPeriodLabel = row.monthlyPeriodLabel.ifBlank { defaultPeriodLabel }.take(60),
                            createdAtMs = now,
                            updatedAtMs = now
                        )
                    )
                }
                summaryParts.add("${report.riderRows.size} riders")
            }
        }

        // 6. Stock Closing (only update on today/same day)
        if (!isPastDate && report.hasStockSection && report.stockRows.isNotEmpty()) {
            importStockBatch(
                userId = userId,
                branchId = branchId,
                activeDate = safeDate,
                rows = report.stockRows,
                existingBranchStock = existingBranchStock,
                mode = StockImportMode.SET_QTY,
                sourceLabel = sourceLabel
            ).getOrThrow()
            summaryParts.add("${report.stockRows.size} SKUs")
        }

        buildString {
            if (summaryParts.isEmpty()) {
                append("Daily report synced")
            } else {
                append("Daily report synced (${summaryParts.joinToString(", ")})")
            }
            if (isPastDate) {
                append(" • Past date: stock, 2nd-hand & scrap unchanged")
            }
        }
    }

    override suspend fun saveSecondHandItem(
        userId: String,
        branchId: String,
        item: SecondHandItem,
        existingId: String?
    ): Result<Unit> = runCatchingSafe {
        val code = item.sizeCode.trim().take(40)
        require(code.isNotEmpty()) { "Size code is required." }
        val now = System.currentTimeMillis()
        val id = if (existingId.isNullOrBlank()) newId() else existingId
        dao.upsertSecondHand(
            LocalSecondHandEntity(
                id = id,
                userId = userId,
                branchId = branchId,
                sizeCode = code,
                quantity = item.quantity.coerceIn(0L, 10000L),
                floatingQty = item.floatingQty.coerceIn(0L, 10000L),
                detailText = item.detailText.trim().take(120),
                floatingNote = item.floatingNote.trim().take(80),
                groupOrder = item.groupOrder.coerceIn(0L, 500L),
                createdAtMs = item.createdAt?.toDate()?.time ?: now,
                updatedAtMs = now
            )
        )
    }

    override suspend fun adjustSecondHandQuantity(userId: String, item: SecondHandItem, delta: Long): Result<Unit> =
        runCatchingSafe {
            val newQty = (item.quantity + delta).coerceIn(0L, 10000L)
            dao.updateSecondHandQty(userId, item.id, newQty, System.currentTimeMillis())
        }

    override suspend fun saveScrapItem(
        userId: String,
        branchId: String,
        item: ScrapItem,
        existingId: String?
    ): Result<Unit> = runCatchingSafe {
        val cat = item.categoryName.trim().take(50)
        require(cat.isNotEmpty()) { "Category name is required." }
        val now = System.currentTimeMillis()
        val id = if (existingId.isNullOrBlank()) newId() else existingId
        dao.upsertScrap(
            LocalScrapEntity(
                id = id,
                userId = userId,
                branchId = branchId,
                categoryName = cat,
                quantity = item.quantity.coerceIn(0L, 100000L),
                monthLabel = item.monthLabel.trim().take(30)
                    .ifEmpty { ReportFormatter.isoDateToMonthLabel(ReportFormatter.todayIsoDate()) },
                groupOrder = item.groupOrder.coerceIn(0L, 500L),
                createdAtMs = item.createdAt?.toDate()?.time ?: now,
                updatedAtMs = now
            )
        )
    }

    override suspend fun adjustScrapQuantity(userId: String, item: ScrapItem, delta: Long): Result<Unit> =
        runCatchingSafe {
            val newQty = (item.quantity + delta).coerceIn(0L, 100000L)
            dao.updateScrapQty(userId, item.id, newQty, System.currentTimeMillis())
        }

    override suspend fun saveRiderDaily(
        userId: String,
        branchId: String,
        rider: RiderDailySales,
        existingId: String?
    ): Result<Unit> = runCatchingSafe {
        val name = rider.riderName.trim().uppercase().take(50)
        require(name.isNotEmpty()) { "Rider name is required." }
        val now = System.currentTimeMillis()
        db.withTransaction {
            var profileId = rider.riderProfileId
            if (profileId.isBlank()) {
                val matched = dao.getAllRiderProfiles(userId).firstOrNull {
                    it.branchId == branchId && it.name.equals(name, ignoreCase = true)
                }
                if (matched != null) {
                    profileId = matched.id
                } else {
                    profileId = newId()
                    dao.upsertRiderProfile(
                        LocalRiderProfileEntity(
                            id = profileId,
                            userId = userId,
                            branchId = branchId,
                            name = name,
                            createdAtMs = now,
                            updatedAtMs = now
                        )
                    )
                }
            }
            val id = if (existingId.isNullOrBlank()) newId() else existingId
            val reportDate = rider.reportDate.trim().take(20).ifEmpty { ReportFormatter.todayIsoDate() }
            dao.upsertRiderDaily(
                LocalRiderDailyEntity(
                    id = id,
                    userId = userId,
                    branchId = branchId,
                    riderProfileId = profileId.take(128),
                    riderName = name,
                    reportDate = reportDate,
                    dailySalesRm = rider.dailySalesRm.coerceIn(0.0, 1000000.0),
                    extraRm = rider.extraRm.coerceIn(0.0, 100000.0),
                    otherExtraRm = rider.otherExtraRm.coerceIn(0.0, 100000.0),
                    advanceRm = rider.advanceRm.coerceIn(0.0, 100000.0),
                    medicalRm = rider.medicalRm.coerceIn(0.0, 100000.0),
                    leaveDays = rider.leaveDays.coerceIn(0L, 31L),
                    dailyBatteryJobs = rider.dailyBatteryJobs.coerceIn(0L, 500L),
                    monthlyJobs = rider.monthlyJobs.coerceIn(0L, 5000L),
                    monthlyPeriodLabel = rider.monthlyPeriodLabel.trim().take(40)
                        .ifEmpty { ReportFormatter.monthPeriodLabel(reportDate) },
                    createdAtMs = rider.createdAt?.toDate()?.time ?: now,
                    updatedAtMs = now
                )
            )
        }
    }

    override suspend fun deleteRiderDaily(userId: String, riderId: String): Result<Unit> = runCatchingSafe {
        dao.deleteRiderDaily(userId, riderId)
    }

    override suspend fun setRiderWorking(
        userId: String,
        branchId: String,
        profile: RiderProfile,
        isWorking: Boolean,
        activeDate: String
    ): Result<Unit> = runCatchingSafe {
        val now = System.currentTimeMillis()
        val cleanDate = activeDate.trim().take(20).ifEmpty { ReportFormatter.todayIsoDate() }
        db.withTransaction {
            val existing = dao.getRiderProfileById(userId, profile.id)
            if (existing != null) {
                dao.upsertRiderProfile(existing.copy(isWorking = isWorking, updatedAtMs = now))
            } else {
                dao.upsertRiderProfile(
                    LocalRiderProfileEntity(
                        id = profile.id.ifBlank { newId() },
                        userId = userId,
                        branchId = branchId,
                        name = profile.name.trim().uppercase().take(50),
                        isWorking = isWorking,
                        createdAtMs = now,
                        updatedAtMs = now
                    )
                )
            }
            if (isWorking) {
                val alreadyExists = dao.getAllRiders(userId).any { r ->
                    val sameBranch = r.branchId == branchId || (r.branchId.isEmpty() && branchId == BangiSeedData.DEFAULT_BRANCH_ID)
                    val dateMatch = r.reportDate == cleanDate
                    val riderMatch = (r.riderProfileId.isNotBlank() && r.riderProfileId == profile.id) ||
                        r.riderName.equals(profile.name, ignoreCase = true)
                    sameBranch && dateMatch && riderMatch
                }
                if (!alreadyExists) {
                    dao.upsertRiderDaily(
                        LocalRiderDailyEntity(
                            id = newId(),
                            userId = userId,
                            branchId = branchId,
                            riderProfileId = profile.id,
                            riderName = profile.name.trim().uppercase().take(50),
                            reportDate = cleanDate,
                            dailySalesRm = 0.0,
                            extraRm = 0.0,
                            otherExtraRm = 0.0,
                            advanceRm = 0.0,
                            medicalRm = 0.0,
                            leaveDays = 0L,
                            dailyBatteryJobs = 0L,
                            monthlyJobs = 0L,
                            monthlyPeriodLabel = ReportFormatter.monthPeriodLabel(cleanDate),
                            createdAtMs = now,
                            updatedAtMs = now
                        )
                    )
                }
            }
        }
    }

    override suspend fun saveWarrantyClaim(
        userId: String,
        branchId: String,
        claim: WarrantyClaim,
        existingId: String?
    ): Result<Unit> = runCatchingSafe {
        val now = System.currentTimeMillis()
        val id = if (existingId.isNullOrBlank()) newId() else existingId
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

        db.withTransaction {
            val prevEntity = if (!existingId.isNullOrBlank()) dao.getWarrantyClaimById(userId, existingId) else null
            val previousDeductedStockId = prevEntity?.deductedStockId?.trim().orEmpty()

            if (previousDeductedStockId.isNotEmpty() && previousDeductedStockId != requestedStockId) {
                val prevStock = dao.getStockItemById(userId, previousDeductedStockId)
                if (prevStock != null) {
                    dao.upsertStockItem(prevStock.copy(quantity = prevStock.quantity + 1L, updatedAtMs = now))
                    dao.insertStockMovement(
                        LocalStockMovementEntity(
                            id = newId(),
                            userId = userId,
                            branchId = prevStock.branchId.ifBlank { branchId },
                            stockItemId = prevStock.id,
                            groupName = prevStock.groupName,
                            variantName = prevStock.variantName,
                            movementType = MovementType.ADJUST.name,
                            quantityDelta = 1L,
                            supplier = claim.supplier.trim().take(60),
                            referenceNo = claim.serialNo.trim().uppercase().take(60),
                            note = "Warranty claim updated — stock restored",
                            date = cleanDate,
                            createdAtMs = now,
                            updatedAtMs = now
                        )
                    )
                }
            }

            var finalDeductedStockId = ""
            if (claimTypeEnum.deductsStock && requestedStockId.isNotEmpty()) {
                if (requestedStockId == previousDeductedStockId) {
                    finalDeductedStockId = previousDeductedStockId
                } else {
                    val targetStock = dao.getStockItemById(userId, requestedStockId)
                    if (targetStock != null) {
                        val nextQty = (targetStock.quantity - 1L).coerceAtLeast(0L)
                        dao.upsertStockItem(targetStock.copy(quantity = nextQty, updatedAtMs = now))
                        dao.insertStockMovement(
                            LocalStockMovementEntity(
                                id = newId(),
                                userId = userId,
                                branchId = targetStock.branchId.ifBlank { branchId },
                                stockItemId = targetStock.id,
                                groupName = targetStock.groupName,
                                variantName = targetStock.variantName,
                                movementType = MovementType.STOCK_OUT.name,
                                quantityDelta = -1L,
                                supplier = claim.supplier.trim().take(60),
                                referenceNo = claim.serialNo.trim().uppercase().take(60),
                                note = "Warranty claim: New Battery",
                                date = cleanDate,
                                createdAtMs = now,
                                updatedAtMs = now
                            )
                        )
                        finalDeductedStockId = requestedStockId
                    }
                }
            }

            dao.upsertWarrantyClaim(
                LocalWarrantyClaimEntity(
                    id = id,
                    userId = userId,
                    branchId = branchId,
                    date = cleanDate,
                    batterySize = cleanSize.ifEmpty { cleanBrand.take(50) },
                    brandModel = cleanBrand.ifEmpty { cleanSize.take(60) },
                    claimType = claimTypeEnum.name,
                    deductedStockId = finalDeductedStockId,
                    status = claim.parsedStatus.name,
                    customerPlate = claim.customerPlate.trim().uppercase().take(24),
                    customerName = claim.customerName.trim().take(60),
                    customerPhone = claim.customerPhone.trim().take(24),
                    supplier = claim.supplier.trim().take(60),
                    serialNo = claim.serialNo.trim().uppercase().take(60),
                    note = claim.note.trim().take(400),
                    createdAtMs = claim.createdAt?.toDate()?.time ?: prevEntity?.createdAtMs ?: now,
                    updatedAtMs = now
                )
            )
        }
    }

    override suspend fun deleteWarrantyClaim(userId: String, claimId: String): Result<Unit> = runCatchingSafe {
        val now = System.currentTimeMillis()
        db.withTransaction {
            val prevEntity = dao.getWarrantyClaimById(userId, claimId)
            val deductedId = prevEntity?.deductedStockId?.trim().orEmpty()
            if (deductedId.isNotEmpty()) {
                val stock = dao.getStockItemById(userId, deductedId)
                if (stock != null) {
                    dao.upsertStockItem(stock.copy(quantity = stock.quantity + 1L, updatedAtMs = now))
                    dao.insertStockMovement(
                        LocalStockMovementEntity(
                            id = newId(),
                            userId = userId,
                            branchId = stock.branchId,
                            stockItemId = stock.id,
                            groupName = stock.groupName,
                            variantName = stock.variantName,
                            movementType = MovementType.ADJUST.name,
                            quantityDelta = 1L,
                            supplier = prevEntity?.supplier.orEmpty().take(60),
                            referenceNo = prevEntity?.serialNo.orEmpty().take(60),
                            note = "Warranty claim deleted — stock restored",
                            date = prevEntity?.date.orEmpty().ifBlank { ReportFormatter.todayIsoDate() },
                            createdAtMs = now,
                            updatedAtMs = now
                        )
                    )
                }
            }
            dao.deleteWarrantyClaim(userId, claimId)
        }
    }

    override suspend fun resetBranchClosingData(userId: String, branchId: String): Result<Unit> = runCatchingSafe {
        val now = System.currentTimeMillis()
        db.withTransaction {
            dao.resetBranchCounters(userId, branchId, now)
            dao.deleteBranchJobs(userId, branchId)
        }
    }

    override suspend fun resetBranchStockData(userId: String, branchId: String): Result<Unit> = runCatchingSafe {
        val now = System.currentTimeMillis()
        db.withTransaction {
            dao.resetBranchStockQuantities(userId, branchId, now)
            dao.resetBranchSecondHand(userId, branchId, now)
            dao.resetBranchScrap(userId, branchId, now)
            dao.deleteBranchStockMovements(userId, branchId)
        }
    }

    override suspend fun resetBranchRidersData(userId: String, branchId: String): Result<Unit> = runCatchingSafe {
        db.withTransaction {
            dao.deleteBranchRiders(userId, branchId)
        }
    }

    override suspend fun resetBranchWarrantyData(userId: String, branchId: String): Result<Unit> = runCatchingSafe {
        db.withTransaction {
            dao.deleteBranchWarrantyClaims(userId, branchId)
        }
    }

    override suspend fun resetAllDataToZero(userId: String): Result<Unit> = runCatchingSafe {
        val now = System.currentTimeMillis()
        db.withTransaction {
            dao.resetAllBranchCounters(userId, now)
            dao.resetAllStockQuantities(userId, now)
            dao.resetAllSecondHand(userId, now)
            dao.resetAllScrap(userId, now)
            dao.deleteAllJobs(userId)
            dao.deleteAllStockMovements(userId)
            dao.deleteAllRiders(userId)
            dao.deleteAllWarrantyClaims(userId)
        }
    }

    private suspend fun <T> runCatchingSafe(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
