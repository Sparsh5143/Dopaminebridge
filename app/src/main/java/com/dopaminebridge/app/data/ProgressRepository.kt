package com.dopaminebridge.app.data

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Wraps the DAO with a mutex so core deduction/addition and unlock writes are atomic
 * even if the UI fires multiple actions in quick succession.
 */
class ProgressRepository(context: Context) {

    private val dao = AppDatabase.get(context).userProgressDao()
    private val writeMutex = Mutex()

    suspend fun ensureSeeded() {
        dao.insertIfAbsent(UserProgress())
    }

    fun observeProgress(): Flow<UserProgress> = dao.observe().map { it ?: UserProgress() }

    suspend fun addEnergyCores(amount: Int) = writeMutex.withLock {
        val current = dao.getOnce() ?: UserProgress()
        dao.update(current.copy(energyCores = current.energyCores + amount))
    }

    /** Returns true if the spend succeeded (sufficient balance), false otherwise. */
    suspend fun spendEnergyCores(amount: Int): Boolean = writeMutex.withLock {
        val current = dao.getOnce() ?: UserProgress()
        if (current.energyCores < amount) return@withLock false
        dao.update(current.copy(energyCores = current.energyCores - amount))
        true
    }

    suspend fun addDeepFocusMinutes(minutes: Int) = writeMutex.withLock {
        val current = dao.getOnce() ?: UserProgress()
        dao.update(current.copy(totalDeepFocusMinutes = current.totalDeepFocusMinutes + minutes))
    }

    suspend fun unlockTheme(themeName: String) = writeMutex.withLock {
        val current = dao.getOnce() ?: UserProgress()
        val set = current.unlockedThemes.split(",").filter { it.isNotBlank() }.toMutableSet()
        set.add(themeName)
        dao.update(current.copy(unlockedThemes = set.joinToString(",")))
    }

    suspend fun unlockAudioProfile(profileName: String) = writeMutex.withLock {
        val current = dao.getOnce() ?: UserProgress()
        val set = current.unlockedAudioProfiles.split(",").filter { it.isNotBlank() }.toMutableSet()
        set.add(profileName)
        dao.update(current.copy(unlockedAudioProfiles = set.joinToString(",")))
    }

    suspend fun unlockSoundscape(soundscapeName: String) = writeMutex.withLock {
        val current = dao.getOnce() ?: UserProgress()
        val set = current.unlockedSoundscapes.split(",").filter { it.isNotBlank() }.toMutableSet()
        set.add(soundscapeName)
        dao.update(current.copy(unlockedSoundscapes = set.joinToString(",")))
    }

    suspend fun setActiveTheme(themeName: String) = writeMutex.withLock {
        val current = dao.getOnce() ?: UserProgress()
        dao.update(current.copy(activeTheme = themeName))
    }

    suspend fun setActiveAudioProfile(profileName: String) = writeMutex.withLock {
        val current = dao.getOnce() ?: UserProgress()
        dao.update(current.copy(activeAudioProfile = profileName))
    }

    suspend fun setActiveSoundscape(soundscapeName: String) = writeMutex.withLock {
        val current = dao.getOnce() ?: UserProgress()
        dao.update(current.copy(activeSoundscape = soundscapeName))
    }

    suspend fun setHapticIntensity(intensityName: String) = writeMutex.withLock {
        val current = dao.getOnce() ?: UserProgress()
        dao.update(current.copy(hapticIntensity = intensityName))
    }

    suspend fun setLastTarget(text: String) = writeMutex.withLock {
        val current = dao.getOnce() ?: UserProgress()
        dao.update(current.copy(lastTargetText = text))
    }
}
