package com.rodrigoleao.meuslocais.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** 1 → 2: o modo de transporte de cada local. Os que já existiam continuam indo de carro, como antes. */
val MIGRATION_1_2: Migration = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE locations ADD COLUMN travelMode TEXT NOT NULL DEFAULT 'driving'")
    }
}

/** Todas as migrações, em ordem. Cada versão nova do schema acrescenta a sua aqui. */
val ALL_MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2)
