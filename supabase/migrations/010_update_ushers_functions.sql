-- Atualiza as funções disponíveis para as escalas dos Obreiros.
INSERT INTO team_functions (nome, team_type_id)
SELECT requested.nome, team_types.id
FROM team_types
CROSS JOIN unnest(ARRAY[
    'Recepção 🚪',
    'Ofertas ✉️',
    'Altar 🏛️',
    'Gazofilácio ⚱️',
    'Visitantes 🤝',
    'Santa Ceia 🍇🥖'
]) AS requested(nome)
WHERE team_types.codigo = 'obreiros'
ON CONFLICT DO NOTHING;
