-- 같은 이름의 도구가 있으면 기존 ID를 유지하고 기본 제공 도구로 전환한다.
INSERT INTO tool (name, is_preset) VALUES
    -- 대화·텍스트
    ('ChatGPT', TRUE),
    ('Claude', TRUE),
    ('Gemini', TRUE),
    ('Perplexity', TRUE),
    ('Copilot', TRUE),
    ('Grok', TRUE),
    ('DeepSeek', TRUE),
    ('뤼튼', TRUE),
    ('클로바X', TRUE),
    ('Llama', TRUE),
    ('Mistral', TRUE),
    ('Qwen', TRUE),
    ('Kimi', TRUE),

    -- 이미지
    ('Midjourney', TRUE),
    ('Stable Diffusion', TRUE),
    ('DALL-E', TRUE),
    ('GPT Image', TRUE),
    ('Adobe Firefly', TRUE),
    ('Leonardo AI', TRUE),
    ('Flux', TRUE),
    ('Ideogram', TRUE),
    ('ComfyUI', TRUE),
    ('Imagen', TRUE),
    ('Nano Banana', TRUE),
    ('Whisk', TRUE),
    ('Krea', TRUE),
    ('Recraft', TRUE),
    ('Magnific', TRUE),
    ('Seedream', TRUE),
    ('Photoroom', TRUE),

    -- 영상
    ('Sora', TRUE),
    ('Runway', TRUE),
    ('Pika', TRUE),
    ('Kling', TRUE),
    ('Veo', TRUE),
    ('Luma Dream Machine', TRUE),
    ('Hailuo', TRUE),
    ('Higgsfield', TRUE),
    ('Seedance', TRUE),
    ('Wan', TRUE),
    ('HeyGen', TRUE),
    ('Synthesia', TRUE),
    ('D-ID', TRUE),
    ('Vrew', TRUE),
    ('CapCut', TRUE),

    -- 음악·음성
    ('Suno', TRUE),
    ('Udio', TRUE),
    ('ElevenLabs', TRUE),
    ('Typecast', TRUE),
    ('클로바더빙', TRUE),
    ('Whisper', TRUE),
    ('Stable Audio', TRUE),
    ('AIVA', TRUE),

    -- 코딩·개발
    ('Claude Code', TRUE),
    ('Cursor', TRUE),
    ('GitHub Copilot', TRUE),
    ('Codex', TRUE),
    ('Gemini CLI', TRUE),
    ('Windsurf', TRUE),
    ('Lovable', TRUE),
    ('v0', TRUE),
    ('Bolt', TRUE),
    ('Replit', TRUE),
    ('Devin', TRUE),
    ('Cline', TRUE),
    ('Figma Make', TRUE),

    -- 디자인·편집
    ('Figma', TRUE),
    ('Canva', TRUE),
    ('Photoshop', TRUE),
    ('Illustrator', TRUE),
    ('Premiere Pro', TRUE),
    ('After Effects', TRUE),
    ('DaVinci Resolve', TRUE),
    ('Blender', TRUE),
    ('Spline', TRUE),
    ('Framer', TRUE),
    ('미리캔버스', TRUE),

    -- 리서치·문서·자동화
    ('NotebookLM', TRUE),
    ('Notion AI', TRUE),
    ('Gamma', TRUE),
    ('Napkin AI', TRUE),
    ('Manus', TRUE),
    ('Genspark', TRUE),
    ('Zapier', TRUE),
    ('Make', TRUE),
    ('n8n', TRUE),
    ('Dify', TRUE)
ON DUPLICATE KEY UPDATE is_preset = TRUE;

