# Incongruências do backend vistas pelo front

Notas de contrato que o `check:contrato` não alcança. O backend não foi alterado.

## Contato do cliente — DTO do @Valid diferente do Swagger

Nota ao backend. Nada foi alterado no controller, no YAML nem no schema gerado. `ClienteController.ContatoRequest` (`nome`, `cargo`, `email` e `telefone` com `@NotBlank`; `principal` é `Boolean`) valida `PUT /api/v1/clientes/{id}/contatos` e o item `contatos` de `POST /api/v1/clientes`. O YAML e o `GET /v3/api-docs` publicam um único `ContatoRequest`, o de `ContaController` (`PUT /api/v1/me/contato`), só com `email` e `telefone`. Os dois documentos concordam entre si. `check:contrato` compara rota, método e a lista `required`, então essa diferença não aparece.
