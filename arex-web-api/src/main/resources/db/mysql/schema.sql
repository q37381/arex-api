-- =====================================================================
-- AREX API (arex-web) MySQL schema
-- Creates ONLY the collections owned by arex-api, for
-- arex.api.repository.type=mysql (the default). Deployed into the shared
-- arex_storage_db database.
--
-- REUSED (NOT redefined here): the config_* tables and replay_compare_result
-- already exist in arex_storage_db, created and owned by arex-storage and
-- arex-replay-schedule respectively:
--   config_application, config_service, config_service_operation,
--   config_record_service, config_dynamic_class, config_instances,
--   config_system                (owner: arex-storage)
--   replay_compare_result        (owner: arex-replay-schedule)
-- arex-api reads/writes those tables through ConfigMysqlAutoConfiguration's
-- repositories and ReplayCompareResultMysqlRepository, whose mappers use the
-- identical column layout, so they are intentionally left to their owners.
--
-- Conventions (mirroring the storage / schedule editions):
--   * all dates are epoch millis (BIGINT);
--   * id is a 32-char uuid (mongo ObjectId replacement);
--   * deeply nested documents are persisted losslessly as one JSON `doc`
--     column, with only the queried / mutated keys promoted to columns;
--   * flat mongo collections keep the collection itself as the row type.
-- =====================================================================

-- =====================================================================
-- User / workspace
-- =====================================================================

