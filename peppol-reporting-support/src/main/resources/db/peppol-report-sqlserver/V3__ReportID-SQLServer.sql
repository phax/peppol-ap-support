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
ALTER TABLE peppol_report         ADD id bigint IDENTITY(1,1) NOT NULL CONSTRAINT peppol_report_pk PRIMARY KEY;
ALTER TABLE peppol_sending_report ADD id bigint IDENTITY(1,1) NOT NULL CONSTRAINT peppol_sending_report_pk PRIMARY KEY;

-- The encoding of the payload (see EPeppolReportPayloadEncoding); existing rows are not compressed
ALTER TABLE peppol_report         ADD repencoding varchar(10) NOT NULL CONSTRAINT peppol_report_repencoding_df DEFAULT 'plain';
ALTER TABLE peppol_sending_report ADD repencoding varchar(10) NOT NULL CONSTRAINT peppol_sending_report_repencoding_df DEFAULT 'plain';
