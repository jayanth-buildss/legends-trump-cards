-- Forward-only migration: introduce the single unified LEGENDS deck without dropping existing games or rooms.
INSERT INTO decks (code, name, description, active)
VALUES ('LEGENDS', 'Legends', 'Unified 2026 ODI Edition legends deck', TRUE)
ON CONFLICT (code) DO UPDATE SET active = TRUE, description = EXCLUDED.description;

INSERT INTO deck_cards (deck_id, legend_id, sort_order)
SELECT d.id, l.id, ROW_NUMBER() OVER (ORDER BY l.id) - 1
FROM decks d
CROSS JOIN legends l
WHERE d.code = 'LEGENDS'
  AND l.active = TRUE
ON CONFLICT (deck_id, legend_id) DO NOTHING;
