package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BangiSeedData
import com.example.data.BattOpsDataSource
import com.example.data.BranchSettings
import com.example.data.DailyJob
import com.example.data.JobType
import com.example.data.MovementType
import com.example.data.ParsedDailyReport
import com.example.data.ParsedPastJobRow
import com.example.data.ParsedScrapRow
import com.example.data.ParsedSecondHandRow
import com.example.data.ParsedStockRow
import com.example.data.ParsedWarrantyRow
import com.example.data.PaymentMethod
import com.example.data.ReportFormatter
import com.example.data.RiderDailySales
import com.example.data.RiderProfile
import com.example.data.ScrapItem
import com.example.data.SecondHandItem
import com.example.data.StockImportMode
import com.example.data.StockItem
import com.example.data.StockMovement
import com.example.data.StockNameHelper
import com.example.data.UiState
import com.example.data.WarrantyClaim
import com.example.data.friendlyFirestoreMessage
import com.example.ui.components.RefundDestination
import com.example.util.AppDiagnosticsLog
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class BattOpsViewModel(
    private val repository: BattOpsDataSource,
    val currentUserId: String
) : ViewModel() {

    private fun <T> Flow<T>.toUiStateFlow(label: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                val msg = friendlyFirestoreMessage(root)
                Log.w(TAG, "Error observing $label", root)
                AppDiagnosticsLog.recordError("Observe:$label", msg)
                emit(UiState.Error(msg))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val branchesState: StateFlow<UiState<List<BranchSettings>>> =
        repository.observeBranches(currentUserId).toUiStateFlow("branches")

    val jobsState: StateFlow<UiState<List<DailyJob>>> =
        repository.observeJobs(currentUserId).toUiStateFlow("jobs")

    val stockState: StateFlow<UiState<List<StockItem>>> =
        repository.observeStockItems(currentUserId).toUiStateFlow("stockItems")

    val movementsState: StateFlow<UiState<List<StockMovement>>> =
        repository.observeStockMovements(currentUserId).toUiStateFlow("stockMovements")

    val secondHandState: StateFlow<UiState<List<SecondHandItem>>> =
        repository.observeSecondHandItems(currentUserId).toUiStateFlow("secondHandItems")

    val scrapState: StateFlow<UiState<List<ScrapItem>>> =
        repository.observeScrapItems(currentUserId).toUiStateFlow("scrapItems")

    val riderProfilesState: StateFlow<UiState<List<RiderProfile>>> =
        repository.observeRiderProfiles(currentUserId).toUiStateFlow("riderProfiles")

    val ridersState: StateFlow<UiState<List<RiderDailySales>>> =
        repository.observeRiders(currentUserId).toUiStateFlow("riders")

    val warrantyClaimsState: StateFlow<UiState<List<WarrantyClaim>>> =
        repository.observeWarrantyClaims(currentUserId).toUiStateFlow("warrantyClaims")

    private val _activeBranchId = MutableStateFlow(BangiSeedData.DEFAULT_BRANCH_ID)
    val activeBranchId: StateFlow<String> = _activeBranchId.asStateFlow()

    private val _activeDate = MutableStateFlow(ReportFormatter.todayIsoDate())
    val activeDate: StateFlow<String> = _activeDate.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    fun selectBranch(branchId: String) {
        _activeBranchId.value = branchId
    }

    fun selectDate(isoDate: String) {
        _activeDate.value = isoDate
    }

    fun shiftDate(deltaDays: Int) {
        _activeDate.value = ReportFormatter.shiftIsoDate(_activeDate.value, deltaDays)
    }

    private fun runMutation(successMessage: String?, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                block()
                    .onSuccess { if (successMessage != null) _messages.tryEmit(successMessage) }
                    .onFailure {
                        val msg = friendlyFirestoreMessage(it)
                        AppDiagnosticsLog.recordError("Mutation", msg)
                        _messages.tryEmit(msg)
                    }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun resetBranchClosingData(branchId: String) {
        runMutation("Closing & sales data reset") {
            repository.resetBranchClosingData(currentUserId, branchId)
        }
    }

    fun resetBranchStockData(branchId: String) {
        runMutation("Stock, 2nd-hand & scrap reset to 0") {
            repository.resetBranchStockData(currentUserId, branchId)
        }
    }

    fun resetBranchRidersData(branchId: String) {
        runMutation("Rider daily records reset") {
            repository.resetBranchRidersData(currentUserId, branchId)
        }
    }

    fun resetBranchWarrantyData(branchId: String) {
        runMutation("Warranty claims reset") {
            repository.resetBranchWarrantyData(currentUserId, branchId)
        }
    }

    fun resetAllDataToZero() {
        runMutation("All data reset to 0") {
            repository.resetAllDataToZero(currentUserId)
        }
    }

    fun saveBranch(branch: BranchSettings, existingId: String?, switchToNew: Boolean = true) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repository.saveBranch(currentUserId, branch, existingId)
                    .onSuccess { id ->
                        if (existingId.isNullOrBlank() && switchToNew) {
                            _activeBranchId.value = id
                        }
                        _messages.tryEmit(
                            if (existingId.isNullOrBlank()) "Branch ${branch.branchName.uppercase()} added"
                            else "Branch updated"
                        )
                    }
                    .onFailure { _messages.tryEmit(friendlyFirestoreMessage(it)) }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun deleteBranch(branchId: String, fallbackBranchId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repository.deleteBranch(currentUserId, branchId)
                    .onSuccess {
                        if (_activeBranchId.value == branchId) _activeBranchId.value = fallbackBranchId
                        _messages.tryEmit("Branch removed")
                    }
                    .onFailure { _messages.tryEmit(friendlyFirestoreMessage(it)) }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun saveRiderProfile(branchId: String, name: String, existingProfileId: String?) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repository.saveRiderProfile(currentUserId, branchId, name, existingProfileId)
                    .onSuccess {
                        _messages.tryEmit(if (existingProfileId.isNullOrBlank()) "Rider added" else "Rider renamed")
                    }
                    .onFailure { _messages.tryEmit(friendlyFirestoreMessage(it)) }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun deleteRiderProfile(profileId: String, riderName: String, branchId: String) =
        runMutation("Rider removed") {
            repository.deleteRiderProfile(currentUserId, profileId, riderName, branchId)
        }

    fun setRiderWorking(branchId: String, profile: RiderProfile, isWorking: Boolean) =
        runMutation(
            if (isWorking) "${profile.name} set to Working (ON)"
            else "${profile.name} set to OFF"
        ) {
            repository.setRiderWorking(currentUserId, branchId, profile, isWorking, _activeDate.value)
        }

    fun saveWarrantyClaim(branchId: String, claim: WarrantyClaim, existingId: String?) =
        runMutation(
            when {
                existingId.isNullOrBlank() && claim.parsedClaimType.deductsStock && claim.deductedStockId.isNotBlank() ->
                    "Warranty claim added (stock -1)"
                existingId.isNullOrBlank() -> "Warranty claim added"
                else -> "Warranty claim updated"
            }
        ) {
            repository.saveWarrantyClaim(currentUserId, branchId, claim, existingId)
        }

    fun deleteWarrantyClaim(claimId: String) = runMutation("Warranty claim removed") {
        repository.deleteWarrantyClaim(currentUserId, claimId)
    }

    fun importWarrantyClaimsBatch(branchId: String, rows: List<ParsedWarrantyRow>) {
        if (rows.isEmpty()) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                var saved = 0
                for (row in rows) {
                    val claim = WarrantyClaim(
                        branchId = branchId,
                        date = row.date.ifBlank { _activeDate.value },
                        batterySize = row.batterySize.trim().uppercase().take(40),
                        brandModel = row.brandModel.trim().take(60),
                        claimType = row.claimType.name,
                        status = row.status.name,
                        customerPlate = row.customerPlate.trim().uppercase().take(30),
                        customerPhone = row.customerPhone.trim().take(30),
                        supplier = row.supplier.trim().take(80),
                        serialNo = row.serialNo.trim().take(60),
                        note = row.note.trim().take(400)
                    )
                    repository.saveWarrantyClaim(currentUserId, branchId, claim, null).getOrThrow()
                    saved++
                }
                _messages.tryEmit("Imported $saved warranty claim(s)")
            } catch (e: Exception) {
                _messages.tryEmit(friendlyFirestoreMessage(e))
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun saveJobSynced(
        branch: BranchSettings,
        job: DailyJob,
        existingJob: DailyJob?,
        deductStockItem: StockItem?,
        syncToRider: Boolean,
        syncMonthly: Boolean,
        currentRidersForBranch: List<RiderDailySales>
    ) = runMutation(
        buildString {
            append(if (existingJob != null) "Job updated" else "Job saved")
            val tags = mutableListOf<String>()
            if (existingJob == null && deductStockItem != null) tags.add("stock deducted")
            if (syncToRider && job.riderName.isNotBlank() && !job.riderName.equals("WALK-IN", ignoreCase = true)) {
                tags.add("rider synced")
            }
            if (job.scrapCategory.isNotBlank() && job.scrapQty > 0L) tags.add("scrap synced")
            if (tags.isNotEmpty()) {
                append(" • ")
                append(tags.joinToString(" & "))
            }
        }
    ) {
        repository.saveJobSynced(
            userId = currentUserId,
            branch = branch,
            job = job,
            existingJob = existingJob,
            deductStockItem = deductStockItem,
            syncToRider = syncToRider,
            syncMonthly = syncMonthly,
            currentRidersForBranch = currentRidersForBranch
        )
    }

    fun importPastJobsBatch(
        branch: BranchSettings,
        branchExists: Boolean,
        reportDate: String,
        riderName: String,
        riderProfileId: String,
        rows: List<ParsedPastJobRow>,
        stockItems: List<StockItem> = emptyList(),
        currentRidersForBranch: List<RiderDailySales> = emptyList(),
        riderProfiles: List<RiderProfile> = emptyList(),
        syncStockAndScrap: Boolean = false,
        syncToRider: Boolean = true,
        updateMonthlyCounters: Boolean = true
    ) {
        if (rows.isEmpty()) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val cleanDate = reportDate.trim().take(20).ifEmpty { _activeDate.value }
                val cleanDefaultRider = riderName.trim().uppercase().take(40).ifEmpty { "WALK-IN" }
                var savedCount = 0L
                var deductedCount = 0L

                var addBattery = 0L
                var addWarranty = 0L
                var addFreeWarranty = 0L
                var addJumpstart = 0L
                var addTroubleshoot = 0L
                var addCharging = 0L
                var addSecondHand = 0L

                data class RiderDelta(
                    var salesRm: Double = 0.0,
                    var extraRm: Double = 0.0,
                    var otherExtraRm: Double = 0.0,
                    var batteryJobs: Long = 0L,
                    var profileId: String = ""
                )
                val riderDeltas = linkedMapOf<String, RiderDelta>()

                for (row in rows) {
                    val qty = row.quantity.coerceIn(1L, 999L)
                    val rowRider = row.riderName.trim().uppercase().take(40).ifEmpty { cleanDefaultRider }
                    val matchedProfileId = riderProfiles
                        .firstOrNull { it.name.equals(rowRider, ignoreCase = true) }
                        ?.id
                        ?.takeIf { it.isNotBlank() }
                        ?: if (rowRider.equals(cleanDefaultRider, ignoreCase = true)) riderProfileId else ""

                    val resolvedPayment = row.paymentMethod.trim().ifBlank {
                        if (row.amountRm > 0.0) PaymentMethod.BANK.name else ""
                    }
                    val matchedStock = if (syncStockAndScrap && row.jobType == JobType.BATTERY) {
                        matchStockItemForJob(row.batterySize, row.brandModel, stockItems)
                    } else null

                    val scrapCat = row.scrapCategory.trim().uppercase().take(40)
                    val applyScrapNow = syncStockAndScrap && scrapCat.isNotEmpty() && row.scrapQty > 0L

                    val noteText = buildList {
                        if (row.note.isNotBlank()) add(row.note.trim())
                        if (!syncStockAndScrap && scrapCat.isNotEmpty()) add("Scrap: $scrapCat")
                    }.joinToString(" • ").take(300).ifEmpty {
                        if (syncStockAndScrap) "Report entry" else "Imported past report"
                    }

                    val job = DailyJob(
                        branchId = branch.id,
                        date = cleanDate,
                        batterySize = row.batterySize.trim().uppercase().take(40),
                        brandModel = row.brandModel.trim().uppercase().take(60),
                        jobType = row.jobType.name,
                        quantity = qty,
                        riderName = rowRider,
                        riderProfileId = matchedProfileId,
                        stockItemId = matchedStock?.id.orEmpty(),
                        amountRm = row.amountRm.coerceIn(0.0, 100000.0),
                        extraRm = row.extraRm.coerceIn(0.0, 100000.0),
                        otherExtraRm = row.otherExtraRm.coerceIn(0.0, 100000.0),
                        paymentMethod = resolvedPayment,
                        customerPlate = row.customerPlate.trim().uppercase().take(30),
                        customerPhone = row.customerPhone.trim().take(30),
                        scrapCategory = scrapCat,
                        scrapQty = if (applyScrapNow) row.scrapQty.coerceIn(0L, 99L) else 0L,
                        note = noteText
                    )
                    repository.saveJobSynced(
                        userId = currentUserId,
                        branch = branch,
                        job = job,
                        existingJob = null,
                        deductStockItem = matchedStock,
                        syncToRider = false,
                        syncMonthly = false,
                        currentRidersForBranch = emptyList()
                    ).getOrThrow()

                    if (matchedStock != null) deductedCount += qty

                    if (syncToRider && rowRider.isNotBlank() && rowRider != "WALK-IN") {
                        val delta = riderDeltas.getOrPut(rowRider) { RiderDelta(profileId = matchedProfileId) }
                        if (delta.profileId.isBlank() && matchedProfileId.isNotBlank()) {
                            delta.profileId = matchedProfileId
                        }
                        if (PaymentMethod.countsForRiderSales(resolvedPayment)) {
                            delta.salesRm += row.amountRm.coerceIn(0.0, 100000.0)
                        }
                        delta.extraRm += row.extraRm.coerceIn(0.0, 100000.0)
                        delta.otherExtraRm += row.otherExtraRm.coerceIn(0.0, 100000.0)
                        if (row.jobType == JobType.BATTERY || row.jobType == JobType.SECOND_HAND) {
                            delta.batteryJobs += qty
                        }
                    }

                    when (row.jobType) {
                        JobType.BATTERY -> addBattery += qty
                        JobType.WARRANTY -> addWarranty += qty
                        JobType.FREE_WARRANTY -> addFreeWarranty += qty
                        JobType.JUMPSTART -> addJumpstart += qty
                        JobType.TROUBLESHOOT -> addTroubleshoot += qty
                        JobType.CHARGING -> addCharging += qty
                        JobType.SECOND_HAND -> addSecondHand += qty
                    }
                    savedCount += qty
                }

                // Aggregate & save each named rider ONCE for reportDate (avoids duplicate rider docs)
                if (syncToRider && riderDeltas.isNotEmpty()) {
                    val periodLabel = ReportFormatter.monthPeriodLabel(cleanDate)
                    for ((rName, delta) in riderDeltas) {
                        val existingRider = currentRidersForBranch.firstOrNull {
                            it.reportDate == cleanDate &&
                                ((delta.profileId.isNotBlank() && it.riderProfileId == delta.profileId) ||
                                    it.riderName.equals(rName, ignoreCase = true))
                        }
                        val updatedRider = if (existingRider != null && existingRider.id.isNotBlank()) {
                            existingRider.copy(
                                dailySalesRm = (existingRider.dailySalesRm + delta.salesRm).coerceIn(0.0, 1000000.0),
                                extraRm = (existingRider.extraRm + delta.extraRm).coerceIn(0.0, 100000.0),
                                otherExtraRm = (existingRider.otherExtraRm + delta.otherExtraRm).coerceIn(0.0, 100000.0),
                                dailyBatteryJobs = (existingRider.dailyBatteryJobs + delta.batteryJobs).coerceIn(0L, 500L),
                                monthlyJobs = (existingRider.monthlyJobs + delta.batteryJobs).coerceIn(0L, 5000L)
                            )
                        } else {
                            RiderDailySales(
                                branchId = branch.id,
                                riderProfileId = delta.profileId,
                                riderName = rName,
                                reportDate = cleanDate,
                                dailySalesRm = delta.salesRm.coerceIn(0.0, 1000000.0),
                                extraRm = delta.extraRm.coerceIn(0.0, 100000.0),
                                otherExtraRm = delta.otherExtraRm.coerceIn(0.0, 100000.0),
                                advanceRm = 0.0,
                                medicalRm = 0.0,
                                leaveDays = 0L,
                                dailyBatteryJobs = delta.batteryJobs.coerceIn(0L, 500L),
                                monthlyJobs = delta.batteryJobs.coerceIn(0L, 5000L),
                                monthlyPeriodLabel = periodLabel
                            )
                        }
                        repository.saveRiderDaily(
                            userId = currentUserId,
                            branchId = branch.id,
                            rider = updatedRider,
                            existingId = existingRider?.id?.takeIf { it.isNotBlank() }
                        ).getOrThrow()
                    }
                }

                var didUpdateMonthly = false
                if (updateMonthlyCounters && branch.id.isNotBlank() && branchExists) {
                    val batchYearMonth = cleanDate.take(7)
                    val storedYearMonth = ReportFormatter.monthLabelToYearMonth(branch.reportMonthLabel)
                    val batchMonthLabel = ReportFormatter.isoDateToMonthLabel(cleanDate)
                    val isForwardNewMonth = batchYearMonth.length == 7 &&
                        storedYearMonth.length == 7 &&
                        batchYearMonth > storedYearMonth
                    val isPastOlderMonth = batchYearMonth.length == 7 &&
                        storedYearMonth.length == 7 &&
                        batchYearMonth < storedYearMonth

                    if (!isPastOlderMonth) {
                        val updatedBranch = if (isForwardNewMonth) {
                            branch.copy(
                                reportDate = cleanDate,
                                reportMonthLabel = batchMonthLabel,
                                batteriesSold = addBattery.coerceIn(0L, 100000L),
                                warrantyCount = addWarranty.coerceIn(0L, 100000L),
                                freeWarrantyCount = addFreeWarranty.coerceIn(0L, 100000L),
                                jumpstartCount = addJumpstart.coerceIn(0L, 100000L),
                                troubleshootCount = addTroubleshoot.coerceIn(0L, 100000L),
                                chargingCount = addCharging.coerceIn(0L, 100000L),
                                secondHandCount = addSecondHand.coerceIn(0L, 100000L),
                                totalBatterySalesNote = (addBattery + addSecondHand).coerceIn(0L, 100000L)
                            )
                        } else {
                            branch.copy(
                                batteriesSold = (branch.batteriesSold + addBattery).coerceIn(0L, 100000L),
                                warrantyCount = (branch.warrantyCount + addWarranty).coerceIn(0L, 100000L),
                                freeWarrantyCount = (branch.freeWarrantyCount + addFreeWarranty).coerceIn(0L, 100000L),
                                jumpstartCount = (branch.jumpstartCount + addJumpstart).coerceIn(0L, 100000L),
                                troubleshootCount = (branch.troubleshootCount + addTroubleshoot).coerceIn(0L, 100000L),
                                chargingCount = (branch.chargingCount + addCharging).coerceIn(0L, 100000L),
                                secondHandCount = (branch.secondHandCount + addSecondHand).coerceIn(0L, 100000L),
                                totalBatterySalesNote = (branch.totalBatterySalesNote + addBattery + addSecondHand).coerceIn(0L, 100000L)
                            )
                        }
                        repository.saveBranch(currentUserId, updatedBranch, branch.id).getOrThrow()
                        didUpdateMonthly = true
                    }
                }

                val tags = buildList {
                    if (deductedCount > 0L) add("stock -$deductedCount")
                    if (syncToRider && riderDeltas.isNotEmpty()) add("${riderDeltas.size} rider(s) synced")
                    if (didUpdateMonthly) add("monthly updated")
                }
                val suffix = if (tags.isNotEmpty()) " • ${tags.joinToString(" & ")}" else ""
                _messages.tryEmit(
                    "Saved $savedCount job(s) for ${ReportFormatter.formatDisplayDate(cleanDate)}$suffix"
                )
            } catch (e: Exception) {
                _messages.tryEmit(friendlyFirestoreMessage(e))
            } finally {
                _isBusy.value = false
            }
        }
    }

    private fun matchStockItemForJob(
        batterySize: String,
        brandModel: String,
        stockItems: List<StockItem>
    ): StockItem? {
        val size = batterySize.trim().uppercase()
        val brand = brandModel.trim().uppercase()
        if (size.isEmpty() && brand.isEmpty()) return null
        val targetTokens = listOf(size, brand)
            .joinToString(" ")
            .split(Regex("""[\s/]+"""))
            .filter { it.isNotBlank() }

        return stockItems.firstOrNull { item ->
            val combined = "${item.groupName} ${item.variantName}".uppercase()
            size.isNotEmpty() && brand.isNotEmpty() && combined.contains(size) && combined.contains(brand)
        } ?: stockItems.firstOrNull { item ->
            val combined = "${item.groupName} ${item.variantName}".uppercase()
            targetTokens.size >= 2 && targetTokens.all { combined.contains(it) }
        } ?: stockItems.firstOrNull { item ->
            val combined = "${item.groupName} ${item.variantName}".uppercase()
            size.isNotEmpty() && combined.contains(size)
        }
    }

    fun deleteJobSynced(
        branch: BranchSettings,
        job: DailyJob,
        currentRidersForBranch: List<RiderDailySales>
    ) = runMutation("Job deleted & synced back") {
        repository.deleteJobSynced(currentUserId, branch, job, currentRidersForBranch)
    }

    fun saveStockItem(branchId: String, item: StockItem, existing: StockItem?) {
        val pairs = StockNameHelper.expandPairs(item.groupName, item.variantName)
        if (pairs.size <= 1) {
            runMutation(if (existing == null) "Battery SKU added" else "Battery SKU updated & logged") {
                repository.saveStockItem(currentUserId, branchId, _activeDate.value, item, existing)
            }
            return
        }
        val (firstGroup, firstVariant) = pairs.first()
        val msg = if (existing == null) {
            "Auto-split into ${pairs.size} products"
        } else {
            "Updated & split into ${pairs.size} products"
        }
        runMutation(msg) {
            val firstResult = repository.saveStockItem(
                currentUserId,
                branchId,
                _activeDate.value,
                item.copy(groupName = firstGroup, variantName = firstVariant),
                existing
            )
            if (firstResult.isFailure) return@runMutation firstResult
            pairs.drop(1).forEach { (g, v) ->
                val res = repository.saveStockItem(
                    userId = currentUserId,
                    branchId = branchId,
                    activeDate = _activeDate.value,
                    item = item.copy(
                        id = "",
                        groupName = g,
                        variantName = v,
                        quantity = 0L,
                        warrantyQty = 0L,
                        displayDetail = ""
                    ),
                    existing = null
                )
                if (res.isFailure) return@runMutation res
            }
            Result.success(Unit)
        }
    }

    fun deleteStockItem(item: StockItem) =
        runMutation("Product removed") {
            repository.deleteStockItem(currentUserId, item.id)
        }

    fun renameStockItem(branchId: String, item: StockItem, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        val splitVariants = StockNameHelper.splitSlashNames(clean, maxLength = 80)
        if (splitVariants.size > 1) {
            saveStockItem(branchId, item.copy(variantName = clean), item)
            return
        }
        runMutation("Product renamed") {
            repository.saveStockItem(
                userId = currentUserId,
                branchId = branchId,
                activeDate = _activeDate.value,
                item = item.copy(variantName = clean),
                existing = item
            )
        }
    }

    fun renameStockGroup(
        branchId: String,
        oldGroupName: String,
        newGroupName: String,
        allBranchItems: List<StockItem>
    ) {
        val cleanOld = oldGroupName.trim()
        val cleanNew = newGroupName.trim().take(50)
        if (cleanOld.isEmpty() || cleanNew.isEmpty() || cleanOld == cleanNew) return
        val itemsInGroup = allBranchItems.filter { it.groupName == cleanOld }
        if (itemsInGroup.isEmpty()) return

        val splitGroups = StockNameHelper.splitSlashNames(cleanNew, maxLength = 50)
        runMutation(
            if (splitGroups.size > 1) {
                "Group split into ${splitGroups.joinToString(", ")}"
            } else {
                "Group renamed to $cleanNew"
            }
        ) {
            val renameRes = repository.renameStockGroup(
                userId = currentUserId,
                branchId = branchId,
                oldGroupName = cleanOld,
                newGroupName = cleanNew,
                itemsInGroup = itemsInGroup
            )
            if (renameRes.isFailure) return@runMutation renameRes.map { Unit }
            if (splitGroups.size > 1) {
                val updatedItems = allBranchItems.map { item ->
                    if (item.groupName == cleanOld) item.copy(groupName = cleanNew) else item
                }
                repository.splitSlashStockItems(currentUserId, branchId, updatedItems).map { Unit }
            } else {
                Result.success(Unit)
            }
        }
    }

    fun autoSplitSlashStockItems(branchId: String, allBranchItems: List<StockItem>) {
        if (allBranchItems.none { StockNameHelper.needsSplit(it.groupName, it.variantName) }) return
        runMutation("Auto-separated '/' products") {
            repository.splitSlashStockItems(currentUserId, branchId, allBranchItems).map { Unit }
        }
    }

    fun moveStockItem(branchItems: List<StockItem>, item: StockItem, direction: Int) {
        val grouped = branchItems
            .sortedWith(compareBy<StockItem> { it.groupOrder }.thenBy { it.variantName })
            .groupBy { it.groupName }
            .mapValues { it.value.toMutableList() }
            .toMutableMap()
        val list = grouped[item.groupName] ?: return
        val idx = list.indexOfFirst { it.id == item.id }
        val targetIdx = idx + direction
        if (idx < 0 || targetIdx !in list.indices) return
        val moved = list.removeAt(idx)
        list.add(targetIdx, moved)

        val updates = mutableListOf<Pair<String, Long>>()
        var order = 1L
        grouped.values.forEach { itemsInGroup ->
            itemsInGroup.forEach { current ->
                val clamped = order.coerceIn(0L, 500L)
                if (current.groupOrder != clamped) {
                    updates.add(current.id to clamped)
                }
                order++
            }
        }
        if (updates.isNotEmpty()) {
            runMutation(null) {
                repository.reorderStockItems(currentUserId, updates)
            }
        }
    }

    fun moveStockGroup(branchItems: List<StockItem>, groupName: String, direction: Int) {
        val entries = branchItems
            .sortedWith(compareBy<StockItem> { it.groupOrder }.thenBy { it.variantName })
            .groupBy { it.groupName }
            .entries
            .map { it.key to it.value }
            .toMutableList()
        val idx = entries.indexOfFirst { it.first == groupName }
        val targetIdx = idx + direction
        if (idx < 0 || targetIdx !in entries.indices) return
        val moved = entries.removeAt(idx)
        entries.add(targetIdx, moved)

        val updates = mutableListOf<Pair<String, Long>>()
        var order = 1L
        entries.forEach { (_, itemsInGroup) ->
            itemsInGroup.forEach { current ->
                val clamped = order.coerceIn(0L, 500L)
                if (current.groupOrder != clamped) {
                    updates.add(current.id to clamped)
                }
                order++
            }
        }
        if (updates.isNotEmpty()) {
            runMutation(null) {
                repository.reorderStockItems(currentUserId, updates)
            }
        }
    }

    fun adjustStock(branchId: String, item: StockItem, delta: Long) = runMutation(null) {
        repository.adjustStockQuantitySynced(currentUserId, branchId, _activeDate.value, item, delta)
    }

    fun recordStockMovement(
        branchId: String,
        item: StockItem,
        type: MovementType,
        qtyAbs: Long,
        supplier: String,
        referenceNo: String,
        note: String,
        date: String
    ) = runMutation("${type.label} synced (${item.variantName})") {
        repository.recordStockMovement(currentUserId, branchId, item, type, qtyAbs, supplier, referenceNo, note, date)
    }

    fun importStockBatch(
        branchId: String,
        rows: List<ParsedStockRow>,
        existingBranchStock: List<StockItem>,
        mode: StockImportMode,
        sourceLabel: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repository.importStockBatch(
                    userId = currentUserId,
                    branchId = branchId,
                    activeDate = _activeDate.value,
                    rows = rows,
                    existingBranchStock = existingBranchStock,
                    mode = StockImportMode.SET_QTY,
                    sourceLabel = sourceLabel
                )
                    .onSuccess { count ->
                        _messages.tryEmit("Stock updated to match file ($count SKUs)")
                    }
                    .onFailure { _messages.tryEmit(friendlyFirestoreMessage(it)) }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun importDailyReport(
        branch: BranchSettings,
        report: ParsedDailyReport,
        sourceLabel: String,
        existingBranchJobsForDate: List<DailyJob>,
        existingBranchStock: List<StockItem>,
        existingBranchSecondHand: List<SecondHandItem>,
        existingBranchScrap: List<ScrapItem>,
        existingBranchRiderProfiles: List<RiderProfile>,
        existingBranchRiderRecords: List<RiderDailySales>
    ) {
        val targetDate = report.reportDateIso?.takeIf { it.isNotBlank() } ?: _activeDate.value
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repository.importDailyReport(
                    userId = currentUserId,
                    branch = branch,
                    targetDate = targetDate,
                    report = report,
                    sourceLabel = sourceLabel,
                    existingBranchJobsForDate = existingBranchJobsForDate,
                    existingBranchStock = existingBranchStock,
                    existingBranchSecondHand = existingBranchSecondHand,
                    existingBranchScrap = existingBranchScrap,
                    existingBranchRiderProfiles = existingBranchRiderProfiles,
                    existingBranchRiderRecords = existingBranchRiderRecords
                )
                    .onSuccess { summary ->
                        if (!report.reportDateIso.isNullOrBlank()) {
                            _activeDate.value = report.reportDateIso
                        }
                        _messages.tryEmit(summary)
                    }
                    .onFailure { _messages.tryEmit(friendlyFirestoreMessage(it)) }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun saveSecondHand(branchId: String, item: SecondHandItem, existingId: String?) =
        runMutation("2nd-hand battery saved") {
            repository.saveSecondHandItem(currentUserId, branchId, item, existingId)
        }

    fun adjustSecondHand(item: SecondHandItem, delta: Long) = runMutation(null) {
        val newQty = (item.quantity + delta).coerceIn(0L, 10000L)
        val trimmedDetail = item.detailText.trim()
        val updatedDetail = if (trimmedDetail.isNotEmpty() && trimmedDetail.all(Char::isDigit)) {
            newQty.toString()
        } else {
            item.detailText
        }
        if (updatedDetail != item.detailText) {
            repository.saveSecondHandItem(
                currentUserId,
                item.branchId.ifBlank { _activeBranchId.value },
                item.copy(quantity = newQty, detailText = updatedDetail),
                item.id
            )
        } else {
            repository.adjustSecondHandQuantity(currentUserId, item, delta)
        }
    }

    fun adjustSecondHandFloating(branchId: String, item: SecondHandItem, delta: Long) {
        if (delta == 0L) return
        if (delta > 0L) {
            if (item.quantity <= 0L) {
                _messages.tryEmit("No Ready Stock left to move to Floating")
                return
            }
            val move = minOf(delta, item.quantity)
            val newQty = (item.quantity - move).coerceAtLeast(0L)
            val newFloating = (item.floatingQty + move).coerceIn(0L, 10000L)
            val updated = buildUpdatedSecondHandTransfer(item, newQty, newFloating)
            runMutation(null) {
                repository.saveSecondHandItem(currentUserId, branchId, updated, item.id)
            }
        } else {
            val ret = minOf(-delta, item.floatingQty)
            if (ret <= 0L) return
            val newFloating = (item.floatingQty - ret).coerceAtLeast(0L)
            val newQty = (item.quantity + ret).coerceIn(0L, 10000L)
            val updated = buildUpdatedSecondHandTransfer(item, newQty, newFloating)
            runMutation(null) {
                repository.saveSecondHandItem(currentUserId, branchId, updated, item.id)
            }
        }
    }

    private fun buildUpdatedSecondHandTransfer(
        item: SecondHandItem,
        newQty: Long,
        newFloating: Long
    ): SecondHandItem {
        val trimmedDetail = item.detailText.trim()
        val nextDetail = if (trimmedDetail.isNotEmpty() && trimmedDetail.all(Char::isDigit)) {
            newQty.toString()
        } else {
            item.detailText
        }
        val trimmedFloatNote = item.floatingNote.trim()
        val isAutoFloatNote = trimmedFloatNote.isEmpty() ||
            Regex("^\\d+\\s*floating$", RegexOption.IGNORE_CASE).matches(trimmedFloatNote)
        val nextFloatNote = if (isAutoFloatNote) {
            if (newFloating > 0L) "$newFloating Floating" else ""
        } else {
            item.floatingNote
        }
        return item.copy(
            quantity = newQty,
            floatingQty = newFloating,
            detailText = nextDetail,
            floatingNote = nextFloatNote
        )
    }

    fun saveScrap(branchId: String, item: ScrapItem, existingId: String?) =
        runMutation("Scrap category saved") {
            repository.saveScrapItem(currentUserId, branchId, item, existingId)
        }

    fun adjustScrap(item: ScrapItem, delta: Long) = runMutation(null) {
        repository.adjustScrapQuantity(currentUserId, item, delta)
    }

    fun clearBranchScrap(branchId: String, items: List<ScrapItem>, clearDateLabel: String = "") {
        val nonZero = items.filter { it.quantity > 0L && it.id.isNotBlank() }
        if (nonZero.isEmpty()) {
            _messages.tryEmit(
                if (clearDateLabel.isNotBlank()) "Scrap clear date saved ($clearDateLabel)"
                else "Scrap clear date saved"
            )
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            try {
                for (item in nonZero) {
                    repository.saveScrapItem(
                        currentUserId,
                        branchId,
                        item.copy(quantity = 0L),
                        item.id
                    ).getOrThrow()
                }
                val datePart = if (clearDateLabel.isNotBlank()) " ($clearDateLabel)" else ""
                _messages.tryEmit("Scrap cleared to 0$datePart")
            } catch (e: Exception) {
                _messages.tryEmit(friendlyFirestoreMessage(e))
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun importSecondHandBatch(
        branchId: String,
        rows: List<ParsedSecondHandRow>,
        existing: List<SecondHandItem>
    ) {
        if (rows.isEmpty()) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                var nextOrder = (existing.maxOfOrNull { it.groupOrder } ?: 0L) + 1L
                val existingByCode = existing.associateBy { it.sizeCode.trim().uppercase() }
                var savedCount = 0
                for (row in rows) {
                    val codeKey = row.sizeCode.trim().uppercase()
                    val match = existingByCode[codeKey]
                    val item = SecondHandItem(
                        id = match?.id.orEmpty(),
                        branchId = branchId,
                        sizeCode = codeKey,
                        quantity = row.quantity.coerceIn(0L, 10000L),
                        floatingQty = row.floatingQty.coerceIn(0L, 10000L),
                        detailText = row.detailText.ifBlank { match?.detailText.orEmpty() },
                        floatingNote = row.floatingNote.ifBlank { match?.floatingNote.orEmpty() },
                        groupOrder = match?.groupOrder ?: nextOrder++
                    )
                    repository.saveSecondHandItem(
                        currentUserId,
                        branchId,
                        item,
                        match?.id?.takeIf { it.isNotBlank() }
                    ).getOrThrow()
                    savedCount++
                }
                _messages.tryEmit("2nd-hand list imported ($savedCount items)")
            } catch (e: Exception) {
                _messages.tryEmit(friendlyFirestoreMessage(e))
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun importScrapBatch(
        branchId: String,
        monthLabel: String,
        rows: List<ParsedScrapRow>,
        existing: List<ScrapItem>
    ) {
        if (rows.isEmpty()) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                var nextOrder = (existing.maxOfOrNull { it.groupOrder } ?: 0L) + 1L
                val existingByCat = existing.associateBy { it.categoryName.trim().uppercase() }
                var savedCount = 0
                for (row in rows) {
                    val catKey = row.categoryName.trim().uppercase()
                    val match = existingByCat[catKey]
                    val item = ScrapItem(
                        id = match?.id.orEmpty(),
                        branchId = branchId,
                        categoryName = catKey,
                        quantity = row.quantity.coerceIn(0L, 100000L),
                        monthLabel = monthLabel.ifBlank { match?.monthLabel.orEmpty() },
                        groupOrder = match?.groupOrder ?: nextOrder++
                    )
                    repository.saveScrapItem(
                        currentUserId,
                        branchId,
                        item,
                        match?.id?.takeIf { it.isNotBlank() }
                    ).getOrThrow()
                    savedCount++
                }
                _messages.tryEmit("Scrap list imported ($savedCount items)")
            } catch (e: Exception) {
                _messages.tryEmit(friendlyFirestoreMessage(e))
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun saveRiderDaily(branchId: String, rider: RiderDailySales, existingId: String?) =
        runMutation(if (existingId.isNullOrBlank()) "Rider sales saved" else "Rider sales updated") {
            repository.saveRiderDaily(currentUserId, branchId, rider, existingId)
        }

    fun deleteRiderDaily(riderId: String) = runMutation("Daily rider record removed") {
        repository.deleteRiderDaily(currentUserId, riderId)
    }

    private data class RiderDeductResult(
        val message: String,
        val deductedRiderName: String = "",
        val actualDeductRm: Double = 0.0,
        val actualDeductJobs: Long = 0L
    )

    private suspend fun deductFromRiderSales(
        branchId: String,
        currentRidersForBranch: List<RiderDailySales>,
        riderProfile: RiderProfile,
        date: String,
        deductRm: Double,
        deductJobs: Long
    ): RiderDeductResult? {
        if (deductRm <= 0.0 && deductJobs <= 0L) return null
        val targetName = riderProfile.name.trim().uppercase()
        val matched = currentRidersForBranch.firstOrNull {
            it.reportDate == date &&
                ((riderProfile.id.isNotBlank() && it.riderProfileId == riderProfile.id) ||
                    it.riderName.equals(targetName, ignoreCase = true))
        } ?: return RiderDeductResult(
            message = "No rider sale entry for $targetName on ${ReportFormatter.formatDisplayDate(date)}"
        )

        val newSalesRm = (matched.dailySalesRm - deductRm.coerceAtLeast(0.0)).coerceAtLeast(0.0)
        val actualDeductRm = (matched.dailySalesRm - newSalesRm).coerceAtLeast(0.0)
        val newDailyJobs = (matched.dailyBatteryJobs - deductJobs.coerceAtLeast(0L)).coerceAtLeast(0L)
        val newMonthlyJobs = (matched.monthlyJobs - deductJobs.coerceAtLeast(0L)).coerceAtLeast(0L)
        val actualDeductJobs = (matched.monthlyJobs - newMonthlyJobs).coerceAtLeast(0L)
        val updated = matched.copy(
            dailySalesRm = newSalesRm,
            dailyBatteryJobs = newDailyJobs,
            monthlyJobs = newMonthlyJobs
        )
        repository.saveRiderDaily(
            userId = currentUserId,
            branchId = branchId,
            rider = updated,
            existingId = matched.id.takeIf { it.isNotBlank() }
        ).getOrThrow()

        val parts = buildList {
            if (deductRm > 0.0) {
                val clamped = if (actualDeductRm + 0.005 < deductRm) " (clamped to RM 0)" else ""
                add("-${ReportFormatter.formatRm(actualDeductRm)}$clamped")
            }
            if (deductJobs > 0L) add("-$actualDeductJobs job${if (actualDeductJobs == 1L) "" else "s"}")
        }.joinToString(" ")
        return RiderDeductResult(
            message = "$targetName $parts",
            deductedRiderName = targetName,
            actualDeductRm = actualDeductRm,
            actualDeductJobs = actualDeductJobs
        )
    }

    fun recordScrapBuy(
        branch: BranchSettings,
        scrapItems: List<ScrapItem>,
        categoryName: String,
        quantity: Long,
        amountRm: Double,
        paymentMethod: String,
        date: String,
        customerName: String,
        customerPlate: String,
        customerPhone: String,
        note: String,
        deductRider: RiderProfile? = null,
        currentRidersForBranch: List<RiderDailySales> = emptyList(),
        onSuccess: (deductedRiderName: String, deductedAmountRm: Double) -> Unit = { _, _ -> }
    ) {
        val cleanCat = categoryName.trim().uppercase().take(40)
        val safeQty = quantity.coerceIn(1L, 999L)
        if (cleanCat.isEmpty()) {
            _messages.tryEmit("Please enter a scrap category.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val match = scrapItems.firstOrNull {
                    it.categoryName.trim().equals(cleanCat, ignoreCase = true)
                }
                if (match != null && match.id.isNotBlank()) {
                    repository.adjustScrapQuantity(currentUserId, match, safeQty).getOrThrow()
                } else {
                    val maxOrder = scrapItems.maxOfOrNull { it.groupOrder } ?: 0L
                    val newItem = ScrapItem(
                        branchId = branch.id,
                        categoryName = cleanCat,
                        quantity = safeQty,
                        monthLabel = branch.reportMonthLabel
                            .ifBlank { ReportFormatter.isoDateToMonthLabel(date) }
                            .ifBlank { "CURRENT MONTH" }
                            .take(30),
                        groupOrder = (maxOrder + 1L).coerceIn(0L, 500L)
                    )
                    repository.saveScrapItem(currentUserId, branch.id, newItem, null).getOrThrow()
                }
                val riderResult = if (deductRider != null && amountRm > 0.0) {
                    deductFromRiderSales(
                        branchId = branch.id,
                        currentRidersForBranch = currentRidersForBranch,
                        riderProfile = deductRider,
                        date = date,
                        deductRm = amountRm,
                        deductJobs = 0L
                    )
                } else null
                val riderMsg = riderResult?.message?.let { " • Rider: $it" }.orEmpty()
                val payLabel = PaymentMethod.fromRaw(paymentMethod)?.label.orEmpty()
                val amountPart = if (amountRm > 0.0) " (${ReportFormatter.formatRm(amountRm)}${if (payLabel.isNotBlank()) " $payLabel" else ""})" else ""
                _messages.tryEmit("Scrap added: +$safeQty $cleanCat$amountPart$riderMsg")
                onSuccess(riderResult?.deductedRiderName.orEmpty(), riderResult?.actualDeductRm ?: 0.0)
            } catch (e: Exception) {
                _messages.tryEmit(friendlyFirestoreMessage(e))
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun recordCustomerRefund(
        branch: BranchSettings,
        scrapItems: List<ScrapItem>,
        destination: RefundDestination,
        stockItem: StockItem?,
        scrapCategory: String,
        quantity: Long,
        refundAmountRm: Double,
        paymentMethod: String,
        date: String,
        customerName: String,
        customerPlate: String,
        customerPhone: String,
        note: String,
        deductRider: RiderProfile? = null,
        deductRiderJobQty: Boolean = false,
        currentRidersForBranch: List<RiderDailySales> = emptyList(),
        onSuccess: (deductedRiderName: String, deductedAmountRm: Double, deductedJobs: Long) -> Unit = { _, _, _ -> }
    ) {
        val safeQty = quantity.coerceIn(1L, 999L)
        val payLabel = PaymentMethod.fromRaw(paymentMethod)?.label.orEmpty()
        val refundDetail = buildList {
            add("Customer Refund")
            if (refundAmountRm > 0.0) add(ReportFormatter.formatRm(refundAmountRm))
            if (payLabel.isNotBlank()) add(payLabel)
            if (deductRider != null) add("Deduct: ${deductRider.name.uppercase()}")
            if (customerPlate.isNotBlank()) add(customerPlate.trim().uppercase())
            if (customerPhone.isNotBlank()) add(customerPhone.trim())
            if (note.isNotBlank()) add(note.trim())
        }.joinToString(" • ").take(200)

        viewModelScope.launch {
            _isBusy.value = true
            try {
                val baseMsg = when (destination) {
                    RefundDestination.RETURN_TO_STOCK -> {
                        val sku = stockItem ?: throw IllegalArgumentException("Please select a battery SKU.")
                        repository.recordStockMovement(
                            userId = currentUserId,
                            branchId = branch.id,
                            item = sku,
                            type = MovementType.STOCK_IN,
                            qtyAbs = safeQty,
                            supplier = customerName.trim().take(80),
                            referenceNo = "REFUND",
                            note = refundDetail,
                            date = date
                        ).getOrThrow()
                        "Refund saved: +$safeQty back to ${sku.groupName} ${sku.variantName}".trim()
                    }
                    RefundDestination.WARRANTY_RETURN -> {
                        val sku = stockItem ?: throw IllegalArgumentException("Please select a battery SKU.")
                        repository.recordStockMovement(
                            userId = currentUserId,
                            branchId = branch.id,
                            item = sku,
                            type = MovementType.WARRANTY_IN,
                            qtyAbs = safeQty,
                            supplier = customerName.trim().take(80),
                            referenceNo = "REFUND",
                            note = refundDetail,
                            date = date
                        ).getOrThrow()
                        "Refund warranty return saved: +$safeQty ${sku.groupName} ${sku.variantName}".trim()
                    }
                    RefundDestination.ADD_TO_SCRAP -> {
                        val cleanCat = scrapCategory.trim().uppercase().take(40)
                        if (cleanCat.isEmpty()) throw IllegalArgumentException("Please enter a scrap category.")
                        val match = scrapItems.firstOrNull {
                            it.categoryName.trim().equals(cleanCat, ignoreCase = true)
                        }
                        if (match != null && match.id.isNotBlank()) {
                            repository.adjustScrapQuantity(currentUserId, match, safeQty).getOrThrow()
                        } else {
                            val maxOrder = scrapItems.maxOfOrNull { it.groupOrder } ?: 0L
                            val newItem = ScrapItem(
                                branchId = branch.id,
                                categoryName = cleanCat,
                                quantity = safeQty,
                                monthLabel = branch.reportMonthLabel
                                    .ifBlank { ReportFormatter.isoDateToMonthLabel(date) }
                                    .ifBlank { "CURRENT MONTH" }
                                    .take(30),
                                groupOrder = (maxOrder + 1L).coerceIn(0L, 500L)
                            )
                            repository.saveScrapItem(currentUserId, branch.id, newItem, null).getOrThrow()
                        }
                        val amountPart = if (refundAmountRm > 0.0) " (${ReportFormatter.formatRm(refundAmountRm)})" else ""
                        "Refund scrap saved: +$safeQty $cleanCat$amountPart"
                    }
                }
                val riderResult = if (deductRider != null) {
                    deductFromRiderSales(
                        branchId = branch.id,
                        currentRidersForBranch = currentRidersForBranch,
                        riderProfile = deductRider,
                        date = date,
                        deductRm = refundAmountRm,
                        deductJobs = if (deductRiderJobQty) safeQty else 0L
                    )
                } else null
                val riderMsg = riderResult?.message?.let { " • Rider: $it" }.orEmpty()
                _messages.tryEmit("$baseMsg$riderMsg")
                onSuccess(
                    riderResult?.deductedRiderName.orEmpty(),
                    riderResult?.actualDeductRm ?: 0.0,
                    riderResult?.actualDeductJobs ?: 0L
                )
            } catch (e: Exception) {
                _messages.tryEmit(friendlyFirestoreMessage(e))
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun recordShopExpense(
        branch: BranchSettings,
        category: String,
        description: String,
        amountRm: Double,
        paymentMethod: String,
        date: String,
        deductRider: RiderProfile? = null,
        currentRidersForBranch: List<RiderDailySales> = emptyList(),
        onSuccess: (deductedRiderName: String, deductedAmountRm: Double) -> Unit = { _, _ -> }
    ) {
        val cleanCat = category.trim().take(40).ifEmpty { "Other" }
        val safeAmt = amountRm.coerceAtLeast(0.0)
        if (safeAmt <= 0.0) {
            _messages.tryEmit("Please enter an expense amount greater than RM 0.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val riderResult = if (deductRider != null) {
                    deductFromRiderSales(
                        branchId = branch.id,
                        currentRidersForBranch = currentRidersForBranch,
                        riderProfile = deductRider,
                        date = date,
                        deductRm = safeAmt,
                        deductJobs = 0L
                    )
                } else null
                val riderMsg = riderResult?.message?.let { " • Rider: $it" }.orEmpty()
                val label = if (description.isNotBlank()) "$cleanCat — ${description.trim()}" else cleanCat
                val payLabel = PaymentMethod.fromRaw(paymentMethod)?.label.orEmpty()
                val payPart = if (payLabel.isNotBlank()) " $payLabel" else ""
                _messages.tryEmit("Expense saved: $label (${ReportFormatter.formatRm(safeAmt)}$payPart)$riderMsg")
                onSuccess(riderResult?.deductedRiderName.orEmpty(), riderResult?.actualDeductRm ?: 0.0)
            } catch (e: Exception) {
                _messages.tryEmit(friendlyFirestoreMessage(e))
            } finally {
                _isBusy.value = false
            }
        }
    }

    private companion object {
        const val TAG = "BattOpsVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
