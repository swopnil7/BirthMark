package io.github.swopnil.birthmark.core.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PersonDao {
    @Query("SELECT * FROM people WHERE deletedAtEpochMillis IS NULL ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<PersonEntity>>

    @Query(
        "SELECT * FROM people WHERE deletedAtEpochMillis IS NOT NULL " +
            "ORDER BY deletedAtEpochMillis DESC",
    )
    fun observeTrash(): Flow<List<PersonEntity>>

    @Query("SELECT * FROM people WHERE id = :id AND deletedAtEpochMillis IS NULL")
    fun observeById(id: Long): Flow<PersonEntity?>

    @Query("SELECT * FROM people WHERE deletedAtEpochMillis IS NULL ORDER BY name COLLATE NOCASE ASC")
    suspend fun getAll(): List<PersonEntity>

    @Query(
        "SELECT * FROM people WHERE deletedAtEpochMillis IS NULL AND remindMe = 1",
    )
    suspend fun getRemindablePeople(): List<PersonEntity>

    @Query("SELECT * FROM people WHERE id = :id AND deletedAtEpochMillis IS NULL")
    suspend fun getById(id: Long): PersonEntity?

    @Query("SELECT * FROM people WHERE id = :id")
    suspend fun getByIdIncludingDeleted(id: Long): PersonEntity?

    @Insert
    suspend fun insert(person: PersonEntity): Long

    @Insert
    suspend fun insertAll(people: List<PersonEntity>): List<Long>

    @Update
    suspend fun update(person: PersonEntity)

    @Query(
        "UPDATE people SET deletedAtEpochMillis = :deletedAtEpochMillis WHERE id = :id",
    )
    suspend fun moveToTrash(id: Long, deletedAtEpochMillis: Long)

    @Query("UPDATE people SET deletedAtEpochMillis = NULL WHERE id = :id")
    suspend fun restore(id: Long)

    @Delete
    suspend fun delete(person: PersonEntity)

    @Query("DELETE FROM people WHERE id = :id")
    suspend fun deleteById(id: Long)
}
