package com.cngamau.mpesaledgerbook.data.parser

import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt module for providing parser dependencies
 */
@Module
@InstallIn(SingletonComponent::class)
object ParserModule {
    // MpesaMessageParser can be provided as singleton
    // Since it has no dependencies, we can use @Inject constructor
    // No explicit provides needed
}
