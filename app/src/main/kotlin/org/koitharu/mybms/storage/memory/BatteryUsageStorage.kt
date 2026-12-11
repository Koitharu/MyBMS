package org.koitharu.mybms.storage.memory

import androidx.collection.ArrayMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BatteryUsageStorage @Inject constructor() {

    private val collectors = ArrayMap<String, BatteryUsageCollector>(1)

    @Synchronized
    operator fun get(address: String): BatteryUsageCollector = collectors.getOrPut(address) {
        BatteryUsageCollector(maxCapacity = 200)
    }
}