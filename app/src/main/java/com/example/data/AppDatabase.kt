package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Dao
interface BillingDao {
    @Query("SELECT * FROM draft WHERE id = 1 LIMIT 1")
    fun observeDraft(): Flow<DraftEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveDraft(draft: DraftEntity)

    @Query("SELECT * FROM bills ORDER BY savedAt DESC, id DESC")
    fun observeBills(): Flow<List<BillEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBill(bill: BillEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBills(bills: List<BillEntity>)

    @Query("DELETE FROM bills WHERE id = :id")
    suspend fun deleteBillById(id: Long)

    @Query("SELECT * FROM preset_items ORDER BY createdAt DESC, id DESC")
    fun observePresets(): Flow<List<PresetItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPreset(item: PresetItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPresets(items: List<PresetItemEntity>)

    @Query("DELETE FROM preset_items WHERE id = :id")
    suspend fun deletePresetById(id: Long)
}

@Database(
    entities = [DraftEntity::class, BillEntity::class, PresetItemEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun billingDao(): BillingDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "kashmi_billing.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

class BillingRepository(private val dao: BillingDao) {

    val bills: Flow<List<SavedBill>> = dao.observeBills().map { entities ->
        entities.map { entity ->
            val decoded = runCatching { BillJsonCodec.decodeBillData(entity.payloadJson) }
                .getOrElse {
                    BillData(
                        custName = entity.custName,
                        billDate = entity.billDate,
                        billNo = entity.billNo
                    )
                }
            SavedBill(id = entity.id, savedAt = entity.savedAt, data = decoded)
        }
    }

    val presets: Flow<List<PresetItem>> = dao.observePresets().map { entities ->
        entities.map { PresetItem(id = it.id, name = it.name, rate = it.rate) }
    }

    val draft: Flow<BillData?> = dao.observeDraft().map { entity ->
        entity?.let {
            runCatching { BillJsonCodec.decodeBillData(it.payloadJson) }.getOrNull()
        }
    }

    suspend fun saveDraft(bill: BillData) {
        dao.saveDraft(
            DraftEntity(
                id = 1,
                payloadJson = BillJsonCodec.encodeBillData(bill),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun saveBill(bill: BillData) {
        dao.insertBill(
            BillEntity(
                billNo = bill.billNo,
                custName = bill.custName,
                billDate = bill.billDate,
                grandTotal = bill.grandTotal,
                payloadJson = BillJsonCodec.encodeBillData(bill),
                savedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteBill(id: Long) {
        dao.deleteBillById(id)
    }

    suspend fun addPreset(name: String, rate: Double) {
        dao.insertPreset(
            PresetItemEntity(
                name = name.trim(),
                rate = rate.coerceAtLeast(0.0),
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deletePreset(id: Long) {
        dao.deletePresetById(id)
    }

    suspend fun importBackup(decoded: BillJsonCodec.DecodedBackup) {
        if (decoded.bills.isNotEmpty()) {
            dao.insertBills(
                decoded.bills.map { bill ->
                    BillEntity(
                        billNo = bill.data.billNo,
                        custName = bill.data.custName,
                        billDate = bill.data.billDate,
                        grandTotal = bill.data.grandTotal,
                        payloadJson = BillJsonCodec.encodeBillData(bill.data),
                        savedAt = bill.savedAt
                    )
                }
            )
        }
        if (decoded.presets.isNotEmpty()) {
            dao.insertPresets(
                decoded.presets.map { preset ->
                    PresetItemEntity(
                        name = preset.name,
                        rate = preset.rate,
                        createdAt = System.currentTimeMillis()
                    )
                }
            )
        }
    }
}
