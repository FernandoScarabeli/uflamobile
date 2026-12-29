# UFLAmobile

App Android não oficial que junta o SIG e o Campus Virtual da UFLA. Escopo, regras de negócio e etapas estão em `SPEC.md`; visual, textos e usabilidade, em `docs/design.md`.

## Comandos

```sh
./gradlew assembleDebug        # compila o APK de debug
./gradlew testDebugUnitTest    # testes, sem celular
./gradlew recordRoborazziDebug # imagens em app/build/component-images e app/build/screen-images
./gradlew lintDebug            # Android Lint
./gradlew spotlessApply        # formata
./gradlew spotlessCheck        # confere a formatação
```

O Gradle roda com JDK 21, definido em `gradle/gradle-daemon-jvm.properties`.

## Convenções

- Código e nomes em inglês. Textos do app em português, em `strings.xml`.
- Commits no padrão Conventional Commits.
- Nenhuma dependência ou camada sem uso real.

## Armadilhas

- **SIG não tem API.** Os dados saem do HTML, que pode mudar sem aviso.
- **Nota final:** o SIG mostra "Aguarde" até o semestre fechar. O alvo pra passar é 59,5, porque a UFLA arredonda.
- **Faltas:** o SIG conta em horas-aula (2 por dia de aula), o app em dias.
- **Créditos:** vêm da matriz curricular. Deduzir pelo horário dá errado.
- **Cardápio do RU:** é digitado à mão, com tradução, parêntese sem par e "c/". A limpeza fica em `domain/MenuText.kt` e, na dúvida, mantém o texto (alergia).
- **Planos de ensino variam:** a linha de avaliações quebra em várias linhas, os nomes podem ter ":" e parênteses, e uma frase pode continuar na linha seguinte da tabela. Trabalho quase nunca tem data própria no cronograma. Pra conferir com planos reais, rode os testes com `SYLLABUS_DIR` apontando pra pasta deles; o resultado sai em `app/build/syllabus.txt`.
- **Páginas reais do SIG:** `SIG_PAGES_DIR` funciona como o `SYLLABUS_DIR`, com o resultado em `app/build/sig.txt`.
- **Dados pessoais:** páginas do SIG e planos reais nunca entram no Git. Teste versionado usa página fictícia.
- **Privacidade prometida no Login:** a senha fica só no aparelho, cifrada, e o app só fala com o SIG e o Campus Virtual. O código precisa manter isso verdadeiro.
