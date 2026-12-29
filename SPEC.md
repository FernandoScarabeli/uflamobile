# UFLAmobile: especificação da v0.1.0

## Objetivo

App Android não oficial que junta, num lugar só, o que o aluno da UFLA hoje procura em dois sites: o SIG (notas, faltas, horário, planos de ensino) e o Campus Virtual (entregas e materiais).

**Problema:** pra saber quanto falta pra passar, quantas faltas ainda pode ter ou quando é a próxima prova, o aluno entra em dois sistemas, abre matéria por matéria e faz a conta na mão.

**Pra quem:** alunos de graduação presencial da UFLA com Android 8 ou mais novo.

**Princípios**
- Sem servidor: o app fala só com `sig.ufla.br` e `campusvirtual.ufla.br`.
- A senha fica no celular, cifrada.
- Só leitura: o app nunca altera nada no SIG nem no Campus Virtual.
- Usável de primeira, sem explicação e sem jargão.

## Funcionalidades

| Tela | O que faz |
|---|---|
| **Login** | Usuário e senha do SIG. "É o login da UFLA?" abre um resumo de privacidade. |
| **Início** | Aula atual ou próxima, próxima refeição do RU e próximas atividades. |
| **RU** | Créditos, com atalho pra comprar no SIG, e cardápio por dia e refeição. |
| **Notas** | Todas as matérias com pontos e barra. Filtro: todas, ainda não passou, já passou e não lançou. |
| **Matéria** | Avaliações com peso e nota, e quanto tirar no que falta. |
| **Faltas** | Faltas do SIG junto com as marcadas pelo aluno, sem contar em dobro, contra o limite. Marcar e desfazer. |
| **Aulas** | Grade da semana com horário e sala. |
| **Atividades** | "Provas e entregas", por data, e "Materiais", por matéria. Criar, editar, apagar e restaurar. |
| **Meu perfil** | Quanto do curso já foi, o que falta em cada exigência, CRA e previsão de formatura, tudo do SIG. Sair, com confirmação. |
| **Notificações** | Nota, entrega nova e data mudada, lembrete do que é pra amanhã e cardápio do RU. |
| **Widget** | Na tela inicial do celular, a aula de agora ou a próxima, com sala e hora. |

O app abre com os últimos dados salvos e atualiza em seguida, se eles tiverem 15 minutos ou mais. O que é do curso inteiro (matriz, progresso e previsão de formatura) e os planos de ensino são lidos uma vez por dia. O SIG e o Campus Virtual atualizam separados: se um cair, o outro continua funcionando.

### Regras de negócio

- **Aprovação:** média 60. A UFLA arredonda a nota final, então o alvo real é 59,5.
- **Limite de faltas:** 2 dias por crédito (4 créditos = 8 dias). Os créditos vêm da matriz curricular, nunca do horário.
- **Aviso de faltas:** atenção a partir de 75% do limite. No limite, não dá mais pra faltar; acima dele, passou do limite.
- **Faltas do SIG:** vêm em horas-aula. O app conta 2 horas-aula como 1 dia, e hora que sobra conta como dia inteiro.
- **Falta marcada e lançada:** o SIG só informa o total por avaliação, sem os dias. Até a data da última avaliação lançada, vale o maior número entre o do SIG e o marcado. As marcadas depois somam.
- **Falta marcada:** no máximo uma por dia em cada matéria.
- **Provas:** nomes, pesos e datas vêm do PDF do plano de ensino. O app só afirma a data quando o cronograma aponta um único dia. Senão, aparece "Sem data", com sugestões quando houver. A data que o professor digita no SIG entra só como sugestão, porque nem sempre bate com o plano.
- **Edições do aluno têm prioridade:** item editado ou apagado nunca é sobrescrito. Se o plano mudar, o app mostra "Mudou" e o aluno escolhe a data.
- **Feitas e atrasadas:** prova vai pra "Feitas" quando a data passa ou a nota sai. Entrega, quando foi enviada, tem nota ou o aluno marca "Já entreguei", porque o Campus Virtual não avisa quando um colega envia uma tarefa individual pelo grupo. Prazo vencido vira "Atrasada" quando o Campus Virtual diz que falta enviar. Com a nota final da matéria no SIG, tudo dela vai pra "Feitas".
- **Login recusado:** só a recusa do SIG volta pro Login, e a senha salva é apagada, pra não insistir com ela e bloquear a conta. Se foi em segundo plano, chega o aviso "Entre de novo". A recusa do Campus Virtual vira um aviso na tela.
- **Segundo plano:** de hora em hora, com internet e bateria, o app lê só notas e entregas e avisa o que mudou. Das 23h às 7h não faz nada. O horário é aproximado, porque quem decide é o Android. Sair para a checagem, e desligar "Novidades" ou "Cardápio do RU" para a parte de cada um.
- **Cardápio do RU:** vem de uma página pública do SIG, um pedido por dia, sem login. O RU costuma lançar só o do dia, então a checagem olha hoje e amanhã, e o resto da semana só se amanhã já saiu. Dia com almoço e jantar já salvos não é pedido de novo na checagem. O aviso traz o que saiu e abre na refeição certa. Refeição que já acabou não avisa. Dia que o app não consegue ler é pulado, sem perder os outros nem o que já estava salvo dele.
- **Próxima refeição:** o almoço vale até as 13h e o jantar até as 19h, que é quando a entrada fecha nos dias úteis.
- **Pratos:** o RU digita à mão, às vezes com tradução pro inglês. O app tira a tradução, mas na dúvida mantém o texto, porque pode ser ingrediente de quem tem alergia.
- **Lembrete:** a partir das 18h, uma vez por dia, com o que já está salvo. Entrega enviada não entra.
- **Sair:** apaga senha, sessão e dados baixados. Faltas marcadas, entregas marcadas e edições ficam no aparelho, ligadas ao usuário, e só aparecem se ele entrar de novo.

