package com.dalmia.anicca.data

/**
 * Copies sittings saved on the phone by older versions of the app to the signed-in account,
 * once. Then it empties the phone's table, so running it again copies nothing.
 *
 * Works offline too: the cloud keeps the copies on the phone and sends them when online.
 */
class LocalSittingsUpload(
    private val dao: SittingDao,
    private val docs: SittingDocs,
) {
    /** Returns how many sittings were copied. */
    suspend fun run(uid: String): Int {
        val saved = dao.saved()
        saved.forEach { docs.put(uid, it.toDoc()) }
        dao.clear()
        return saved.size
    }
}

internal fun SittingEntity.toDoc() =
    SittingDoc(
        id = id,
        startedAtMs = startedAtMs,
        timeSatSeconds = timeSatSeconds,
        source = source,
        startWithAnapana = startWithAnapana,
        createdAtMs = createdAtMs,
        updatedAtMs = updatedAtMs,
    )
