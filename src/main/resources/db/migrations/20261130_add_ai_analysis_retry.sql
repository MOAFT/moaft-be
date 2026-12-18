ALTER TABLE `ai_analysis_job`
    ADD COLUMN `attempt_count` INT NOT NULL DEFAULT 1 AFTER `status`,
    ADD COLUMN `request_data` JSON NULL AFTER `attempt_count`;
