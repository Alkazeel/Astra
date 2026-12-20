package pt.weightwatcher.app

import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import pt.weightwatcher.app.nutrition.OpenFoodFacts
import pt.weightwatcher.app.nutrition.OpenFoodFacts.BarcodeResult
import java.net.ServerSocket
import kotlin.concurrent.thread

/** Simula as respostas reais da Open Food Facts com um servidor local. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OpenFoodFactsNetworkTest {
    private lateinit var server: ServerSocket
    private val oldBase = OpenFoodFacts.base
    private val routes = mutableMapOf<String, Pair<Int, String>>()

    @Before fun start() {
        routes["/api/v2/product/5601234567890.json"] = 200 to
            """{"status":1,"product":{"code":"5601234567890","product_name":"Iogurte grego","brands":"Marca","nutriments":{"energy-kcal_100g":118}}}"""
        // é assim que a API responde a um código que não conhece: HTTP 404 com JSON
        routes["/api/v2/product/0000000000000.json"] = 404 to """{"status":0,"status_verbose":"product not found"}"""
        routes["/api/v2/product/1111111111111.json"] = 200 to """{"status":1,"product":{"product_name":"Água","nutriments":{}}}"""
        routes["/api/v2/product/2222222222222.json"] = 503 to "Service Unavailable"
        server = ServerSocket(0)
        thread(isDaemon = true) {
            while (!server.isClosed) {
                val sock = runCatching { server.accept() }.getOrNull() ?: break
                sock.use { c ->
                    val reader = c.getInputStream().bufferedReader()
                    val path = reader.readLine().orEmpty().split(" ").getOrElse(1) { "/" }.substringBefore("?")
                    while (reader.readLine()?.isNotEmpty() == true) { /* cabeçalhos */ }
                    val (code, body) = routes[path] ?: (404 to "{}")
                    val bytes = body.toByteArray()
                    val out = c.getOutputStream()
                    out.write("HTTP/1.1 $code X\r\nContent-Type: application/json\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n".toByteArray())
                    out.write(bytes); out.flush()
                }
            }
        }
        OpenFoodFacts.base = "http://127.0.0.1:${server.localPort}"
    }

    @After fun stop() { server.close(); OpenFoodFacts.base = oldBase }

    @Test fun found() = runBlocking {
        val r = OpenFoodFacts.byBarcode("5601234567890")
        assertTrue(r is BarcodeResult.Found)
        assertEquals(118.0, (r as BarcodeResult.Found).item.kcal100, 0.01)
    }

    @Test fun notFoundIsNotOffline() = runBlocking {
        assertEquals(BarcodeResult.NotFound, OpenFoodFacts.byBarcode("0000000000000"))
    }

    @Test fun withoutCaloriesKeepsName() = runBlocking {
        assertEquals(BarcodeResult.NoNutrition("Água"), OpenFoodFacts.byBarcode("1111111111111"))
    }

    @Test fun serverErrorIsReportedAsServer() = runBlocking {
        val e = runCatching { OpenFoodFacts.byBarcode("2222222222222") }.exceptionOrNull()
        assertTrue(e is OpenFoodFacts.ServerException)
        assertEquals(503, (e as OpenFoodFacts.ServerException).code)
    }

    @Test fun noServerIsOffline() = runBlocking {
        OpenFoodFacts.base = "http://host-que-nao-existe.invalid"
        val e = runCatching { OpenFoodFacts.byBarcode("5601234567890") }.exceptionOrNull()
        assertTrue("$e", e is OpenFoodFacts.OfflineException)
    }
}
