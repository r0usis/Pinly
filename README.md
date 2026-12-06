# Pinly

Widgets personalizáveis para a tela inicial do Android, com visual rosa, calendário de desafios e clima. Feito em Kotlin, Jetpack Compose e Jetpack Glance. A interface é em português do Brasil.

Pinly não é um app de lembretes. A ideia é personalizar o celular com widgets bonitos e úteis.

## Widgets

| Widget | Tamanhos | O que faz |
|---|---|---|
| Contagem regressiva | P, M, G | Dias até uma data. Com data de início vira um **desafio**, com barra de progresso. |
| Nota | P, M, G | Título, corpo e divisor. Pode ter data e aparecer no calendário. |
| Checklist | M, G | Itens com caixinha real, marcados direto no widget. |
| Metas do dia | M, G | Metas com alvo diário, como "Escovar os dentes" 3x. Toque soma 1 e zera à meia-noite. |
| Água | P | Contador de copos com meta. |
| Pomodoro | P, M | Foco e pausa com anel de progresso. |
| Citação do dia | M | Frase do dia ou texto seu. |
| Calendário | P, M, G | Mês, faixa do desafio, pontos por tipo, feriados nacionais e "Próximos". |
| Clima | P, M | Temperatura, máx/mín, chuva e próximos dias (Open-Meteo). |
| Humor | P, M | Registro diário com três rostos. |
| Foto / álbum | P, G | Fotos que trocam no intervalo escolhido. |

Os widgets se adaptam ao tamanho real que você dá a eles na tela inicial.

## Também tem

- Calendário em tela cheia, com navegação por mês, dias selecionáveis e botão "Hoje".
- Aniversários, cadastrados em Ajustes.
- Feriados nacionais, fixos e móveis (a Páscoa é calculada).
- Tema claro e escuro, fonte Plus Jakarta Sans.
- Backup e restauração em JSON.

## Tecnologias

Kotlin 2.1, Jetpack Compose (Material 3), Jetpack Glance 1.1, DataStore, kotlinx-serialization, WorkManager e AlarmManager. SDK mínimo 26 (Android 8), alvo 35.

## Instalar (Android 8 ou superior)

1. Baixe o `Pinly-v1.1.apk` na página de [Releases](https://github.com/r0usis/Pinly/releases).
2. Abra o arquivo no celular. Se o Android pedir, permita "instalar apps desconhecidos" para o navegador ou gerenciador de arquivos que você usou.
3. Abra o Pinly, crie um widget e use "Adicionar à tela inicial". Se o seu launcher não oferecer isso, segure um espaço vazio da tela inicial, escolha Widgets e procure por Pinly.

As atualizações futuras instalam por cima, sem perder seus widgets, porque todos os APKs das releases são assinados com a mesma chave.

## Como compilar

Precisa de JDK 17 ou superior e do Android SDK.

```bash
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Privacidade

O app guarda tudo no próprio aparelho. O widget de clima envia apenas o nome da cidade ou a localização aproximada (se você escolher "Usar minha localização") à API gratuita [Open-Meteo](https://open-meteo.com). Não há conta nem anúncios.

## Para estudar

O [GUIA-DO-APP.md](GUIA-DO-APP.md) explica o desenvolvimento Android e mostra o que há dentro do projeto, arquivo por arquivo.

## Publicar uma versão

Para gerar o APK assinado de release, crie uma chave uma única vez e guarde-a fora do repositório:

```bash
keytool -genkeypair -keystore ~/.pinly/pinly-release.keystore -alias pinly -keyalg RSA -keysize 2048 -validity 10000
```

Depois crie `~/.pinly/keystore.properties` com `storeFile`, `storePassword`, `keyAlias` e `keyPassword`, e rode `./gradlew assembleRelease`. O APK sai em `app/build/outputs/apk/release/`.
