package br.rio.painelcor

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                PainelCorScreen()
            }
        }
    }
}

@Composable
fun PainelCorScreen() {
    val context = LocalContext.current
    val prefs = remember { PreferenciasPainel(context) }

    var favoritos by remember { mutableStateOf(prefs.listarFavoritos()) }
    var bairroAtual by remember { mutableStateOf("Bangu") }
    var alertaBairro by remember { mutableStateOf(prefs.alertaAtivo("Bangu")) }
    var mostrarMapa by remember { mutableStateOf(true) }
    var janelaEventosAberta by remember { mutableStateOf(false) }
    var eventoEmFoco by remember { mutableStateOf<OcorrenciaCor?>(null) }
    var ocorrencias by remember { mutableStateOf<List<OcorrenciaCor>>(emptyList()) }
    var avisoApi by remember { mutableStateOf<String?>(null) }
    var recarregarTick by remember { mutableStateOf(0) }

    val notificacaoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedida ->
        if (concedida) {
            alertaBairro = true
            prefs.definirAlerta(bairroAtual, true)
        }
    }

    LaunchedEffect(bairroAtual, recarregarTick) {
        alertaBairro = prefs.alertaAtivo(bairroAtual)
        DataRioRepositorio.carregarOcorrencias(bairroAtual)
            .onSuccess { lista ->
                ocorrencias = lista
                avisoApi = if (lista.isEmpty()) {
                    "Sem ocorrências retornadas agora para $bairroAtual."
                } else {
                    null
                }
                if (alertaBairro && lista.isNotEmpty()) {
                    AcoesExternas.dispararAlertaLocal(
                        context,
                        bairroAtual,
                        "${lista.size} ocorrência(s) listada(s). Ex.: ${lista.first().titulo}"
                    )
                }
            }
            .onFailure { erro ->
                ocorrencias = emptyList()
                avisoApi = "Não foi possível consultar os dados agora (${erro.message})."
            }
    }

    val coord = BairrosRio.buscar(bairroAtual)
    val ehFavorito = bairroAtual in favoritos

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp)
    ) {
        Text("Painel COR - $bairroAtual", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(BairrosRio.lista) { bairro ->
                val marcador = if (bairro.nome in favoritos) "★ ${bairro.nome}" else bairro.nome
                FilterChip(
                    selected = bairro.nome == bairroAtual,
                    onClick = { bairroAtual = bairro.nome },
                    label = { Text(marcador) }
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                modifier = Modifier.weight(1f),
                onClick = { mostrarMapa = !mostrarMapa }
            ) {
                Text(if (mostrarMapa) "Ocultar mapa" else "Mostrar mapa")
            }
            Button(
                modifier = Modifier.weight(1f),
                onClick = {
                    eventoEmFoco = null
                    janelaEventosAberta = true
                }
            ) {
                Text("Eventos (${ocorrencias.size})")
            }
        }

        Spacer(Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                modifier = Modifier.weight(1f),
                onClick = { favoritos = prefs.alternarFavorito(bairroAtual) }
            ) {
                Text(if (ehFavorito) "Favorito ★" else "Favoritar ☆")
            }
            OutlinedButton(
                modifier = Modifier.weight(1f),
                onClick = {
                    if (alertaBairro) {
                        alertaBairro = false
                        prefs.definirAlerta(bairroAtual, false)
                    } else if (
                        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                        ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) == PackageManager.PERMISSION_GRANTED
                    ) {
                        alertaBairro = true
                        prefs.definirAlerta(bairroAtual, true)
                    } else {
                        notificacaoLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            ) {
                Text(if (alertaBairro) "Alerta: ON" else "Alerta: OFF")
            }
            OutlinedButton(
                modifier = Modifier.weight(1f),
                onClick = { recarregarTick++ }
            ) {
                Text("Atualizar")
            }
        }

        Spacer(Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                modifier = Modifier.weight(1f),
                onClick = { AcoesExternas.abrirAppCorRio(context) }
            ) {
                Text("COR.Rio")
            }
            OutlinedButton(
                modifier = Modifier.weight(1f),
                onClick = {
                    val referencia = ocorrencias.firstOrNull()?.via ?: "Informar via em $bairroAtual"
                    val dataHora = ocorrencias.firstOrNull()?.dataHora ?: "Informar data e hora"
                    AcoesExternas.abrirSolicitacaoImagensEmail(
                        context,
                        bairroAtual,
                        referencia,
                        dataHora
                    )
                }
            ) {
                Text("Reservar")
            }
            OutlinedButton(
                modifier = Modifier.weight(1f),
                onClick = { AcoesExternas.ligarCentral1746(context) }
            ) {
                Text("1746")
            }
        }

        if (mostrarMapa) {
            Spacer(Modifier.height(8.dp))
            MapaLeafletView(centro = coord, ocorrencias = ocorrencias)
        }

        Text(
            text = "Consulte o órgão responsável para confirmar prazos de retenção e requisitos para reserva de imagens.",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(vertical = 6.dp)
        )

        avisoApi?.let {
            Text(it, style = MaterialTheme.typography.bodySmall)
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ocorrencias, key = { it.id }) { ocorrencia ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            "${ocorrencia.titulo} (${ocorrencia.status})",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(ocorrencia.via, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = {
                                eventoEmFoco = ocorrencia
                                janelaEventosAberta = true
                            }
                        ) {
                            Text("Abrir na janela")
                        }
                    }
                }
            }
        }
    }

    if (janelaEventosAberta) {
        JanelaEventosDialog(
            bairro = bairroAtual,
            ocorrencias = ocorrencias,
            selecionado = eventoEmFoco,
            onSelecionar = { eventoEmFoco = it },
            onVoltarLista = { eventoEmFoco = null },
            onFechar = { janelaEventosAberta = false },
            onAbrirCorRio = { AcoesExternas.abrirAppCorRio(context) },
            onReservarImagem = { ocorrencia ->
                AcoesExternas.abrirSolicitacaoImagensEmail(
                    context,
                    ocorrencia.bairro,
                    ocorrencia.via,
                    ocorrencia.dataHora.ifBlank { "Informar data e hora" }
                )
            },
            onLigar1746 = { AcoesExternas.ligarCentral1746(context) }
        )
    }
}

