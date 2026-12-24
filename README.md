# Multimedia Car App

App Android que transforma um tablet em central multimídia para o carro. Reúne Google Maps, Spotify e câmera de ré em uma tela inicial e mantém um menu flutuante sobre os outros apps.

## Funcionalidades

- **Tela inicial:** relógio, data, estado do Wi-Fi e atalhos. Pode ser definida como tela inicial do tablet.
- **Menu flutuante:** fica sobre o Maps, o Spotify e os demais apps. Pode ser recolhido, some quando o teclado abre e pode ficar à esquerda, à direita, em cima ou embaixo.
- **Tela dividida:** um toque abre o Maps e o Spotify lado a lado.
- **Câmera de ré:** imagem ao vivo da câmera escolhida (externa, traseira ou frontal). A abertura é manual, pelo menu; o app não detecta a marcha à ré.

## Requisitos

**No tablet**

- Android 7.0 (API 24) ou superior
- Google Maps e Spotify; se faltar algum, o app abre a página dele na Play Store

**Para compilar**

- Android Studio compatível com o Android Gradle Plugin 9.5
- Android SDK Platform 37
- Um JDK para iniciar o Gradle; o JDK 25 usado pelo daemon é baixado automaticamente, se necessário

## Compilar e instalar

Abra o projeto no Android Studio e execute a configuração `app`, ou use o terminal com o tablet conectado e a depuração USB ativada:

```bash
./gradlew installDebug
```

No Windows, use `gradlew.bat` no lugar de `./gradlew`. Para gerar apenas o APK, em `app/build/outputs/apk/debug/`:

```bash
./gradlew assembleDebug
```

O build de release ainda não tem assinatura configurada.

## Configuração no tablet

1. Abra o app e toque em **Ativar menu flutuante e tela dividida**.
2. Nas configurações de acessibilidade, ative **Multimedia Car App**.
3. Abra a câmera de ré, permita o acesso à câmera e escolha qual usar.
4. Opcional: defina o app como tela inicial padrão nas configurações do Android.

Sem o serviço de acessibilidade, os atalhos e a câmera funcionam, mas o menu flutuante e a tela dividida ficam indisponíveis.

## Permissões e privacidade

| Permissão | Uso |
| --- | --- |
| Serviço de acessibilidade | Exibir o menu sobre outros apps e acionar a tela dividida. Verifica qual app está visível e se o teclado está aberto. |
| `CAMERA` | Exibir a imagem da câmera de ré, sem gravar. |
| `ACCESS_WIFI_STATE` | Mostrar o sinal e, quando disponível, o nome da rede. |

O app não solicita acesso à internet e não armazena nem envia os dados observados pelo serviço de acessibilidade.

## Estrutura do código

O código fica em `app/src/main/java/com/example/multimediacarapp/`:

| Arquivo | Responsabilidade |
| --- | --- |
| `MainActivity.kt` | Tela inicial |
| `CarControlService.kt` | Serviço de acessibilidade: menu flutuante e tela dividida |
| `RailView.kt` | Menu usado na tela inicial e sobre os outros apps |
| `ReverseCameraActivity.kt` | Câmera de ré, com CameraX |
| `CarApp.kt` | Apps controlados pela central |
| `CarPreferences.kt` | Posição do menu e câmera escolhida |
| `WifiMonitor.kt` | Estado da rede Wi-Fi |
| `OwnScreens.kt` | Oculta o menu flutuante nas telas do próprio app e configura a tela cheia |

## Limitações conhecidas

- A partir do Android 8.1, o nome da rede Wi-Fi exige permissão de localização, que o app não solicita. Nesse caso, aparece apenas "Wi-Fi conectado".
- A tela dividida depende do suporte do aparelho e do sistema.
- Ainda não há testes automatizados além dos exemplos gerados pelo Android Studio.
