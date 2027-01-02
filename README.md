# Astra

App Android (Kotlin + Jetpack Compose) para acompanhar a perda de peso. Todos os dados ficam guardados apenas no telemóvel (base de dados Room).

## Instalar no telemóvel

1. Copia `Astra.apk` para o telemóvel (cabo USB, Google Drive, email...).
2. Abre o ficheiro no telemóvel. Se o Android pedir, autoriza "Instalar apps desconhecidas" para a app com que o abriste (Ficheiros, Drive, etc.).
3. Instala e abre a **Astra**. A partir da 1.5 não precisas de repetir isto: a app avisa quando há versão nova (Definições > Atualizações) e instala-a por cima com um toque. Os teus registos mantêm-se.

Requer Android 8.0 ou superior.

A Astra é a mesma app que se chamava WeightWatcher: o identificador interno (`pt.weightwatcher.app`) e a chave de assinatura mantêm-se para que a atualização instale por cima sem perder dados.

## O que faz

- **Semana** (1.5): plano semanal que junta treino e alimentação. Cada dia é de treino, cardio leve ou folga, com alvo de calorias, proteína e dias de pesagem; os alvos semanais (treinos, cardio, orçamento de calorias, dias com proteína, pesagens, dias registados e ritmo de perda) enchem à medida que registas. O plano é sugerido a partir do programa de treino e da meta de calorias, e pode ser editado.
- **Lembretes** (1.5): notificações de pesagem, almoço, jantar (com as calorias que faltam), treino do dia e resumo da semana ao domingo. Só tocam quando fazem falta (se já te pesaste ou já treinaste, ficam caladas). Horas configuráveis.
- **Atualizações** (1.5): a app procura versões novas em https://github.com/alkazeel/astra (ramo `updates`, ou nas releases) e instala por cima. O repositório tem de ser público para o telemóvel ver as versões.
- **Nota do dia**: no Início e na Semana, uma nota curta diz o que falta para os alvos.

- **Peso**: registo manual (com data), composição corporal opcional (gordura, músculo, água, visceral), meta e IMC. Gráfico detalhado (1M/3M/6M/1A/Tudo) com média de 7 dias, mínimo/máximo, meta e toque/arrasto para ver o valor de cada dia; ritmo por semana e data prevista para a meta. Registos agrupados por mês com a variação de cada pesagem.
- **Medidas** (submenu do separador Peso): pescoço, peito, braço, cintura, abdómen, anca, coxa e gémeo. Cada medida tem uma silhueta a mostrar onde medir, instruções, espaço para a **tua fotografia de referência** (câmara ou galeria) e notas pessoais. Histórico e gráfico por medida e **volume total** (soma das medidas) ao longo do tempo.
- **Comida**: registo por refeição e por dia. As calorias e macros são calculados automaticamente pela quantidade (1.4): tabela offline com ~200 alimentos e pratos portugueses (valores médios por 100 g e porções habituais), pesquisa online na Open Food Facts para produtos embalados e leitura do código de barras com a câmara. Continua a ser possível escrever os valores à mão.
- **Treino** (refeito na 1.6): 8 programas por nível — Iniciante (Corpo inteiro A/B, Máquinas para começar, Em casa), Intermédio (Corpo inteiro · 3 dias, Superior/Inferior, Força), Avançado (PHUL, Push/Pull/Legs 6 dias). Todos treinam cada grupo grande pelo menos 2× por semana e mostram as séries semanais por músculo; um teste verifica esses critérios. O próximo treino é escolhido automaticamente. No treino, só um exercício está aberto de cada vez, com uma tabela de séries: nº, o que fizeste da última vez, kg, reps e feito. Tocar numa série feita corrige-a ou apaga-a. Sugestão de progressão (progressão dupla), temporizador de descanso no fundo do ecrã, recordes pessoais (peso máximo, 1RM estimado, máx. repetições), gráfico por exercício, histórico e resumo semanal. Biblioteca de exercícios com dicas de técnica, e podes criar os teus.
- **Sugestões** (botão da lâmpada no separador Comida): analisa o que comeste nos últimos 7/14/30 dias e propõe alternativas mais saudáveis aos pratos que mais pesam (francesinha, fritos, pizza, doces, refrigerantes, álcool...), com calorias estimadas e dicas (meta, proteína, petiscos noturnos, legumes).
- **Aparência**: modo claro, escuro ou automático e 5 temas de cor (Astra, Oceano, Floresta, Pôr do sol, Framboesa). Desde a 1.5.1: cores lisas e vivas sobre fundos neutros, cartões com linha fina, letras Archivo e IBM Plex Sans (licença SIL OFL). Cada área tem a sua cor: peso roxo, medidas turquesa, comida laranja, treino coral, semana azul.
- **Definições**: altura, peso-meta, meta de calorias/proteína, tempo de descanso entre séries e exportação de todos os dados para CSV (cópia de segurança).

## Balança Bluetooth (próxima fase)

O modelo de dados já está preparado: cada pesagem guarda a origem (`manual` ou `bluetooth:<dispositivo>`) e os campos que as balanças costumam enviar (gordura, água, músculo, massa óssea, gordura visceral). Ver `app/src/main/java/pt/weightwatcher/app/data/Entities.kt`.

## Publicar uma versão nova

1. Sobe `versionCode` e `versionName` em `app/build.gradle.kts` e compila (`gradlew assembleRelease`).
2. No ramo `updates` do repositório, põe o APK (ex.: `Astra-1.5.2.apk`) e atualiza `latest.json`: `{"version":"1.5.2","notes":"...","apk":"Astra-1.5.2.apk"}`. Em alternativa, cria uma release com a etiqueta `v1.5.2` e o APK anexado.
3. A app encontra-a sozinha (verifica no máximo de 12 em 12 horas) ou em Definições > Atualizações.

## Compilar

Abre a pasta no Android Studio, ou na linha de comandos (com o Android SDK instalado):

```
gradlew assembleRelease
```

O APK fica em `app/build/outputs/apk/release/app-release.apk`.

**Importante:** `astra-release.jks` e `keystore.properties` são a chave de assinatura da app. Guarda-os bem: as próximas versões têm de ser assinadas com a mesma chave para instalarem por cima sem perder os dados.

## Capturas de ecrã

```
gradlew testDebugUnitTest -Pscreenshots -Dshots.dir=capturas
```

## Testes

```
gradlew testDebugUnitTest
```

Inclui testes ao motor de sugestões, à lógica de treino (recordes, progressão, rotação do programa), à atualização da base de dados v1 → v2 sem perder registos, e um teste que percorre a app (peso, medidas, refeição, sugestões, treino).