### Estados de toda tela

Carregando, com dados, vazio, sem conexão (com os dados salvos), SIG fora do ar e sessão expirada.

### Fora da v0.1.0

RU e cardápio (entram na próxima versão), extrato de créditos do RU, iPhone e publicação em loja.

## Tecnologias

| Escolha | Motivo |
|---|---|
| Kotlin 2.5 e Jetpack Compose (Material 3) | Padrão atual do Android. |
| AGP 9.5, Gradle 9, JDK 21 | Versões estáveis atuais. |
| `minSdk` 26, `compileSdk` 37 | O 26 traz `java.time` sem biblioteca extra. |
| Navigation Compose | Navegação oficial, com botão voltar e estado das abas. |
| OkHttp | Cookies e formulários, necessários pro login do SIG. |
| jsoup | O SIG não tem API: os dados saem do HTML. |
| kotlinx.serialization | JSON do Moodle e dados salvos. |
| DataStore | Um só mecanismo pra dados baixados, faltas marcadas e edições. São poucos dados, então banco (Room) seria excesso. |
| JobScheduler | Checagem em segundo plano com o que já vem no Android, sem biblioteca. |
| Android Keystore (AES-GCM) | Cifra a senha. Substitui `EncryptedSharedPreferences`, descontinuada pelo Google. |
| PdfBox-Android | Extrai o texto do plano de ensino no próprio celular, em segundo plano, e roda também nos testes do PC. Sem versão nova desde 2023. O ComposePdfReader, mais novo, foi descartado porque só lê o PDF de dentro de uma tela. |
| JUnit, Robolectric e Roborazzi | Testes de regra e de tela no PC. As imagens geradas também servem de print no README. |
| Spotless (ktlint) e Android Lint | Formatação e análise. |

**Sem:** framework de injeção de dependência, vários módulos Gradle e analytics. O app é pequeno e não precisa.

## Estrutura

A raiz do repositório é a raiz do projeto Gradle. Código em inglês, textos do app em português.

```text
.
├── .github/                  CI, Dependabot, modelos de issue e PR
├── app/src/
│   ├── main/java/io/github/fernandoscarabeli/uflamobile/
│   │   ├── data/
│   │   │   ├── sig/          cliente e leitores do HTML do SIG
│   │   │   ├── moodle/       cliente da API do Campus Virtual
│   │   │   ├── syllabus/     leitor do PDF do plano de ensino
│   │   │   ├── local/        credenciais e dados salvos
│   │   │   └── StudentRepository.kt
│   │   ├── domain/           modelos e regras (notas, faltas, atividades)
│   │   ├── notifications/    avisos e checagem em segundo plano
│   │   ├── widget/           próxima aula na tela inicial
│   │   └── ui/
│   │       ├── theme/        cores, tipografia e movimento
│   │       ├── components/
│   │       └── login/ home/ restaurant/ grades/ subject/ absences/ schedule/ activities/ profile/
│   └── test/                 testes, páginas fictícias e imagens de tela
├── docs/                     design e imagens do README
└── gradle/libs.versions.toml
```

Fluxo: `clientes → StudentRepository → ViewModel → tela`. A pasta `domain/` não depende de Android nem de rede.

## Privacidade no repositório

- Páginas reais do SIG, planos de ensino reais e a foto atual do campus (direitos reservados) não entram no Git, nem no histórico.
- A chave de assinatura do APK e as senhas dela não entram no Git.
- Os testes usam páginas fictícias com a mesma estrutura das reais.
- A conferência com páginas reais roda só na máquina do desenvolvedor, lendo uma pasta fora do repositório.
- O fundo do Login é um desenho original do campus, sem foto de terceiros.
- A fonte Overpass (OFL 1.1) e os ícones Solar (CC BY 4.0) entram com crédito em `docs/licenses/`.
- O app e o README avisam que o projeto não é oficial.

## Etapas

1. **Base:** projeto Gradle, formatador, lint, CI e arquivos do repositório.
2. **Prova do PDF:** ler 5 planos reais com o PdfBox-Android e conferir nome, peso e data de cada avaliação.
3. **Regras e dados:** domínio, SIG, Moodle, plano de ensino e armazenamento, com testes.
4. **Tema e componentes:** claro e escuro, conforme o Figma.
5. **Telas:** Login, Início, Notas, Matéria, Faltas, Aulas e Atividades. Cada desenho é aprovado antes do código.
6. **Publicação:** README, revisão de segredos, GitHub e release com APK assinado e SHA-256.

## Pronto quando

- [ ] As 7 telas funcionam com uma conta real num celular Android.
- [ ] Cada tela tem todos os estados listados acima, em claro e escuro.
- [x] Sem internet, o app abre com os últimos dados.
- [ ] Notas, faltas e horário conferem com o SIG.
- [x] O leitor de planos acerta nomes e pesos nos planos reais de teste, e não inventa data.
- [x] Edições e exclusões sobrevivem a uma atualização.
- [ ] Alvos de toque têm 48 dp ou mais, e o app respeita fonte grande e "remover animações".
- [ ] A senha não aparece em log, backup nem em texto puro no aparelho.
- [ ] Formatador, lint, build e testes passam no PC e no CI.
- [x] Não há segredo, dado pessoal nem a foto em nenhum commit.
- [x] Um clone novo compila seguindo só o README.
- [ ] A release v0.1.0 está publicada com o CI verde, o APK assinado e o SHA-256 dele.
- [ ] O APK baixado da release instala e abre num celular.
