package com.network.logger.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.network.logger.storage.LogRepository

@Composable
actual fun rememberNetworkLoggerViewModel(repository: LogRepository): NetworkLoggerViewModel {
    return remember { NetworkLoggerViewModel(repository) }
}
