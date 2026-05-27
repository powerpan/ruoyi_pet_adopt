-- Cleanup script for an existing ruoyi_pet_adopt database.
-- Use this in phpMyAdmin when the database was imported before the simplified adoption-loop refactor.

USE `ruoyi_pet_adopt`;
SET FOREIGN_KEY_CHECKS = 0;

-- Remove old admin menus and permissions that point to deleted Vue pages.
DELETE FROM `sys_role_menu` WHERE `menu_id` IN
  (3003,3004,3005,3006,3007,3008,3009,3010,3011,3013,
   3016,3101,3102,3103,3104,3105,3106,3107,3108,3109,3110,3111,3114);

DELETE FROM `sys_menu` WHERE `menu_id` IN
  (3003,3004,3005,3006,3007,3008,3009,3010,3011,3013,
   3016,3101,3102,3103,3104,3105,3106,3107,3108,3109,3110,3111,3114);

-- Remove the old blogger role and service dictionary.
DELETE FROM `sys_user_role` WHERE `role_id` = 4;
DELETE FROM `sys_role_menu` WHERE `role_id` = 4;
DELETE FROM `sys_role` WHERE `role_id` = 4 AND `role_key` = 'pet_blogger';
DELETE FROM `sys_dict_data` WHERE `dict_type` = 'pet_service_type';
DELETE FROM `sys_dict_type` WHERE `dict_type` = 'pet_service_type';

-- Drop business tables that are no longer part of the course version.
DROP TABLE IF EXISTS `pet_topic`;
DROP TABLE IF EXISTS `pet_post`;
DROP TABLE IF EXISTS `pet_post_media`;
DROP TABLE IF EXISTS `pet_post_topic`;
DROP TABLE IF EXISTS `pet_comment`;
DROP TABLE IF EXISTS `pet_interaction`;
DROP TABLE IF EXISTS `pet_merchant`;
DROP TABLE IF EXISTS `pet_merchant_qualification`;
DROP TABLE IF EXISTS `pet_service_item`;
DROP TABLE IF EXISTS `pet_service_request`;
DROP TABLE IF EXISTS `pet_service_message`;
DROP TABLE IF EXISTS `pet_service_review`;
DROP TABLE IF EXISTS `pet_boarding_relation`;
DROP TABLE IF EXISTS `pet_boarding_user_candidate`;
DROP TABLE IF EXISTS `pet_health_record`;
DROP TABLE IF EXISTS `pet_reminder`;
DROP TABLE IF EXISTS `pet_adoption_followup`;

DELETE FROM `pet_notification`
WHERE `target_type` = 'adoption_followup'
   OR `notice_type` LIKE 'adoption_followup%';

DROP PROCEDURE IF EXISTS `drop_pet_column_if_exists`;
DELIMITER $$
CREATE PROCEDURE `drop_pet_column_if_exists`(IN tableName VARCHAR(64), IN columnName VARCHAR(64))
BEGIN
  IF EXISTS (
    SELECT 1
    FROM INFORMATION_SCHEMA.COLUMNS
    WHERE BINARY TABLE_SCHEMA = BINARY DATABASE()
      AND BINARY TABLE_NAME = BINARY tableName
      AND BINARY COLUMN_NAME = BINARY columnName
  ) THEN
    SET @dropSql = CONCAT('ALTER TABLE `', tableName, '` DROP COLUMN `', columnName, '`');
    PREPARE stmt FROM @dropSql;
    EXECUTE stmt;
    DEALLOCATE PREPARE stmt;
  END IF;
END$$
DELIMITER ;

-- Remove fields coupled to blogger/community/merchant flows.
CALL `drop_pet_column_if_exists`('pet_user_profile', 'blogger_status');
CALL `drop_pet_column_if_exists`('pet_user_profile', 'follower_count');
CALL `drop_pet_column_if_exists`('pet_user_profile', 'following_count');
CALL `drop_pet_column_if_exists`('pet_user_profile', 'post_count');

CALL `drop_pet_column_if_exists`('pet_adoption_pet', 'publisher_type');
CALL `drop_pet_column_if_exists`('pet_adoption_pet', 'merchant_id');
CALL `drop_pet_column_if_exists`('pet_adoption_pet', 'district');
CALL `drop_pet_column_if_exists`('pet_adoption_pet', 'vaccine_status');
CALL `drop_pet_column_if_exists`('pet_adoption_pet', 'source_desc');

DROP PROCEDURE IF EXISTS `drop_pet_column_if_exists`;

SET FOREIGN_KEY_CHECKS = 1;
