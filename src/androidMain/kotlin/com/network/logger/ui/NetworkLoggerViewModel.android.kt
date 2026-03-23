package com.network.logger.ui

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import com.network.logger.storage.LogRepository

@Composable
actual fun rememberNetworkLoggerViewModel(repository: LogRepository): NetworkLoggerViewModel {
    return viewModel { NetworkLoggerViewModel(repository) }
}
