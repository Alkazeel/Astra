package pt.weightwatcher.app.nutrition

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.net.URL
import java.net.URLEncoder

/**
 * Pesquisa de produtos embalados na Open Food Facts (base de dados aberta, sem conta nem chave).
 * Só é chamada quando o utilizador carrega em "Procurar online" ou lê um código de barras.
 */
object OpenFoodFacts {
    /** Pode ser trocado nos testes por um servidor local. */
    @Volatile internal var base = "https://world.openfoodfacts.org"
    private const val FIELDS = "code,product_name,product_name_pt,generic_name_pt,brands,nutriments,serving_quantity,product_quantity,product_quantity_unit,quantity"
    private val AGENT = "Astra/${pt.weightwatcher.app.BuildConfig.VERSION_NAME} (Android; app pessoal de registo de calorias)"

    /** Erros de rede separados, para a mensagem ao utilizador dizer o que se passou de facto. */
    sealed class LookupException(msg: String, cause: Throwable? = null) : Exception(msg, cause)
    class OfflineException(cause: Throwable) : LookupException("Sem ligação à internet", cause)
    class TimeoutException(cause: Throwable) : LookupException("O servidor demorou demasiado", cause)
    class ServerException(val code: Int) : LookupException("Servidor respondeu $code")

    sealed interface BarcodeResult {
        data class Found(val item: NutritionItem) : BarcodeResult
        /** Existe na base de dados mas sem calorias: dá pelo menos o nome. */
        data class NoNutrition(val name: String) : BarcodeResult
        data object NotFound : BarcodeResult
    }

    suspend fun search(query: String): List<NutritionItem> = withContext(Dispatchers.IO) {
        val q = URLEncoder.encode(query.trim(), "UTF-8")
        val common = "search_terms=$q&search_simple=1&action=process&json=1&page_size=20&sort_by=unique_scans_n&fields=$FIELDS"
        // primeiro produtos vendidos em Portugal; se não houver, pesquisa em todo o mundo
        val pt = parseSearch(get("$base/cgi/search.pl?$common&tagtype_0=countries&tag_contains_0=contains&tag_0=portugal").body)
        if (pt.size >= 3) pt else (pt + parseSearch(get("$base/cgi/search.pl?$common").body)).distinctBy { it.barcode ?: it.displayName }
    }

    suspend fun byBarcode(code: String): BarcodeResult = withContext(Dispatchers.IO) {
        val clean = code.filter { it.isDigit() }
        // A API responde 404 quando o produto não existe: isso não é falta de internet.
        val r = get("$base/api/v2/product/$clean.json?fields=$FIELDS", okCodes = setOf(404))
        val o = runCatching { JSONObject(r.body) }.getOrNull()
        val product = o?.takeIf { it.optInt("status", 0) == 1 }?.optJSONObject("product")
        when {
            product == null -> BarcodeResult.NotFound
            else -> parseProduct(product)?.let { BarcodeResult.Found(it) }
                ?: productName(product)?.let { BarcodeResult.NoNutrition(it) }
                ?: BarcodeResult.NotFound
        }
    }

    private class Response(val code: Int, val body: String)

    private fun get(url: String, okCodes: Set<Int> = emptySet()): Response {
        val c = try {
            (URL(url).openConnection() as HttpURLConnection).apply {
                setRequestProperty("User-Agent", AGENT)
                setRequestProperty("Accept", "application/json")
                connectTimeout = 10_000
                readTimeout = 20_000
            }
        } catch (e: IOException) { throw OfflineException(e) }
        try {
            val code = try { c.responseCode } catch (e: SocketTimeoutException) { throw TimeoutException(e) }
            // com HttpURLConnection, inputStream lança FileNotFoundException (uma IOException) em respostas 4xx/5xx;
            // antes isso era tratado como "sem internet"
            val stream = if (code in 200..299) c.inputStream else c.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299 && code !in okCodes) throw ServerException(code)
            return Response(code, body)
        } catch (e: LookupException) { throw e
        } catch (e: SocketTimeoutException) { throw TimeoutException(e)
        } catch (e: UnknownHostException) { throw OfflineException(e)
        } catch (e: ConnectException) { throw OfflineException(e)
        } catch (e: NoRouteToHostException) { throw OfflineException(e)
        } catch (e: IOException) { throw ServerException(-1).apply { initCause(e) }
        } finally { c.disconnect() }
    }

    private fun productName(p: JSONObject) =
        listOf("product_name_pt", "product_name", "generic_name_pt").map { p.optString(it).trim() }.firstOrNull { it.isNotEmpty() }

    fun parseSearch(json: String): List<NutritionItem> {
        val arr = JSONObject(json).optJSONArray("products") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.let(::parseProduct) }
    }

    /** Converte um produto da Open Food Facts; ignora os que não têm calorias. */
    fun parseProduct(p: JSONObject): NutritionItem? {
        val name = productName(p) ?: return null
        val n = p.optJSONObject("nutriments") ?: return null
        fun num(key: String): Double? = if (n.has(key)) n.optDouble(key).takeIf { !it.isNaN() } else null
        val kcal = num("energy-kcal_100g") ?: num("energy_100g")?.div(4.184) ?: return null
        val liquid = p.optString("product_quantity_unit").lowercase() == "ml" ||
            p.optString("quantity").lowercase().let { it.endsWith("ml") || it.endsWith(" l") || it.endsWith("cl") }
        val portions = buildList {
            p.optDouble("serving_quantity").takeIf { !it.isNaN() && it > 0 }?.let { add(Portion("1 porção", it)) }
            p.optDouble("product_quantity").takeIf { !it.isNaN() && it > 0 && it <= 3000 }?.let { add(Portion("1 embalagem", it)) }
        }
        return NutritionItem(
            name = name, kcal100 = kcal,
            protein100 = num("proteins_100g"), carbs100 = num("carbohydrates_100g"), fat100 = num("fat_100g"),
            liquid = liquid, portions = portions, source = "Open Food Facts",
            brand = p.optString("brands").split(",").firstOrNull()?.trim()?.takeIf { it.isNotEmpty() },
            barcode = p.optString("code").takeIf { it.isNotEmpty() },
        )
    }
}
