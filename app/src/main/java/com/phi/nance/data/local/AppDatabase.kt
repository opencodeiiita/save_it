package com.phi.nance.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.phi.nance.data.local.dao.AccountDao
import com.phi.nance.data.local.dao.FriendDao
import com.phi.nance.data.local.dao.RecurringBillDao
import com.phi.nance.data.local.dao.TransactionDao
import com.phi.nance.data.local.entity.AccountEntity
import com.phi.nance.data.local.entity.FriendEntity
import com.phi.nance.data.local.entity.RecurringBillEntity
import com.phi.nance.data.local.entity.TransactionEntity

@Database(
    entities = [TransactionEntity::class, FriendEntity::class, AccountEntity::class, RecurringBillEntity::class],
    version  = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun friendDao(): FriendDao
    abstract fun accountDao(): AccountDao
    abstract fun recurringBillDao(): RecurringBillDao
}
