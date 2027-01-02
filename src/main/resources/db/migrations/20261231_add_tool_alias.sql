CREATE TABLE IF NOT EXISTS `tool_alias` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `tool_id` BIGINT NOT NULL,
    `alias` VARCHAR(100) COLLATE utf8mb4_bin NOT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `UK_tool_alias` (`tool_id`, `alias`),
    INDEX `IDX_tool_alias_alias` (`alias`),
    CONSTRAINT `FK_tool_alias_tool` FOREIGN KEY (`tool_id`) REFERENCES `tool` (`id`) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
