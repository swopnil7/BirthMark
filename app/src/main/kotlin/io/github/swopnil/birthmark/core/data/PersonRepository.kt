package io.github.swopnil.birthmark.core.data

import io.github.swopnil.birthmark.core.data.local.PersonDao
import io.github.swopnil.birthmark.core.data.local.PersonEntity
import io.github.swopnil.birthmark.core.model.Person
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

class PersonRepository(
    private val dao: PersonDao,
) {
    fun observePeople(): Flow<List<Person>> =
        dao.observeAll()
            .map { people -> people.map(PersonEntity::toDomain) }
            .flowOn(Dispatchers.Default)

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
