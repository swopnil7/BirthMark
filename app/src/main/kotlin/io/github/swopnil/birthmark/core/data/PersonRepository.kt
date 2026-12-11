package io.github.swopnil.birthmark.core.data

import io.github.swopnil.birthmark.core.data.local.PersonDao
import io.github.swopnil.birthmark.core.data.local.PersonEntity
import io.github.swopnil.birthmark.core.model.Person
import java.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn

class PersonRepository(
    private val dao: PersonDao,
    appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) {
    private val people = dao.observeAll()
        .map { people -> people.map(PersonEntity::toDomain) }
        .flowOn(Dispatchers.Default)
        .shareIn(appScope, SharingStarted.WhileSubscribed(5_000), replay = 1)

    fun observePeople(): Flow<List<Person>> = people

    /** One-shot read for callers that need the latest committed state. */
    suspend fun getAll(): List<Person> = dao.getAll().map(PersonEntity::toDomain)

    suspend fun getRemindablePeople(): List<Person> =
        dao.getRemindablePeople().map(PersonEntity::toDomain)

    fun observeTrash(): Flow<List<Person>> =
        dao.observeTrash()
            .map { people -> people.map(PersonEntity::toDomain) }
            .flowOn(Dispatchers.Default)

    fun observePerson(id: Long): Flow<Person?> =
        dao.observeById(id)
            .map { it?.toDomain() }
            .flowOn(Dispatchers.Default)

    suspend fun getPerson(id: Long): Person? = dao.getById(id)?.toDomain()

    suspend fun getPersonIncludingDeleted(id: Long): Person? =
        dao.getByIdIncludingDeleted(id)?.toDomain()

    suspend fun add(person: Person): Long = dao.insert(person.toEntity())

    suspend fun addAll(people: List<Person>): List<Long> =
        dao.insertAll(people.map(Person::toEntity))

    suspend fun update(person: Person) = dao.update(person.toEntity())

    suspend fun moveToTrash(person: Person): Boolean {
        if (dao.getById(person.id) == null) return false
        dao.moveToTrash(person.id, Instant.now().toEpochMilli())
        return true
    }

    suspend fun restore(id: Long) = dao.restore(id)

    suspend fun delete(person: Person) = dao.delete(person.toEntity())

    suspend fun delete(id: Long) = dao.deleteById(id)
}
