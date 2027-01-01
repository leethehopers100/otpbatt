package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "local_branches")
data class LocalBranchEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val branchName: String,
    val branchAddress: String = "",
    val branchPhone: String = "",
    val reportDate: String,
    val reportMonthLabel: String,
    val batteriesSold: Long,
    val warrantyCount: Long,
    val freeWarrantyCount: Long,
    val jumpstartCount: Long,
    val troubleshootCount: Long,
    val chargingCount: Long,
    val secondHandCount: Long,
    val totalBatterySalesNote: Long,
    val createdAtMs: Long,
    val updatedAtMs: Long
)

@Entity(tableName = "local_jobs")
data class LocalJobEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val branchId: String,
    val date: String,
    val batterySize: String,
    val brandModel: String,
    val jobType: String,
    val quantity: Long,
    val riderName: String,
    val riderProfileId: String,
    val stockItemId: String,
    val amountRm: Double,
    val discountRm: Double,
    val extraRm: Double,
    val otherExtraRm: Double,
    val customerPlate: String,
    val customerName: String,
    val customerPhone: String,
    val note: String,
    val paymentMethod: String = "",
    val scrapCategory: String = "",
    val scrapQty: Long = 0L,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val warrantyMonths: Long = 0L
)

@Entity(tableName = "local_stock_items")
data class LocalStockItemEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val branchId: String,
    val groupName: String,
    val groupOrder: Long,
    val variantName: String,
    val quantity: Long,
    val warrantyQty: Long,
    val unitPriceRm: Double?,
    val displayDetail: String,
    val lowStockThreshold: Long,
    val createdAtMs: Long,
    val updatedAtMs: Long
)

@Entity(tableName = "local_stock_movements")
data class LocalStockMovementEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val branchId: String,
    val stockItemId: String,
    val groupName: String,
    val variantName: String,
    val movementType: String,
    val quantityDelta: Long,
    val supplier: String,
    val referenceNo: String,
    val note: String,
    val date: String,
    val createdAtMs: Long,
    val updatedAtMs: Long
)

@Entity(tableName = "local_second_hand_items")
data class LocalSecondHandEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val branchId: String,
    val sizeCode: String,
    val quantity: Long,
    val floatingQty: Long,
    val detailText: String,
    val floatingNote: String,
    val groupOrder: Long,
    val createdAtMs: Long,
    val updatedAtMs: Long
)

@Entity(tableName = "local_scrap_items")
data class LocalScrapEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val branchId: String,
    val categoryName: String,
    val quantity: Long,
    val monthLabel: String,
    val groupOrder: Long,
    val createdAtMs: Long,
    val updatedAtMs: Long
)

@Entity(tableName = "local_rider_profiles")
data class LocalRiderProfileEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val branchId: String,
    val name: String,
    val isWorking: Boolean = false,
    val createdAtMs: Long,
    val updatedAtMs: Long
)

@Entity(tableName = "local_warranty_claims")
data class LocalWarrantyClaimEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val branchId: String,
    val date: String,
    val batterySize: String,
    val brandModel: String,
    val claimType: String = WarrantyClaimType.SUPPLIER_CLAIM.name,
    val deductedStockId: String = "",
    val status: String,
    val customerPlate: String,
    val customerName: String,
    val customerPhone: String,
    val supplier: String,
    val serialNo: String,
    val note: String,
    val createdAtMs: Long,
    val updatedAtMs: Long
)

@Entity(tableName = "local_riders")
data class LocalRiderDailyEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val branchId: String,
    val riderProfileId: String,
    val riderName: String,
    val reportDate: String,
    val dailySalesRm: Double,
    val extraRm: Double,
    val otherExtraRm: Double,
    val advanceRm: Double,
    val medicalRm: Double,
    val leaveDays: Long,
    val dailyBatteryJobs: Long,
    val monthlyJobs: Long,
    val monthlyPeriodLabel: String,
    val createdAtMs: Long,
    val updatedAtMs: Long
)

