package com.network.logger

import android.content.Context
import com.network.logger.util.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

/**
 * Android-specific initialization for the Network Logger SDK
 */
fun NetworkLogger.initialize(context: Context) {
    val appContext = context.applicationContext
    
    // Setup notification observation
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    
    getRepository().logs
        .onEach { logs ->
            NotificationHelper.showNotification(appContext, logs.size)
        }
        .launchIn(scope)
}
