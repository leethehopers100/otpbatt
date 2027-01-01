package com.example.data

import kotlinx.coroutines.flow.Flow

interface BattOpsDataSource {
    fun observeBranches(userId: String): Flow<List<BranchSettings>>
    fun observeJobs(userId: String): Flow<List<DailyJob>>
    fun observeStockItems(userId: String): Flow<List<StockItem>>
    fun observeStockMovements(userId: String): Flow<List<StockMovement>>
    fun observeSecondHandItems(userId: String): Flow<List<SecondHandItem>>
    fun observeScrapItems(userId: String): Flow<List<ScrapItem>>
    fun observeRiderProfiles(userId: String): Flow<List<RiderProfile>>
    fun observeRiders(userId: String): Flow<List<RiderDailySales>>
    fun observeWarrantyClaims(userId: String): Flow<List<WarrantyClaim>>

    suspend fun saveBranch(
        userId: String,
        branch: BranchSettings,
        existingId: String? = null
    ): Result<String>

    suspend fun deleteBranch(userId: String, branchId: String): Result<Unit>

    suspend fun saveRiderProfile(
        userId: String,
        branchId: String,
        name: String,
        existingProfileId: String? = null
    ): Result<String>

    suspend fun deleteRiderProfile(
        userId: String,
        profileId: String,
        riderName: String,
        branchId: String
    ): Result<Unit>

    suspend fun setRiderWorking(
        userId: String,
        branchId: String,
        profile: RiderProfile,
        isWorking: Boolean,
        activeDate: String
    ): Result<Unit>

    suspend fun saveJobSynced(
        userId: String,
        branch: BranchSettings,
        job: DailyJob,
        existingJob: DailyJob? = null,
        deductStockItem: StockItem? = null,
        syncToRider: Boolean = true,
        syncMonthly: Boolean = true,
        currentRidersForBranch: List<RiderDailySales> = emptyList()
    ): Result<Unit>

    suspend fun deleteJobSynced(
        userId: String,
        branch: BranchSettings,
        job: DailyJob,
        currentRidersForBranch: List<RiderDailySales>
    ): Result<Unit>

    suspend fun saveStockItem(
        userId: String,
        branchId: String,
        activeDate: String,
        item: StockItem,
        existing: StockItem? = null
    ): Result<Unit>

    suspend fun deleteStockItem(userId: String, stockItemId: String): Result<Unit>

    suspend fun reorderStockItems(userId: String, orderUpdates: List<Pair<String, Long>>): Result<Unit>

    suspend fun renameStockGroup(
        userId: String,
        branchId: String,
        oldGroupName: String,
        newGroupName: String,
        itemsInGroup: List<StockItem>
    ): Result<Int>

    suspend fun splitSlashStockItems(
        userId: String,
        branchId: String,
        allBranchItems: List<StockItem>
    ): Result<Int>

    suspend fun adjustStockQuantitySynced(
        userId: String,
        branchId: String,
        activeDate: String,
        item: StockItem,
        delta: Long
    ): Result<Unit>

    suspend fun recordStockMovement(
        userId: String,
        branchId: String,
        item: StockItem,
        type: MovementType,
        qtyAbs: Long,
        supplier: String,
        referenceNo: String,
        note: String,
        date: String
    ): Result<Unit>

    suspend fun importStockBatch(
        userId: String,
        branchId: String,
        activeDate: String,
        rows: List<ParsedStockRow>,
        existingBranchStock: List<StockItem>,
        mode: StockImportMode,
        sourceLabel: String
    ): Result<Int>

    suspend fun importDailyReport(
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
    ): Result<String>

    suspend fun saveSecondHandItem(
        userId: String,
        branchId: String,
        item: SecondHandItem,
        existingId: String? = null
    ): Result<Unit>

    suspend fun adjustSecondHandQuantity(userId: String, item: SecondHandItem, delta: Long): Result<Unit>

    suspend fun saveScrapItem(
        userId: String,
        branchId: String,
        item: ScrapItem,
        existingId: String? = null
    ): Result<Unit>

    suspend fun adjustScrapQuantity(userId: String, item: ScrapItem, delta: Long): Result<Unit>

    suspend fun saveRiderDaily(
        userId: String,
        branchId: String,
        rider: RiderDailySales,
        existingId: String? = null
    ): Result<Unit>

    suspend fun deleteRiderDaily(userId: String, riderId: String): Result<Unit>

    suspend fun saveWarrantyClaim(
        userId: String,
        branchId: String,
        claim: WarrantyClaim,
        existingId: String? = null
    ): Result<Unit>

    suspend fun deleteWarrantyClaim(userId: String, claimId: String): Result<Unit>

    suspend fun resetBranchClosingData(userId: String, branchId: String): Result<Unit>
    suspend fun resetBranchStockData(userId: String, branchId: String): Result<Unit>
    suspend fun resetBranchRidersData(userId: String, branchId: String): Result<Unit>
    suspend fun resetBranchWarrantyData(userId: String, branchId: String): Result<Unit>

    suspend fun resetAllDataToZero(userId: String): Result<Unit>
}
