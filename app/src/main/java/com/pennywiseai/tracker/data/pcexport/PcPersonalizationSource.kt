package com.pennywiseai.tracker.data.pcexport

/** How the user's app looks. Implemented by the UI layer, which owns icons and themes. */
interface PcPersonalizationSource {
    suspend fun read(merchants: Collection<String>): PcPersonalization
}