@Dao
interface LocalBattOpsDao {
    // Branches
    @Query("SELECT * FROM local_branches WHERE userId = :userId ORDER BY createdAtMs ASC")
    fun observeBranches(userId: String): Flow<List<LocalBranchEntity>>

    @Query("SELECT * FROM local_branches WHERE id = :id LIMIT 1")
    suspend fun getBranchById(id: String): LocalBranchEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBranch(entity: LocalBranchEntity)

    @Query("DELETE FROM local_branches WHERE userId = :userId AND id = :branchId")
    suspend fun deleteBranch(userId: String, branchId: String)

    @Query(
        "UPDATE local_branches SET batteriesSold = 0, warrantyCount = 0, freeWarrantyCount = 0, " +
            "jumpstartCount = 0, troubleshootCount = 0, chargingCount = 0, secondHandCount = 0, " +
            "totalBatterySalesNote = 0, updatedAtMs = :now WHERE userId = :userId"
    )
    suspend fun resetAllBranchCounters(userId: String, now: Long)

    @Query(
        "UPDATE local_branches SET batteriesSold = 0, warrantyCount = 0, freeWarrantyCount = 0, " +
            "jumpstartCount = 0, troubleshootCount = 0, chargingCount = 0, secondHandCount = 0, " +
            "totalBatterySalesNote = 0, updatedAtMs = :now WHERE userId = :userId AND id = :branchId"
    )
    suspend fun resetBranchCounters(userId: String, branchId: String, now: Long)

    // Jobs
    @Query("SELECT * FROM local_jobs WHERE userId = :userId ORDER BY date DESC, createdAtMs DESC")
    fun observeJobs(userId: String): Flow<List<LocalJobEntity>>

    @Query("SELECT * FROM local_jobs WHERE userId = :userId")
    suspend fun getAllJobs(userId: String): List<LocalJobEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJob(entity: LocalJobEntity)

    @Query("DELETE FROM local_jobs WHERE userId = :userId AND id = :jobId")
    suspend fun deleteJob(userId: String, jobId: String)

    @Query("DELETE FROM local_jobs WHERE userId = :userId")
    suspend fun deleteAllJobs(userId: String)

    @Query("DELETE FROM local_jobs WHERE userId = :userId AND branchId = :branchId")
    suspend fun deleteBranchJobs(userId: String, branchId: String)

    // Stock Items
    @Query("SELECT * FROM local_stock_items WHERE userId = :userId ORDER BY groupOrder ASC, variantName ASC")
    fun observeStockItems(userId: String): Flow<List<LocalStockItemEntity>>

    @Query("SELECT * FROM local_stock_items WHERE userId = :userId AND id = :id LIMIT 1")
    suspend fun getStockItemById(userId: String, id: String): LocalStockItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStockItem(entity: LocalStockItemEntity)

    @Query("DELETE FROM local_stock_items WHERE userId = :userId AND id = :stockItemId")
    suspend fun deleteStockItem(userId: String, stockItemId: String)

    @Query("UPDATE local_stock_items SET groupOrder = :newOrder, updatedAtMs = :now WHERE userId = :userId AND id = :stockItemId")
    suspend fun updateStockOrder(userId: String, stockItemId: String, newOrder: Long, now: Long)

    @Query("UPDATE local_stock_items SET groupName = :newGroupName, updatedAtMs = :now WHERE userId = :userId AND branchId = :branchId AND groupName = :oldGroupName")
    suspend fun renameStockGroup(userId: String, branchId: String, oldGroupName: String, newGroupName: String, now: Long)

    @Query("UPDATE local_stock_items SET quantity = 0, warrantyQty = 0, displayDetail = '', updatedAtMs = :now WHERE userId = :userId")
    suspend fun resetAllStockQuantities(userId: String, now: Long)

    @Query("UPDATE local_stock_items SET quantity = 0, warrantyQty = 0, displayDetail = '', updatedAtMs = :now WHERE userId = :userId AND branchId = :branchId")
    suspend fun resetBranchStockQuantities(userId: String, branchId: String, now: Long)

