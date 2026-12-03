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

import java.time.YearMonth;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.annotation.style.ReturnsMutableCopy;
import com.helger.base.state.ESuccess;
import com.helger.collection.commons.CommonsArrayList;
import com.helger.collection.commons.ICommonsList;
import com.helger.peppol.reportingsupport.domain.PeppolReportData;
import com.helger.peppol.reportingsupport.domain.PeppolReportInfo;
import com.helger.peppol.reportingsupport.domain.PeppolReportSendingReportData;
import com.helger.peppol.reportingsupport.domain.PeppolReportSendingReportInfo;

/**
 * Interface for reading the Peppol Reports and their sending reports, that were stored via
 * {@link IPeppolReportStorage}. The IDs are storage specific and must be treated as opaque.<br>
 * The <code>forEach</code> methods hand out one entry after the other, so that not all entries need
 * to be kept in memory. The consumers are invoked in the order of the creation date and time
 * descending (newest first). If reading fails in the middle, the consumer may already have received
 * some entries.
 *
 * @author Philip Helger
 * @since 2.6.0
 */
public interface IPeppolReportStorageReader
{
  /**
   * Iterate the metadata of all stored Peppol Reports of a period and a report type.
   *
   * @param aReportPeriod
   *        The year and month of the reports. May not be <code>null</code>.
   * @param eReportType
   *        The report type. May not be <code>null</code>.
   * @param aConsumer
   *        The consumer to be invoked for each report, newest first. May not be <code>null</code>.
   * @return {@link ESuccess#FAILURE} if reading from the storage failed. Never <code>null</code>.
   */
  @NonNull
  ESuccess forEachPeppolReportInfo (@NonNull YearMonth aReportPeriod,
                                    @NonNull EPeppolReportType eReportType,
                                    @NonNull Consumer <? super PeppolReportInfo> aConsumer);

  /**
   * Iterate all stored Peppol Reports of a period and a report type, including the report XML.
   *
   * @param aReportPeriod
   *        The year and month of the reports. May not be <code>null</code>.
   * @param eReportType
   *        The report type. May not be <code>null</code>.
   * @param aConsumer
   *        The consumer to be invoked with the ID and the data of each report, newest first. May not
   *        be <code>null</code>.
   * @return {@link ESuccess#FAILURE} if reading from the storage failed. Never <code>null</code>.
   */
  @NonNull
  ESuccess forEachPeppolReport (@NonNull YearMonth aReportPeriod,
                                @NonNull EPeppolReportType eReportType,
                                @NonNull BiConsumer <? super String, ? super PeppolReportData> aConsumer);

  /**
   * Get the metadata of all stored Peppol Reports of a period and a report type.
   *
   * @param aReportPeriod
   *        The year and month of the reports. May not be <code>null</code>.
   * @param eReportType
   *        The report type. May not be <code>null</code>.
   * @return <code>null</code> if reading from the storage failed. Otherwise a non-<code>null</code>
   *         but maybe empty list, ordered by the creation date and time descending (newest first).
   * @see #forEachPeppolReportInfo(YearMonth, EPeppolReportType, Consumer)
   */
  @Nullable
  @ReturnsMutableCopy
  default ICommonsList <PeppolReportInfo> getAllPeppolReports (@NonNull final YearMonth aReportPeriod,
                                                               @NonNull final EPeppolReportType eReportType)
  {
    final ICommonsList <PeppolReportInfo> ret = new CommonsArrayList <> ();
    if (forEachPeppolReportInfo (aReportPeriod, eReportType, ret::add).isFailure ())
      return null;
    return ret;
  }

  /**
   * Read a single stored Peppol Report including the report XML.
   *
   * @param sID
   *        The ID of the report, as returned by {@link PeppolReportInfo#getID()}. May be
   *        <code>null</code>.
   * @return <code>null</code> if no such report exists or if reading from the storage failed.
   */
  @Nullable
  PeppolReportData getPeppolReport (@Nullable String sID);

  /**
   * Iterate the metadata of all stored Peppol Report Sending Reports of a period and a report type.
   *
   * @param aReportPeriod
   *        The year and month of the reports. May not be <code>null</code>.
   * @param eReportType
   *        The report type. May not be <code>null</code>.
   * @param aConsumer
   *        The consumer to be invoked for each sending report, newest first. May not be
   *        <code>null</code>.
   * @return {@link ESuccess#FAILURE} if reading from the storage failed. Never <code>null</code>.
   */
  @NonNull
  ESuccess forEachPeppolReportingSendingReportInfo (@NonNull YearMonth aReportPeriod,
                                                    @NonNull EPeppolReportType eReportType,
                                                    @NonNull Consumer <? super PeppolReportSendingReportInfo> aConsumer);

  /**
   * Iterate all stored Peppol Report Sending Reports of a period and a report type, including the
   * sending report content.
   *
   * @param aReportPeriod
   *        The year and month of the reports. May not be <code>null</code>.
   * @param eReportType
   *        The report type. May not be <code>null</code>.
   * @param aConsumer
   *        The consumer to be invoked with the ID and the data of each sending report, newest first.
   *        May not be <code>null</code>.
   * @return {@link ESuccess#FAILURE} if reading from the storage failed. Never <code>null</code>.
   */
  @NonNull
  ESuccess forEachPeppolReportingSendingReport (@NonNull YearMonth aReportPeriod,
                                                @NonNull EPeppolReportType eReportType,
                                                @NonNull BiConsumer <? super String, ? super PeppolReportSendingReportData> aConsumer);

  /**
   * Get the metadata of all stored Peppol Report Sending Reports of a period and a report type.
   *
   * @param aReportPeriod
   *        The year and month of the reports. May not be <code>null</code>.
   * @param eReportType
   *        The report type. May not be <code>null</code>.
   * @return <code>null</code> if reading from the storage failed. Otherwise a non-<code>null</code>
   *         but maybe empty list, ordered by the creation date and time descending (newest first).
   * @see #forEachPeppolReportingSendingReportInfo(YearMonth, EPeppolReportType, Consumer)
   */
  @Nullable
  @ReturnsMutableCopy
  default ICommonsList <PeppolReportSendingReportInfo> getAllPeppolReportingSendingReports (@NonNull final YearMonth aReportPeriod,
                                                                                            @NonNull final EPeppolReportType eReportType)
  {
    final ICommonsList <PeppolReportSendingReportInfo> ret = new CommonsArrayList <> ();
    if (forEachPeppolReportingSendingReportInfo (aReportPeriod, eReportType, ret::add).isFailure ())
      return null;
    return ret;
  }

  /**
   * Read a single stored Peppol Report Sending Report including the sending report content.
   *
   * @param sID
   *        The ID of the sending report, as returned by
   *        {@link PeppolReportSendingReportInfo#getID()}. May be <code>null</code>.
   * @return <code>null</code> if no such sending report exists or if reading from the storage
   *         failed.
   */
  @Nullable
  PeppolReportSendingReportData getPeppolReportingSendingReport (@Nullable String sID);
}
