# Painel COR Bairro

Aplicativo Android simples para consultar ocorrências, visualizar pontos no mapa e abrir ações relacionadas ao COR.Rio e à Central 1746.

## GitHub Pages

O workflow `Atualizar Ocorrencias DATA.RIO` publica `ocorrencias.json` na branch `gh-pages` a cada 30 minutos. Em **Settings → Pages**, selecione **Deploy from a branch**, branch `gh-pages` e pasta `/(root)`.

O app consulta:

`https://danielle55-cyber.github.io/servicos-de-utilidades-da-cidade/ocorrencias.json`

O workflow de coleta está configurado com `https://dados.rio`; confirme que esse endereço retorna JSON de ocorrências no formato esperado ou substitua-o pelo endpoint oficial antes de depender da atualização automática.

## APK

O workflow `Build APK Painel COR` gera o APK debug em cada push para `main` e o publica como artefato da execução. Para assinar também um APK release, configure os secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` e `KEY_PASSWORD`.
