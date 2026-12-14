package com.rodrigoleao.meuslocais.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Banco local (armazenamento privado do app). Os dados nunca saem do aparelho.
 *
 * Regras para evoluir o schema: nunca usar `fallbackToDestructiveMigration()` (apagaria os locais do
 * usuário). Crie uma `Migration` explícita, incremente [VERSION] e mantenha os JSONs de `data/schemas`.
 */
@Database(entities = [LocationEntity::class], version = MeusLocaisDatabase.VERSION, exportSchema = true)
abstract class MeusLocaisDatabase : RoomDatabase() {

    abstract fun locationDao(): LocationDao

    companion object {
        const val VERSION = 1
        const val NAME = "meus_locais.db"

        fun create(context: Context): MeusLocaisDatabase =
            Room.databaseBuilder(context.applicationContext, MeusLocaisDatabase::class.java, NAME).build()
    }
}
