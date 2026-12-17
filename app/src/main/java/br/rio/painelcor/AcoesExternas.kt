package br.rio.painelcor

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat

object AcoesExternas {
    private const val PACOTE_COR = "bugarin.t.comando"
    private const val CANAL_ALERTAS = "alertas_bairro_cor"

    fun abrirAppCorRio(context: Context) {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(PACOTE_COR)
        val destino = launchIntent ?: Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://play.google.com/store/apps/details?id=bugarin.t.comando")
        )
        destino.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(destino)
    }

    fun abrirSolicitacaoImagensEmail(
        context: Context,
        bairro: String,
        viaOuReferencia: String,
        dataHora: String
    ) {
        val assunto = "Solicitação de reserva de imagens - $bairro"
        val corpo = """
            Solicito a reserva de imagens de câmera pública para ocorrência de trânsito/segurança:

            - Bairro: $bairro
            - Via / Ponto de referência: $viaOuReferencia
            - Data e faixa de horário aproximada: $dataHora
            - Número do Boletim de Ocorrência (BO): [preencher]
            - Órgão / Ofício requisitante: [preencher]
            - Nome e telefone para retorno: [preencher]

            Observação: confirme os prazos e requisitos vigentes diretamente com o órgão responsável.
        """.trimIndent()

        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:imagens.rio@prefeitura.rio")
            putExtra(Intent.EXTRA_SUBJECT, assunto)
            putExtra(Intent.EXTRA_TEXT, corpo)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Enviar pedido de reserva de imagens"))
    }

    fun ligarCentral1746(context: Context) {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:1746")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun dispararAlertaLocal(context: Context, bairro: String, resumo: String) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val canal = NotificationChannel(
                CANAL_ALERTAS,
                "Alertas por bairro",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            manager.createNotificationChannel(canal)
        }
        val notificacao = NotificationCompat.Builder(context, CANAL_ALERTAS)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Alerta COR - $bairro")
            .setContentText(resumo)
            .setAutoCancel(true)
            .build()
        manager.notify(bairro.hashCode(), notificacao)
    }
}
