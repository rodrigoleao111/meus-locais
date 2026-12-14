package com.rodrigoleao.meuslocais.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.rodrigoleao.meuslocais.data.local.MeusLocaisDatabase
import com.rodrigoleao.meuslocais.data.repository.LocationRepositoryImpl
import com.rodrigoleao.meuslocais.domain.model.Location
import com.rodrigoleao.meuslocais.domain.model.TravelMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LocationRepositoryTest {

    private lateinit var db: MeusLocaisDatabase
    private lateinit var repository: LocationRepositoryImpl

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, MeusLocaisDatabase::class.java).build()
        repository = LocationRepositoryImpl(db.locationDao())
    }

    @After
    fun tearDown() = db.close()

    private fun sample(
        name: String,
        favorite: Boolean = false,
        sortOrder: Int = 999,
        travelMode: TravelMode = TravelMode.DEFAULT,
    ) = Location(
        name = name,
        mapsUrl = "https://www.google.com/maps/place/$name",
        destination = name,
        latitude = -23.5,
        longitude = -46.6,
        iconId = "home",
        isFavorite = favorite,
        sortOrder = sortOrder,
        createdAt = 1,
        updatedAt = 1,
        travelMode = travelMode,
    )

    @Test
    fun modoDeTransporte_ficaGravadoEPodeSerTrocado() = runTest {
        val ids = TravelMode.entries.map { repository.add(sample("Local ${it.id}", travelMode = it)) }

        assertThat(ids.map { repository.getById(it)!!.travelMode }).containsExactlyElementsIn(TravelMode.entries).inOrder()

        val first = repository.getById(ids.first())!!
        repository.update(first.copy(travelMode = TravelMode.WALKING))
        assertThat(repository.getById(first.id)!!.travelMode).isEqualTo(TravelMode.WALKING)
    }

    @Test
    fun localSemModoInformadoVaiDeCarro() = runTest {
        val id = repository.add(sample("A"))

        assertThat(repository.getById(id)!!.travelMode).isEqualTo(TravelMode.DRIVING)
    }

    @Test
    fun add_geraIdLocalEColocaNoFimIgnorandoOSortOrderRecebido() = runTest {
        val a = repository.add(sample("A", sortOrder = 50))
        val b = repository.add(sample("B", sortOrder = 0))

        val all = repository.observeAll().first()

        assertThat(a).isNotEqualTo(b)
        assertThat(all.map { it.name }).containsExactly("A", "B").inOrder()
        assertThat(all.map { it.sortOrder }).containsExactly(0, 1).inOrder()
    }

    @Test
    fun reorder_persisteANovaOrdem() = runTest {
        val a = repository.add(sample("A"))
        val b = repository.add(sample("B"))
        val c = repository.add(sample("C"))

        repository.reorder(listOf(c, a, b))

        assertThat(repository.observeAll().first().map { it.name }).containsExactly("C", "A", "B").inOrder()
    }

    @Test
    fun novoLocalAposReordenarVaiParaOFim() = runTest {
        val a = repository.add(sample("A"))
        val b = repository.add(sample("B"))
        repository.reorder(listOf(b, a))

        repository.add(sample("C"))

        assertThat(repository.observeAll().first().map { it.name }).containsExactly("B", "A", "C").inOrder()
    }

    @Test
    fun favoritos_filtramEAcompanhamAOrdemDaGrade() = runTest {
        val a = repository.add(sample("A"))
        repository.add(sample("B"))
        val c = repository.add(sample("C"))

        repository.setFavorite(c, true)
        repository.setFavorite(a, true)

        assertThat(repository.observeFavorites().first().map { it.name }).containsExactly("A", "C").inOrder()

        repository.setFavorite(a, false)
        assertThat(repository.observeFavorites().first().map { it.name }).containsExactly("C")
    }

    @Test
    fun update_alteraOsCamposEmantemOId() = runTest {
        val id = repository.add(sample("A"))
        val saved = repository.getById(id)!!

        repository.update(saved.copy(name = "Novo nome", iconId = "work", updatedAt = 99))

        val updated = repository.getById(id)!!
        assertThat(updated.name).isEqualTo("Novo nome")
        assertThat(updated.iconId).isEqualTo("work")
        assertThat(updated.updatedAt).isEqualTo(99)
        assertThat(updated.createdAt).isEqualTo(1)
    }

    @Test
    fun delete_removeEObserveByIdEmiteNull() = runTest {
        val id = repository.add(sample("A"))
        assertThat(repository.observeById(id).first()).isNotNull()

        repository.delete(id)

        assertThat(repository.observeById(id).first()).isNull()
        assertThat(repository.observeAll().first()).isEmpty()
    }

    @Test
    fun osDadosSobrevivemAoFechamentoEReaberturaDoBanco() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.deleteDatabase("persistencia_test.db")
        fun open() = Room.databaseBuilder(context, MeusLocaisDatabase::class.java, "persistencia_test.db").build()

        val first = open()
        LocationRepositoryImpl(first.locationDao()).apply {
            val a = add(sample("A"))
            add(sample("B"))
            setFavorite(a, true)
            reorder(listOf(2, 1))
        }
        first.close()

        val second = open()
        try {
            val all = LocationRepositoryImpl(second.locationDao()).observeAll().first()
            assertThat(all.map { it.name }).containsExactly("B", "A").inOrder()
            assertThat(all.first { it.name == "A" }.isFavorite).isTrue()
        } finally {
            second.close()
            context.deleteDatabase("persistencia_test.db")
        }
    }
}
