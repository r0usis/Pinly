# Guia completo: desenvolvimento mobile (Android) e o app Pinly

> Feito para você estudar com calma. Está em duas partes:
> **Parte A** ensina como o mundo mobile/Android funciona. **Parte B** mostra o que existe dentro do *nosso* app, arquivo por arquivo.
> Sempre que aparecer `caminho/Arquivo.kt`, ele fica em `app/src/main/java/com/example/widgetsapp/`, salvo quando indicado.

---

## Sumário

**Parte A: Mobile na prática**
1. O que é um app Android
2. Ferramentas: Kotlin, Gradle, SDK, ADB
3. Anatomia de um projeto Android
4. Como a tela é desenhada: Jetpack Compose
5. Widgets de tela inicial (o coração do nosso app)
6. Guardar dados: DataStore e serialização
7. Rodar coisas em segundo plano: WorkManager e AlarmManager
8. Permissões, internet e privacidade
9. Debug × Release, APK × AAB, Play Store

**Parte B: O app Pinly por dentro**
10. O que o app faz
11. Mapa de pastas e arquivos
12. Modelo de dados (`Model.kt`)
13. Design tokens e tema (`Tokens.kt`, `Theme.kt`)
14. Como um widget nasce, é desenhado e é atualizado
15. Responsividade: o widget se adapta ao tamanho real
16. Cada tipo de widget
17. Calendário (widgets + tela cheia)
18. Clima (Open-Meteo)
19. Telas do app (galeria, editor, ajustes, calendário)
20. Segundo plano no app (relógio dos widgets)
21. Como compilar e instalar no celular
22. Problemas que enfrentamos e o que aprendemos
23. Caminho para publicar na Play Store
24. Glossário
25. Plano de estudos e exercícios

---

# PARTE A: Mobile na prática

## 1. O que é um app Android

Um app Android é um **pacote (APK/AAB)** com código compilado, imagens, textos e um arquivo de configuração chamado **AndroidManifest.xml**. O sistema operacional instala esse pacote em uma área isolada (a *sandbox*): um app não enxerga os dados de outro, a não ser que o usuário dê permissão.

Ideias centrais:

- **Componentes**: o Android não "roda um programa do começo ao fim". Ele chama *componentes* do seu app quando precisa. Os quatro tipos:
  - **Activity**: uma tela. Nosso app tem basicamente uma, a `QuadroActivity`, que troca de "telas" internas.
  - **Service**: trabalho sem tela (tocar música, sincronizar). Hoje se prefere WorkManager (seção 7).
  - **BroadcastReceiver**: recebe avisos do sistema ("o celular reiniciou", "chegou a hora do alarme", "o widget precisa se atualizar"). **Cada widget é um receiver.**
  - **ContentProvider**: compartilha dados entre apps (usamos um discreto, para fotos/arquivos).
- **Ciclo de vida**: o sistema pode fechar seu app a qualquer momento para liberar memória. Por isso nunca se guarda dado importante só "em variáveis": salva-se em disco (seção 6).
- **dp e sp**: tamanhos no Android são em *dp* (density-independent pixels; 1 dp ≈ mesmo tamanho físico em qualquer tela) e fontes em *sp* (dp + preferência de tamanho de fonte do usuário). Por isso sua tela de 900 px de largura tem ~411 dp.
- **Versões**: `minSdk 26` (Android 8.0, o mínimo que aceitamos), `targetSdk/compileSdk 35` (Android 15, contra o qual compilamos e testamos).

## 2. Ferramentas

| Ferramenta | Para que serve | No nosso projeto |
|---|---|---|
| **Kotlin** | Linguagem oficial do Android (moderna, concisa, segura contra `null`) | 2.1.21 |
| **JDK** | Java Development Kit, necessário para o Gradle e o compilador | `~/android-build-tools/jdk` |
| **Android SDK** | Bibliotecas do Android, `adb`, ferramentas de build | `~/android-build-tools/sdk` |
| **Gradle** | Sistema de build: baixa dependências, compila, empacota o APK | Gradle 8.10.2 + plugin Android (AGP) 8.7.3 |
| **ADB** (Android Debug Bridge) | Fala com o celular: instalar, abrir app, ver logs | `adb install -r app-debug.apk` |
| **Android Studio** | IDE oficial (nós trabalhamos pelo terminal/VS Code) | opcional |

