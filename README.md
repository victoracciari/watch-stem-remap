# watch-stem-remap

Faz o botão de baixo do Galaxy Watch8 abrir a **Google Wallet** quando é segurado, em vez da Samsung Wallet.

Testado em um Galaxy Watch8 40mm (SM-L320) com One UI 9 Watch / Wear OS 7 (`L320XXU2BZJ7`).

## Por que existe

No Galaxy Watch, segurar o botão de baixo (`KEYCODE_STEM_PRIMARY`) abre a Samsung Wallet, e a Samsung não deixa trocar isso nas configurações. O sistema registra assim:

```
SingleKeyGesture: KEYCODE_STEM_PRIMARY, LONG_PRESS
WindowManager: stemPrimaryLongPress: 101
SamsungPayManager: getSamsungPayLaunchComponent → MainActivityWallet
```

Com a Samsung Wallet desativada, o sistema detecta o toque longo (`samsung pay state=3`) e não abre nada. O gesto fica livre para este app.

## Como funciona

- Um serviço de acessibilidade (`StemRemapService`) com uma única tarefa: filtrar eventos de tecla.
- Quando o botão de baixo fica pressionado por **500 ms**, o mesmo limite que o sistema usa, ele abre a Google Wallet.
- Ele nunca consome a tecla, então o clique simples continua sendo "voltar".
- Não lê o log, não assina eventos de janela e não roda nada em segundo plano: só reage quando o botão é apertado.

Não tem tela nem ícone; é só o serviço.

## Build

Sem Gradle. Usa `aapt2`, `javac` (JDK 17), `d8`, `zipalign` e `apksigner` do Android SDK (build-tools 36.0.0, platform android-36):

```sh
./build.sh   # gera build/stem-remap.apk, assinado com ~/.android/debug.keystore (criado se não existir)
```

## Instalação (via ADB Wi-Fi no relógio)

```sh
W=<ip:porta do relógio>

# 1. Tira a Samsung Wallet do caminho, para o sistema não abri-la no toque longo
adb -s $W shell pm disable-user --user 0 com.samsung.android.samsungpay.gear

# 2. Instala e liga o serviço
adb -s $W install -r build/stem-remap.apk
adb -s $W shell settings put secure enabled_accessibility_services dev.local.stemremap/dev.local.stemremap.StemRemapService
adb -s $W shell settings put secure accessibility_enabled 1
```

Atenção: `enabled_accessibility_services` substitui a lista inteira. Se houver outro serviço de acessibilidade ligado, junte os dois separados por `:`.

## Como desfazer

```sh
adb -s $W shell settings put secure enabled_accessibility_services null
adb -s $W shell pm uninstall dev.local.stemremap
adb -s $W shell pm enable com.samsung.android.samsungpay.gear
```

## Limitações conhecidas

- O app abre a activity da Google Wallet pelo nome (`WalletThemedWearCardListActivity`). Se uma atualização da Wallet mudar esse nome, ele cai para a entrada do launcher do pacote.
- O ADB não serve para testar: `adb shell input keyevent --longpress 264` não chega aos serviços de acessibilidade. O teste tem que ser no botão físico.
- Uma atualização do One UI Watch pode reativar a Samsung Wallet ou mudar o comportamento do botão.
