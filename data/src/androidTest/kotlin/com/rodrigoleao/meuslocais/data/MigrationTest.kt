package com.rodrigoleao.meuslocais.data

import android.content.Context
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import com.rodrigoleao.meuslocais.data.local.ALL_MIGRATIONS
import com.rodrigoleao.meuslocais.data.local.MIGRATION_1_2
import com.rodrigoleao.meuslocais.data.local.MeusLocaisDatabase
import com.rodrigoleao.meuslocais.data.repository.LocationRepositoryImpl
import com.rodrigoleao.meuslocais.domain.model.TravelMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** As migrações do banco: um erro aqui apagaria ou corromperia os locais de quem atualiza o app. */
@RunWith(AndroidJUnit4::class)
class MigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), MeusLocaisDatabase::class.java)

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        context.deleteDatabase(DB)
    }

    @After
    fun tearDown() {
        context.deleteDatabase(DB)
    }

    /** Dois locais como a versão 1 do app os gravava: sem a coluna do modo de transporte. */
    private fun createVersion1WithTwoLocations() {
        helper.createDatabase(DB, 1).apply {
            execSQL(
                "INSERT INTO locations (id, name, mapsUrl, destination, latitude, longitude, iconId, isFavorite, sortOrder, createdAt, updatedAt) " +
                    "VALUES (1, 'Casa da vovó', 'https://maps.app.goo.gl/abc', 'Casa da vovó', -23.5, -46.6, 'home', 1, 0, 100, 200)",
            )
            execSQL(
                "INSERT INTO locations (id, name, mapsUrl, destination, latitude, longitude, iconId, isFavorite, sortOrder, createdAt, updatedAt) " +
                    "VALUES (2, 'Trabalho', 'https://www.google.com/maps/place/Trabalho', NULL, NULL, NULL, 'work', 0, 1, 300, 300)",
            )
            close()
        }
    }

    @Test
    fun migracao1Para2_levaOsLocaisExistentesParaCarroSemPerderNada() {
        createVersion1WithTwoLocations()

        val db = helper.runMigrationsAndValidate(DB, 2, true, MIGRATION_1_2)

        db.query("SELECT id, name, mapsUrl, destination, latitude, longitude, iconId, isFavorite, sortOrder, createdAt, updatedAt, travelMode FROM locations ORDER BY id").use { c ->
            assertThat(c.count).isEqualTo(2)

            c.moveToFirst()
            assertThat(c.getLong(0)).isEqualTo(1)
            assertThat(c.getString(1)).isEqualTo("Casa da vovó")
            assertThat(c.getString(2)).isEqualTo("https://maps.app.goo.gl/abc")
            assertThat(c.getString(3)).isEqualTo("Casa da vovó")
            assertThat(c.getDouble(4)).isEqualTo(-23.5)
            assertThat(c.getDouble(5)).isEqualTo(-46.6)
            assertThat(c.getString(6)).isEqualTo("home")
            assertThat(c.getInt(7)).isEqualTo(1)
            assertThat(c.getInt(8)).isEqualTo(0)
            assertThat(c.getLong(9)).isEqualTo(100)
            assertThat(c.getLong(10)).isEqualTo(200)
            assertThat(c.getString(11)).isEqualTo("driving")

            c.moveToNext()
            assertThat(c.getString(1)).isEqualTo("Trabalho")
            assertThat(c.isNull(3)).isTrue()
            assertThat(c.isNull(4)).isTrue()
            assertThat(c.getString(11)).isEqualTo("driving")
        }
    }

    @Test
    fun bancoMigradoAbreNoRoomComOsDadosIntactosEAceitaTrocarOModo() = runTest {
        createVersion1WithTwoLocations()
        helper.runMigrationsAndValidate(DB, 2, true, MIGRATION_1_2).close()

        val db = Room.databaseBuilder(context, MeusLocaisDatabase::class.java, DB).addMigrations(*ALL_MIGRATIONS).build()
        try {
            val repository = LocationRepositoryImpl(db.locationDao())
            val all = repository.observeAll().first()

            assertThat(all.map { it.name }).containsExactly("Casa da vovó", "Trabalho").inOrder()
            assertThat(all.map { it.travelMode }).containsExactly(TravelMode.DRIVING, TravelMode.DRIVING)
            assertThat(all.first().isFavorite).isTrue()

            repository.update(all.first().copy(travelMode = TravelMode.TRANSIT))
            assertThat(repository.getById(1)!!.travelMode).isEqualTo(TravelMode.TRANSIT)
            assertThat(repository.getById(2)!!.travelMode).isEqualTo(TravelMode.DRIVING)
        } finally {
            db.close()
        }
    }

    @Test
    fun bancoNovoJaNasceNaVersaoAtual() = runTest {
        val db = Room.databaseBuilder(context, MeusLocaisDatabase::class.java, DB).addMigrations(*ALL_MIGRATIONS).build()
        try {
            assertThat(db.openHelper.writableDatabase.version).isEqualTo(MeusLocaisDatabase.VERSION)
            assertThat(LocationRepositoryImpl(db.locationDao()).observeAll().first()).isEmpty()
        } finally {
            db.close()
        }
    }

    private companion object {
        const val DB = "migration_test.db"
    }
}