Arquivos de build importantes:
- `build.gradle.kts` (raiz e `app/`): plugins, `minSdk`, dependências (`implementation("...")`).
- `gradle/libs.versions.toml` (se existir): catálogo de versões.
- `settings.gradle.kts`: quais módulos existem (`:app`).

**Gradle em uma frase:** você descreve *o que* quer (dependências, versão) e ele resolve *como* (baixar, compilar, juntar). O comando `./gradlew assembleDebug` gera `app/build/outputs/apk/debug/app-debug.apk`. A flag `--offline` usa só o que já está em cache (evita travar sem internet).

## 3. Anatomia de um projeto Android

```
widgets_app/
├── build.gradle.kts / settings.gradle.kts / gradlew   ← build
└── app/
    ├── build.gradle.kts                               ← config do módulo app
    └── src/main/
        ├── AndroidManifest.xml                        ← "RG" do app
        ├── java/com/example/widgetsapp/               ← código Kotlin
        ├── res/                                        ← recursos (layouts XML, imagens, textos, fontes)
        │   ├── drawable/    ícones vetoriais (ic_w_*.xml)
        │   ├── font/        fonte Plus Jakarta Sans
        │   ├── values/      strings.xml (textos), cores, temas
        │   └── xml/         configuração de cada widget (quadro_*_info.xml)
        └── assets/fonts/   a mesma fonte, lida "crua" (para desenhar em bitmaps)
```

**AndroidManifest.xml** declara: nome do app, ícone, permissões, a Activity principal e **todos os receivers de widget**. Se algo não está no manifest, o Android "não sabe que existe".

