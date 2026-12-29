# Design

A direção é "placa de campus": as placas verdes de sinalização da universidade, com fonte Overpass e ícones Solar (outline).

## Cores

| Papel | Claro | Escuro |
|---|---|---|
| Fundo | `#F3F3F0` | `#1C1C1D` |
| Card | `#FFFFFF` | `#262627` |
| Borda | `#E2E3DE` | `#343436` |
| Barra de navegação | `#FFFFFF` | `#222223` |
| Texto | `#121412` | `#EDEDED` |
| Texto secundário | `#5C605B` | `#A6A6A8` |
| Texto terciário (contagem, horário) | `#6B6F69` | `#8D8D90` |
| Placa | `#0B6640` | `#11724A` |
| Destaque (texto e ícone) | `#0B6640` | `#7FD9A8` |
| Pílula | `#D6EADD` | `#2B3F34` |
| Atenção | `#9A5300` (barra `#C26A00`) | `#F0B35A` |
| Erro | `#B3261E` | `#F2B8B5` |

O tema segue o celular, e em Meu perfil dá pra fixar Claro ou Escuro.

O modo escuro é cinza neutro, nunca quase preto nem esverdeado. A lista completa está em `ui/theme/Color.kt`, e um teste garante contraste de 4,5 em todo texto.

## Movimento

Os tempos e curvas ficam em `ui/theme/Motion.kt`. Tela nova usa o que já existe ali.

- Curva: `cubic-bezier(0.23, 1, 0.32, 1)`. O que desliza de um lugar pro outro (pílula da barra e dos filtros) usa `cubic-bezier(0.77, 0, 0.175, 1)`.
- Troca de tela em 280 ms: a antiga some primeiro e a nova entra andando um pouco. Entre abas, o lado segue a ordem da barra; abrir vem da direita e voltar, da esquerda.
- O formulário sobe e a barra de baixo desce.
- Filtro, dia da semana e carregamento trocam com `AnimatedSwap`, igual às telas.
- Interface abaixo de 300 ms. Toque: escala 0,97 em 160 ms.
- Em Matéria e Meu perfil, as barras enchem em 450 ms, só na primeira vez que a tela abre. Na lista de Notas já aparecem cheias.
- Atualizar gira enquanto busca e termina a volta. O que está carregando pulsa.
- Lista não entra item por item: o app abre várias vezes por dia e isso faria esperar.
- Rolagem com `appScroll`, que desliza por mais tempo que o padrão do Android.
- O app não toca som de clique.
- Com "remover animações" ligado, nada se move, fora a rolagem.

## Acessibilidade

- Alvo de toque com 48 dp ou mais e texto em `sp`.
- Botões com ícone e texto.
- Cor nunca é o único sinal.

## Textos

Pouco texto, sem frase explicativa nem tom de conversa. Nunca junte informações com "·": use espaço, vírgula ou outra linha. As frases são um conjunto fixo, só os valores mudam.

| Onde | Frases |
|---|---|
| Prazos | "Hoje {hh:mm}" · "Amanhã {hh:mm}" · "{Dia} {dd/mm} {hh:mm}" |
| Aulas | "Sua próxima aula" · "Sua aula agora" · "Até {hh:mm}" · "Acaba em {n} min" · "Em {n} min" · "Em {n} dias" · "{Dia}, até {hh:mm}" · "{n} min" · "Online" · "Sem aulas à vista" · "Aproveite o descanso" |
| Atualização | "Atualizado {hh:mm}" · "Atualizando…" |
| Conexão | "Sem conexão com o {SIG ou Campus Virtual}" · "{SIG ou Campus Virtual} fora do ar" · "Não deu pra ler tudo no {SIG ou Campus Virtual}" · "Campus Virtual recusou o login" · "Tentar de novo" |
| Sessão | "Sessão expirada" · "Abrir o SIG" |
| Login | "Entrar" · "Entrando…" · "Usuário ou senha incorretos" · "Senha não foi salva no celular" |
| Faltas | "Pode faltar mais {n} dias" · "Não pode mais faltar" · "Passou do limite" · "Falta marcada em {dd/mm}" · "Falta desmarcada em {dd/mm}" · "Desfazer" |

Nas listas de matérias aparecem só nome, pontos e barra. "Tirar {x} em {atividade}" só existe no destaque da tela Matéria.

## Cabeçalho

- As seis abas (Início, Notas, Aulas, Atividades, Faltas e RU) usam o mesmo: "Atualizado {hh:mm}", o título e o botão Atualizar. Só o Início tem mais um botão, o de Meu perfil.
- Na barra de baixo, só a aba aberta mostra o nome. O leitor de tela lê o de todas.
- Se um site falhar, o aviso é um cartão logo abaixo, igual em todas. O título não muda de lugar.
- Tela aberta a partir de outra tem Voltar e o título embaixo.
- O conteúdo começa 20 dp abaixo do cabeçalho.

