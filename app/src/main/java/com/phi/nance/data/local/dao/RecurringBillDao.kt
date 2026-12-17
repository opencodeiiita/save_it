package com.phi.nance.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Delete
import com.phi.nance.data.local.entity.RecurringBillEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RecurringBillDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(bill: RecurringBillEntity): Long
    
    @Update
    suspend fun update(bill: RecurringBillEntity)
    
    @Delete
    suspend fun delete(bill: RecurringBillEntity)
    
    @Query("DELETE FROM recurring_bills WHERE id = :id")
    suspend fun deleteById(id: Long)
    
    @Query("SELECT * FROM recurring_bills ORDER BY nextDueDate ASC")
    fun getAll(): Flow<List<RecurringBillEntity>>
    
    @Query("SELECT * FROM recurring_bills WHERE isActive = 1 ORDER BY nextDueDate ASC")
    fun getActive(): Flow<List<RecurringBillEntity>>
    
    @Query("SELECT * FROM recurring_bills WHERE isActive = 1 AND nextDueDate >= :now ORDER BY nextDueDate ASC LIMIT :limit")
    fun getUpcoming(now: Long, limit: Int): Flow<List<RecurringBillEntity>>
    
    @Query("SELECT * FROM recurring_bills WHERE id = :id")
    suspend fun getById(id: Long): RecurringBillEntity?
    
    @Query("UPDATE recurring_bills SET nextDueDate = :newDueDate, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateNextDueDate(id: Long, newDueDate: Long, updatedAt: Long)
}