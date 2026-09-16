# MKD.Pro 2.0 — Arquitetura do frontend

## Objetivo

Evoluir o MKD.Pro de forma incremental, mantendo o sistema atual em funcionamento
enquanto cada módulo é migrado para uma arquitetura simples, testável e segura.

O projeto não terá uma segunda aplicação paralela: cada rota será substituída somente
quando o respectivo módulo estiver pronto e validado.

## Convenções de idioma

- Código de negócio, componentes próprios, variáveis, tipos, casos de uso e textos de
  documentação usam português.
- Endpoints, rotas públicas, nomes físicos do banco, colunas, RPCs, payloads do Supabase
  e tipos gerados do banco permanecem em inglês, pois são contratos externos.
- A tradução entre banco e domínio ocorre exclusivamente nos mapeadores da infraestrutura.
- Nomes de bibliotecas externas não são traduzidos.
- Pastas de convenção técnica como `components`, `shared`, `ui`, `features`, `hooks`
  e `layouts` permanecem em inglês. Seus componentes, tipos, métodos e variáveis próprios
  usam português.

Exemplo:

```ts
type Usuario = { id: string; nome: string }

type UserProfileRow = Database["public"]["Tables"]["users_profile"]["Row"]

function paraUsuario(linha: UserProfileRow): Usuario {
  return { id: linha.id, nome: linha.nome }
}
```

## Estrutura alvo

```text
src/
  app/                         # composição global da aplicação
    configuracao/              # Query Client e configurações sem regra de negócio
    provedores/                # providers e limite global de erro
    rotas/                     # definição de rotas e guards

  modulos/                     # módulos de negócio isolados
    autenticacao/
    equipes/
    escalas/
    usuarios/
    louvor/
    celulas/
    audicoes/
      dominio/                 # entidades e regras puras
      aplicacao/               # casos de uso e contratos
      infraestrutura/          # repositórios e mapeadores do módulo
      apresentacao/            # páginas, componentes e hooks

  compartilhado/               # código reutilizável sem regra de módulo
    componentes/
    hooks/
    validacoes/
    tipos/
    utilitarios/

  infraestrutura/
    supabase/                  # cliente, tipos e mapeadores de dados remotos
```

Pastas vazias não são criadas antecipadamente. Elas nascem junto com o primeiro código
real do módulo para evitar uma estrutura apenas decorativa. A camada `app` já está migrada:
`Aplicacao`, `RotasPublicas`, `RotasAutenticadas`, guards e `LayoutPainel` vivem nela.

## Regras de dependência

```text
apresentacao -> aplicacao -> dominio
                    |
                    -> infraestrutura (implementa contratos)
```

- Componentes e páginas não acessam Supabase diretamente.
- Casos de uso não importam React, Zustand, React Query ou componentes.
- O domínio não conhece HTTP, Supabase, navegador ou banco de dados.
- A infraestrutura é o único local que conhece tabelas, colunas e RPCs.
- Cada módulo expõe somente sua API pública pelo arquivo `index.ts` quando necessário.

## Responsabilidade única

- Página: compõe a experiência e conecta rotas.
- Componente: renderiza e emite eventos; não decide regra de autorização.
- Hook: coordena estado de tela e chamadas de casos de uso.
- Caso de uso: executa uma intenção de negócio, por exemplo `criarEscala`.
- Repositório: consulta ou persiste dados.
- Mapeador: converte linha/payload do banco em entidade de domínio.
- Policy/guard: decide acesso de interface; nunca substitui a proteção do backend.

## Dados, estado e performance

- React Query é a fonte de verdade para dados remotos, com invalidação após mutações.
- Zustand fica restrito a sessão e estado de interface que não pertence ao servidor.
- Consultas devem selecionar apenas colunas necessárias, paginar listas e filtrar no banco.
- Um guard consulta apenas a permissão necessária; ele não deve carregar todas as equipes.
- Lazy loading é mantido por rota. Memoização só será aplicada depois de medição.
- Todo módulo novo deve prever estados de carregamento, vazio, erro e nova tentativa.

## Segurança

- O navegador usa apenas a publishable key (ou a anon key legada durante a transição).
- `service_role`/secret key nunca entra em `VITE_*`, código cliente, GitHub Pages ou Git.
- RLS e grants mínimos são a autorização real; guards protegem somente a navegação.
- Operações administrativas e qualquer operação que precise de segredo usam Edge Function ou backend.
- Cada migração SQL altera uma responsabilidade e inclui uma estratégia de validação e rollback.
- Dados públicos, como audições, serão isolados das tabelas internas e passarão por validação,
  limite de requisições e proteção antiabuso antes de serem reabertos.

## Qualidade obrigatória para módulos novos

- TypeScript estrito, sem introduzir `any`.
- Zod para entradas de formulários e contratos externos.
- Testes unitários para regras, casos de uso e mapeadores.
- Testes de interface para fluxos críticos e testes de autorização no banco antes do deploy.
- Erros registrados sem senha, token, CPF, e-mail completo ou outros dados pessoais.

## Ordem de migração

1. Fundação da aplicação e convenções — em andamento.
2. Autenticação, sessão e guards.
3. Equipes como módulo piloto.
4. Usuários e permissões.
5. Escalas e músicas.
6. Células, notificações, conteúdo e audições.
7. Migrações RLS e Edge Functions, por módulo já migrado.

## Definição de pronto por módulo

Um módulo só substitui o legado quando possui rota, caso de uso, repositório, validação,
tratamento de erro, testes mínimos e políticas de acesso documentadas.
