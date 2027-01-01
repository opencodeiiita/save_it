package com.phi.nance.data.local

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * 4 → 5: adds the `budgets` table and its unique index. Existing tables are not touched.
 * The SQL is the same as Room generates in `schemas/.../5.json`, so Room's schema check passes.
 *
 * Written against [SQLiteConnection] (Room's current migration API), which covers both the
 * app's database and the driver-based MigrationTestHelper used in the tests.
 */
val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `budgets` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`amountMinor` INTEGER NOT NULL, " +
                "`year` INTEGER NOT NULL, " +
                "`month` INTEGER NOT NULL, " +
                "`category` TEXT NOT NULL)"
        )
        connection.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_budgets_year_month_category` " +
                "ON `budgets` (`year`, `month`, `category`)"
        )
    }
}

/**
 * 5 → 6: adds `savings_goals` and `savings_contributions` tables with foreign-key cascade
 * deletion and an index on `goalId`. Existing tables are left untouched.
 */
val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `savings_goals` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`name` TEXT NOT NULL, " +
                "`targetAmountMinor` INTEGER NOT NULL, " +
                "`createdAt` INTEGER NOT NULL, " +
                "`targetDate` INTEGER)"
        )
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `savings_contributions` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`goalId` INTEGER NOT NULL, " +
                "`amountMinor` INTEGER NOT NULL, " +
                "`timestamp` INTEGER NOT NULL, " +
                "`note` TEXT, " +
                "FOREIGN KEY(`goalId`) REFERENCES `savings_goals`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_savings_contributions_goalId` " +
                "ON `savings_contributions` (`goalId`)"
        )
    }
}

/**
 * 6 → 7: adds nullable `lastProcessedDate` and `recurrenceAnchorDate` to `transactions`.
 * Both store timezone-independent calendar days encoded as UTC midnight (matching
 * `CalculateRecurringDatesUseCase.toCalendarDayCutoff`). Existing recurring rows derive their
 * anchor from `timestamp` in the local timezone at upgrade time, while `lastProcessedDate`
 * starts at the upgrade date so historical missed occurrences are skipped.
 */
val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE `transactions` ADD COLUMN `lastProcessedDate` INTEGER")
        connection.execSQL("ALTER TABLE `transactions` ADD COLUMN `recurrenceAnchorDate` INTEGER")
        connection.execSQL(
            "UPDATE `transactions` " +
                "SET `recurrenceAnchorDate` = CAST(strftime('%s', `timestamp` / 1000, 'unixepoch', 'localtime', 'start of day') AS INTEGER) * 1000, " +
                "`lastProcessedDate` = CAST(strftime('%s', 'now', 'localtime', 'start of day') AS INTEGER) * 1000 " +
                "WHERE `recurrence` IN ('WEEKLY', 'MONTHLY')"
        )
    }
}

/** Every migration, in order. Used by the app's database builder and by the migration tests. */
val ALL_MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
