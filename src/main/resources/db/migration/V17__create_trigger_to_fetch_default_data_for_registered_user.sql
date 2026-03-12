CREATE OR REPLACE FUNCTION fn_initialize_user_data()
    RETURNS TRIGGER AS
$$
BEGIN
    -- 1. Дефолтный счет
    INSERT INTO accounts (user_id, name, type, currency_id, current_balance,
                          include_in_total_balance, default_account, savings_account, archive_account)
    VALUES (NEW.id, 'Наличные', 0, 'BYN', 0, TRUE, TRUE, FALSE, FALSE);

    -- 2. Привязываем дефолтные категории
    INSERT INTO categories (id, name, author_id, icon_id, color_id, for_income, for_outcome, mandatory_outcome)
    SELECT gen_random_uuid(),
           d.name,
           NEW.id,
           d.icon_uuid,
           c.name,
           d.inc,
           d.out,
           d.mand
    FROM (VALUES ('Транспорт', '550e8400-e29b-41d4-a716-446655440001'::uuid, 'Sand Yellow', FALSE, TRUE, FALSE),
                 ('Алкоголь', '550e8400-e29b-41d4-a716-446655440002'::uuid, 'Amber Orange', FALSE, TRUE, FALSE),
                 ('Путешествия', '550e8400-e29b-41d4-a716-446655440003'::uuid, 'Deep Blue', FALSE, TRUE, FALSE),
                 ('Возврат', '550e8400-e29b-41d4-a716-446655440004'::uuid, 'Emerald Green', TRUE, FALSE, FALSE),
                 ('Семья', '550e8400-e29b-41d4-a716-446655440025'::uuid, 'Rose Pink', FALSE, TRUE, TRUE),
                 ('Документы', '550e8400-e29b-41d4-a716-446655440006'::uuid, 'Slate Gray', FALSE, TRUE, TRUE),
                 ('Жилье', '550e8400-e29b-41d4-a716-446655440007'::uuid, 'Midnight Navy', FALSE, TRUE, TRUE),
                 ('Питомцы', '550e8400-e29b-41d4-a716-446655440008'::uuid, 'Warm Brown', FALSE, TRUE, FALSE),
                 ('Доставка', '550e8400-e29b-41d4-a716-446655440009'::uuid, 'Sky Blue', FALSE, TRUE, FALSE),
                 ('Фастфуд', '550e8400-e29b-41d4-a716-446655440010'::uuid, 'Amber Orange', FALSE, TRUE, FALSE),
                 ('Интернет', '550e8400-e29b-41d4-a716-446655440011'::uuid, 'Deep Blue', FALSE, TRUE, TRUE),
                 ('Кино', '550e8400-e29b-41d4-a716-446655440012'::uuid, 'Amethyst Purple', FALSE, TRUE, FALSE),
                 ('Здоровье', '550e8400-e29b-41d4-a716-446655440026'::uuid, 'Vivid Red', FALSE, TRUE, TRUE),
                 ('Зарплата', '550e8400-e29b-41d4-a716-446655440020'::uuid, 'Emerald Green', TRUE, FALSE, FALSE),
                 ('Прочее', '550e8400-e29b-41d4-a716-446655440015'::uuid, 'Graphite', TRUE, TRUE, FALSE))
             AS d(name, icon_uuid, color_name, inc, out, mand)
             JOIN colors c ON c.name = d.color_name;

    -- 3. Привязываем только те места, где is_default = TRUE
    INSERT INTO user_places (user_id, place_id)
    SELECT NEW.id, id
    FROM places
    WHERE is_default = TRUE;

    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- Пересоздание триггера
DROP TRIGGER IF EXISTS tr_after_user_registration ON users;
CREATE TRIGGER tr_after_user_registration
    AFTER INSERT
    ON users
    FOR EACH ROW
EXECUTE FUNCTION fn_initialize_user_data();