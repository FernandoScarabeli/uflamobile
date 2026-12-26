# UFLAmobile

App Android não oficial que junta o SIG e o Campus Virtual da UFLA: notas, faltas, aulas e atividades num lugar só.

> Em desenvolvimento: por enquanto o app só abre uma tela inicial. O plano da primeira versão está no [SPEC.md](SPEC.md).

Projeto feito por aluno, sem ligação com a UFLA.

## Como compilar

Você precisa do JDK 21 e do Android SDK. O jeito mais fácil é abrir a pasta no Android Studio.

No terminal, defina `ANDROID_HOME` com a pasta do Android SDK e rode:

```sh
git clone https://github.com/FernandoScarabeli/uflamobile.git
cd uflamobile
./gradlew assembleDebug
```

No PowerShell, troque `./gradlew` por `.\gradlew`. O APK sai em `app/build/outputs/apk/debug/`.

## Como testar

```sh
./gradlew spotlessCheck lintDebug testDebugUnitTest
```

## Como contribuir

Leia o [CONTRIBUTING.md](CONTRIBUTING.md). Falha de segurança vai pelo [SECURITY.md](SECURITY.md), nunca por issue.

## Licença

[MIT](LICENSE)
