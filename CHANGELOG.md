# Changelog

Mudanças relevantes do projeto. O formato segue o [Keep a Changelog](https://keepachangelog.com/pt-BR/1.1.0/) e as versões seguem o [SemVer](https://semver.org/lang/pt-BR/).

## [Não lançado]

## [0.2.0] - 2026-12-29

### Adicionado

- Aba RU, com os créditos e o cardápio de cada dia, e a próxima refeição no Início.
- Aviso quando sai o cardápio do RU, que abre direto no almoço ou no jantar.
- Aba Faltas, com as faltas e o limite de cada matéria e cores de aviso perto, no limite e acima dele.
- Desenho de praia no Início e no widget quando não há aula no horário, como nas férias.

### Alterado

- Os atalhos do Início agora são Marcar falta e Nova atividade.
- Na barra de baixo, só a aba aberta mostra o nome, e Aulas tem ícone de livros.
- Meu perfil abre pelo topo do Início.
- Placa da próxima aula com código, turma, lugar e hora do fim, e com o andamento durante a aula. O widget segue o mesmo visual.
- As duas "naves" no desenho do Login.
- Mais espaço entre a barra de abas e a barra do Android.
- Reabrir o app até 15 minutos depois de atualizar não baixa tudo de novo, e o que quase nunca muda no SIG é lido uma vez por dia.
- Atualizar e trocar de aba pesam menos no celular.

### Removido

- "Em aberto" do Início. As matérias em aberto continuam em Notas.

## [0.1.0] - 2026-12-26

### Adicionado

- Notificações de nota, entrega nova e data mudada, com checagem leve de hora em hora, e lembrete de prova ou entrega na véspera.
- Escolha de tema em Meu perfil: automático, claro ou escuro.
- Transições entre telas, filtros, dias e carregamento, com o mesmo ritmo no app todo.
- Widget com a aula de agora ou a próxima, em três formatos.
- Tela Meu perfil, com o andamento do curso, o que falta, o CRA e a previsão de formatura. O Sair agora fica nela.
- Base do projeto Android, com formatador, lint, testes e CI.
- Leitura de notas, faltas, horário e planos de ensino do SIG, e de entregas e materiais do Campus Virtual.
- Nas férias, quando o SIG já virou o período e ainda não há matérias, o app mostra o período que fechou.
- Tela Atividades, com provas e entregas por data, feitas, atrasadas, apagadas e materiais. Dá pra criar, editar, apagar e restaurar.
- "Já entreguei", pra trabalho enviado por um colega ou entregue em papel.
- Tela Aulas, com a semana e o andamento da aula de agora.
- Marcar falta pelo Início, em várias matérias de uma vez, ou pela Matéria, com desfazer.
- Cabeçalho único nas abas, com o mesmo aviso quando um site falha.
- Telas Notas, com filtro por situação, e Matéria, com quanto tirar no que falta.
- Tela Início, com a próxima aula, as matérias em aberto e as próximas atividades, e navegação entre as abas.
- Tela de Login, com os estados de senha errada, sem conexão, SIG fora do ar e sessão expirada.
- Tema claro e escuro, componentes visuais e ícone do app.

[Não lançado]: https://github.com/FernandoScarabeli/uflamobile/compare/v0.2.0...HEAD
[0.2.0]: https://github.com/FernandoScarabeli/uflamobile/compare/v0.1.0...v0.2.0
[0.1.0]: https://github.com/FernandoScarabeli/uflamobile/releases/tag/v0.1.0