    // Stock Movements
    @Query("SELECT * FROM local_stock_movements WHERE userId = :userId ORDER BY createdAtMs DESC")
    fun observeStockMovements(userId: String): Flow<List<LocalStockMovementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStockMovement(entity: LocalStockMovementEntity)

    @Query("DELETE FROM local_stock_movements WHERE userId = :userId")
    suspend fun deleteAllStockMovements(userId: String)

    @Query("DELETE FROM local_stock_movements WHERE userId = :userId AND branchId = :branchId")
    suspend fun deleteBranchStockMovements(userId: String, branchId: String)

    // Second-Hand Items
    @Query("SELECT * FROM local_second_hand_items WHERE userId = :userId ORDER BY groupOrder ASC")
    fun observeSecondHandItems(userId: String): Flow<List<LocalSecondHandEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSecondHand(entity: LocalSecondHandEntity)

    @Query("UPDATE local_second_hand_items SET quantity = :qty, updatedAtMs = :now WHERE userId = :userId AND id = :id")
    suspend fun updateSecondHandQty(userId: String, id: String, qty: Long, now: Long)

    @Query("UPDATE local_second_hand_items SET quantity = 0, floatingQty = 0, detailText = '', floatingNote = '', updatedAtMs = :now WHERE userId = :userId")
    suspend fun resetAllSecondHand(userId: String, now: Long)

    @Query("DELETE FROM local_second_hand_items WHERE userId = :userId AND id = :id")
    suspend fun deleteSecondHandItem(userId: String, id: String)

    @Query("UPDATE local_second_hand_items SET quantity = 0, floatingQty = 0, detailText = '', floatingNote = '', updatedAtMs = :now WHERE userId = :userId AND branchId = :branchId")
    suspend fun resetBranchSecondHand(userId: String, branchId: String, now: Long)

    // Scrap Items
    @Query("SELECT * FROM local_scrap_items WHERE userId = :userId ORDER BY groupOrder ASC")
    fun observeScrapItems(userId: String): Flow<List<LocalScrapEntity>>

    @Query("SELECT * FROM local_scrap_items WHERE userId = :userId")
    suspend fun getAllScrapItems(userId: String): List<LocalScrapEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertScrap(entity: LocalScrapEntity)

    @Query("UPDATE local_scrap_items SET quantity = :qty, updatedAtMs = :now WHERE userId = :userId AND id = :id")
    suspend fun updateScrapQty(userId: String, id: String, qty: Long, now: Long)

    @Query("UPDATE local_scrap_items SET quantity = 0, updatedAtMs = :now WHERE userId = :userId")
    suspend fun resetAllScrap(userId: String, now: Long)

    @Query("UPDATE local_scrap_items SET quantity = 0, updatedAtMs = :now WHERE userId = :userId AND branchId = :branchId")
    suspend fun resetBranchScrap(userId: String, branchId: String, now: Long)

    @Query("DELETE FROM local_scrap_items WHERE userId = :userId AND id = :id")
    suspend fun deleteScrapItem(userId: String, id: String)

    // Rider Profiles
    @Query("SELECT * FROM local_rider_profiles WHERE userId = :userId ORDER BY name ASC")
    fun observeRiderProfiles(userId: String): Flow<List<LocalRiderProfileEntity>>

    @Query("SELECT * FROM local_rider_profiles WHERE userId = :userId")
    suspend fun getAllRiderProfiles(userId: String): List<LocalRiderProfileEntity>

    @Query("SELECT * FROM local_rider_profiles WHERE userId = :userId AND id = :id LIMIT 1")
    suspend fun getRiderProfileById(userId: String, id: String): LocalRiderProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRiderProfile(entity: LocalRiderProfileEntity)

    @Query("DELETE FROM local_rider_profiles WHERE userId = :userId AND id = :profileId")
    suspend fun deleteRiderProfile(userId: String, profileId: String)

