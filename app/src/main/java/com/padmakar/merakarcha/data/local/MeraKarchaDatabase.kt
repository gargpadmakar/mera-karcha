package com.padmakar.merakarcha.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.padmakar.merakarcha.data.local.dao.CategoryDao
import com.padmakar.merakarcha.data.local.dao.ExpenseDao
import com.padmakar.merakarcha.data.local.entity.CategoryEntity
import com.padmakar.merakarcha.data.local.entity.ExpenseEntity

@Database(
    entities = [CategoryEntity::class, ExpenseEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class MeraKarchaDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun expenseDao(): ExpenseDao

    companion object {
        private const val DB_NAME = "mera_karcha.db"

        @Volatile
        private var instance: MeraKarchaDatabase? = null

        fun getInstance(context: Context): MeraKarchaDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MeraKarchaDatabase::class.java,
                    DB_NAME
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