## Telas

### Login

- Campus desenhado em faixas (serra, caixa d'água, pavilhões, as duas "naves", ipês e estrada, no traço do letreiro) com um painel embaixo e o letreiro "UFLA mobile". Sem título nem slogan. O desenho é igual no claro e no escuro.
- Campos Usuário e Senha. O usuário é a parte do e-mail antes do `@`.
- "É o login da UFLA?" abre um painel curto:
  - "Sim, o mesmo do SIG"
  - "Sua senha fica no seu celular / Guardada com criptografia"
  - "O app não tem servidor / Ele fala direto com o SIG e o Campus Virtual"
  - "App não oficial / Feito por aluno, sem ligação com a UFLA"
  - Botão "Entendi"

### Início

- Placa verde com a aula de agora ou a próxima, dois atalhos e até 3 atividades com data. Nota fica só em Notas.
- Os atalhos são "Marcar falta", que abre o painel ali mesmo, e "Nova atividade", que abre o formulário. Atalho faz uma ação: pra trocar de tela já existe a barra.
- A placa tem o filete claro por dentro, o código e a turma embaixo do nome, e a sala e a hora com o mesmo peso. Durante a aula, uma barra mostra o andamento e a hora vira quanto falta.
- Sem aula no horário do SIG, como nas férias, entra a praia com "Sem aulas à vista". Se o horário nunca foi lido, não aparece nada.

### RU

- Aba com garfo e faca. O cartão do Início também leva pra ela. Abre sempre na próxima refeição: até as 13h é o almoço, até as 19h o jantar. O prato principal aparece já no Início, porque é o que mais importa.
- A placa verde tem os créditos. "Comprar" abre o SIG no navegador, porque o app só lê. Sem cadastro no RU, a placa não aparece.
- Na semana, ponto é dia com cardápio. As setas trocam de semana.
- A ordem é prato principal, vegetariano e vegano, guarnição, salada e base. Se o vegetariano e o vegano forem iguais, viram uma linha só. Dia com uma refeição só não mostra a escolha.

### Notas e Matéria

- Grupos "Em aberto", "Passou", "Sem nota" e "Não passou", com filtro. "Não passou" só existe com a nota final no SIG.
- "Novo" aparece por 3 dias a partir da data em que o SIG diz que a nota saiu.
- "Tirar {x} em {atividade}" só quando falta uma avaliação. Com mais de uma, "Tirar {x} em média no que falta".
- Quem não alcança mais os 60 vê a data da avaliação adicional, quando o plano de ensino informa.

### Faltas

- A aba lista as matérias, com faltas, limite, créditos e quanto ainda dá pra faltar. As mais críticas ficam em cima.
- Um traço por dia do limite. Verde é tranquilo, laranja é a partir de 75% do limite e vermelho é no limite. Quem passou tem a linha toda vermelha. Laranja e vermelho têm ícone e texto.
- Tocar na matéria mostra quantas vieram do SIG e os dias marcados. Sem falta, não há o que abrir.
- "Marcar falta" abre um painel por cima da lista (matérias e depois dias) ou da Matéria (só o dia).
- Dá pra marcar várias matérias de uma vez. O segundo passo mostra os dias de cada uma, com a última aula já escolhida, e o "Desfazer" vale pra todas.
- Escolha única tem bolinha; a que aceita várias tem quadradinho.
- Sugere os 3 últimos dias com aula que ainda não estão marcados. "Outro dia" abre o calendário, só até hoje.
- Os dias marcados aparecem na lista e na Matéria, e tocar num deles desmarca. Marcar e desmarcar mostram "Desfazer".

### Aulas

- Faixa da semana em cima e as aulas do dia escolhido embaixo. A aba sempre abre em hoje.
- Hoje, a aula que já acabou fica apagada e a que está acontecendo mostra quanto falta. Aula online fica fora disso, porque não tem hora marcada.
- A placa verde do Início abre o dia da aula, mesmo que seja na outra semana. "Hoje" volta.

### Atividades

- Dois segmentos: "Provas e entregas" (lista única por data) e "Materiais" (novos e por matéria).
- Placa de data: verde é prova, clara é entrega, laranja é entrega de hoje ou amanhã, vermelha é atrasada, tracejada é sem data.
- A lista vem em blocos: "Atrasadas", "Esta semana" (até domingo), "Semana que vem", "Depois" e "Sem data".
- O mesmo trabalho no SIG e no Campus Virtual, com o mesmo nome e matéria, vira um item só: valor do SIG, prazo e envio do Campus Virtual.
- Tocar abre os detalhes. Item sem data vai direto pro formulário, com as datas que o plano ou o SIG citam.
- O valor que vem do SIG não é editável, porque a conta da nota usa ele.
- Se a origem mudar uma data que o aluno editou, aparece "Mudou", com "Usar {data}" e "Manter {data}".
- Prova vai pra "Feitas" quando a data passa ou a nota sai. Entrega, quando foi enviada ou tem nota.
- Entrega com prazo vencido fica "Atrasada" só se o Campus Virtual disser que não foi enviada. Sem essa informação, vai pra "Feitas".
- Quando a nota final da matéria sai no SIG, tudo dela vai pra "Feitas". A que não foi enviada mostra "Não enviada" em vermelho.
- Trabalho entregue pelo colega ou em papel: "Já entreguei", nos detalhes, leva pra "Feitas" como "Entregue". Dá pra desfazer na hora ou depois, em "Desmarcar entrega". Se o Campus Virtual confirmar o envio, vale o que ele diz.
- Questionário aparece enquanto está aberto e some depois: o Campus Virtual só lista o que falta fazer.
- Apagados vão pra "Apagadas", com "Restaurar". Logo após apagar, aparece "Desfazer".
- Material abre no navegador. Link externo abre direto, sem passar pelo login do Campus Virtual.

### Meu perfil

- Abre pelo botão no topo do Início, com Voltar.
- Nome, período e matrícula, a placa verde do curso, o que falta, o CRA, as notificações, o tema e Sair, que pede confirmação.
- A porcentagem é a que o SIG calcula, arredondada pra baixo. As horas somam obrigatórias, eletivas e estágio, sem contar o que passa do exigido num grupo.
- "Faltam" já desconta o que o aluno está cursando. Se o resto todo está em andamento, a linha mostra "Cursando". Só vira "Feito" quando o SIG conta como concluído.
- O CRA mostra os 6 últimos semestres (3 com letra grande).
- Da página de dados do aluno, o app lê só a previsão de formatura.

### Notificações

- O Android desenha. O app escolhe o U branco no círculo verde, o título e uma linha.
- Novidades: "Saiu nota: {avaliação} / {x} em {matéria}", "Saiu a nota final", "Entrega nova: {nome} / {matéria}, até {data}" e "Data mudou: {nome} / {matéria}, agora {data}". Várias de uma vez viram "{n} novidades", com a lista.
- Senha recusada pelo SIG numa checagem: "Entre de novo / O SIG recusou a senha salva", uma vez.
- Lembretes: "Amanhã: {nome} / {matéria}, vale {x} pts" ou ", até {hh:mm}".
- Na tela bloqueada de quem esconde conteúdo sensível, só "Saiu nota", sem valor nem matéria.
- Tocar em nota abre a Matéria. Entrega e prova abrem Atividades.
- Cardápio do RU tem um aviso próprio, com o prato no título. Se saiu só o jantar, abre no jantar. Vários dias viram um aviso só, que abre no primeiro.
- A permissão é pedida depois do primeiro carregamento, uma vez. Depois, só se o aluno ligar um aviso em Meu perfil.

### Widget

- A placa verde do Início na tela inicial do celular. O largo tem tudo que ela tem; o quadrado e a faixa ficam com nome, código, sala e hora. Nome comprido tira o código do quadrado e a linha de baixo do largo. Na faixa e no compacto, o nome comprido fica numa linha só, com letra fixa, e termina em "...". Abaixo de 300 dp de largura, a faixa vira o compacto: a hora toma o lugar de "Sua próxima aula".
- Durante o dia: "Sua próxima aula … Hoje 17:00", "Sua aula agora … Até 18:40" e, depois da última, "Amanhã 19:00". Aula online não entra.
- Sem aula, mostra a praia do Início. Atrás do texto é sempre verde liso, e o desenho aparece aos poucos pra direita e pra baixo dele. Antes do Android 12 fica só o texto. Sem login, diz isso no lugar da matéria. Tocar abre o app.
- Usa a fonte do sistema, porque o Android não aceita fonte do app em widget. A letra cresce só até onde cabe.
- A troca pode atrasar até 10 minutos. Na hora exata, o app precisaria de uma permissão a mais.

## Teste do Cafezinho

Toda tela precisa ser usável por alguém de primeira, sem explicação. Antes de entregar, avalie clareza, navegação, hierarquia, retorno (feito, carregando, erro), consistência, prevenção de erros e autonomia. Não presuma que a pessoa conhece jargão, como "ANP", "A3" ou arredondamento. Liste os problemas com gravidade, justificativa, solução e prioridade.