    // Rider Daily Sales
    @Query("SELECT * FROM local_riders WHERE userId = :userId ORDER BY dailySalesRm DESC")
    fun observeRiders(userId: String): Flow<List<LocalRiderDailyEntity>>

    @Query("SELECT * FROM local_riders WHERE userId = :userId")
    suspend fun getAllRiders(userId: String): List<LocalRiderDailyEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRiderDaily(entity: LocalRiderDailyEntity)

    @Query("DELETE FROM local_riders WHERE userId = :userId AND id = :riderId")
    suspend fun deleteRiderDaily(userId: String, riderId: String)

    @Query("DELETE FROM local_riders WHERE userId = :userId")
    suspend fun deleteAllRiders(userId: String)

    @Query("DELETE FROM local_riders WHERE userId = :userId AND branchId = :branchId")
    suspend fun deleteBranchRiders(userId: String, branchId: String)

    // Warranty Claims
    @Query("SELECT * FROM local_warranty_claims WHERE userId = :userId ORDER BY date DESC, createdAtMs DESC")
    fun observeWarrantyClaims(userId: String): Flow<List<LocalWarrantyClaimEntity>>

    @Query("SELECT * FROM local_warranty_claims WHERE userId = :userId AND id = :id LIMIT 1")
    suspend fun getWarrantyClaimById(userId: String, id: String): LocalWarrantyClaimEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWarrantyClaim(entity: LocalWarrantyClaimEntity)

    @Query("DELETE FROM local_warranty_claims WHERE userId = :userId AND id = :claimId")
    suspend fun deleteWarrantyClaim(userId: String, claimId: String)

    @Query("DELETE FROM local_warranty_claims WHERE userId = :userId")
    suspend fun deleteAllWarrantyClaims(userId: String)

    @Query("DELETE FROM local_warranty_claims WHERE userId = :userId AND branchId = :branchId")
    suspend fun deleteBranchWarrantyClaims(userId: String, branchId: String)
}

@Database(
    entities = [
        LocalBranchEntity::class,
        LocalJobEntity::class,
        LocalStockItemEntity::class,
        LocalStockMovementEntity::class,
        LocalSecondHandEntity::class,
        LocalScrapEntity::class,
        LocalRiderProfileEntity::class,
        LocalRiderDailyEntity::class,
        LocalWarrantyClaimEntity::class
    ],
    version = 6,
    exportSchema = false
)
abstract class LocalBattOpsDatabase : RoomDatabase() {
    abstract fun dao(): LocalBattOpsDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE local_jobs ADD COLUMN paymentMethod TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE local_jobs ADD COLUMN scrapCategory TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE local_jobs ADD COLUMN scrapQty INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE local_rider_profiles ADD COLUMN isWorking INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS local_warranty_claims (
                        id TEXT NOT NULL PRIMARY KEY,
                        userId TEXT NOT NULL,
                        branchId TEXT NOT NULL,
                        date TEXT NOT NULL,
                        batterySize TEXT NOT NULL,
                        brandModel TEXT NOT NULL,
                        status TEXT NOT NULL,
                        customerPlate TEXT NOT NULL,
                        customerName TEXT NOT NULL,
                        customerPhone TEXT NOT NULL,
                        supplier TEXT NOT NULL,
                        serialNo TEXT NOT NULL,
                        note TEXT NOT NULL,
                        createdAtMs INTEGER NOT NULL,
                        updatedAtMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE local_warranty_claims ADD COLUMN claimType TEXT NOT NULL DEFAULT 'SUPPLIER_CLAIM'")
                db.execSQL("ALTER TABLE local_warranty_claims ADD COLUMN deductedStockId TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE local_branches ADD COLUMN branchAddress TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE local_branches ADD COLUMN branchPhone TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE local_jobs ADD COLUMN warrantyMonths INTEGER NOT NULL DEFAULT 0")
            }
        }

        @Volatile
        private var INSTANCE: LocalBattOpsDatabase? = null

        fun getInstance(context: Context): LocalBattOpsDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LocalBattOpsDatabase::class.java,
                    "battops_trial_local.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
