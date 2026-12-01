# Maré Native
Aplicativo Android independente. Usa uma cena 2D sintética para validar o ciclo de vida dos módulos, entrada por toque e desenho GLES 3. O projeto não se conecta ao Minecraft.
## Primeiro build
Instale Android Studio, JDK 17, Android SDK Platform 35, NDK 27.2.12479018, CMake 3.22.1 e Git. Abra a pasta que contém settings.gradle. Use Gradle 8.9. A primeira configuração baixa Dear ImGui v1.91.9b. Com Gradle 8.9 instalado e o Android SDK configurado:
```sh
gradle :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n br.mare.lab/.Main
```
O plugin Android empacota libclient.so em lib/arm64-v8a/. O Gradle assina o APK de depuração do próprio aplicativo. Não há Gradle Wrapper incluído.
## Teste no telefone
Arraste a janela pela barra de título. Fullbright clareia a parede. X-Ray oculta a camada de pedra e revela os quadrados de minério desenhados atrás. Radar PvE marca o hostil vivo mais próximo da origem. Passe o raio de 2 para 3 para ver o alvo entrar. Com X-Ray e Fullbright ativos, a camada de pedra está oculta, então desligue X-Ray para comparar sua iluminação.
## Teste no computador
```sh
g++ -std=c++17 tests/modules.cpp -o /tmp/mare-test && /tmp/mare-test
```
## Organização
Main.java cria a superfície GLES e entrega entrada na thread gráfica. renderer.cpp contém os callbacks JNI e a fase de desenho. modules.hpp concentra estado e lógica com ativação idempotente. tests/modules.cpp cobre restauração da luz, visibilidade dos blocos, raio inclusivo e filtro de entidades.
