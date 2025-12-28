package com.cngamau.mpesaledgerbook.data.repository

import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * Hilt module for providing repository dependencies
 * Repositories are already annotated with @Singleton, so no explicit provides needed
 */
@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {
    // Repositories are provided via @Inject constructor
    // No additional setup needed
}
