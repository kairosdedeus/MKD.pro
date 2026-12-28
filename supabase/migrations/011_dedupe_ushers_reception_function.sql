-- Unifica a função antiga "Recepção" com "Recepção 🚪" para Obreiros,
-- preservando vínculos de membros, escalas e equipes fixas.
DO $$
DECLARE
    ushers_type_id UUID;
    old_function_id UUID;
    new_function_id UUID;
BEGIN
    SELECT id INTO ushers_type_id
    FROM team_types
    WHERE codigo = 'obreiros';

    IF ushers_type_id IS NULL THEN
        RETURN;
    END IF;

    SELECT id INTO old_function_id
    FROM team_functions
    WHERE team_type_id = ushers_type_id AND nome = 'Recepção';

    SELECT id INTO new_function_id
    FROM team_functions
    WHERE team_type_id = ushers_type_id AND nome = 'Recepção 🚪';

    IF old_function_id IS NULL THEN
        RETURN;
    END IF;

    IF new_function_id IS NULL THEN
        UPDATE team_functions
        SET nome = 'Recepção 🚪'
        WHERE id = old_function_id;
        RETURN;
    END IF;

    INSERT INTO team_member_functions (team_member_id, function_id)
    SELECT team_member_id, new_function_id
    FROM team_member_functions
    WHERE function_id = old_function_id
    ON CONFLICT (team_member_id, function_id) DO NOTHING;
    DELETE FROM team_member_functions WHERE function_id = old_function_id;

    INSERT INTO schedule_member_functions (schedule_member_id, function_id)
    SELECT schedule_member_id, new_function_id
    FROM schedule_member_functions
    WHERE function_id = old_function_id
    ON CONFLICT (schedule_member_id, function_id) DO NOTHING;
    DELETE FROM schedule_member_functions WHERE function_id = old_function_id;

    INSERT INTO worship_fixed_team_members (preset_id, team_member_id, function_id, sort_order)
    SELECT preset_id, team_member_id, new_function_id, sort_order
    FROM worship_fixed_team_members
    WHERE function_id = old_function_id
    ON CONFLICT (preset_id, team_member_id, function_id) DO NOTHING;
    DELETE FROM worship_fixed_team_members WHERE function_id = old_function_id;

    INSERT INTO worship_fixed_function_assignments (team_member_id, function_id, is_always_assigned, notes)
    SELECT team_member_id, new_function_id, is_always_assigned, notes
    FROM worship_fixed_function_assignments
    WHERE function_id = old_function_id
    ON CONFLICT (team_member_id, function_id) DO NOTHING;
    DELETE FROM worship_fixed_function_assignments WHERE function_id = old_function_id;

    UPDATE worship_member_rules
    SET preferred_function_id = new_function_id
    WHERE preferred_function_id = old_function_id;

    DELETE FROM team_functions WHERE id = old_function_id;
END;
$$;
jus