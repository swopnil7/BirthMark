package io.github.swopnil.birthmark.core.data.backup

import com.google.common.truth.Truth.assertThat
import io.github.swopnil.birthmark.core.data.PersonRepository
import io.github.swopnil.birthmark.core.data.local.PersonDao
import io.github.swopnil.birthmark.core.data.local.PersonEntity
import io.github.swopnil.birthmark.core.model.EventType
import io.github.swopnil.birthmark.core.model.PersonReminder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test

class BackupManagerTest {

    private lateinit var repository: PersonRepository
    private lateinit var backupManager: BackupManager
    private lateinit var dao: FakePersonDao

    @Before
    fun setUp() {
        dao = FakePersonDao()
        repository = PersonRepository(dao)
        backupManager = BackupManager(repository)
    }

    @Test
    fun `imports valid AD and BS birthdays`() = runTest {
        val result = backupManager.import(
            """
            {
              "app": "BirthMark",
              "version": 1,
              "exportedAt": "2026-11-14T09:00:00Z",
              "people": [
                {
                  "name": "Asha",
                  "birthday": "1990-05-12",
                  "calendarId": "gregorian",
                  "relationship": "FAMILY",
                  "notes": "Loves chocolate",
                  "remindMe": true
                },
                {
                  "name": "Bikash",
                  "birthday": "2080-01-01",
                  "calendarId": "bikram_sambat",
                  "relationship": "FRIEND",
                  "remindMe": false
                }
              ]
            }
            """.trimIndent(),
        )

        assertThat(result.imported).isEqualTo(2)
        assertThat(result.skipped).isEqualTo(0)
        assertThat(dao.insertAllCalls).isEqualTo(1)

        val people = repository.getAll()
        assertThat(people.map { it.name }).containsExactly("Asha", "Bikash")
        assertThat(people.first { it.name == "Bikash" }.birthday.toString())
            .isEqualTo("2080-01-01")
        assertThat(people.first { it.name == "Asha" }.notes).isEqualTo("Loves chocolate")
    }

    @Test
    fun `skips entries with invalid data`() = runTest {
        val result = backupManager.import(
            """
            {
              "people": [
                {
                  "name": " ",
                  "birthday": "1990-05-12",
                  "calendarId": "gregorian"
                },
                {
                  "name": "Bad calendar",
                  "birthday": "1990-05-12",
                  "calendarId": "hijri"
                },
                {
                  "name": "Bad date",
                  "birthday": "1990-02-30",
                  "calendarId": "gregorian"
                },
                {
                  "name": "Out of range BS",
                  "birthday": "1960-01-01",
                  "calendarId": "bikram_sambat"
                }
              ]
            }
            """.trimIndent(),
        )

        assertThat(result.imported).isEqualTo(0)
        assertThat(result.skipped).isEqualTo(4)
        assertThat(repository.getAll()).isEmpty()
    }

    @Test
    fun `does not import the same person twice`() = runTest {
        val json = """
            {
              "people": [
                {
                  "name": "Asha",
                  "birthday": "1990-05-12",
                  "calendarId": "gregorian"
                }
              ]
            }
            """.trimIndent()

        val first = backupManager.import(json)
        val second = backupManager.import(json)

        assertThat(first.imported).isEqualTo(1)
        assertThat(second.imported).isEqualTo(0)
        assertThat(second.skipped).isEqualTo(1)
        assertThat(repository.getAll()).hasSize(1)
    }

    @Test
    fun `preserves an unknown birth year`() = runTest {
        backupManager.import(
            """
            {
              "people": [
                {
                  "name": "Asha",
                  "birthday": "1990-05-12",
                  "yearKnown": false,
                  "calendarId": "gregorian"
                }
              ]
            }
            """.trimIndent(),
        )

        val person = repository.getAll().single()
        assertThat(person.yearKnown).isFalse()
    }

