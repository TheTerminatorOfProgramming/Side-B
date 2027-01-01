package com.ttop.audiodeck.data.remote.github

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class GitHubServiceTest {

    @Test
    fun `buildRawFileUrl percent-encodes special characters per path segment`() {
        val url = GitHubService.buildRawFileUrl(
            owner = "jaakkopasanen",
            repo = "AutoEq",
            branch = "master",
            path = "results/oratory1990/over-ear/Sennheiser HD 650 #1 (100% ?test)/Sennheiser HD 650 #1 ParametricEQ.txt"
        )

        assertFalse("Fragment delimiter '#' must be percent-encoded", url.contains('#'))
        assertFalse("Query delimiter '?' must be percent-encoded", url.contains('?'))
        assertEquals(
            "https://raw.githubusercontent.com/jaakkopasanen/AutoEq/master/results/oratory1990/over-ear/" +
                "Sennheiser%20HD%20650%20%231%20(100%25%20%3Ftest)/" +
                "Sennheiser%20HD%20650%20%231%20ParametricEQ.txt",
            url
        )
    }
}
