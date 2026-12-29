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
    <td valign="top"><img src="docs/images/inicio.png" alt="Tela Início, com a próxima aula, as matérias em aberto e as atividades" width="200"></td>
    <td valign="top"><img src="docs/images/materia.png" alt="Tela de uma matéria, com as notas, quanto tirar na última prova e as faltas" width="200"></td>
    <td valign="top"><img src="docs/images/atividades.png" alt="Tela Atividades, com provas e entregas separadas por data" width="200"></td>
    <td valign="top"><img src="docs/images/aulas.png" alt="Tela Aulas, com o horário do dia e as salas" width="200"></td>
  </tr>
</table>

As telas acima usam uma aluna e notas inventadas.

> Projeto feito por aluno, sem ligação com a UFLA.

## Por que existe

Pra saber quanto falta pra passar, quantas faltas ainda pode ter ou quando é a próxima prova, o aluno entra em dois sites, abre matéria por matéria e faz a conta na mão. O app faz isso sozinho.

## O que faz

- Mostra as notas de cada matéria e quanto tirar no que falta.
- Junta as faltas do SIG com as que você marca, contra o limite.
- Lista provas, entregas e materiais. Você pode criar, editar e apagar.
- Mostra o horário da semana, com sala, e a próxima aula num widget.
- Avisa nota nova, entrega nova, data mudada e o que é pra amanhã.
- Mostra o cardápio do RU e seus créditos, e avisa quando sai cardápio novo.
- Mostra o andamento do curso e o CRA.
- Abre sem internet, com os últimos dados baixados.

O app só lê: nunca altera nada no SIG nem no Campus Virtual.

## Privacidade

- O app fala só com `sig.ufla.br` e `campusvirtual.ufla.br`. Não há servidor do projeto, anúncio nem analytics.
- A senha fica só no celular, cifrada com o Android Keystore.
- Sair apaga a senha, a sessão e os dados baixados. O que você marcou ou editou fica no aparelho e volta se você entrar de novo.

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

## Exemplos

O que o app recebe e o que ele mostra:

| Entra | Sai | Conta |
|---|---|---|
| Quatro provas de 25 pontos, com notas 70, 61 e 42 nas três primeiras | "Tirar 65 em Prova 4" | Você tem 43,25. A UFLA arredonda a nota final, então 59,5 já passa: faltam 16,25 de 25. |
| Matéria de 4 créditos | Limite de 8 dias de falta | 2 dias por crédito |
| 2 horas-aula de falta no SIG | 1 dia de falta | 2 horas-aula por dia de aula |

O leitor de planos de ensino também roda no PC, com os seus PDFs:

```sh
SYLLABUS_DIR=/caminho/dos/planos ./gradlew testDebugUnitTest --tests '*RealSyllabusTest'
```

O resultado sai em `app/build/syllabus.txt`, com o nome, o peso e a data de cada avaliação.

## Variáveis de ambiente

O app não usa nenhuma. Estas são só pra quem desenvolve:

| Variável | Obrigatória | Pra que serve |
|---|---|---|
| `ANDROID_HOME` | Só no terminal | Pasta do Android SDK. O Android Studio configura sozinho. |
| `SYLLABUS_DIR` | Não | Pasta com PDFs reais de planos de ensino, pra conferir o leitor. |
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

## Próximos passos

- Extrato de créditos do RU
- Publicação em loja

Ideias e problemas vão nas [issues](https://github.com/FernandoScarabeli/uflamobile/issues).

## Como contribuir

Leia o [CONTRIBUTING.md](CONTRIBUTING.md). Falha de segurança vai pelo [SECURITY.md](SECURITY.md), nunca por issue.

## Licença

[MIT](LICENSE). A fonte e os ícones têm licença própria, em [docs/licenses](docs/licenses/README.md).