    @Test
    fun `imports and exports tags`() = runTest {
        val json = """
            {
              "people": [
                {
                  "name": "Asha",
                  "birthday": "1990-05-12",
                  "calendarId": "gregorian",
                  "tags": ["family", "school"]
                }
              ]
            }
            """.trimIndent()

        assertThat(backupManager.import(json).imported).isEqualTo(1)

        val person = repository.getAll().single()
        assertThat(person.tags).containsExactly("family", "school").inOrder()

        val secondRepository = PersonRepository(FakePersonDao())
        BackupManager(secondRepository).import(backupManager.export())

        assertThat(secondRepository.getAll().single().tags)
            .containsExactly("family", "school").inOrder()
    }

    @Test
    fun `imports and exports custom reminder schedules`() = runTest {
        val json = """
            {
              "people": [
                {
                  "name": "Asha",
                  "birthday": "1990-05-12",
                  "calendarId": "gregorian",
                  "reminders": [
                    { "daysBefore": 7, "hour": 8, "minute": 30 },
                    { "daysBefore": 0, "hour": 9, "minute": 0 }
                  ]
                }
              ]
            }
            """.trimIndent()

        assertThat(backupManager.import(json).imported).isEqualTo(1)

        val person = repository.getAll().single()
        assertThat(person.reminders).containsExactly(
            PersonReminder(daysBefore = 0, hour = 9, minute = 0),
            PersonReminder(daysBefore = 7, hour = 8, minute = 30),
        ).inOrder()

        val secondRepository = PersonRepository(FakePersonDao())
        BackupManager(secondRepository).import(backupManager.export())

        assertThat(secondRepository.getAll().single().reminders)
            .containsExactly(
                PersonReminder(daysBefore = 0, hour = 9, minute = 0),
                PersonReminder(daysBefore = 7, hour = 8, minute = 30),
            ).inOrder()
    }

    @Test
    fun `old backups without reminders use the default schedule`() = runTest {
        backupManager.import(
            """
            {
              "people": [
                {
                  "name": "Asha",
                  "birthday": "1990-05-12",
                  "calendarId": "gregorian"
                }
              ]
            }
            """.trimIndent(),
        )

        assertThat(repository.getAll().single().reminders)
            .containsExactly(PersonReminder())
    }

    @Test
    fun `imports and exports additional events`() = runTest {
        val json = """
            {
              "people": [
                {
                  "name": "Asha",
                  "birthday": "1990-05-12",
                  "calendarId": "gregorian",
                  "events": [
                    {
                      "id": "anniversary-1",
                      "type": "ANNIVERSARY",
                      "title": "Wedding anniversary",
                      "date": "2010-11-20",
                      "calendarId": "gregorian",
                      "yearKnown": true,
                      "remindMe": true
                    }
                  ]
                }
              ]
            }
            """.trimIndent()

        val result = backupManager.import(json)
        assertThat(result.imported).isEqualTo(1)

        val person = repository.getAll().single()
        assertThat(person.events).hasSize(1)
        assertThat(person.events.single().type).isEqualTo(EventType.ANNIVERSARY)
        assertThat(person.events.single().title).isEqualTo("Wedding anniversary")

        val exported = backupManager.export()
        val secondRepository = PersonRepository(FakePersonDao())
        val secondManager = BackupManager(secondRepository)
        secondManager.import(exported)

        val restored = secondRepository.getAll().single()
        assertThat(restored.events).hasSize(1)
        assertThat(restored.events.single().date.toString()).isEqualTo("2010-11-20")
    }

    @Test
    fun `exports and imports a person with events but no birthday`() = runTest {
        val json = """
            {
              "people": [
                {
                  "name": "Asha",
                  "calendarId": "gregorian",
                  "events": [
                    {
                      "id": "anniversary-1",
                      "type": "ANNIVERSARY",
                      "title": "Wedding anniversary",
                      "partnerName": "Ravi",
                      "date": "2010-11-20",
                      "calendarId": "gregorian",
                      "yearKnown": true,
                      "remindMe": true
                    }
                  ]
                }
              ]
            }
            """.trimIndent()

        assertThat(backupManager.import(json).imported).isEqualTo(1)

        val person = repository.getAll().single()
        assertThat(person.birthday).isNull()
        assertThat(person.events).hasSize(1)
        assertThat(person.events.single().partnerName).isEqualTo("Ravi")

        val exported = backupManager.export()
        val secondRepository = PersonRepository(FakePersonDao())
        BackupManager(secondRepository).import(exported)

        val restored = secondRepository.getAll().single()
        assertThat(restored.birthday).isNull()
        assertThat(restored.events.single().title).isEqualTo("Wedding anniversary")
        assertThat(restored.events.single().partnerName).isEqualTo("Ravi")
    }

