package com.cngamau.mpesaledgerbook.data.database

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt module for providing database dependencies
 */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    
    /**
     * Provides Room database instance
     */
    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context
    ): MpesaDatabase {
        return Room.databaseBuilder(
            context,
            MpesaDatabase::class.java,
            MpesaDatabase.DATABASE_NAME
        )
            .fallbackToDestructiveMigration() // For development - remove in production
            .build()
    }
    
    /**
     * Provides TransactionDao
     */
    @Provides
    fun provideTransactionDao(database: MpesaDatabase): TransactionDao {
        return database.transactionDao()
    }
}
