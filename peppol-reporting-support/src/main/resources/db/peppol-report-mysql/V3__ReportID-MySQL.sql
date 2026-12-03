--
-- Copyright (C) 2025-2026 Philip Helger
-- philip[at]helger[dot]com
--
-- Licensed under the Apache License, Version 2.0 (the "License");
-- you may not use this file except in compliance with the License.
-- You may obtain a copy of the License at
--
--         http://www.apache.org/licenses/LICENSE-2.0
--
-- Unless required by applicable law or agreed to in writing, software
-- distributed under the License is distributed on an "AS IS" BASIS,
-- WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
-- See the License for the specific language governing permissions and
-- limitations under the License.
--

-- Add a generated primary key to identify single entries; existing rows get a value
ALTER TABLE `peppol_report`         ADD COLUMN `id` BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY FIRST;
ALTER TABLE `peppol_sending_report` ADD COLUMN `id` BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY FIRST;

-- Change type from "mediumtext" (16MB) to "longtext" (4GB)
ALTER TABLE `peppol_report`         MODIFY `report` LONGTEXT NOT NULL;
ALTER TABLE `peppol_sending_report` MODIFY `sendingreport` LONGTEXT DEFAULT NULL;

-- The encoding of the payload (see EPeppolReportPayloadEncoding); existing rows are not compressed
ALTER TABLE `peppol_report`         ADD COLUMN `repencoding` VARCHAR(10) NOT NULL DEFAULT 'plain';
ALTER TABLE `peppol_sending_report` ADD COLUMN `repencoding` VARCHAR(10) NOT NULL DEFAULT 'plain';
