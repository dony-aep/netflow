package com.donyaep.netflow.core.update

import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.time.Instant

class GitHubUpdateServiceTest {
    private val server = MockWebServer()

    @Before
    fun setUp() = server.start()

    @After
    fun tearDown() = server.close()

    private fun check(response: MockResponse): UpdateResult = runBlocking {
        server.enqueue(response)
        GitHubUpdateService.checkForUpdates("2.2.0", server.url("/latest").toString())
    }

    @Test
    fun `una version mayor avisa de que hay actualizacion`() {
        val result = check(MockResponse(body = """{"tag_name":"v2.3.0"}"""))

        assertEquals(UpdateCheckStatus.UpdateAvailable, result.status)
        assertEquals("2.3.0", result.releaseInfo?.version)
    }

    @Test
    fun `el limite de consultas dice cuando se renueva`() {
        val result = check(
            MockResponse.Builder()
                .code(403)
                .addHeader("X-RateLimit-Remaining", "0")
                .addHeader("X-RateLimit-Reset", "1798599562")
                .build(),
        )

        assertEquals(UpdateCheckStatus.Error, result.status)
        assertEquals(UpdateError.RateLimited(Instant.ofEpochSecond(1_798_599_562)), result.error)
    }

    @Test
    fun `un 403 con consultas disponibles es un fallo de GitHub`() {
        val result = check(MockResponse.Builder().code(403).addHeader("X-RateLimit-Remaining", "12").build())

        assertEquals(UpdateError.ServerFailure, result.error)
    }

    @Test
    fun `un error del servidor es un fallo de GitHub`() {
        assertEquals(UpdateError.ServerFailure, check(MockResponse(code = 500)).error)
    }

    @Test
    fun `sin conexion lo indica`() = runBlocking {
        val url = server.url("/latest").toString()
        server.close()

        assertEquals(UpdateError.Offline, GitHubUpdateService.checkForUpdates("2.2.0", url).error)
    }
}
