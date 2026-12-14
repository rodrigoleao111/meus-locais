package com.rodrigoleao.meuslocais.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Banco local (armazenamento privado do app). Os dados nunca saem do aparelho.
 *
 * Regras para evoluir o schema: nunca usar `fallbackToDestructiveMigration()` (apagaria os locais do
 * usuário). Crie uma `Migration` explícita em `Migrations.kt`, acrescente-a a [ALL_MIGRATIONS], incremente
 * [VERSION], mantenha os JSONs de `data/schemas` e escreva o teste em `MigrationTest`.
 */
@Database(entities = [LocationEntity::class], version = MeusLocaisDatabase.VERSION, exportSchema = true)
abstract class MeusLocaisDatabase : RoomDatabase() {

    abstract fun locationDao(): LocationDao

    companion object {
        const val VERSION = 2
        const val NAME = "meus_locais.db"

        fun create(context: Context): MeusLocaisDatabase =
            Room.databaseBuilder(context.applicationContext, MeusLocaisDatabase::class.java, NAME)
                .addMigrations(*ALL_MIGRATIONS)
                .build()
    }
}
