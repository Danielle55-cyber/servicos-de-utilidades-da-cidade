package br.rio.painelcor

import android.annotation.SuppressLint
import android.webkit.WebView
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import org.json.JSONArray
import org.json.JSONObject

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun MapaLeafletView(
    centro: BairroCoord,
    ocorrencias: List<OcorrenciaCor>
) {
    val pontosJson = JSONArray().apply {
        ocorrencias.forEach { oc ->
            put(
                JSONObject()
                    .put("titulo", oc.titulo)
                    .put("via", oc.via)
                    .put("lat", oc.latitude)
                    .put("lon", oc.longitude)
            )
        }
    }.toString()

    val html = """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1.0">
          <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css" />
          <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
          <style>html, body, #map { height: 100%; margin: 0; padding: 0; }</style>
        </head>
        <body>
          <div id="map"></div>
          <script>
            const map = L.map('map').setView([${centro.lat}, ${centro.lon}], 13);
            L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
              attribution: '&copy; OpenStreetMap'
            }).addTo(map);
            const pontos = JSON.parse(${JSONObject.quote(pontosJson)});
            pontos.forEach(p => {
              const popup = document.createElement('div');
              const titulo = document.createElement('strong');
              titulo.textContent = p.titulo;
              popup.appendChild(titulo);
              popup.appendChild(document.createElement('br'));
              popup.appendChild(document.createTextNode(p.via));
              L.marker([p.lat, p.lon]).addTo(map).bindPopup(popup);
            });
          </script>
        </body>
        </html>
    """.trimIndent()

    AndroidView(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp),
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
            }
        },
        update = { webView ->
            webView.loadDataWithBaseURL("https://unpkg.com", html, "text/html", "UTF-8", null)
        }
    )
}