@Composable
private fun JanelaEventosDialog(
    bairro: String,
    ocorrencias: List<OcorrenciaCor>,
    selecionado: OcorrenciaCor?,
    onSelecionar: (OcorrenciaCor) -> Unit,
    onVoltarLista: () -> Unit,
    onFechar: () -> Unit,
    onAbrirCorRio: () -> Unit,
    onReservarImagem: (OcorrenciaCor) -> Unit,
    onLigar1746: () -> Unit
) {
    Dialog(onDismissRequest = onFechar) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 280.dp, max = 560.dp),
            shape = MaterialTheme.shapes.large,
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (selecionado == null) "Eventos em $bairro" else selecionado.titulo,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onFechar) {
                        Text("Fechar")
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (selecionado != null) {
                    Text("Protocolo/ID: ${selecionado.id}", style = MaterialTheme.typography.bodySmall)
                    Text("Bairro: ${selecionado.bairro}", style = MaterialTheme.typography.bodyMedium)
                    Text("Status: ${selecionado.status}", style = MaterialTheme.typography.bodyMedium)
                    Text("Via: ${selecionado.via}", style = MaterialTheme.typography.bodyMedium)
                    if (selecionado.dataHora.isNotBlank()) {
                        Text("Data/Hora: ${selecionado.dataHora}", style = MaterialTheme.typography.bodySmall)
                    }
                    Text(
                        "Coordenadas: ${selecionado.latitude}, ${selecionado.longitude}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(modifier = Modifier.weight(1f), onClick = onAbrirCorRio) {
                            Text("Ver no COR.Rio")
                        }
                        OutlinedButton(
                            modifier = Modifier.weight(1f),
                            onClick = { onReservarImagem(selecionado) }
                        ) {
                            Text("Reservar")
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(modifier = Modifier.weight(1f), onClick = onLigar1746) {
                            Text("Ligar 1746")
                        }
                        OutlinedButton(modifier = Modifier.weight(1f), onClick = onVoltarLista) {
                            Text("Ver lista")
                        }
                    }
                } else if (ocorrencias.isEmpty()) {
                    Text(
                        "Nenhuma ocorrência carregada para $bairro no momento.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ocorrencias, key = { it.id }) { ocorrencia ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        "${ocorrencia.titulo} (${ocorrencia.status})",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(ocorrencia.via, style = MaterialTheme.typography.bodySmall)
                                    TextButton(onClick = { onSelecionar(ocorrencia) }) {
                                        Text("Ver detalhes")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
