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

    @Query("SELECT * FROM vip_packages ORDER BY dateKey DESC, createdAt ASC")
    fun observeVipPackages(): Flow<List<VipPackageEntity>>

    @Query("SELECT COUNT(*) FROM vip_packages WHERE id = :id")
    suspend fun countVipPackage(id: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVipPackage(pkg: VipPackageEntity)

    @Query("DELETE FROM vip_packages")
    suspend fun clearVipPackages()
}
