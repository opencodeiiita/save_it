package com.phi.nance.di

import androidx.room.Room
import com.phi.nance.data.local.AppDatabase
import com.phi.nance.data.local.dao.RecurringBillDao
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val databaseModule = module {
    single {
        Room.databaseBuilder(
            androidContext(),
            AppDatabase::class.java,
            "phinance.db"
        )
        .fallbackToDestructiveMigration()
        .build()
    }

    single { get<AppDatabase>().transactionDao() }
    single { get<AppDatabase>().friendDao() }
    single { get<AppDatabase>().accountDao() }
    single { get<AppDatabase>().recurringBillDao() }
}
