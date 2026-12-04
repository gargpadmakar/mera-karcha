package com.padmakar.merakarcha.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.padmakar.merakarcha.data.local.entity.ExpenseEntity
import com.padmakar.merakarcha.data.local.entity.ExpenseWithCategoryTuple
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {
    @Transaction
    @Query("SELECT * FROM expenses ORDER BY timestampMillis DESC, id DESC")
    fun observeAllWithCategory(): Flow<List<ExpenseWithCategoryTuple>>

    @Transaction
    @Query(
        "SELECT * FROM expenses WHERE timestampMillis >= :startMillis AND timestampMillis < :endMillis " +
            "ORDER BY timestampMillis DESC, id DESC LIMIT :limit"
    )
    fun observeMonthPagedWithCategory(
        startMillis: Long,
        endMillis: Long,
        limit: Int
    ): Flow<List<ExpenseWithCategoryTuple>>

    @Query("SELECT COUNT(*) FROM expenses WHERE timestampMillis >= :startMillis AND timestampMillis < :endMillis")
    fun observeMonthCount(startMillis: Long, endMillis: Long): Flow<Int>

    @Query("SELECT COALESCE(SUM(amountPaise), 0) FROM expenses WHERE timestampMillis >= :startMillis AND timestampMillis < :endMillis")
    fun observeMonthTotalPaise(startMillis: Long, endMillis: Long): Flow<Long>

    @Query("SELECT COALESCE(SUM(amountPaise), 0) FROM expenses WHERE timestampMillis >= :startMillis AND timestampMillis < :endMillis")
    suspend fun getTotalPaiseBetween(startMillis: Long, endMillis: Long): Long

    @Transaction
    @Query("SELECT * FROM expenses ORDER BY timestampMillis DESC, id DESC")
    suspend fun getAllWithCategoryOnce(): List<ExpenseWithCategoryTuple>

    @Transaction
    @Query("SELECT * FROM expenses WHERE id = :id LIMIT 1")
    fun observeByIdWithCategory(id: Long): Flow<ExpenseWithCategoryTuple?>

    @Query("SELECT COUNT(*) FROM expenses")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(expense: ExpenseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(expenses: List<ExpenseEntity>): List<Long>

    @Update
    suspend fun update(expense: ExpenseEntity)

    @Query("UPDATE expenses SET categoryId = :newCategoryId WHERE categoryId = :oldCategoryId")
    suspend fun reassignCategory(oldCategoryId: Long, newCategoryId: Long)

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM expenses")
    suspend fun deleteAll()
}