-- User (mongo: User). favorite_apps is a JSON array.
CREATE TABLE IF NOT EXISTS `user` (
  `auto_id`                 BIGINT       NOT NULL AUTO_INCREMENT,
  `id`                      VARCHAR(64)  NOT NULL,
  `user_name`               VARCHAR(255) DEFAULT NULL,
  `verification_code`       VARCHAR(64)  DEFAULT NULL,
  `verification_time`       BIGINT       DEFAULT NULL COMMENT 'epoch millis',
  `profile`                 VARCHAR(512) DEFAULT NULL,
  `favorite_apps`           TEXT         DEFAULT NULL COMMENT 'JSON array',
  `status`                  INT          DEFAULT NULL,
  `data_change_create_time` BIGINT       DEFAULT NULL,
  `data_change_update_time` BIGINT       DEFAULT NULL,
  PRIMARY KEY (`auto_id`),
  UNIQUE KEY `uk_id` (`id`),
  KEY `idx_user_name` (`user_name`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- Seed a built-in offline admin account (status = 1 = VERIFIED). Email
-- verification is unavailable offline, so this account logs in through the
-- unauthenticated, always-whitelisted endpoint GET /api/login/refresh/{userName}
-- (no verification code, no mail service needed):
--   GET /api/login/refresh/admin@arex.com  ->  returns accessToken/refreshToken
-- then call business APIs with header  access-token: <accessToken>.
-- Idempotent: guarded by user_name so re-running the script never duplicates it.
INSERT INTO `user`
  (`id`, `user_name`, `verification_code`, `verification_time`, `profile`, `favorite_apps`,
   `status`, `data_change_create_time`, `data_change_update_time`)
SELECT 'arexofflineadmin0000000000000001', 'admin@arex.com', NULL, NULL, NULL, NULL,
       1, UNIX_TIMESTAMP(NOW(3)) * 1000, UNIX_TIMESTAMP(NOW(3)) * 1000
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `user` WHERE `user_name` = 'admin@arex.com');

-- UserWorkspace (mongo: UserWorkspace). (user_name, workspace_id) unique.
CREATE TABLE IF NOT EXISTS `user_workspace` (
  `auto_id`                 BIGINT       NOT NULL AUTO_INCREMENT,
  `id`                      VARCHAR(64)  NOT NULL,
  `user_name`               VARCHAR(255) NOT NULL,
  `workspace_id`            VARCHAR(64)  NOT NULL,
  `role`                    INT          DEFAULT NULL,
  `status`                  INT          DEFAULT NULL,
  `token`                   VARCHAR(255) DEFAULT NULL,
  `data_change_create_time` BIGINT       DEFAULT NULL,
  `data_change_update_time` BIGINT       DEFAULT NULL,
  PRIMARY KEY (`auto_id`),
  UNIQUE KEY `uk_id` (`id`),
  UNIQUE KEY `uk_user_ws` (`user_name`, `workspace_id`),
  KEY `idx_ws` (`workspace_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- =====================================================================
-- File system (debugging) collections
-- =====================================================================

-- FSTree (mongo: FSTree). roots is the whole workspace tree (JSON array).
CREATE TABLE IF NOT EXISTS `fs_tree` (
  `auto_id`                 BIGINT       NOT NULL AUTO_INCREMENT,
  `id`                      VARCHAR(64)  NOT NULL,
  `workspace_name`          VARCHAR(255) DEFAULT NULL,
  `user_name`               VARCHAR(255) DEFAULT NULL,
  `roots`                   LONGTEXT     DEFAULT NULL COMMENT 'JSON array of FSNode',
  `data_change_create_time` BIGINT       DEFAULT NULL,
  `data_change_update_time` BIGINT       DEFAULT NULL,
  PRIMARY KEY (`auto_id`),
  UNIQUE KEY `uk_id` (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- FSFolder (mongo: FSFolder). custom_tags is a JSON object.
CREATE TABLE IF NOT EXISTS `fs_folder` (
  `auto_id`                 BIGINT       NOT NULL AUTO_INCREMENT,
  `id`                      VARCHAR(64)  NOT NULL,
  `workspace_id`            VARCHAR(64)  DEFAULT NULL,
  `parent_id`               VARCHAR(64)  DEFAULT NULL,
  `name`                    VARCHAR(512) DEFAULT NULL,
  `parent_node_type`        INT          DEFAULT NULL,
  `custom_tags`             TEXT         DEFAULT NULL COMMENT 'JSON object',
  `data_change_create_time` BIGINT       DEFAULT NULL,
  `data_change_update_time` BIGINT       DEFAULT NULL,
  PRIMARY KEY (`auto_id`),
  UNIQUE KEY `uk_id` (`id`),
  KEY `idx_ws_parent` (`workspace_id`, `parent_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- FSInterface (mongo: FSInterface). Whole document in `doc`.
CREATE TABLE IF NOT EXISTS `fs_interface` (
  `auto_id`                 BIGINT       NOT NULL AUTO_INCREMENT,
  `id`                      VARCHAR(64)  NOT NULL,
  `workspace_id`            VARCHAR(64)  DEFAULT NULL,
  `parent_id`               VARCHAR(64)  DEFAULT NULL,
  `name`                    VARCHAR(512) DEFAULT NULL,
  `doc`                     LONGTEXT     DEFAULT NULL COMMENT 'JSON of FSInterfaceCollection',
  `data_change_create_time` BIGINT       DEFAULT NULL,
  `data_change_update_time` BIGINT       DEFAULT NULL,
  PRIMARY KEY (`auto_id`),
  UNIQUE KEY `uk_id` (`id`),
  KEY `idx_ws_parent` (`workspace_id`, `parent_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- FSCase (mongo: FSCase). Whole document in `doc`.
CREATE TABLE IF NOT EXISTS `fs_case` (
  `auto_id`                 BIGINT       NOT NULL AUTO_INCREMENT,
  `id`                      VARCHAR(64)  NOT NULL,
  `workspace_id`            VARCHAR(64)  DEFAULT NULL,
  `parent_id`               VARCHAR(64)  DEFAULT NULL,
  `name`                    VARCHAR(512) DEFAULT NULL,
  `doc`                     LONGTEXT     DEFAULT NULL COMMENT 'JSON of FSCaseCollection',
  `data_change_create_time` BIGINT       DEFAULT NULL,
  `data_change_update_time` BIGINT       DEFAULT NULL,
  PRIMARY KEY (`auto_id`),
  UNIQUE KEY `uk_id` (`id`),
  KEY `idx_ws_parent` (`workspace_id`, `parent_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- FSTraceLog (mongo: FSTraceLog). node / items keep zstd+base64 payloads.
CREATE TABLE IF NOT EXISTS `fs_trace_log` (
  `auto_id`                 BIGINT       NOT NULL AUTO_INCREMENT,
  `id`                      VARCHAR(64)  NOT NULL,
  `workspace_id`            VARCHAR(64)  DEFAULT NULL,
  `trace_type`              INT          DEFAULT NULL,
  `user_name`               VARCHAR(255) DEFAULT NULL,
  `info_id`                 VARCHAR(64)  DEFAULT NULL,
  `parent_id`               VARCHAR(64)  DEFAULT NULL,
  `node`                    LONGTEXT     DEFAULT NULL,
  `items`                   LONGTEXT     DEFAULT NULL,
  `data_change_create_time` BIGINT       DEFAULT NULL,
  `data_change_update_time` BIGINT       DEFAULT NULL,
  PRIMARY KEY (`auto_id`),
  UNIQUE KEY `uk_id` (`id`),
  KEY `idx_ws_info` (`workspace_id`, `info_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- =====================================================================
-- Comparison configuration (7 collections extending AbstractComparisonDetails).
-- Identical layout; de-duplication on the composite key is done in the
-- repository (select-then-insert/update), so no DB unique constraint.
-- NOTE: distinct from the config-library's `config_comparison_exclusions`
-- table (owner: arex-storage), which is unrelated to these UI config tables.
-- =====================================================================
CREATE TABLE IF NOT EXISTS `ConfigComparisonExclusions` (
  `auto_id`                 BIGINT       NOT NULL AUTO_INCREMENT,
  `id`                      VARCHAR(64)  NOT NULL,
  `app_id`                  VARCHAR(128) DEFAULT NULL,
  `operation_id`            VARCHAR(64)  DEFAULT NULL,
  `compare_config_type`     INT          DEFAULT NULL,
  `fs_interface_id`         VARCHAR(64)  DEFAULT NULL,
  `dependency_id`           VARCHAR(64)  DEFAULT NULL,
  `detail_key`              TEXT         DEFAULT NULL COMMENT 'JSON of the detail field(s) in the dedup key',
  `doc`                     LONGTEXT     DEFAULT NULL COMMENT 'JSON of the collection',
  `data_change_create_time` BIGINT       DEFAULT NULL,
  `data_change_update_time` BIGINT       DEFAULT NULL,
  PRIMARY KEY (`auto_id`),
  UNIQUE KEY `uk_id` (`id`),
  KEY `idx_app_type` (`app_id`, `compare_config_type`),
  KEY `idx_interface` (`fs_interface_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE IF NOT EXISTS `config_comparison_inclusions` (
  `auto_id`                 BIGINT       NOT NULL AUTO_INCREMENT,
  `id`                      VARCHAR(64)  NOT NULL,
  `app_id`                  VARCHAR(128) DEFAULT NULL,
  `operation_id`            VARCHAR(64)  DEFAULT NULL,
  `compare_config_type`     INT          DEFAULT NULL,
  `fs_interface_id`         VARCHAR(64)  DEFAULT NULL,
  `dependency_id`           VARCHAR(64)  DEFAULT NULL,
  `detail_key`              TEXT         DEFAULT NULL,
  `doc`                     LONGTEXT     DEFAULT NULL,
  `data_change_create_time` BIGINT       DEFAULT NULL,
  `data_change_update_time` BIGINT       DEFAULT NULL,
  PRIMARY KEY (`auto_id`),
  UNIQUE KEY `uk_id` (`id`),
  KEY `idx_app_type` (`app_id`, `compare_config_type`),
  KEY `idx_interface` (`fs_interface_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE IF NOT EXISTS `config_comparison_ignore_category` (
  `auto_id`                 BIGINT       NOT NULL AUTO_INCREMENT,
  `id`                      VARCHAR(64)  NOT NULL,
  `app_id`                  VARCHAR(128) DEFAULT NULL,
  `operation_id`            VARCHAR(64)  DEFAULT NULL,
  `compare_config_type`     INT          DEFAULT NULL,
  `fs_interface_id`         VARCHAR(64)  DEFAULT NULL,
  `dependency_id`           VARCHAR(64)  DEFAULT NULL,
  `detail_key`              TEXT         DEFAULT NULL,
  `doc`                     LONGTEXT     DEFAULT NULL,
  `data_change_create_time` BIGINT       DEFAULT NULL,
  `data_change_update_time` BIGINT       DEFAULT NULL,
  PRIMARY KEY (`auto_id`),
  UNIQUE KEY `uk_id` (`id`),
  KEY `idx_app_type` (`app_id`, `compare_config_type`),
  KEY `idx_interface` (`fs_interface_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE IF NOT EXISTS `config_comparison_list_sort` (
  `auto_id`                 BIGINT       NOT NULL AUTO_INCREMENT,
  `id`                      VARCHAR(64)  NOT NULL,
  `app_id`                  VARCHAR(128) DEFAULT NULL,
  `operation_id`            VARCHAR(64)  DEFAULT NULL,
  `compare_config_type`     INT          DEFAULT NULL,
  `fs_interface_id`         VARCHAR(64)  DEFAULT NULL,
  `dependency_id`           VARCHAR(64)  DEFAULT NULL,
  `detail_key`              TEXT         DEFAULT NULL,
  `doc`                     LONGTEXT     DEFAULT NULL,
  `data_change_create_time` BIGINT       DEFAULT NULL,
  `data_change_update_time` BIGINT       DEFAULT NULL,
  PRIMARY KEY (`auto_id`),
  UNIQUE KEY `uk_id` (`id`),
  KEY `idx_app_type` (`app_id`, `compare_config_type`),
  KEY `idx_interface` (`fs_interface_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE IF NOT EXISTS `config_comparison_reference` (
  `auto_id`                 BIGINT       NOT NULL AUTO_INCREMENT,
  `id`                      VARCHAR(64)  NOT NULL,
  `app_id`                  VARCHAR(128) DEFAULT NULL,
  `operation_id`            VARCHAR(64)  DEFAULT NULL,
  `compare_config_type`     INT          DEFAULT NULL,
  `fs_interface_id`         VARCHAR(64)  DEFAULT NULL,
  `dependency_id`           VARCHAR(64)  DEFAULT NULL,
  `detail_key`              TEXT         DEFAULT NULL,
  `doc`                     LONGTEXT     DEFAULT NULL,
  `data_change_create_time` BIGINT       DEFAULT NULL,
  `data_change_update_time` BIGINT       DEFAULT NULL,
  PRIMARY KEY (`auto_id`),
  UNIQUE KEY `uk_id` (`id`),
  KEY `idx_app_type` (`app_id`, `compare_config_type`),
  KEY `idx_interface` (`fs_interface_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE IF NOT EXISTS `config_comparison_transform` (
  `auto_id`                 BIGINT       NOT NULL AUTO_INCREMENT,
  `id`                      VARCHAR(64)  NOT NULL,
  `app_id`                  VARCHAR(128) DEFAULT NULL,
  `operation_id`            VARCHAR(64)  DEFAULT NULL,
  `compare_config_type`     INT          DEFAULT NULL,
  `fs_interface_id`         VARCHAR(64)  DEFAULT NULL,
  `dependency_id`           VARCHAR(64)  DEFAULT NULL,
  `detail_key`              TEXT         DEFAULT NULL,
  `doc`                     LONGTEXT     DEFAULT NULL,
  `data_change_create_time` BIGINT       DEFAULT NULL,
  `data_change_update_time` BIGINT       DEFAULT NULL,
  PRIMARY KEY (`auto_id`),
  UNIQUE KEY `uk_id` (`id`),
  KEY `idx_app_type` (`app_id`, `compare_config_type`),
  KEY `idx_interface` (`fs_interface_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE IF NOT EXISTS `config_comparison_encryption` (
  `auto_id`                 BIGINT       NOT NULL AUTO_INCREMENT,
  `id`                      VARCHAR(64)  NOT NULL,
  `app_id`                  VARCHAR(128) DEFAULT NULL,
  `operation_id`            VARCHAR(64)  DEFAULT NULL,
  `compare_config_type`     INT          DEFAULT NULL,
  `fs_interface_id`         VARCHAR(64)  DEFAULT NULL,
  `dependency_id`           VARCHAR(64)  DEFAULT NULL,
  `detail_key`              TEXT         DEFAULT NULL,
  `doc`                     LONGTEXT     DEFAULT NULL,
  `data_change_create_time` BIGINT       DEFAULT NULL,
  `data_change_update_time` BIGINT       DEFAULT NULL,
  PRIMARY KEY (`auto_id`),
  UNIQUE KEY `uk_id` (`id`),
  KEY `idx_app_type` (`app_id`, `compare_config_type`),
  KEY `idx_interface` (`fs_interface_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- =====================================================================
-- Mocker / preprocess / label / environment / logs / schedule / scene
-- =====================================================================

-- ServletMocker (mongo: ServletMocker). Read-only in arex-api; `index` is the
-- pagination cursor column (a MySQL reserved word, hence backticked).
CREATE TABLE IF NOT EXISTS `servlet_mocker` (
  `auto_id`                 BIGINT       NOT NULL AUTO_INCREMENT,
  `id`                      VARCHAR(64)  NOT NULL,
  `app_id`                  VARCHAR(128) DEFAULT NULL,
  `path`                    VARCHAR(512) DEFAULT NULL,
  `request`                 LONGTEXT     DEFAULT NULL,
  `response`                LONGTEXT     DEFAULT NULL,
  `index`                   VARCHAR(64)  DEFAULT NULL,
  `data_change_create_time` BIGINT       DEFAULT NULL,
  `data_change_update_time` BIGINT       DEFAULT NULL,
  PRIMARY KEY (`auto_id`),
  UNIQUE KEY `uk_id` (`id`),
  KEY `idx_index` (`index`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- PreprocessConfig (mongo: PreprocessConfig). name is the unique upsert key.
CREATE TABLE IF NOT EXISTS `preprocess_config` (
  `auto_id`                 BIGINT       NOT NULL AUTO_INCREMENT,
  `id`                      VARCHAR(64)  NOT NULL,
  `name`                    VARCHAR(255) NOT NULL,
  `index`                   INT          DEFAULT NULL,
  `data_change_create_time` BIGINT       DEFAULT NULL,
  `data_change_update_time` BIGINT       DEFAULT NULL,
  PRIMARY KEY (`auto_id`),
  UNIQUE KEY `uk_id` (`id`),
  UNIQUE KEY `uk_name` (`name`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- MessagePreprocess (mongo: MessagePreprocess). (key, path) unique upsert key.
CREATE TABLE IF NOT EXISTS `message_preprocess` (
  `auto_id`                 BIGINT       NOT NULL AUTO_INCREMENT,
  `id`                      VARCHAR(64)  NOT NULL,
  `key`                     VARCHAR(255) NOT NULL,
  `path`                    VARCHAR(512) NOT NULL DEFAULT '',
  `publish_date`            BIGINT       DEFAULT NULL COMMENT 'epoch millis; written on insert only',
  `data_change_create_time` BIGINT       DEFAULT NULL,
  `data_change_update_time` BIGINT       DEFAULT NULL,
  PRIMARY KEY (`auto_id`),
  UNIQUE KEY `uk_id` (`id`),
  UNIQUE KEY `uk_key_path` (`key`, `path`(191)),
  KEY `idx_key` (`key`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- Label (mongo: Label). id is the upsert key.
CREATE TABLE IF NOT EXISTS `label` (
  `auto_id`                 BIGINT       NOT NULL AUTO_INCREMENT,
  `id`                      VARCHAR(64)  NOT NULL,
  `label_name`              VARCHAR(255) DEFAULT NULL,
  `color`                   VARCHAR(64)  DEFAULT NULL,
  `workspace_id`            VARCHAR(64)  DEFAULT NULL,
  `data_change_create_time` BIGINT       DEFAULT NULL,
  `data_change_update_time` BIGINT       DEFAULT NULL,
  PRIMARY KEY (`auto_id`),
  UNIQUE KEY `uk_id` (`id`),
  KEY `idx_ws` (`workspace_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- Environment (mongo: Environment). Whole document in `doc`.
CREATE TABLE IF NOT EXISTS `environment` (
  `auto_id`                 BIGINT       NOT NULL AUTO_INCREMENT,
  `id`                      VARCHAR(64)  NOT NULL,
  `workspace_id`            VARCHAR(64)  DEFAULT NULL,
  `doc`                     LONGTEXT     DEFAULT NULL COMMENT 'JSON of EnvironmentCollection',
  `data_change_create_time` BIGINT       DEFAULT NULL,
  `data_change_update_time` BIGINT       DEFAULT NULL,
  PRIMARY KEY (`auto_id`),
  UNIQUE KEY `uk_id` (`id`),
  KEY `idx_ws` (`workspace_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- logs (mongo: Logs). Read-only in arex-api (written by the log appender).
-- `doc` holds the full LogsCollection JSON and is queried via JSON_EXTRACT.
CREATE TABLE IF NOT EXISTS `logs` (
  `auto_id`                 BIGINT       NOT NULL AUTO_INCREMENT,
  `id`                      VARCHAR(64)  NOT NULL,
  `level`                   VARCHAR(32)  DEFAULT NULL,
  `millis`                  BIGINT       DEFAULT NULL COMMENT 'epoch millis',
  `doc`                     LONGTEXT     DEFAULT NULL COMMENT 'JSON of LogsCollection',
  PRIMARY KEY (`auto_id`),
  UNIQUE KEY `uk_id` (`id`),
  KEY `idx_level_millis` (`level`, `millis`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- ReplayScheduleConfig (mongo: ReplayScheduleConfig). appId unique key.
CREATE TABLE IF NOT EXISTS `replay_schedule_config` (
  `auto_id`                 BIGINT       NOT NULL AUTO_INCREMENT,
  `id`                      VARCHAR(64)  NOT NULL,
  `app_id`                  VARCHAR(128) NOT NULL,
  `doc`                     LONGTEXT     DEFAULT NULL COMMENT 'JSON of ScheduleCollection',
  `data_change_create_time` BIGINT       DEFAULT NULL,
  `data_change_update_time` BIGINT       DEFAULT NULL,
  PRIMARY KEY (`auto_id`),
  UNIQUE KEY `uk_id` (`id`),
  UNIQUE KEY `uk_app_id` (`app_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- SceneInfo (mongo: SceneInfo). Whole document in `doc`; query keys promoted.
CREATE TABLE IF NOT EXISTS `scene_info` (
  `auto_id`                 BIGINT       NOT NULL AUTO_INCREMENT,
  `id`                      VARCHAR(64)  NOT NULL,
  `plan_id`                 VARCHAR(64)  DEFAULT NULL,
  `plan_item_id`            VARCHAR(64)  DEFAULT NULL,
  `category_key`            BIGINT       NOT NULL DEFAULT 0,
  `code`                    INT          NOT NULL DEFAULT 0,
  `re_calculated`           TINYINT(1)   NOT NULL DEFAULT 0,
  `doc`                     LONGTEXT     DEFAULT NULL COMMENT 'JSON of SceneInfoCollection',
  `data_change_create_time` BIGINT       DEFAULT NULL,
  `data_change_update_time` BIGINT       DEFAULT NULL,
  PRIMARY KEY (`auto_id`),
  UNIQUE KEY `uk_id` (`id`),
  KEY `idx_plan_item` (`plan_item_id`),
  KEY `idx_plan_cat_code` (`plan_id`, `category_key`, `code`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- AppContract (mongo: AppContract). Flat; `contract` holds the serialized text.
CREATE TABLE IF NOT EXISTS `app_contract` (
  `auto_id`                 BIGINT       NOT NULL AUTO_INCREMENT,
  `id`                      VARCHAR(64)  NOT NULL,
  `app_id`                  VARCHAR(128) DEFAULT NULL,
  `contract_type`           INT          DEFAULT NULL,
  `operation_id`            VARCHAR(64)  DEFAULT NULL,
  `operation_name`          VARCHAR(512) DEFAULT NULL,
  `operation_type`          VARCHAR(64)  DEFAULT NULL,
  `contract`                LONGTEXT     DEFAULT NULL,
  `data_change_create_time` BIGINT       DEFAULT NULL,
  `data_change_update_time` BIGINT       DEFAULT NULL,
  PRIMARY KEY (`auto_id`),
  UNIQUE KEY `uk_id` (`id`),
  KEY `idx_app_id` (`app_id`),
  KEY `idx_operation` (`operation_id`, `operation_type`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- =====================================================================
-- Report / statistics
-- =====================================================================

-- CaseSummary (mongo: CaseSummary). Whole document in `doc`.
CREATE TABLE IF NOT EXISTS `case_summary` (
  `auto_id`                 BIGINT       NOT NULL AUTO_INCREMENT,
  `id`                      VARCHAR(64)  NOT NULL,
  `plan_id`                 VARCHAR(64)  DEFAULT NULL,
  `plan_item_id`            VARCHAR(64)  DEFAULT NULL,
  `record_id`               VARCHAR(64)  DEFAULT NULL,
  `doc`                     LONGTEXT     DEFAULT NULL COMMENT 'JSON of CaseSummaryCollection',
  `data_change_create_time` BIGINT       DEFAULT NULL,
  `data_change_update_time` BIGINT       DEFAULT NULL,
  PRIMARY KEY (`auto_id`),
  UNIQUE KEY `uk_id` (`id`),
  KEY `idx_item_record` (`plan_item_id`, `record_id`),
  KEY `idx_plan` (`plan_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- ReportDiffAggStatistic (mongo: ReportDiffAggStatistic). Whole document in `doc`.
CREATE TABLE IF NOT EXISTS `report_diff_agg_statistic` (
  `auto_id`                 BIGINT       NOT NULL AUTO_INCREMENT,
  `id`                      VARCHAR(64)  NOT NULL,
  `plan_id`                 VARCHAR(64)  DEFAULT NULL,
  `plan_item_id`            VARCHAR(64)  DEFAULT NULL,
  `category_name`           VARCHAR(128) DEFAULT NULL,
  `operation_name`          VARCHAR(512) DEFAULT NULL,
  `doc`                     LONGTEXT     DEFAULT NULL COMMENT 'JSON of ReportDiffAggStatisticCollection',
  `data_change_create_time` BIGINT       DEFAULT NULL,
  `data_change_update_time` BIGINT       DEFAULT NULL,
  PRIMARY KEY (`auto_id`),
  UNIQUE KEY `uk_id` (`id`),
  KEY `idx_plan_item` (`plan_item_id`),
  KEY `idx_plan` (`plan_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- ReportPlanItemStatistic (mongo: ReportPlanItemStatistic). Whole document in `doc`.
CREATE TABLE IF NOT EXISTS `report_plan_item_statistic` (
  `auto_id`                 BIGINT       NOT NULL AUTO_INCREMENT,
  `id`                      VARCHAR(64)  NOT NULL,
  `plan_item_id`            VARCHAR(64)  DEFAULT NULL,
  `plan_id`                 VARCHAR(64)  DEFAULT NULL,
  `doc`                     LONGTEXT     DEFAULT NULL COMMENT 'JSON of ReportPlanItemStatisticCollection',
  `data_change_create_time` BIGINT       DEFAULT NULL,
  `data_change_update_time` BIGINT       DEFAULT NULL,
  PRIMARY KEY (`auto_id`),
  UNIQUE KEY `uk_id` (`id`),
  KEY `idx_plan_item` (`plan_item_id`),
  KEY `idx_plan` (`plan_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- ReportPlanStatistic (mongo: ReportPlanStatistic). Whole document in `doc`.
CREATE TABLE IF NOT EXISTS `report_plan_statistic` (
  `auto_id`                 BIGINT       NOT NULL AUTO_INCREMENT,
  `id`                      VARCHAR(64)  NOT NULL,
  `plan_id`                 VARCHAR(64)  DEFAULT NULL,
  `app_id`                  VARCHAR(128) DEFAULT NULL,
  `target_image_id`         VARCHAR(64)  DEFAULT NULL,
  `doc`                     LONGTEXT     DEFAULT NULL COMMENT 'JSON of ReportPlanStatisticCollection',
  `data_change_create_time` BIGINT       DEFAULT NULL,
  `data_change_update_time` BIGINT       DEFAULT NULL,
  PRIMARY KEY (`auto_id`),
  UNIQUE KEY `uk_id` (`id`),
  KEY `idx_plan` (`plan_id`),
  KEY `idx_app_create` (`app_id`, `data_change_create_time`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- =====================================================================
-- Manual report
-- =====================================================================

-- ManualReportPlan (mongo: ManualReportPlan). Whole document in `doc`.
CREATE TABLE IF NOT EXISTS `manual_report_plan` (
  `auto_id`                 BIGINT       NOT NULL AUTO_INCREMENT,
  `id`                      VARCHAR(64)  NOT NULL,
  `doc`                     LONGTEXT     DEFAULT NULL COMMENT 'JSON of ManualReportPlanCollection',
  `data_change_create_time` BIGINT       DEFAULT NULL,
  `data_change_update_time` BIGINT       DEFAULT NULL,
  PRIMARY KEY (`auto_id`),
  UNIQUE KEY `uk_id` (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- ManualReportPlanItem (mongo: ManualReportPlanItem). planId is the logical FK.
CREATE TABLE IF NOT EXISTS `manual_report_plan_item` (
  `auto_id`                 BIGINT       NOT NULL AUTO_INCREMENT,
  `id`                      VARCHAR(64)  NOT NULL,
  `plan_id`                 VARCHAR(64)  DEFAULT NULL,
  `doc`                     LONGTEXT     DEFAULT NULL COMMENT 'JSON of ManualReportPlanItemCollection',
  `data_change_create_time` BIGINT       DEFAULT NULL,
  `data_change_update_time` BIGINT       DEFAULT NULL,
  PRIMARY KEY (`auto_id`),
  UNIQUE KEY `uk_id` (`id`),
  KEY `idx_plan` (`plan_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- ManualReportCase (mongo: ManualReportCase). planItemId FK + diffResultCode.
CREATE TABLE IF NOT EXISTS `manual_report_case` (
  `auto_id`                 BIGINT       NOT NULL AUTO_INCREMENT,
  `id`                      VARCHAR(64)  NOT NULL,
  `plan_item_id`            VARCHAR(64)  DEFAULT NULL,
  `diff_result_code`        INT          DEFAULT NULL,
  `doc`                     LONGTEXT     DEFAULT NULL COMMENT 'JSON of ManualReportCaseCollection',
  `data_change_create_time` BIGINT       DEFAULT NULL,
  `data_change_update_time` BIGINT       DEFAULT NULL,
  PRIMARY KEY (`auto_id`),
  UNIQUE KEY `uk_id` (`id`),
  KEY `idx_plan_item` (`plan_item_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
