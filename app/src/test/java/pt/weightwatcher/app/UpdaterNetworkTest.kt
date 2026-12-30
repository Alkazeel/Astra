package pt.weightwatcher.app

import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import pt.weightwatcher.app.update.Updater
import java.net.ServerSocket
import kotlin.concurrent.thread

/** Simula a API de releases do GitHub e o download do APK (com redirecionamento) num servidor local. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UpdaterNetworkTest {
    private lateinit var server: ServerSocket
    private val routes = mutableMapOf<String, Triple<Int, String, String?>>()
    private val base get() = "http://127.0.0.1:${server.localPort}"

    @Before fun start() {
        server = ServerSocket(0)
        routes["/repos/eu/astra/releases/latest"] = Triple(200, """{"tag_name":"v9.0.0","body":"Novidades","draft":false,"prerelease":false,
            "assets":[{"name":"notas.txt","browser_download_url":"x"},{"name":"Astra.apk","size":5,"browser_download_url":"$base/dl"}]}""", null)
        routes["/repos/eu/velha/releases/latest"] = Triple(200, """{"tag_name":"v0.1","assets":[{"name":"Astra.apk","browser_download_url":"$base/dl"}]}""", null)
        routes["/eu/manifesto/updates/latest.json"] = Triple(200, """{"version":"9.1.0","notes":"Olá","apk":"Astra-9.1.0.apk","size":5}""", null)
        routes["/eu/manifesto/updates/Astra-9.1.0.apk"] = Triple(200, "APK91", null)
        routes["/eu/portal/updates/latest.json"] = Triple(200, "<html>Entrar na rede</html>", null)
        routes["/dl"] = Triple(302, "", "$base/real.apk")
        routes["/real.apk"] = Triple(200, "APK!!", null)
        thread(isDaemon = true) {
            while (!server.isClosed) {
                val sock = runCatching { server.accept() }.getOrNull() ?: break
                sock.use { c ->
                    val reader = c.getInputStream().bufferedReader()
                    val path = reader.readLine().orEmpty().split(" ").getOrElse(1) { "/" }
                    while (reader.readLine()?.isNotEmpty() == true) { }
                    val (code, body, loc) = routes[path] ?: Triple(404, """{"message":"Not Found"}""", null)
                    val bytes = body.toByteArray()
                    c.getOutputStream().apply {
                        write(("HTTP/1.1 $code X\r\nContent-Length: ${bytes.size}\r\n" + (loc?.let { "Location: $it\r\n" } ?: "") + "Connection: close\r\n\r\n").toByteArray())
                        write(bytes); flush()
                    }
                }
            }
        }
    }

    @After fun stop() = server.close()

    @Test fun findsNewerReleaseAndDownloads() = runBlocking {
        val r = Updater.check("eu/astra", base, base)
        assertTrue(r.toString(), r is Updater.Check.Available)
        val info = (r as Updater.Check.Available).info
        assertEquals("9.0.0", info.version)
        val f = Updater.download(RuntimeEnvironment.getApplication(), info) { }
        assertEquals("APK!!", f.readText())
    }

    @Test fun manifestOnUpdatesBranch() = runBlocking {
        val r = Updater.check("eu/manifesto", base, base) as Updater.Check.Available
        assertEquals("9.1.0", r.info.version)
        assertEquals("$base/eu/manifesto/updates/Astra-9.1.0.apk", r.info.apkUrl)
        assertEquals("APK91", Updater.download(RuntimeEnvironment.getApplication(), r.info) { }.readText())
    }

    @Test fun olderIsUpToDate() = runBlocking { assertEquals(Updater.Check.UpToDate, Updater.check("eu/velha", base, base)) }

    /** Wi-Fi com página de entrada: responde 200 com HTML. Antes fechava a app no arranque. */
    @Test fun captivePortalDoesNotCrash() = runBlocking {
        assertTrue(Updater.check("eu/portal", base, base) is Updater.Check.Failed)
    }

    @Test fun privateOrMissingRepo() = runBlocking {
        assertTrue(Updater.check("eu/nada", base, base) is Updater.Check.Failed)
        assertEquals(Updater.Check.NotConfigured, Updater.check("", base, base))
    }
}