**res/**: o Android escolhe recursos automaticamente (por idioma, densidade, modo escuro). `R.drawable.ic_w_sun` é o "apelido" gerado para `res/drawable/ic_w_sun.xml`.

## 4. Como a tela é desenhada: Jetpack Compose

Antigamente: layouts em XML + código para mexer neles. Hoje: **Compose**, onde a tela é uma *função Kotlin*:

```kotlin
@Composable
fun Saudacao(nome: String) {
    Text("Oi, $nome!")
}
```

Conceitos que você vai ver no app:

- **@Composable**: função que descreve UI. Chamar de novo = redesenhar.
- **Estado** (`remember { mutableStateOf(...) }`): quando o valor muda, o Compose redesenha só o que depende dele.
- **Modifier**: encadeia aparência/comportamento: `Modifier.size(44.dp).clip(CircleShape).clickable { ... }`.
- **Layouts**: `Column` (vertical), `Row` (horizontal), `Box` (empilhado), `LazyColumn/LazyVerticalGrid` (listas rolantes eficientes).
- **Material3**: componentes e tema prontos (usamos o tema, mas com cores/tipografia nossas).
- **Tema**: cores e fontes definidas uma vez e usadas em tudo (seção 13).
- **Hoisting de estado**: telas recebem dados e *callbacks* (`onClick`) por parâmetro, em vez de mexer em tudo por dentro. Fica fácil testar e reutilizar.

## 5. Widgets de tela inicial

Esta é a parte **diferente** do desenvolvimento mobile comum, e a mais importante para entender o nosso app.

**Como funciona de verdade:** um widget **não roda dentro da tela inicial**. Quem desenha a tela inicial é o *launcher* (outro app). O seu app só entrega ao launcher uma descrição da interface pronta, chamada **RemoteViews**. O launcher "infla" e mostra. Consequências:

1. Você só pode usar um **conjunto limitado de componentes** (texto, imagem, caixas, listas simples, botões).
2. Não existe `Canvas`, animação livre, fonte customizada nem arco/traço livre. Tudo isso a gente contorna **desenhando uma imagem (bitmap)** e mostrando como `Image`.
3. Interação = **ações** (`actionRunCallback`, `actionStartActivity`) que disparam código do app; depois o app manda o widget se redesenhar.
4. O launcher decide o tamanho. O usuário pode redimensionar. O widget precisa se virar com qualquer tamanho (seção 15).

**Jetpack Glance** é uma biblioteca que deixa você escrever widget **parecido com Compose** (`Column`, `Row`, `Text`…) e converte em RemoteViews. Usamos `androidx.glance:glance-appwidget:1.1.1`.

Peças de um widget:

| Peça | Função | Onde no app |
|---|---|---|
| `GlanceAppWidget` | Define *o que desenhar* | `widget/QuadroWidget.kt` |
| `GlanceAppWidgetReceiver` | Recebe os avisos do sistema (criar, atualizar, remover) | `widget/Receivers.kt` |
| `res/xml/*_info.xml` | Tamanho mínimo/padrão, descrição | `res/xml/quadro_*_info.xml` |
| Manifest `<receiver>` | Registra o receiver | `AndroidManifest.xml` |
| `ActionCallback` | Código executado ao tocar | `widget/Actions.kt` |

Limites do Glance que nos mordem (e já tratamos):
- No máximo **10 filhos** por `Row`/`Column`: aninhamos grupos.
- Sem fonte customizada em texto: o widget usa a fonte do sistema (a Plus Jakarta Sans só aparece no app e nas imagens desenhadas por nós).
- Tamanho em modo `SizeMode.Exact`: recebemos o tamanho real em dp via `LocalSize`.

## 6. Guardar dados

- **DataStore Preferences**: substituto moderno do SharedPreferences; guarda pares chave/valor em disco, de forma assíncrona e segura. Usamos para guardar **todos os widgets e as configurações**.
- **kotlinx-serialization**: converte objetos Kotlin ⇄ JSON. Nossos conteúdos (`Content`) são classes `@Serializable` com discriminador `"kind"` (polimórfico: o JSON sabe se é contagem, nota, clima…).
- **Arquivos de foto**: imagens ficam em pasta interna do app (`PhotoStore`), nunca expostas.
- **Backup/restauração**: exporta tudo como JSON (`pinly-backup.json`).

Regra de ouro: **a fonte da verdade é o `Repository`**. Telas e widgets *observam* o repositório (`repo.observe(id)`): quando muda, tudo se atualiza.

## 7. Segundo plano

O Android é rígido com bateria. Duas ferramentas:

- **WorkManager**: tarefas garantidas, mas com horário "aproximado". Usamos um trabalho periódico de **15 min** (`TickWorker`) para redesenhar widgets, trocar fotos e atualizar o clima, e um trabalho único (`ResyncWorker`) para recriar alarmes.
- **AlarmManager**: disparo em hora marcada (meia-noite, fim da contagem, fim do pomodoro, lembretes de água/humor). Alarmes exatos exigem cuidado com a permissão e a bateria.

Por que os dois? WorkManager é econômico mas impreciso; alarme é preciso, mas caro. Cada um no seu uso.

## 8. Permissões, internet e privacidade

- **Permissões normais** (INTERNET) são concedidas na instalação.
- **Permissões perigosas** (localização) pedem autorização em tempo de execução.
- O app usa: `INTERNET` (clima) e `ACCESS_COARSE_LOCATION` (localização *aproximada*, só se você escolher "Usar minha localização").
- **Privacidade**: para o clima, enviamos apenas latitude/longitude (ou nome da cidade) à API Open-Meteo. Nada de conta, nada de seus dados pessoais. Isso precisa constar numa **política de privacidade** para publicar na Play Store.

## 9. Debug × Release, APK × AAB, Play Store

- **Debug**: build para desenvolvimento, assinada com chave de teste; é o que instalamos por Wi-Fi.
- **Release**: build final, minificada (**R8** reduz e ofusca código), assinada com **sua chave** (guarde-a para sempre; perdê-la = não atualizar o app).
- **APK**: arquivo instalável direto. **AAB** (Android App Bundle): formato que a Play Store exige; ela gera APKs otimizados por aparelho.
- **applicationId**: identificador único mundial do app (`com.example.widgetsapp` é de exemplo; precisa mudar antes de publicar, e **não pode mais mudar depois**).

---

# PARTE B: O app Pinly por dentro

## 10. O que o app faz

Pinly é um app de **widgets personalizáveis** para a tela inicial (não é app de lembretes: a ideia é personalizar o celular). Dentro dele você cria widgets, edita conteúdo e estilo (cor, fonte, borda, cantos, foto de fundo), e eles aparecem na tela inicial do celular, que se atualizam sozinhos.

**Tipos de widget**: Contagem regressiva, Nota, Checklist, Pomodoro, Citação do dia, Calendário, Metas do dia, Clima, Contador de água, Humor do dia, Foto/álbum.
**Extras**: calendário em tela cheia, aniversários, feriados nacionais, desafios (contagem com data de início), tema claro/escuro, backup/restauração.

Decisões de produto já tomadas: não existe widget "desafio" separado (desafio = contagem com início); feriados são a lista nacional fixa (calculada, inclusive a Páscoa); aniversários são cadastrados em Ajustes.

## 11. Mapa de pastas e arquivos

### `model/`: *o que os dados são*
| Arquivo | Conteúdo |
|---|---|
| `Model.kt` | `WidgetType`, `WSize` (P/M/G), `StyleConfig`, todas as classes `*Content`, `AppSettings`, `Birthday` |
| `Defaults.kt` | Conteúdo e cor padrão ao criar cada tipo (`designBg`) |

### `data/`: *de onde os dados vêm e onde ficam*
| Arquivo | Conteúdo |
|---|---|
| `Repository.kt` | Guarda/lê tudo no DataStore; `observe`, `update`, `all` |
| `CalendarData.kt` | Junta contagens, notas com data, rotinas, aniversários e feriados em eventos; calcula "Próximos" e o desafio |
| `CalendarEvents.kt` | Consultas de eventos por período |
| `Weather.kt` | Busca cidade e previsão na Open-Meteo, atualiza o cache |
| `PhotoStore.kt` | Cópias das fotos escolhidas |

### `widget/`: *o que aparece na tela inicial*
| Arquivo | Conteúdo |
|---|---|
| `QuadroWidget.kt` | O widget Glance único + `Widgets.refresh/refreshAll` |
| `Receivers.kt` | Um receiver por (tipo × tamanho) e o mapa `ALL_RECEIVERS` |
| `Ui.kt` | `WidgetRoot`, `effectiveSize`, escolha do layout por tipo |
| `Render.kt` | Paleta (`WPalette`/`paletteFor`), desenho do fundo, borda, scrim de foto |
| `Parts.kt` | Peças reutilizáveis: ícones, selos, rótulos em caixa-alta, anel do Pomodoro |
| `CountdownUi.kt`, `NoteUi.kt`, `OtherUi.kt` | Layouts de contagem, nota e demais |
| `CalendarUi.kt`, `CalendarPainter.kt` | Widgets de calendário e o desenho (bitmap) da grade |
| `WeatherUi.kt` | Widget de clima |
| `Actions.kt` | O que acontece ao tocar (marcar meta, +1 copo, pomodoro, atualizar clima) |

### `ui/`: *as telas do app*
| Arquivo | Conteúdo |
|---|---|
| `QuadroActivity.kt` | Única Activity; navega entre `Gallery`, `Editor`, `Settings`, `Calendar` |
| `GalleryScreen.kt` | Tela inicial do app ("seus widgets", filtros, criar novo, FAB) |
| `EditorScreen.kt` | Editor com preview ao vivo |
| `ContentPanels.kt`, `MorePanels.kt`, `StylePanel.kt` | Painéis de edição por tipo e de estilo |
| `CalendarScreen.kt` | Calendário em tela cheia, interativo |
| `SettingsScreen.kt` | Ajustes, aniversários, backup, tema |
| `PreviewHost.kt` | Mostra o *mesmo* widget real como preview dentro do app |
| `Tokens.kt`, `Theme.kt`, `Components.kt` | Design system (seção 13) |
| `Pinning.kt` | Pedir ao launcher para fixar o widget na tela inicial |

### `work/`
| Arquivo | Conteúdo |
|---|---|
| `Scheduler.kt` | `TickWorker`, `ResyncWorker`, cálculo de alarmes |
| `Alarms.kt` | Agendar/cancelar alarmes (contagem zerou, pomodoro, água, humor, meia-noite) |

> Ainda existem alguns arquivos de protótipo antigos que podem ser apagados (você já autorizou).

## 12. Modelo de dados (`Model.kt`)

Tudo gira em torno de **`WidgetConfig`**:

```kotlin
data class WidgetConfig(
    val id: Int,            // id do widget no Android
    val type: WidgetType,   // COUNTDOWN, NOTE, ...
    val size: WSize,        // P, M ou G
    val style: StyleConfig, // cor, fonte, borda, cantos...
    val content: Content,   // conteúdo específico do tipo
)
```

`Content` é uma **sealed interface**: só existe um número fechado de subtipos, então o `when` do Kotlin exige tratar todos (o compilador avisa se você esquecer um!):

- `CountdownContent(title, targetMillis, unit, startMillis, onZero, challengeName)`
- `NoteContent(title, body, ..., checklist, date)`
- `ChecklistContent`, `PomodoroContent`, `QuoteContent`, `CalendarContent`
- `GoalsContent(goals: List<GoalItem(name, target, count)>, date)`
- `WeatherContent(city, lat, lon, useLocation, temp, code, isDay, high, low, rain, days, updatedMillis)`
- `WaterContent`, `MoodContent`, `PhotoContent`

`WSize`: P = 170×170 dp, M = 358×170, G = 358×358 (referências, não obrigações: o tamanho **real** manda, seção 15).

**Por que `startMillis`/`challengeName` na contagem?** Porque um "desafio" é só uma contagem com início. O calendário olha: tem início? Então desenha a faixa rosa do início até hoje.

## 13. Design tokens e tema

**Token** = valor de design nomeado ("a cor primária", "o raio dos cards"). Em vez de espalhar `#B83A72` pelo código, existe um **único arquivo** (`ui/Tokens.kt`, objeto `Tk`) com todos:

- Fundo `#FFF4F6`, superfície branca, bordas rosa-claras
- `PRIMARY #B83A72`, `DEEP #9E1050`, `ACCENT #D2412C`
- Textos `INK`, `INK_SOFT`, `MUTED`
- Cores de pontos do calendário (nota azul, rotina verde, feriado laranja)
- Cores do clima (degradê azul) e da água
- Raios (cards 28, mini-cards 20), margem lateral 16, espaço entre cards 14

`Theme.kt` monta o tema claro/escuro do Material3 a partir de `Tk`. `jakartaTypography()` aplica a fonte **Plus Jakarta Sans** (variável: pesos 400–800) em todos os textos do app.

**Benefício:** quer trocar o rosa por azul? Muda em um arquivo.

Nos widgets, a paleta (`WPalette`) é calculada por `paletteFor`: ela olha o fundo do widget e decide cor de texto, divisor, destaque etc. Se o fundo for um dos tokens conhecidos, usa a combinação do design; senão, decide por **luminância** (fundo escuro → texto claro).

## 14. Como um widget nasce, é desenhado e é atualizado

1. **Criar**: na galeria você toca em "novo widget"/um tipo. `Pinning.kt` pede ao launcher para fixar o widget (o usuário confirma).
2. **Registro**: o launcher chama o receiver correspondente (`Receivers.kt`), que diz "existe um widget novo com id X".
3. **Conteúdo padrão**: o `Repository` salva um `WidgetConfig` inicial (`Defaults.kt`).
4. **Desenho**: `QuadroWidget.provideGlance` → `WidgetRoot(cfg, env)`:
   - lê o tamanho real (`LocalSize`),
   - calcula `effectiveSize`,
   - pinta o fundo como bitmap (`BackgroundPainter`: cantos, gradiente, foto, borda),
   - chama o layout do tipo (`CountdownUi`, `NoteUi`, …),
   - envia o resultado ao launcher.
5. **Interação**: tocar numa meta dispara `GoalAction` → `Logic.tapGoal` atualiza o repositório → `Widgets.refresh` pede novo desenho.
6. **Atualização automática**: `TickWorker` a cada 15 min, alarme à meia-noite, e `refresh` sempre que algo muda.
7. **Remover**: `Scheduler.onWidgetRemoved` cancela alarmes e apaga fotos.

**O preview do editor** usa o *mesmo* código (`WidgetPreview` renderiza o composable Glance para RemoteViews e infla dentro do app). Por isso o que você vê no editor é o que vai para a tela inicial.

## 15. Responsividade

Problema: o usuário pode colocar o widget com **qualquer** tamanho, e o launcher o corta se o layout for maior que o espaço.

Solução no app:
- `SizeMode.Exact`: recebemos a largura/altura reais.
- `effectiveSize(type)` escolhe o layout: **G** se altura ≥ 240 dp e largura ≥ 150 dp; senão **M** se largura ≥ 250 dp; senão **P**. Depois usa o maior tamanho que o tipo suporta.
- Por isso o seletor de tamanho no editor não muda um widget já colocado: manda o tamanho real.
- Layouts compactos: se faltar altura, escondemos informações menos importantes (ex.: clima baixo mostra só ícone + temperatura + descrição; contagem G "baixa" reduz título e número).
- Metas e checklists calculam quantas linhas cabem pela altura.
- Calendário G tem modo **cheio** (altura ≥ 480 dp) e **compacto**.

Regra para novos widgets: **nunca assuma o tamanho; leia `LocalSize` e escolha o que cabe.**

## 16. Cada tipo de widget

- **Contagem regressiva**: dias até a data (ou semanas, ou "d/h/m"). P: título + número + data. M: informações à esquerda, número grande à direita. G: ampulheta, título (até 2 linhas), data/hora, número gigante, "dd hh mm", barra de progresso e "% do caminho · dia X de Y". Ao chegar a zero: "Hoje!" ou "há X dias" (configurável).
- **Nota**: título + divisor + corpo; negrito/itálico/alinhamento/auto-tamanho; pode ter **data** (aparece no calendário) e ser checklist.
- **Checklist**: itens com caixinha real (preenchida com ✓ quando feito, contorno quando vazia); toque marca sem abrir o app.
- **Metas do dia**: você define metas com alvo diário (ex.: "Escovar os dentes", 3x). Toque soma 1; ao passar do alvo volta a 0; zera à meia-noite.
- **Água**: 0/8 copos, barrinhas, botão "+ 1 copo" (volta a 0 depois da meta).
- **Pomodoro**: foco/pausa/ciclos, anel de progresso (bitmap), play/reset; usa cronômetro nativo enquanto roda e alarme exato no fim.
- **Citação do dia**: lista embutida (muda a cada dia) ou texto seu.
- **Humor**: três rostos, histórico por dia; pergunta opcional por notificação.
- **Foto/álbum**: várias fotos, troca no intervalo escolhido; legenda sobre degradê escuro.
- **Calendário**: seção 17. **Clima**: seção 18.

## 17. Calendário

**Dados** (`CalendarData.load`): junta
- datas-alvo das contagens (ponto *contagem*),
- notas com data (ponto *nota*),
- rotinas (ponto *rotina*),
- aniversários (Ajustes),
- **feriados nacionais** (fixos + móveis: Carnaval, Sexta-feira Santa e Corpus Christi derivam da **Páscoa**, calculada pelo algoritmo clássico),
- **desafio**: a contagem ativa que tem `startMillis`.

**Desenho**: a grade do mês é um **bitmap** (`CalendarPainter`) porque o Glance não permite "faixa contínua" nem círculos arbitrários. O pintor desenha: 7 colunas coladas, a faixa do desafio com pontas arredondadas só nas quebras (domingo, dia 1, início, sábado, fim de mês, hoje), círculo de hoje (vermelho), até 3 pontos por dia, feriado em laranja, domingo cinza.

**Widgets**: **P** (card vermelho com número do dia + 7 barrinhas da semana), **M** (mês, "dia N do desafio", tira da semana, próximo evento), **G** (cabeçalho com bloco da data, grade do mês, legenda, divisor e "PRÓXIMOS").

**Tela cheia** (`CalendarScreen.kt`): navega entre meses (‹ ›), toca num dia para ver os itens, botão "Hoje", 3 cards de resumo, e "Lembrete neste dia" que abre o editor com a data já preenchida. Cada dia tem rótulo de acessibilidade ("11 de dezembro, 1 lembrete(s)").

## 18. Clima

- **Fonte**: API **Open-Meteo** (gratuita, sem chave): geocodificação (nome da cidade → lat/lon) e previsão (temperatura, código do tempo, máx/mín, chance de chuva, próximos dias).
- **Local**: você escolhe uma cidade ou usa "Minha localização" (permissão aproximada; guardamos só as coordenadas).
- **Atualização**: se o dado tem mais de 30 min, `TickWorker`/`ResyncWorker` renovam; tocar no widget força atualização; no editor há "Atualizar agora".
- **Visual**: degradê azul (céu), ícone (sol/lua/nuvem/chuva/tempestade/neve/neblina) a partir do `code` da API, temperatura grande, descrição ("Céu limpo"), máx/mín/chuva. M adiciona os próximos 3 dias.
- **Rede**: `HttpURLConnection` + `org.json`, sem bibliotecas extras. Falhas de rede mantêm o último valor.

## 19. Telas do app

- **Galeria**: data por extenso, nome com "!" vermelho, botões de calendário e ajustes (44 dp), chips de filtro por grupo (Todos · N, Tempo, Texto, Rotina, Foto), "NA TELA INICIAL" com previews reais, "CRIAR NOVO" em grade de 3, FAB "novo widget". Na galeria, os widgets G são mostrados mais baixos para encurtar a rolagem.
- **Editor**: preview ao vivo no topo; abaixo, painel de conteúdo do tipo e painel de estilo (cores-token, fonte, cantos, transparência, borda, foto de fundo).
- **Ajustes**: tema (claro/sistema/escuro), Material You, fonte e cor padrão, início da semana, notificações de contagem/água/humor, **Aniversários** (nome, data, ano opcional), backup e restauração.
- **Calendário**: seção 17.

Navegação: um `sealed interface Screen` (`Gallery`, `Editor(type, widgetId, presetDate)`, `Settings`, `Calendar`) guardado em estado; trocar de tela = trocar o valor. Simples e suficiente para este app.

## 20. Segundo plano no app

| Evento | Mecanismo | O que faz |
|---|---|---|
| A cada ~15 min | `TickWorker` | Troca foto no intervalo, atualiza clima, redesenha todos |
| Mudança de widget/ajuste/boot | `ResyncWorker` | Recria alarmes, atualiza clima, redesenha |
| Meia-noite | Alarme `DAY_TICK` | Virada de dia: zera água/metas, atualiza calendário |
| Data final da contagem | Alarme `COUNTDOWN_ZERO` | Notificação (se ligada) |
| Fim do foco/pausa | Alarme exato `POMODORO_END` | Troca de fase e notifica |
| Água / humor | Alarmes `WATER_REMIND`, `MOOD_ASK` | Lembretes (só entre 8h e 22h, no caso da água) |

Além disso, quando qualquer widget muda, os widgets de calendário também são atualizados (os pontos dependem dos outros).

## 21. Como compilar e instalar

```bash
# 1) Compilar (na pasta do projeto)
cd /home/roserc/Downloads/widgets_app
JAVA_HOME=~/android-build-tools/jdk ./gradlew assembleDebug --offline
# resultado: app/build/outputs/apk/debug/app-debug.apk

# 2) Instalar por Wi-Fi (Depuração sem fio)
adb pair IP:PORTA_PAREAMENTO      # digita o código de 6 dígitos que o celular mostra
adb connect IP:PORTA_CONEXAO      # a porta de conexão é outra!
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.example.widgetsapp/.ui.QuadroActivity
```

Dicas aprendidas:
- No celular: *Opções do desenvolvedor → Depuração sem fio*. As portas **mudam** sempre que você liga/desliga; `adb mdns services` ajuda a descobrir.
- O primeiro build leva minutos; os seguintes são incrementais. Disco ocupado (extrações grandes) deixa tudo muito lento.
- `-r` reinstala mantendo os dados.
- Para ver erros do app: `adb logcat | grep widgetsapp`.

## 22. Problemas que enfrentamos e o que aprendemos

| Problema | Causa | Lição |
|---|---|---|
| Widget cortado embaixo | Layout maior que a altura real | Sempre ler `LocalSize` e ter versão compacta |
| Widget "enorme" e "+1 metas" | Layout escolhido pelo tamanho *configurado*, não o real | Tamanho real manda (`effectiveSize`) |
| Fonte não aparecia nos bitmaps | `Typeface.Builder` não aceita recurso `R.font` direto | Copiar a fonte para `assets/` e carregar de lá |
| Build travando por 40 min | Disco saturado por outros programas | `--offline`, `setsid nohup`, esperar o disco liberar |
| `pkill` matou meu shell | Padrão do `pkill -f` casou com o próprio comando | Usar `"[G]radleWrapperMain"` |
| `adb: connection refused` | Portas de pareamento e conexão são diferentes e mudam | Descobrir via `adb mdns services` |
| Imports faltando em `SettingsScreen` | Compose exige import de cada `Modifier` extension | Ler o erro: "Unresolved reference X" → importar X |

Lição geral: **leia a mensagem de erro inteira, a linha e o arquivo estão nela**.

## 23. Caminho para publicar na Play Store

1. **Nome do app**: agora é "Pinly". Verifique disponibilidade na Play Store e marca no INPI. Trocar em: `res/values/strings.xml` (`app_name`), rótulos "Pinly · …" dos widgets, texto "Sobre" em Ajustes e nome do arquivo de backup.
2. **applicationId** próprio (ex.: `br.com.suaempresa.app`): *definitivo*.
3. **Chave de assinatura** (keystore) + **AAB** assinado; ativar **R8**/minify e testar.
4. **Política de privacidade** (URL pública) explicando Open-Meteo e localização aproximada.
5. **Formulário "Segurança dos dados"** e declarações de permissão (localização, alarmes exatos).
6. **Ícone, capturas de tela, descrição** em pt-BR.
7. Teste fechado (conta nova exige 12 testadores por 14 dias, regra vigente da Play Console para contas pessoais; confira a regra atual).
8. Revisar acessibilidade (alvos ≥ 44 dp, contraste ≥ 4,5:1) e o checklist do redesign.

