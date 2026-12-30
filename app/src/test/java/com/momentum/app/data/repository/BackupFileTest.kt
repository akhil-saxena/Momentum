package com.momentum.app.data.repository

import com.momentum.app.data.repository.BackupRepository.Companion.fileToUpdate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BackupFileTest {

    @Test
    fun `the backup this phone made is updated, even when another is more recent`() {
        assertEquals("mine", fileToUpdate(listOf("other", "mine"), "mine", true))
    }

    @Test
    fun `a new phone or an emptied app never writes over an existing backup`() {
        assertNull(fileToUpdate(listOf("old-phone"), null, false))
    }

    @Test
    fun `backups from an earlier version are carried on from the most recent`() {
        assertEquals("yesterday", fileToUpdate(listOf("yesterday", "before"), null, true))
        assertNull(fileToUpdate(emptyList(), null, true))
    }

    @Test
    fun `a backup deleted from Drive, or on another account, is started again`() {
        assertNull(fileToUpdate(listOf("other"), "gone", true))
    }
}
