package com.phi.nance.di

import com.phi.nance.data.datastore.PreferencesDataStore
import com.phi.nance.data.repository.AccountRepositoryImpl
import com.phi.nance.data.repository.FriendRepositoryImpl
import com.phi.nance.data.repository.GamificationRepositoryImpl
import com.phi.nance.data.repository.RecurringBillRepositoryImpl
import com.phi.nance.data.repository.TransactionRepositoryImpl
import com.phi.nance.domain.repository.AccountRepository
import com.phi.nance.domain.repository.FriendRepository
import com.phi.nance.domain.repository.GamificationRepository
import com.phi.nance.domain.repository.RecurringBillRepository
import com.phi.nance.domain.repository.TransactionRepository
import com.phi.nance.domain.usecase.AddAccountUseCase
import com.phi.nance.domain.usecase.AddFriendUseCase
import com.phi.nance.domain.usecase.AddRecurringBillUseCase
import com.phi.nance.domain.usecase.AddTransactionUseCase
import com.phi.nance.domain.usecase.CalculateFinancialHealthUseCase
import com.phi.nance.domain.usecase.CalculateSavingsProjectionUseCase
import com.phi.nance.domain.usecase.CategorizeExpenseUseCase
import com.phi.nance.domain.usecase.CheckAchievementsUseCase
import com.phi.nance.domain.usecase.DeleteAccountUseCase
import com.phi.nance.domain.usecase.DeleteRecurringBillByIdUseCase
import com.phi.nance.domain.usecase.DeleteRecurringBillUseCase
import com.phi.nance.domain.usecase.DeleteTransactionUseCase
import com.phi.nance.domain.usecase.DetectRecurringBillsUseCase
import com.phi.nance.domain.usecase.GetAccountsUseCase
import com.phi.nance.domain.usecase.GetActiveRecurringBillsUseCase
import com.phi.nance.domain.usecase.GetFriendsUseCase
import com.phi.nance.domain.usecase.GetLevelProgressUseCase
import com.phi.nance.domain.usecase.GetRecurringBillsUseCase
import com.phi.nance.domain.usecase.GetStreakUseCase
import com.phi.nance.domain.usecase.GetTransactionsUseCase
import com.phi.nance.domain.usecase.GetUpcomingRecurringBillsUseCase
import com.phi.nance.domain.usecase.MarkRecurringBillPaidUseCase
import com.phi.nance.domain.usecase.ParseQuickEntryUseCase
import com.phi.nance.domain.usecase.PerformDailyCheckInUseCase
import com.phi.nance.domain.usecase.SettleFriendDebtUseCase
import com.phi.nance.domain.usecase.UpdateRecurringBillUseCase
import com.phi.nance.domain.usecase.UpdateTransactionUseCase
import com.phi.nance.ui.screens.add.AddTransactionViewModel
import com.phi.nance.ui.screens.analytics.AnalyticsViewModel
import com.phi.nance.ui.screens.boarding.BoardingViewModel
import com.phi.nance.ui.screens.bills.BillsViewModel
import com.phi.nance.ui.screens.calendar.CalendarViewModel
import com.phi.nance.ui.screens.friends.FriendsViewModel
import com.phi.nance.ui.screens.home.HomeViewModel
import com.phi.nance.ui.screens.settings.SettingsViewModel
import com.phi.nance.ui.screens.transactions.TransactionsViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module

val appModule = module {
    // DataStore
    single { PreferencesDataStore(androidContext()) }

    // Repositories
    single<TransactionRepository> { TransactionRepositoryImpl(get()) }
    single<FriendRepository> { FriendRepositoryImpl(get()) }
    single<AccountRepository> { AccountRepositoryImpl(get()) }
    single<RecurringBillRepository> { RecurringBillRepositoryImpl(get()) as RecurringBillRepository }
    single<GamificationRepository> { GamificationRepositoryImpl(get()) }

    // Use cases
    factory { ParseQuickEntryUseCase() }
    factory { AddTransactionUseCase(get()) }
    factory { DeleteTransactionUseCase(get()) }
    factory { UpdateTransactionUseCase(get()) }
    factory { GetTransactionsUseCase(get()) }
    factory { AddFriendUseCase(get()) }
    factory { GetFriendsUseCase(get()) }
    factory { SettleFriendDebtUseCase(get()) }
    factory { GetAccountsUseCase(get()) }
    factory { AddAccountUseCase(get()) }
    factory { DeleteAccountUseCase(get()) }
    
    // Recurring Bills
    factory { GetRecurringBillsUseCase(get()) }
    factory { GetActiveRecurringBillsUseCase(get()) }
    factory { GetUpcomingRecurringBillsUseCase(get()) }
    factory { AddRecurringBillUseCase(get()) }
    factory { UpdateRecurringBillUseCase(get()) }
    factory { DeleteRecurringBillUseCase(get()) }
    factory { DeleteRecurringBillByIdUseCase(get()) }
    factory { MarkRecurringBillPaidUseCase(get()) }
    factory { DetectRecurringBillsUseCase(get()) }
    
    // Gamification
    factory { PerformDailyCheckInUseCase(get()) }
    factory { CheckAchievementsUseCase(get()) }
    factory { GetStreakUseCase(get()) }
    factory { GetLevelProgressUseCase(get()) }

    // AI/ML
    factory { CategorizeExpenseUseCase() }
    factory { CalculateFinancialHealthUseCase(get(), get(), get()) }
    factory { CalculateSavingsProjectionUseCase(get(), get()) }

    // ViewModels
    viewModel { HomeViewModel(get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get()) }
    viewModel { TransactionsViewModel(get(), get(), get()) }
    viewModel { AnalyticsViewModel(get(), get()) }
    viewModel { SettingsViewModel(get()) }
    viewModel { AddTransactionViewModel(get(), get(), get()) }
    viewModel { FriendsViewModel(get(), get(), get()) }
    viewModel { BoardingViewModel(get(), get()) }
    viewModel { CalendarViewModel(get(), get()) }
    viewModel { BillsViewModel(get(), get(), get(), get(), get(), get()) }
}