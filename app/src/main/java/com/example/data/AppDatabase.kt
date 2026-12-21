package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        PrintRecordEntity::class,
        SpoolWeighInEntity::class,
        CustomerEntity::class,
        RecyclingEntryEntity::class,
    ],
    version = 9,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun printRecordDao(): PrintRecordDao
    abstract fun spoolWeighInDao(): SpoolWeighInDao
    abstract fun customerDao(): CustomerDao
    abstract fun recyclingEntryDao(): RecyclingEntryDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE print_records ADD COLUMN quantity INTEGER NOT NULL DEFAULT 1"
                )
                db.execSQL(
                    "ALTER TABLE print_records ADD COLUMN soldQuantity INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "UPDATE print_records SET soldQuantity = CASE WHEN isSold = 1 THEN 1 ELSE 0 END"
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "UPDATE print_records SET gramsUsed = gramsUsed * quantity WHERE quantity > 1"
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE print_records ADD COLUMN isOrder INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE print_records ADD COLUMN dueDateMillis INTEGER"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `spool_weigh_ins` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `dateMillis` INTEGER NOT NULL,
                        `spool1GrossGrams` REAL NOT NULL,
                        `spool2GrossGrams` REAL NOT NULL,
                        `spool3GrossGrams` REAL NOT NULL,
                        `spool4GrossGrams` REAL NOT NULL,
                        `wasteGrossGrams` REAL NOT NULL,
                        `spoolTareGrams` REAL NOT NULL,
                        `wasteTareGrams` REAL NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE print_records ADD COLUMN customerName TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "ALTER TABLE print_records ADD COLUMN prepayment REAL NOT NULL DEFAULT 0.0"
                )
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE print_records ADD COLUMN isPersonal INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE print_records ADD COLUMN supportGrams REAL NOT NULL DEFAULT 0.0"
                )
                db.execSQL(
                    "ALTER TABLE print_records ADD COLUMN isFailed INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE print_records ADD COLUMN tags TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "ALTER TABLE print_records ADD COLUMN readyQuantity INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE print_records ADD COLUMN orderStatus TEXT NOT NULL DEFAULT 'QUEUED'"
                )
                db.execSQL(
                    "ALTER TABLE print_records ADD COLUMN agreedPrice REAL NOT NULL DEFAULT 0.0"
                )
                db.execSQL(
                    "UPDATE print_records SET orderStatus = 'COMPLETED', readyQuantity = quantity WHERE isOrder = 1 AND (isSold = 1 OR soldQuantity >= quantity)"
                )
                db.execSQL(
                    "ALTER TABLE spool_weigh_ins ADD COLUMN wasteStatus TEXT NOT NULL DEFAULT 'TRASH'"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `customers` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `contact` TEXT NOT NULL,
                        `note` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE spool_weigh_ins ADD COLUMN wasteAfterRecycleGrossGrams REAL NOT NULL DEFAULT 0.0"
                )
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `recycling_entries` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `dateMillis` INTEGER NOT NULL,
                        `weightBeforeGrams` REAL NOT NULL,
                        `weightAfterGrams` REAL,
                        `pricePerGram` REAL NOT NULL,
                        `note` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `completedAt` INTEGER
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "sloy_prints.db",
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9,
                    )
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