-- 기존 DB마다 도구 ID가 다르므로 이름으로 연결하고 별칭 순서를 유지한다.
INSERT INTO tool_alias (tool_id, alias)
SELECT t.id, s.alias_name
FROM tool t
JOIN (
    SELECT 'ChatGPT' AS tool_name, '챗지피티' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'ChatGPT' AS tool_name, '챗GPT' AS alias_name, 2 AS position_no UNION ALL
    SELECT 'ChatGPT' AS tool_name, '지피티' AS alias_name, 3 AS position_no UNION ALL
    SELECT 'ChatGPT' AS tool_name, 'GPT' AS alias_name, 4 AS position_no UNION ALL
    SELECT 'Claude' AS tool_name, '클로드' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Gemini' AS tool_name, '제미나이' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Gemini' AS tool_name, '제미니' AS alias_name, 2 AS position_no UNION ALL
    SELECT 'Gemini' AS tool_name, '바드' AS alias_name, 3 AS position_no UNION ALL
    SELECT 'Perplexity' AS tool_name, '퍼플렉시티' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Copilot' AS tool_name, '코파일럿' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Copilot' AS tool_name, 'MS 코파일럿' AS alias_name, 2 AS position_no UNION ALL
    SELECT 'Grok' AS tool_name, '그록' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'DeepSeek' AS tool_name, '딥시크' AS alias_name, 1 AS position_no UNION ALL
    SELECT '뤼튼' AS tool_name, 'Wrtn' AS alias_name, 1 AS position_no UNION ALL
    SELECT '뤼튼' AS tool_name, 'wrtn' AS alias_name, 2 AS position_no UNION ALL
    SELECT '클로바X' AS tool_name, 'CLOVA X' AS alias_name, 1 AS position_no UNION ALL
    SELECT '클로바X' AS tool_name, '네이버 클로바' AS alias_name, 2 AS position_no UNION ALL
    SELECT 'Llama' AS tool_name, '라마' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Mistral' AS tool_name, '미스트랄' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Qwen' AS tool_name, '큐웬' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Kimi' AS tool_name, '키미' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Midjourney' AS tool_name, '미드저니' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Midjourney' AS tool_name, 'MJ' AS alias_name, 2 AS position_no UNION ALL
    SELECT 'Stable Diffusion' AS tool_name, '스테이블 디퓨전' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Stable Diffusion' AS tool_name, '스테이블디퓨전' AS alias_name, 2 AS position_no UNION ALL
    SELECT 'Stable Diffusion' AS tool_name, 'SD' AS alias_name, 3 AS position_no UNION ALL
    SELECT 'DALL-E' AS tool_name, '달리' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'DALL-E' AS tool_name, 'DALL·E' AS alias_name, 2 AS position_no UNION ALL
    SELECT 'DALL-E' AS tool_name, 'DALLE' AS alias_name, 3 AS position_no UNION ALL
    SELECT 'GPT Image' AS tool_name, 'GPT 이미지' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'GPT Image' AS tool_name, '이미지젠' AS alias_name, 2 AS position_no UNION ALL
    SELECT 'GPT Image' AS tool_name, 'ChatGPT 이미지' AS alias_name, 3 AS position_no UNION ALL
    SELECT 'Adobe Firefly' AS tool_name, '파이어플라이' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Adobe Firefly' AS tool_name, 'Firefly' AS alias_name, 2 AS position_no UNION ALL
    SELECT 'Leonardo AI' AS tool_name, '레오나르도' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Leonardo AI' AS tool_name, 'Leonardo' AS alias_name, 2 AS position_no UNION ALL
    SELECT 'Flux' AS tool_name, '플럭스' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Flux' AS tool_name, 'FLUX' AS alias_name, 2 AS position_no UNION ALL
    SELECT 'Ideogram' AS tool_name, '아이디오그램' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'ComfyUI' AS tool_name, '컴피UI' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'ComfyUI' AS tool_name, '컴피유아이' AS alias_name, 2 AS position_no UNION ALL
    SELECT 'ComfyUI' AS tool_name, '컴피' AS alias_name, 3 AS position_no UNION ALL
    SELECT 'Imagen' AS tool_name, '이마젠' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Nano Banana' AS tool_name, '나노바나나' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Nano Banana' AS tool_name, '나노 바나나' AS alias_name, 2 AS position_no UNION ALL
    SELECT 'Whisk' AS tool_name, '위스크' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Krea' AS tool_name, '크레아' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Recraft' AS tool_name, '리크래프트' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Magnific' AS tool_name, '마그니픽' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Seedream' AS tool_name, '씨드림' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Photoroom' AS tool_name, '포토룸' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Sora' AS tool_name, '소라' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Runway' AS tool_name, '런웨이' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Pika' AS tool_name, '피카' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Kling' AS tool_name, '클링' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Veo' AS tool_name, '비오' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Veo' AS tool_name, '베오' AS alias_name, 2 AS position_no UNION ALL
    SELECT 'Luma Dream Machine' AS tool_name, '루마' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Luma Dream Machine' AS tool_name, '드림머신' AS alias_name, 2 AS position_no UNION ALL
    SELECT 'Luma Dream Machine' AS tool_name, 'Luma' AS alias_name, 3 AS position_no UNION ALL
    SELECT 'Hailuo' AS tool_name, '하이루오' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Higgsfield' AS tool_name, '힉스필드' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Seedance' AS tool_name, '씨댄스' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Wan' AS tool_name, '완' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'HeyGen' AS tool_name, '헤이젠' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Synthesia' AS tool_name, '신세시아' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'D-ID' AS tool_name, '디아이디' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Vrew' AS tool_name, '브루' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'CapCut' AS tool_name, '캡컷' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Suno' AS tool_name, '수노' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Udio' AS tool_name, '유디오' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'ElevenLabs' AS tool_name, '일레븐랩스' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'ElevenLabs' AS tool_name, '일레븐랩' AS alias_name, 2 AS position_no UNION ALL
    SELECT 'ElevenLabs' AS tool_name, '11랩스' AS alias_name, 3 AS position_no UNION ALL
    SELECT 'Typecast' AS tool_name, '타입캐스트' AS alias_name, 1 AS position_no UNION ALL
    SELECT '클로바더빙' AS tool_name, 'Clova Dubbing' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Whisper' AS tool_name, '위스퍼' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Stable Audio' AS tool_name, '스테이블 오디오' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'AIVA' AS tool_name, '아이바' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Claude Code' AS tool_name, '클로드 코드' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Claude Code' AS tool_name, '클로드코드' AS alias_name, 2 AS position_no UNION ALL
    SELECT 'Cursor' AS tool_name, '커서' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'GitHub Copilot' AS tool_name, '깃허브 코파일럿' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'GitHub Copilot' AS tool_name, '코파일럿' AS alias_name, 2 AS position_no UNION ALL
    SELECT 'Codex' AS tool_name, '코덱스' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Gemini CLI' AS tool_name, '제미나이 CLI' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Windsurf' AS tool_name, '윈드서프' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Lovable' AS tool_name, '러버블' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'v0' AS tool_name, '브이제로' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'v0' AS tool_name, 'v0.dev' AS alias_name, 2 AS position_no UNION ALL
    SELECT 'Bolt' AS tool_name, '볼트' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Bolt' AS tool_name, 'bolt.new' AS alias_name, 2 AS position_no UNION ALL
    SELECT 'Replit' AS tool_name, '레플릿' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Devin' AS tool_name, '데빈' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Cline' AS tool_name, '클라인' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Figma Make' AS tool_name, '피그마 메이크' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Figma' AS tool_name, '피그마' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Canva' AS tool_name, '캔바' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Photoshop' AS tool_name, '포토샵' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Photoshop' AS tool_name, '포토샵 AI' AS alias_name, 2 AS position_no UNION ALL
    SELECT 'Photoshop' AS tool_name, '생성형 채우기' AS alias_name, 3 AS position_no UNION ALL
    SELECT 'Illustrator' AS tool_name, '일러스트레이터' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Premiere Pro' AS tool_name, '프리미어' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Premiere Pro' AS tool_name, '프리미어 프로' AS alias_name, 2 AS position_no UNION ALL
    SELECT 'After Effects' AS tool_name, '애프터이펙트' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'After Effects' AS tool_name, '애프터 이펙트' AS alias_name, 2 AS position_no UNION ALL
    SELECT 'DaVinci Resolve' AS tool_name, '다빈치 리졸브' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'DaVinci Resolve' AS tool_name, '다빈치' AS alias_name, 2 AS position_no UNION ALL
    SELECT 'Blender' AS tool_name, '블렌더' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Spline' AS tool_name, '스플라인' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Framer' AS tool_name, '프레이머' AS alias_name, 1 AS position_no UNION ALL
    SELECT '미리캔버스' AS tool_name, 'Miricanvas' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'NotebookLM' AS tool_name, '노트북LM' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'NotebookLM' AS tool_name, '노트북엘엠' AS alias_name, 2 AS position_no UNION ALL
    SELECT 'Notion AI' AS tool_name, '노션 AI' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Notion AI' AS tool_name, '노션' AS alias_name, 2 AS position_no UNION ALL
    SELECT 'Gamma' AS tool_name, '감마' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Napkin AI' AS tool_name, '냅킨' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Manus' AS tool_name, '마누스' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Genspark' AS tool_name, '젠스파크' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Zapier' AS tool_name, '재피어' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Make' AS tool_name, '메이크' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'n8n' AS tool_name, '엔에이엔' AS alias_name, 1 AS position_no UNION ALL
    SELECT 'Dify' AS tool_name, '디파이' AS alias_name, 1 AS position_no
) s ON s.tool_name = t.name
ORDER BY t.id, s.position_no
ON DUPLICATE KEY UPDATE alias = s.alias_name;
