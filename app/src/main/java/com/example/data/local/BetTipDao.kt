package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BetTipDao {
    @Query("SELECT * FROM bet_tips WHERE status IN (:statuses) ORDER BY kickoffIso ASC")
    fun observeTipsByStatus(statuses: List<String>): Flow<List<BetTipEntity>>

    @Query("SELECT * FROM bet_tips WHERE status = 'FINISHED' ORDER BY kickoffIso DESC")
    fun observeFinishedTips(): Flow<List<BetTipEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTips(tips: List<BetTipEntity>)

    @Query("DELETE FROM bet_tips WHERE updatedAt < :cutoffMillis")
    suspend fun deleteStaleTips(cutoffMillis: Long)

    @Query("DELETE FROM bet_tips")
    suspend fun clearCachedTips()

    @Query("SELECT * FROM ai_combo_records ORDER BY dateKey DESC, tier ASC")
    fun observeAiCombos(): Flow<List<AiComboEntity>>

    @Query("SELECT COUNT(*) FROM ai_combo_records WHERE id = :id")
    suspend fun countAiCombo(id: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAiCombo(combo: AiComboEntity)
}