## 24. Glossário

- **Activity**: uma tela do app. **Receiver**: componente que escuta avisos. **Manifest**: configuração do app.
- **APK/AAB**: pacote instalável / pacote para a loja. **Sideload**: instalar fora da loja.
- **ADB**: ferramenta para falar com o celular via cabo/Wi-Fi.
- **Compose**: UI declarativa em Kotlin. **Glance**: Compose-like para widgets.
- **RemoteViews**: descrição de UI enviada ao launcher. **Launcher**: o app da tela inicial.
- **Composable**: função que descreve UI. **Estado**: valor que, ao mudar, redesenha a UI.
- **DataStore**: armazenamento chave/valor assíncrono. **Serialização**: objeto ⇄ JSON.
- **WorkManager**: tarefas em segundo plano. **AlarmManager**: disparo em hora marcada.
- **dp/sp**: unidades de tamanho/fonte. **Densidade**: pixels por polegada da tela.
- **Token de design**: valor visual nomeado (cor, raio, espaço).
- **Bitmap**: imagem em pixels; usamos para desenhar o que o Glance não desenha.
- **R8**: reduz/ofusca o código na release. **Keystore**: arquivo da sua chave de assinatura.
- **Sealed interface**: conjunto fechado de tipos, ótimo com `when`.
- **minSdk/targetSdk**: versão mínima suportada / versão-alvo.

