package br.rio.painelcor

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class OcorrenciaCor(
    val id: String,
    val titulo: String,
    val bairro: String,
    val via: String,
    val status: String,
    val dataHora: String,
    val latitude: Double,
    val longitude: Double
)

data class BairroCoord(
    val nome: String,
    val lat: Double,
    val lon: Double
)

object BairrosRio {
    val lista = listOf(
        BairroCoord("Bangu", -22.8759, -43.4658),
        BairroCoord("Campo Grande", -22.9035, -43.5591),
        BairroCoord("Realengo", -22.8774, -43.4317),
        BairroCoord("Centro", -22.9068, -43.1729),
        BairroCoord("Barra da Tijuca", -23.0004, -43.3659),
        BairroCoord("Tijuca", -22.9249, -43.2325),
        BairroCoord("Copacabana", -22.9711, -43.1825)
    )

    fun buscar(nome: String): BairroCoord =
        lista.firstOrNull { it.nome.equals(nome, ignoreCase = true) } ?: lista.first()
}

class PreferenciasPainel(context: Context) {
    private val prefs = context.getSharedPreferences("painel_cor_prefs", Context.MODE_PRIVATE)

    fun listarFavoritos(): Set<String> =
        prefs.getStringSet("favoritos", setOf("Bangu", "Centro"))?.toSet() ?: setOf("Bangu")

    fun alternarFavorito(bairro: String): Set<String> {
        val atual = listarFavoritos().toMutableSet()
        if (!atual.add(bairro)) atual.remove(bairro)
        prefs.edit().putStringSet("favoritos", atual).apply()
        return atual
    }

    fun alertaAtivo(bairro: String): Boolean =
        prefs.getBoolean("alerta_$bairro", bairro == "Bangu")

    fun definirAlerta(bairro: String, ativo: Boolean) {
        prefs.edit().putBoolean("alerta_$bairro", ativo).apply()
    }
}

object DataRioRepositorio {
    private const val URL_GITHUB_PAGES =
        "https://danielle55-cyber.github.io/servicos-de-utilidades-da-cidade/ocorrencias.json"

    suspend fun carregarOcorrencias(
        bairro: String,
        endpointCustomizado: String = URL_GITHUB_PAGES
    ): Result<List<OcorrenciaCor>> = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(endpointCustomizado).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/json")
            }

            try {
                val codigo = conn.responseCode
                check(codigo in 200..299) { "Resposta HTTP $codigo em $endpointCustomizado" }
                val corpo = conn.inputStream.bufferedReader().use { it.readText() }
                parseJson(corpo, bairro).filter {
                    it.bairro.contains(bairro, ignoreCase = true) ||
                        it.via.contains(bairro, ignoreCase = true)
                }
            } finally {
                conn.disconnect()
            }
        }
    }

    private fun parseJson(corpo: String, bairroPadrao: String): List<OcorrenciaCor> {
        val array = when {
            corpo.trim().startsWith("[") -> JSONArray(corpo)
            else -> {
                val obj = JSONObject(corpo)
                obj.optJSONArray("data")
                    ?: obj.optJSONArray("items")
                    ?: obj.optJSONArray("ocorrencias")
                    ?: JSONArray()
            }
        }
        val coordPadrao = BairrosRio.buscar(bairroPadrao)
        return buildList {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val id = item.optString("id_evento")
                    .ifBlank { item.optString("id") }
                    .ifBlank { "COR-$i" }
                add(
                    OcorrenciaCor(
                        id = id,
                        titulo = item.optString("tipo")
                            .ifBlank { item.optString("titulo", "Ocorrência viária") },
                        bairro = item.optString("bairro", bairroPadrao),
                        via = item.optString("descricao")
                            .ifBlank { item.optString("logradouro", "Via não informada") },
                        status = item.optString("status", "ABERTA"),
                        dataHora = item.optString("data_inicio", ""),
                        latitude = item.optDouble("latitude", coordPadrao.lat),
                        longitude = item.optDouble("longitude", coordPadrao.lon)
                    )
                )
            }
        }
    }
}
