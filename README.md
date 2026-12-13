# Astraly

**0.0.1 Genesis** · Your music, your universe.

Aplicativo de música em português brasileiro para Android 8.0 ou superior. O tema padrão combina roxo escuro e lilás. A opção AMOLED fica em Configurações.

## Ouvir áudio

No Início, toque em **Ouvir no Media3** para carregar Órbita e Aurora, dois estudos instrumentais de 36 segundos criados para o Astraly. Os arquivos WAV PCM mono a 22.050 Hz e as capas já estão no projeto. O gerador reproduzível está em [tools/genesis.py](tools/genesis.py) e usa Python 3 em sistema little-endian. O build não executa o gerador.

**Abrir arquivos de áudio** usa o seletor do Android. Selecione um ou mais arquivos que tenha autorização para ouvir. A seleção substitui a fila. O formato e o acesso dependem do dispositivo e do provedor de documentos. A fila é temporária. O player exibe a arte incorporada que o Media3 disponibilizar e usa a estrela quando não houver capa.

Em **Pesquisa**, cole um link HTTPS direto de áudio que você tenha autorização para reproduzir, toque na lupa e no resultado **Verificar**. Para experimentar com áudio do projeto, use [Órbita em WAV](https://raw.githubusercontent.com/AndrewDebug/Astraly/main/app/src/main/res/raw/orbita.wav). A verificação consulta o servidor de origem e examina o tipo de conteúdo e o início do arquivo antes de enviá-lo ao Media3. A faixa entra na fila atual e começa a tocar se o dispositivo puder decodificá-la. Selecionar o mesmo link novamente reutiliza sua posição na fila.

A verificação aceita assinaturas de MP3, AAC, WAV, FLAC, Ogg e M4A. Páginas HTML, playlists, links de vídeo e URLs que exigem autenticação não são fontes diretas suportadas. Use somente links públicos sem credenciais. A disponibilidade do seek depende da mídia e do suporte do servidor. O endereço é enviado ao host indicado, inclusive para validar redirecionamentos HTTPS, e não é usado como identificador da sessão.

O miniplayer abre o player completo. Use a barra de progresso, os controles de faixa, a reprodução aleatória e a repetição de uma faixa ou de toda a fila. Em Fila, toque para escolher ou remova pelo botão X. O serviço Media3 fornece a sessão e a notificação para o áudio compatível em segundo plano.

## Pesquisar no YouTube

A busca interna usa [NewPipe Extractor v0.27.1](https://github.com/TeamNewPipe/NewPipeExtractor/releases/tag/v0.27.1) por padrão. **Não é necessário configurar uma chave.** Em Pesquisa, digite **Red Hot Chili Peppers** e toque na lupa. Use **Carregar mais** ao fim da lista. Se uma página falhar, os resultados anteriores permanecem disponíveis para nova tentativa. A ordem das respostas e a disponibilidade dependem do YouTube.

Para testar uma faixa, pesquise **Red Hot Chili Peppers I Could Die for You**, escolha o vídeo, confirme **Assistir no Astraly** e toque em reproduzir no player oficial. Cancelar mantém o áudio atual. Somente o botão **Abrir no YouTube** solicita um aplicativo externo durante a exibição. Também é possível compartilhar um vídeo com o Astraly ou colar um link youtube.com/watch ou youtu.be. O botão **Pesquisar no YouTube** é um atalho externo separado.

O provedor usa o filtro de vídeos públicos do YouTube, em português do Brasil. Exibe título, canal, miniatura e duração quando disponíveis. A [extração do NewPipe](https://teamnewpipe.github.io/documentation/) depende de interfaces não oficiais, sujeitas a alterações, limites de consultas e verificações de acesso. Consulte os [termos do YouTube](https://www.youtube.com/t/terms) antes de distribuir. O aplicativo não resolve desafios de autenticação ou CAPTCHA. Um vídeo listado pode recusar incorporação. A presença no catálogo não autoriza extrair uma faixa de áudio.

A integração anterior com a [YouTube Data API v3](https://developers.google.com/youtube/v3/docs/search/list) continua opcional. Inserir uma chave nas configurações ativa esse modo para as próximas pesquisas, com até 20 vídeos por consulta e sem paginação. A chave fica apenas na memória. Apague-a com X para voltar ao NewPipe. Não há troca automática de provedor em caso de erro.

O [player incorporado oficial](https://developers.google.com/youtube/terms/required-minimum-functionality) abre em WebView com Referer do pacote, controles visíveis e sem reprodução automática. Ele pausa o áudio do app. Ao sair do vídeo ou colocar o app em segundo plano, o player é descartado. Ao voltar, pode ser necessário iniciar novamente. Não há fila, miniplayer ou notificação Media3 para vídeos. Se ocorrer bloqueio de incorporação, erro de identificação do cliente ou exigência de login, use **Abrir no YouTube**. Mantenha o WebView atualizado.

## Dados e privacidade

O áudio incluído funciona offline. Não há conta Astraly, histórico persistente, telemetria ou servidor próprio. A busca padrão envia o termo e as informações de paginação ao YouTube por HTTPS. Somente no modo opcional da Data API a chave é enviada ao Google em cabeçalho HTTPS. Miniaturas são carregadas por Coil e podem entrar no cache do dispositivo. Ao abrir vídeos, o WebView se conecta ao YouTube, que pode usar armazenamento local, cookies e informações do dispositivo conforme a [política de privacidade do Google](https://policies.google.com/privacy). Ao usar o YouTube, você concorda com os [termos do serviço](https://www.youtube.com/t/terms). Limpar os dados do app pelo Android remove preferências e caches locais.

## Obter o APK

Abra [Actions → Genesis](https://github.com/AndrewDebug/Astraly/actions/workflows/build.yml) após o envio do workflow. Escolha uma execução bem-sucedida e, em **Artifacts**, baixe **Astraly-v0.0.1-Genesis-debug** com uma conta conectada ao GitHub. Extraia o ZIP e instale **app-debug.apk**. Se necessário, autorize a instalação por essa origem no Android. A assinatura de depuração pode mudar entre runners e exigir desinstalar uma versão anterior, apagando seus dados. Não há publicação automática de releases.

## Compilar e verificar

O [workflow](.github/workflows/build.yml) executa em push, pull request ou disparo manual. Em uma máquina compatível com o SDK Android, use JDK 17, plataforma 36, Build Tools 35.0.0 e ANDROID_HOME configurado.

```sh
./gradlew testDebugUnitTest lintDebug assembleDebug
```

O APK fica em `app/build/outputs/apk/debug/app-debug.apk`. Não é necessário Android Studio. No Termux/PRoot ARM64, prefira o runner Ubuntu do GitHub Actions.

Com um dispositivo ou emulador Android conectado, execute `./gradlew connectedDebugAndroidTest` para testar o serviço com os WAVs do Genesis. O teste aguarda avanço de posição, pausa, seek, retomada e mudança de faixa. O workflow de build não executa esse teste instrumentado.

Os testes JVM verificam normalização, paginação, deduplicação, conversão de metadados, links, disponibilidade e filtragem da fila. Os testes automatizados são locais e não exigem o YouTube online. Para validar no Android, instale e abra o aplicativo, confira as três abas e reinicie após alternar o AMOLED. Siga a busca acima e teste também sem conexão. Depois, em modo avião, reproduza Genesis, alterne entre as telas, arraste a barra, pause, retome, avance, volte, altere a repetição e remova um item da fila. Bloqueie a tela e confira o áudio e os controles da notificação.

## Estrutura e licença

Módulo único `app`, namespace `com.astraly.music`, versionCode 1. A interface observa StateFlow no ViewModel. Catalog recebe um MusicProvider. SessionPlayback envia comandos ao MediaController e observa eventos do MediaSessionService. Apenas MusicService cria o ExoPlayer.

O [catálogo](gradle/libs.versions.toml) fixa AGP 8.11.1, Kotlin e plugin Compose 2.2.20, Material 3 1.4.0 com controles expressivos personalizados, Navigation Compose 2.9.5, Lifecycle 2.9.4, Activity 1.11.0, Media3 1.8.0, Coroutines 1.10.2, DataStore 1.1.7, Coil 2.7.0 e OkHttp 4.12.0. Gradle Wrapper 8.13 com verificação SHA-256.

[NewPipe Extractor](https://github.com/TeamNewPipe/NewPipeExtractor) é desenvolvido pelo Team NewPipe e colaboradores sob [GPL-3.0-or-later](https://github.com/TeamNewPipe/NewPipeExtractor/blob/v0.27.1/LICENSE). O Gradle usa JitPack apenas para o grupo com.github.TeamNewPipe e desugar_jdk_libs_nio 2.1.5 para compatibilidade com Android anterior à API 33.

Código e mídias originais sob [GPL-3.0-only](LICENSE). Kotlin, AndroidX, Coil, OkHttp e Gradle usam Apache-2.0, [compatível com a GPLv3](https://www.gnu.org/licenses/quick-guide-gplv3.html). O Wrapper conserva seus avisos originais. JUnit e a implementação JVM de org.json são dependências apenas de teste. Preserve os avisos das dependências e ofereça o código-fonte correspondente ao distribuir binários. O conteúdo do YouTube permanece sujeito aos direitos dos respectivos titulares.
