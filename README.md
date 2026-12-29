<p align="center">
  <img src="docs/images/banner.svg" alt="UFLAmobile: SIG e Campus Virtual num app só" width="860">
</p>

App Android não oficial que junta o SIG e o Campus Virtual da UFLA: notas, faltas, aulas e atividades num lugar só.

[![CI](https://github.com/FernandoScarabeli/uflamobile/actions/workflows/ci.yml/badge.svg)](https://github.com/FernandoScarabeli/uflamobile/actions/workflows/ci.yml)
[![Versão](https://img.shields.io/github/v/release/FernandoScarabeli/uflamobile?label=vers%C3%A3o)](https://github.com/FernandoScarabeli/uflamobile/releases/latest)
[![Android 8 ou mais novo](https://img.shields.io/badge/Android-8%2B-0B6640)](#instalar)
[![Licença MIT](https://img.shields.io/badge/licen%C3%A7a-MIT-0B6640)](LICENSE)

<table>
  <tr>
    <td valign="top"><img src="docs/images/inicio.png" alt="Tela Início, com a próxima aula, a próxima refeição do RU e as atividades" width="200"></td>
    <td valign="top"><img src="docs/images/materia.png" alt="Tela de uma matéria, com as notas, quanto tirar na última prova e as faltas" width="200"></td>
    <td valign="top"><img src="docs/images/atividades.png" alt="Tela Atividades, com provas e entregas separadas por data" width="200"></td>
    <td valign="top"><img src="docs/images/aulas.png" alt="Tela Aulas, com o horário do dia e as salas" width="200"></td>
  </tr>
</table>

\*Dados fictícios.

## Por que existe

**Sua vida na UFLA, numa tela só.**

Chega de abrir dois sites, caçar matéria por matéria e fazer conta na mão pra saber se vai passar. O UFLAmobile faz isso por você: quanto falta tirar, quantos dias ainda dá pra faltar, qual é a próxima prova e até o que tem no RU.

Você abre o app e já sabe. O resto do tempo é seu.

## O que faz

- **Notas sem calculadora.** Veja quanto você já tem e quanto precisa tirar no que falta.
- **Faltas sob controle.** Saiba quantos dias ainda pode faltar em cada matéria, com alerta na tela quando o limite está perto.
- **Nenhum prazo esquecido.** Provas, entregas e materiais num lugar só. Dá pra criar, editar e apagar.
- **A próxima aula sempre à vista.** Horário da semana, com sala, e um widget na tela inicial.
- **O RU no bolso.** Cardápio do dia, seus créditos e um aviso quando sai cardápio novo.
- **Avisos que importam.** Nota nova, entrega nova, data mudada e o que é pra amanhã.
- **Seu curso de ponta a ponta.** Quanto já foi, quanto falta e o seu CRA.
- **Funciona sem internet.** O app abre com os últimos dados baixados.

## Privacidade

**Seus dados são seus, e ficam com você.**

- **Direto com a UFLA.** O app conversa só com o SIG e o Campus Virtual. Nada passa por servidor nosso, porque ele nem existe.
- **Senha protegida.** Ela fica só no seu celular, criptografada.
- **Sem anúncio e sem rastreio.** Ninguém acompanha o que você faz no app.
- **Só leitura.** O app nunca altera nada no SIG nem no Campus Virtual.
- **Saiu, apagou.** Ao sair, a senha e os dados baixados somem do aparelho. Só fica o que você marcou ou editou, pra quando você voltar.

O código é aberto: qualquer pessoa pode conferir.

## Instalar

Precisa de Android 8 ou mais novo.

1. Baixe o arquivo `.apk` da [última versão](https://github.com/FernandoScarabeli/uflamobile/releases/latest).
2. Abra o arquivo no celular e permita a instalação quando o Android pedir.
3. Entre com o mesmo usuário e senha do SIG.

## Compilar

Você precisa do JDK 21 e do Android SDK. O jeito mais fácil é abrir a pasta no Android Studio.

No terminal, defina `ANDROID_HOME` com a pasta do Android SDK e rode:

```sh
git clone https://github.com/FernandoScarabeli/uflamobile.git
cd uflamobile
./gradlew assembleDebug
```

No PowerShell, troque `./gradlew` por `.\gradlew`. O APK sai em `app/build/outputs/apk/debug/app-debug.apk`. Com um celular ou emulador conectado, `./gradlew installDebug` instala direto.

## Variáveis de ambiente

O app não usa nenhuma. Estas são só pra quem desenvolve:

| Variável | Obrigatória | Pra que serve |
|---|---|---|
| `ANDROID_HOME` | Só no terminal | Pasta do Android SDK. O Android Studio configura sozinho. |
| `SYLLABUS_DIR` | Não | Pasta com PDFs reais de planos de ensino, pra conferir o leitor. O resultado sai em `app/build/syllabus.txt`. |
| `SIG_PAGES_DIR` | Não | Pasta com páginas salvas do SIG, pra conferir o leitor. O resultado sai em `app/build/sig.txt`. |

Páginas e planos reais têm dados pessoais. Deixe essas pastas fora do repositório.

## Como funciona

```mermaid
flowchart LR
    SIG[SIG<br>HTML e PDF] --> Repo[StudentRepository]
    CV[Campus Virtual<br>API do Moodle] --> Repo
    Repo <--> Local[(Dados no celular)]
    Repo --> VM[ViewModel] --> UI[Telas]
    Repo --> Widget
    Job[Checagem de hora em hora] --> Repo
    Job --> Notif[Notificações]
```

O SIG não tem API: as notas saem do HTML das páginas, e as provas, do PDF do plano de ensino. Se o SIG mudar uma página, a leitura pode quebrar até o app ser corrigido.

```text
app/src/main/java/io/github/fernandoscarabeli/uflamobile/
├── data/            SIG, Campus Virtual, plano de ensino e dados salvos
├── domain/          regras de nota, falta, aula e atividade
├── notifications/   avisos e checagem em segundo plano
├── ui/              telas, componentes e tema
└── widget/          próxima aula na tela inicial do celular
```

As regras e as decisões estão no [SPEC.md](SPEC.md). O visual e os textos, no [docs/design.md](docs/design.md).

## Testes

```sh
./gradlew spotlessCheck lintDebug testDebugUnitTest
```

Os testes rodam no PC, sem celular e sem acessar a UFLA. As páginas usadas neles são fictícias.

## Como contribuir

Leia o [CONTRIBUTING.md](CONTRIBUTING.md). Falha de segurança vai pelo [SECURITY.md](SECURITY.md), nunca por issue.

## Licença

[MIT](LICENSE). A fonte e os ícones têm licença própria, em [docs/licenses](docs/licenses/README.md).
