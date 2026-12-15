package com.ren.gongyu.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SemesterDao {
    @Query("SELECT * FROM semesters WHERE isActive = 1 LIMIT 1")
    fun observeActive(): Flow<SemesterEntity?>

    @Query("SELECT * FROM semesters WHERE isActive = 1 LIMIT 1")
    suspend fun getActive(): SemesterEntity?

    @Query("SELECT * FROM semesters WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): SemesterEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(semester: SemesterEntity)

    @Update
    suspend fun update(semester: SemesterEntity)

    @Query("UPDATE semesters SET isActive = 0")
    suspend fun clearActive()
}

@Dao
interface PlanBlockDao {
    @Query("SELECT * FROM plan_blocks WHERE semesterId = :semesterId ORDER BY weekday, startMinute")
    fun observeBySemester(semesterId: String): Flow<List<PlanBlockEntity>>

    @Query("SELECT * FROM plan_blocks WHERE semesterId = :semesterId ORDER BY weekday, startMinute")
    suspend fun getBySemester(semesterId: String): List<PlanBlockEntity>

    @Query("SELECT * FROM plan_blocks")
    suspend fun getAll(): List<PlanBlockEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(block: PlanBlockEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(blocks: List<PlanBlockEntity>)

    @Query("DELETE FROM plan_blocks WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface OneOffDao {
    @Query("SELECT * FROM one_offs WHERE semesterId = :semesterId ORDER BY date, startMinute")
    fun observeBySemester(semesterId: String): Flow<List<OneOffEntity>>

    @Query("SELECT * FROM one_offs WHERE semesterId = :semesterId ORDER BY date, startMinute")
    suspend fun getBySemester(semesterId: String): List<OneOffEntity>

    @Query("SELECT * FROM one_offs")
    suspend fun getAll(): List<OneOffEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(oneOff: OneOffEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(oneOffs: List<OneOffEntity>)
}

@Dao
interface TodoDao {
    @Query(
        """
        SELECT * FROM todos
        ORDER BY CASE WHEN dueDate IS NULL THEN 1 ELSE 0 END,
                 dueDate ASC,
                 COALESCE(dueMinute, 1439) ASC,
                 priority DESC,
                 createdAt ASC
        """
    )
    fun observeAll(): Flow<List<TodoEntity>>

    @Query("SELECT * FROM todos")
    suspend fun getAll(): List<TodoEntity>

    @Query("SELECT * FROM todos WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): TodoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(todo: TodoEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(todos: List<TodoEntity>)

    @Update
    suspend fun update(todo: TodoEntity)

    /** 清示例数据：只删 seed- 前缀的待办。 */
    @Query("DELETE FROM todos WHERE id LIKE 'seed-%'")
    suspend fun deleteSeed(): Int
}

@Dao
interface XpLogDao {
    @Query("SELECT COALESCE(SUM(delta), 0) FROM xp_logs")
    fun observeTotal(): Flow<Int>

    @Query("SELECT COALESCE(SUM(delta), 0) FROM xp_logs")
    suspend fun total(): Int

    @Query("SELECT * FROM xp_logs ORDER BY createdAt")
    suspend fun getAll(): List<XpLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: XpLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<XpLogEntity>)
}
