package com.example

import com.example.data.GitHubUpdateRepository
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GitHubUpdateRepositoryTest {

    @Test
    fun `isValidRepoSlug validates owner slash repo format`() {
        assertTrue(GitHubUpdateRepository.isValidRepoSlug("mon-compte/espace-gaming-pro"))
        assertTrue(GitHubUpdateRepository.isValidRepoSlug("User_123/App.Android"))
        assertFalse(GitHubUpdateRepository.isValidRepoSlug("espace-gaming-pro"))
        assertFalse(GitHubUpdateRepository.isValidRepoSlug("owner/repo/extra"))
        assertFalse(GitHubUpdateRepository.isValidRepoSlug("owner/"))
        assertFalse(GitHubUpdateRepository.isValidRepoSlug("https://github.com/owner/repo"))
    }

    @Test
    fun `isNewerVersion compares semantic versions accurately`() {
        assertTrue(GitHubUpdateRepository.isNewerVersion("v1.0.1", "1.0"))
        assertTrue(GitHubUpdateRepository.isNewerVersion("v1.2.0", "1.0"))
        assertTrue(GitHubUpdateRepository.isNewerVersion("2.0", "1.9.9"))
        assertFalse(GitHubUpdateRepository.isNewerVersion("v1.0", "1.0"))
        assertFalse(GitHubUpdateRepository.isNewerVersion("v1.0.0", "1.0"))
        assertFalse(GitHubUpdateRepository.isNewerVersion("0.9.5", "1.0"))
    }
}
