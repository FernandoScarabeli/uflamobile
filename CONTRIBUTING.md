# Como contribuir

Correções são bem-vindas. Para funcionalidade nova, abra uma issue antes: o escopo está no [SPEC.md](SPEC.md).

## Nunca envie dados pessoais

Páginas do SIG, planos de ensino, prints com nome ou nota, senha e token não entram em issue, commit nem pull request. Para testar a leitura do SIG, crie uma página fictícia com a mesma estrutura.

## Passo a passo

1. Crie um branch a partir da `main`.
2. Faça a mudança, com teste se ela mexer em regra ou leitura de dados.
3. Rode a verificação:

   ```sh
   ./gradlew spotlessApply lintDebug testDebugUnitTest assembleDebug
   ```

4. Atualize o [CHANGELOG.md](CHANGELOG.md) se o usuário for perceber a mudança.
5. Abra o pull request.

## Padrões

- Commits no padrão [Conventional Commits](https://www.conventionalcommits.org/pt-br/), em inglês: `feat:`, `fix:`, `docs:`, `test:`, `build:`, `ci:`, `chore:`.
- Código em inglês, textos do app em português.
- Visual e textos seguem o [docs/design.md](docs/design.md).
- Dependência nova só com uso real, explicado no pull request.
