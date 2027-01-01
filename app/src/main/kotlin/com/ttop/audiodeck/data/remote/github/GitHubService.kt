/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package com.ttop.audiodeck.data.remote.github

import com.ttop.audiodeck.data.remote.github.model.GitHubRelease
import com.ttop.audiodeck.data.remote.github.model.GitHubTreeResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.headers
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.URLBuilder
import io.ktor.http.appendPathSegments
import io.ktor.http.isSuccess
import java.io.IOException

class GitHubService(private val client: HttpClient, private val authToken: String? = null) {

    private suspend fun get(url: String): HttpResponse {
        return client.get(url) {
            authToken?.let {
                headers { append("Authorization", "token $it") }
            }
        }
    }

    private suspend fun fetchStableRelease(user: String, repo: String): GitHubRelease =
        get("${GITHUB_API_URL}repos/$user/$repo/releases/latest").body()

    suspend fun latestRelease(user: String = DEFAULT_USER, repo: String = DEFAULT_REPO): GitHubRelease =
        fetchStableRelease(user, repo)

    suspend fun fetchTree(
        owner: String,
        repo: String,
        branch: String
    ): GitHubTreeResponse {
        val url = "${GITHUB_API_URL}repos/$owner/$repo/git/trees/$branch?recursive=1"
        return client.get(url).body()
    }

    suspend fun fetchRawFile(
        owner: String,
        repo: String,
        branch: String,
        path: String
    ): String {
        val url = buildRawFileUrl(owner, repo, branch, path)
        val response = client.get(url)
        if (!response.status.isSuccess()) {
            throw IOException("HTTP ${response.status.value} fetching raw file: $path")
        }
        return response.bodyAsText()
    }

    companion object {
        private const val GITHUB_API_URL = "https://api.github.com/"
        private const val GITHUB_CONTENT_URL = "https://raw.githubusercontent.com/"

        private const val DEFAULT_USER = "TheTerminatorOfProgramming"
        private const val DEFAULT_REPO = "Side-BReleases"

        internal fun buildRawFileUrl(
            owner: String,
            repo: String,
            branch: String,
            path: String
        ): String {
            val segments = buildList {
                add(owner)
                add(repo)
                add(branch)
                path.split('/').filterTo(this) { it.isNotEmpty() }
            }
            return URLBuilder(GITHUB_CONTENT_URL).apply {
                appendPathSegments(segments)
            }.buildString()
        }
    }
}