## 25. Plano de estudos e exercícios

**Trilha sugerida (cerca de 6–8 semanas, um pouco por dia):**

1. **Kotlin básico** (1 semana): variáveis, funções, `data class`, `when`, lambdas, `null safety`, coleções (`map`, `filter`). Pratique em kotlinlang.org/playground.
2. **Android fundamentos** (1 semana): Activity, Manifest, recursos, ciclo de vida, permissões. Leia o *Android Basics with Compose* (developer.android.com/courses).
3. **Compose** (2 semanas): `Text/Column/Row/Box`, `Modifier`, estado, listas, tema. Refaça a tela de Ajustes do app do zero numa pasta de testes.
4. **Dados** (1 semana): DataStore, JSON/serialização, coroutines e `Flow`.
5. **Segundo plano** (3 dias): WorkManager e alarmes.
6. **Widgets/Glance** (1 semana): leia `widget/Ui.kt` e `widget/CountdownUi.kt`; depois crie um widget simples.
7. **Publicação** (3 dias): assinatura, AAB, Play Console.

**Exercícios usando o próprio app (do mais fácil ao mais difícil):**

1. Mude `Tk.PRIMARY` para outra cor e recompile: veja o app inteiro mudar.
2. Em `Defaults.kt`, mude as metas padrão ("Lavar o rosto" etc.).
3. Acrescente uma frase nova à lista de citações.
4. Mude o texto "Hoje" do botão do calendário para "Voltar a hoje".
5. Em `WeatherUi.kt`, mostre também a **sensação térmica** (precisa ler o campo na API em `Weather.kt`).
6. Adicione o feriado estadual do seu estado em `CalendarData.kt`.
7. Crie um novo tipo de widget "Frase fixa": enum em `Model.kt`, `Content`, `Defaults`, UI em `widget/`, receiver em `Receivers.kt` e `AndroidManifest.xml`, painel de edição em `ui/`.
8. Adicione um modo compacto ao widget de Humor para alturas baixas.

**Como ler código desconhecido:** comece pelo `AndroidManifest.xml` (o que existe), depois pela Activity/Receiver (por onde entra), depois siga as chamadas. Use *Ctrl+clique* no nome para pular à definição.

**Onde aprender mais:**
- developer.android.com (documentação oficial; em português para os cursos)
- kotlinlang.org/docs
- developer.android.com/jetpack/compose
- developer.android.com/develop/ui/compose/glance
- open-meteo.com/en/docs (a API do clima)

---

*Este guia descreve o app no estado atual. Quando ele crescer (nome novo, novos widgets, publicação), vale atualizar as seções 10, 11 e 23.*
