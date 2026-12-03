/*
 * Copyright (C) 2025-2026 Philip Helger
 * philip[at]helger[dot]com
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *         http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.helger.peppol.reportingsupport;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.peppol.reportingsupport.domain.PeppolReportData;
import com.helger.peppol.reportingsupport.domain.PeppolReportSendingReportData;

/**
 * Interface for storing Peppol Reports and their sending reports
 *
 * @author Philip Helger
 */
public interface IPeppolReportStorage
{
  /**
   * Store a new Peppol Report in the persistent storage.
   *
   * @param aReportData
   *        The report data. May not be <code>null</code>.
   * @return The storage specific ID of the new entry (the same ID as used by
   *         {@link IPeppolReportStorageReader}) if the data was stored, <code>null</code> if storing
   *         failed (e.g. because the backend is not reachable). Storage errors are reported via the
   *         return value and not via exceptions. Before v3.0.0 an <code>ESuccess</code> was
   *         returned.
   */
  @Nullable
  String storePeppolReport (@NonNull PeppolReportData aReportData);

  /**
   * Store a new Peppol Report Sending Report in the persistent storage.
   *
   * @param aSendingReportData
   *        The sending report data. May not be <code>null</code>.
   * @return The storage specific ID of the new entry (the same ID as used by
   *         {@link IPeppolReportStorageReader}) if the data was stored, <code>null</code> if storing
   *         failed (e.g. because the backend is not reachable). Storage errors are reported via the
   *         return value and not via exceptions. Before v3.0.0 an <code>ESuccess</code> was
   *         returned.
   */
  @Nullable
  String storePeppolReportingSendingReport (@NonNull PeppolReportSendingReportData aSendingReportData);
}