    @Test
    fun `skips invalid additional events but keeps the person`() = runTest {
        backupManager.import(
            """
            {
              "people": [
                {
                  "name": "Asha",
                  "birthday": "1990-05-12",
                  "calendarId": "gregorian",
                  "events": [
                    {
                      "id": "bad-event",
                      "type": "ANNIVERSARY",
                      "date": "2010-02-30",
                      "calendarId": "gregorian"
                    }
                  ]
                }
              ]
            }
            """.trimIndent(),
        )

        val person = repository.getAll().single()
        assertThat(person.events).isEmpty()
    }

    @Test
    fun `export can be imported again`() = runTest {
        backupManager.import(
            """
            {
              "people": [
                {
                  "name": "Asha",
                  "birthday": "1990-05-12",
                  "calendarId": "gregorian"
                },
                {
                  "name": "Bikash",
                  "birthday": "2080-01-01",
                  "calendarId": "bikram_sambat"
                }
              ]
            }
            """.trimIndent(),
        )

        val exported = backupManager.export()
        val secondRepository = PersonRepository(FakePersonDao())
        val secondManager = BackupManager(secondRepository)
        val result = secondManager.import(exported)

        assertThat(result.imported).isEqualTo(2)
        assertThat(secondRepository.getAll().map { it.name })
            .containsExactly("Asha", "Bikash")
    }
}

private class FakePersonDao : PersonDao {
    private val people = MutableStateFlow<List<PersonEntity>>(emptyList())
    private var nextId = 1L
    var insertAllCalls = 0
        private set

    override fun observeAll(): Flow<List<PersonEntity>> =
        people.map { list -> list.filter { it.deletedAtEpochMillis == null } }

    override fun observeTrash(): Flow<List<PersonEntity>> =
        people.map { list -> list.filter { it.deletedAtEpochMillis != null } }

    override fun observeById(id: Long): Flow<PersonEntity?> =
        people.map { list ->
            list.firstOrNull { it.id == id && it.deletedAtEpochMillis == null }
        }

    override suspend fun getById(id: Long): PersonEntity? =
        people.value.firstOrNull { it.id == id && it.deletedAtEpochMillis == null }

    override suspend fun getByIdIncludingDeleted(id: Long): PersonEntity? =
        people.value.firstOrNull { it.id == id }

    override suspend fun getAll(): List<PersonEntity> =
        people.value.filter { it.deletedAtEpochMillis == null }

    override suspend fun getRemindablePeople(): List<PersonEntity> =
        people.value.filter { it.deletedAtEpochMillis == null && it.remindMe }

    override suspend fun insert(person: PersonEntity): Long {
        val id = nextId++
        people.update { it + person.copy(id = id) }
        return id
    }

    override suspend fun insertAll(people: List<PersonEntity>): List<Long> {
        insertAllCalls += 1
        return people.map { person -> insert(person) }
    }

    override suspend fun update(person: PersonEntity) {
        people.update { list ->
            list.map { item -> if (item.id == person.id) person else item }
        }
    }

    override suspend fun moveToTrash(id: Long, deletedAtEpochMillis: Long) {
        people.update { list ->
            list.map {
                if (it.id == id) it.copy(deletedAtEpochMillis = deletedAtEpochMillis) else it
            }
        }
    }

    override suspend fun restore(id: Long) {
        people.update { list ->
            list.map { if (it.id == id) it.copy(deletedAtEpochMillis = null) else it }
        }
    }

    override suspend fun delete(person: PersonEntity) {
        people.update { list -> list.filterNot { it.id == person.id } }
    }

    override suspend fun deleteById(id: Long) {
        people.update { list -> list.filterNot { it.id == id } }
    }
}
