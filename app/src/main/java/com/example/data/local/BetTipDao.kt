package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BetTipDao {
    @Query("SELECT * FROM bet_tips WHERE status IN (:statuses) ORDER BY isCustom DESC, kickoffIso ASC")
    fun observeTipsByStatus(statuses: List<String>): Flow<List<BetTipEntity>>

    @Query("SELECT * FROM bet_tips WHERE status = 'FINISHED' ORDER BY kickoffIso DESC")
    fun observeFinishedTips(): Flow<List<BetTipEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTips(tips: List<BetTipEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTip(tip: BetTipEntity)

    @Query("DELETE FROM bet_tips WHERE updatedAt < :cutoffMillis AND isCustom = 0")
    suspend fun deleteStaleTips(cutoffMillis: Long)

    @Query("DELETE FROM bet_tips WHERE isCustom = 0")
    suspend fun clearCachedTips()

    @Query("SELECT * FROM slip_items ORDER BY addedAt ASC")
    fun observeSlipItems(): Flow<List<SlipItemEntity>>

    @Query("SELECT COUNT(*) FROM slip_items WHERE id = :itemId")
    suspend fun countSlipItem(itemId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSlipItem(item: SlipItemEntity)

    @Query("DELETE FROM slip_items WHERE id = :itemId")
    suspend fun deleteSlipItem(itemId: String)

    @Query("DELETE FROM slip_items")
    suspend fun clearSlip()

    @Query("SELECT * FROM ai_combo_records ORDER BY dateKey DESC, tier ASC")
    fun observeAiCombos(): Flow<List<AiComboEntity>>

    @Query("SELECT COUNT(*) FROM ai_combo_records WHERE id = :id")
    suspend fun countAiCombo(id: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAiCombo(combo: AiComboEntity)
}
