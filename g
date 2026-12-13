 .github/workflows/build.yml         |  23 [32m+[m
 .gitignore                          |  14 [32m+[m
 AGENTS.md                           |  12 [32m+[m
 LICENSE                             | 674 [32m++++++++++++[m
 README.md                           |  54 [32m+[m
 app/build.gradle.kts                |  46 [32m+[m
 app/src/main/AndroidManifest.xml    |  28 [32m+[m
 .../astraly/music/MainActivity.kt   |  34 [32m+[m
 .../music/core/AstralyModel.kt      | 145 [32m+++[m
 .../remote/ExtractorDownloader.kt   |  35 [32m+[m
 .../data/remote/NewPipeProvider.kt  |  64 [32m++[m
 .../music/data/remote/YouTube.kt    |  98 [32m++[m
 .../data/repository/Catalog.kt      |  19 [32m+[m
 .../music/domain/model/Track.kt     |  19 [32m+[m
 .../repository/MusicRepository.kt   |  15 [32m+[m
 .../music/playback/MusicService.kt  |  38 [32m+[m
 .../music/playback/Playback.kt      | 149 [32m+++[m
 .../music/ui/components/Controls.kt |  76 [32m++[m
 .../music/ui/navigation/Astraly.kt  |  89 [32m++[m
 .../music/ui/screens/Catalog.kt     | 174 [32m+++[m
 .../music/ui/screens/Player.kt      |  75 [32m++[m
 .../music/ui/screens/Video.kt       |  89 [32m++[m
 .../astraly/music/ui/theme/Theme.kt |  28 [32m+[m
 app/src/main/res/drawable/star.xml  |   5 [32m+[m
 .../ic_launcher.xml                 |   4 [32m+[m
 app/src/main/res/raw/aurora.wav     | Bin [31m0[m -> [32m1587644[m bytes
 .../main/res/raw/aurora_cover.png   | Bin [31m0[m -> [32m66769[m bytes
 app/src/main/res/raw/orbita.wav     | Bin [31m0[m -> [32m1587644[m bytes
 .../main/res/raw/orbita_cover.png   | Bin [31m0[m -> [32m67664[m bytes
 app/src/main/res/values/theme.xml   |   8 [32m+[m
 .../astraly/music/GenesisTest.kt    |  76 [32m++[m
 .../astraly/music/NewPipeTest.kt    |  64 [32m++[m
 build.gradle.kts                    |   5 [32m+[m
 gradle.properties                   |   3 [32m+[m
 gradle/libs.versions.toml           |  27 [32m+[m
 gradle/wrapper/gradle-wrapper.jar   | Bin [31m0[m -> [32m43705[m bytes
 .../gradle-wrapper.properties       |   8 [32m+[m
 gradlew                             | 251 [32m+++++[m
 gradlew.bat                         |  94 [32m++[m
 settings.gradle.kts                 |  19 [32m+[m
 tools/genesis.py                    |  38 [32m+[m
 41 files changed, 2600 insertions(+)
