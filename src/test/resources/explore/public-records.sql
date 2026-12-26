INSERT INTO users (id, username, nickname, social_provider, oauth_id, created_at, updated_at)
VALUES (251, 'exp25a', 'maker', 'GOOGLE', 'exp25a', NOW(), NOW()),
       (252, 'exp25b', 'reader', 'GOOGLE', 'exp25b', NOW(), NOW());

INSERT INTO record (id, user_id, title, description, record_type, result_type, category,
                    is_public, status, share_key, view_count, created_at, updated_at)
VALUES (251, 251, '탐색 캐릭터', NULL, 'PRODUCTION', 'IMAGE', 'IMAGE_CHARACTER', TRUE, 'PUBLISHED', UUID(), 3, '2026-01-01', NOW()),
       (252, 251, '영상', '탐색 샘플', 'VARIATION', 'VIDEO', NULL, TRUE, 'PUBLISHED', UUID(), 4, '2026-01-02', NOW()),
       (253, 251, '탐색 초안', NULL, 'PRODUCTION', 'IMAGE', 'IMAGE_CHARACTER', TRUE, 'DRAFT', UUID(), 10, NOW(), NOW()),
       (254, 251, '탐색 비공개', NULL, 'PRODUCTION', 'IMAGE', 'IMAGE_CHARACTER', FALSE, 'PUBLISHED', UUID(), 10, NOW(), NOW()),
       (255, 251, '탐색 포스터', NULL, 'PRODUCTION', 'IMAGE', 'IMAGE_GRAPHIC_POSTER', TRUE, 'PUBLISHED', UUID(), 10, '2025-12-31', NOW());

INSERT INTO saved_record (user_id, record_id, saved_at) VALUES (251, 251, NOW()), (252, 251, NOW()), (252, 255, NOW());
INSERT INTO tag (id, name) VALUES (251, '스케치'), (252, '스케치북');
INSERT INTO record_tag (record_id, tag_id) VALUES (251, 251), (251, 252);
INSERT INTO tool (id, name) VALUES (251, 'ExploreTool'), (252, 'VariationTool');
INSERT INTO variation_item (record_id, tool_id, variation_order) VALUES (252, 252, 1), (252, 252, 2);
INSERT INTO production_step (id, record_id, step_order) VALUES (251, 251, 1), (252, 251, 2);
INSERT INTO production_step_tool (production_step_id, tool_id) VALUES (251, 251), (252, 251);
INSERT INTO media_asset (id, storage_key, original_file_name, mime_type, file_size, media_type, upload_status, created_at, uploaded_at)
VALUES (251, 'images/card.png', 'card.png', 'image/png', 100, 'IMAGE', 'UPLOADED', NOW(), NOW());
INSERT INTO record_material (record_id, media_asset_id, material_type, material_role, display_order)
VALUES (251, 251, 'IMAGE', 'FINAL_OUTPUT', 0);
