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
package com.helger.peppol.reportingsupport.sql;

import java.time.YearMonth;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.helger.base.enforce.ValueEnforcer;
import com.helger.base.state.ESuccess;
import com.helger.base.string.StringParser;
import com.helger.base.wrapper.Wrapper;
import com.helger.collection.commons.ICommonsList;
import com.helger.datetime.helper.PDTFactory;
import com.helger.db.api.helper.DBValueHelper;
import com.helger.db.jdbc.callback.ConstantPreparedStatementDataProvider;
import com.helger.db.jdbc.executor.DBExecutor;
import com.helger.db.jdbc.executor.DBExecutor.CountAndKey;
import com.helger.db.jdbc.executor.DBResultRow;
import com.helger.peppol.reportingsupport.EPeppolReportType;
import com.helger.peppol.reportingsupport.IPeppolReportStorage;
import com.helger.peppol.reportingsupport.IPeppolReportStorageReader;
import com.helger.peppol.reportingsupport.domain.PeppolReportData;
import com.helger.peppol.reportingsupport.domain.PeppolReportInfo;
import com.helger.peppol.reportingsupport.domain.PeppolReportSendingReportData;
import com.helger.peppol.reportingsupport.domain.PeppolReportSendingReportInfo;

/**
 * Implementation of {@link IPeppolReportStorage} and {@link IPeppolReportStorageReader} for SQL
 * backend. The IDs used for reading are the values of the generated <code>id</code> columns.
 */
public class PeppolReportStorageSQL implements IPeppolReportStorage, IPeppolReportStorageReader
{
  private static final Logger LOGGER = LoggerFactory.getLogger (PeppolReportStorageSQL.class);

  private final Supplier <? extends PeppolReportDBExecutor> m_aDBExecutorSupplier;
  private final String m_sTableNamePrefix;

  /**
   * Constructor
   *
   * @param aDBExecutorSupplier
   *        The supplier for specific DB executors. May not be <code>null</code>.
   * @param sTableNamePrefix
   *        The table name prefix to use. May not be <code>null</code> but maybe empty.
   */
  public PeppolReportStorageSQL (@NonNull final Supplier <? extends PeppolReportDBExecutor> aDBExecutorSupplier,
                                 @NonNull final String sTableNamePrefix)
  {
    ValueEnforcer.notNull (aDBExecutorSupplier, "DBExecutorSupplier");
    ValueEnforcer.notNull (sTableNamePrefix, "TableNamePrefix");

    m_aDBExecutorSupplier = aDBExecutorSupplier;
    m_sTableNamePrefix = sTableNamePrefix;
  }

  /**
   * Parse a storage ID into the numeric SQL ID.
   *
   * @param sID
   *        The ID to parse. May be <code>null</code>.
   * @return A value &le; 0 if the ID is invalid.
   */
  private static long _parseID (@Nullable final String sID)
  {
    return StringParser.parseLong (sID, -1);
  }

  /**
   * Convert the generated key of an insert into a storage ID.
   *
   * @param aCAK
   *        The update count and generated key of the insert. May not be <code>null</code>.
   * @return The storage ID. Never <code>null</code>.
   * @throws IllegalStateException
   *         if not exactly one row was inserted or the generated key is not numeric
   */
  @NonNull
  private static String _getInsertedID (@NonNull final CountAndKey aCAK)
  {
    if (aCAK.getUpdateCount () != 1)
      throw new IllegalStateException ("Failed to create new SQL DB entry (" + aCAK.getUpdateCount () + ")");
    if (!(aCAK.getGeneratedKey () instanceof final Number aNumKey))
      throw new IllegalStateException ("The generated SQL DB key is not numeric: " + aCAK.getGeneratedKey ());
    return Long.toString (aNumKey.longValue ());
  }

  @NonNull
  private static YearMonth _getReportPeriod (@NonNull final DBResultRow aRow,
                                             final int nYearIndex,
                                             final int nMonthIndex)
  {
    return YearMonth.of (aRow.getAsInt (nYearIndex), aRow.getAsInt (nMonthIndex));
  }

  @Nullable
  public String storePeppolReport (@NonNull final PeppolReportData aReportData)
  {
    ValueEnforcer.notNull (aReportData, "ReportData");

    if (LOGGER.isDebugEnabled ())
      LOGGER.debug ("Trying to store Peppol Report in SQL DB");

    final DBExecutor aExecutor = m_aDBExecutorSupplier.get ();
    final Wrapper <String> aID = new Wrapper <> ();
    final ESuccess eSuccess = aExecutor.performInTransaction (() -> {
      // Create new
      final CountAndKey aCAK = aExecutor.insertOrUpdateAndGetGeneratedKey ("INSERT INTO " +
                                                                           m_sTableNamePrefix +
                                                                           "peppol_report (reptype, repyear, repmonth, repcreatedt, report, repvalid)" +
                                                                           " VALUES (?, ?, ?, ?, ?, ?)",
                                                                           new ConstantPreparedStatementDataProvider (DBValueHelper.getTrimmedToLength (aReportData.getReportType ()
                                                                                                                                                                   .getID (),
                                                                                                                                                        EPeppolReportType.MAX_LEN_ID),
                                                                                                                      Integer.valueOf (aReportData.getReportPeriod ()
                                                                                                                                                  .getYear ()),
                                                                                                                      Integer.valueOf (aReportData.getReportPeriod ()
                                                                                                                                                  .getMonthValue ()),
                                                                                                                      DBValueHelper.toTimestamp (PDTFactory.getWithMillisOnly (aReportData.getReportCreationDT ())),
                                                                                                                      aReportData.getReportXMLString (),
                                                                                                                      Boolean.valueOf (aReportData.isReportValid ())),
                                                                           "id",
                                                                           null);
      aID.set (_getInsertedID (aCAK));
    });
    if (eSuccess.isFailure ())
    {
      LOGGER.error ("Failed to insert Peppol Report into SQL DB");
      return null;
    }

    if (LOGGER.isDebugEnabled ())
      LOGGER.debug ("Successfully stored Peppol Report in SQL DB with ID " + aID.get ());

    return aID.get ();
  }

  @Nullable
  public String storePeppolReportingSendingReport (@NonNull final PeppolReportSendingReportData aSendingReportData)
  {
    ValueEnforcer.notNull (aSendingReportData, "aSendingReportData");

    if (LOGGER.isDebugEnabled ())
      LOGGER.debug ("Trying to store Peppol Report Sending Report in SQL DB");

    final DBExecutor aExecutor = m_aDBExecutorSupplier.get ();
    final Wrapper <String> aID = new Wrapper <> ();
    final ESuccess eSuccess = aExecutor.performInTransaction (() -> {
      // Create new
      final CountAndKey aCAK = aExecutor.insertOrUpdateAndGetGeneratedKey ("INSERT INTO " +
                                                                           m_sTableNamePrefix +
                                                                           "peppol_sending_report (reptype, repyear, repmonth, repcreatedt, sendingreport)" +
                                                                           " VALUES (?, ?, ?, ?, ?)",
                                                                           new ConstantPreparedStatementDataProvider (DBValueHelper.getTrimmedToLength (aSendingReportData.getReportType ()
                                                                                                                                                                          .getID (),
                                                                                                                                                        EPeppolReportType.MAX_LEN_ID),
                                                                                                                      Integer.valueOf (aSendingReportData.getReportPeriod ()
                                                                                                                                                         .getYear ()),
                                                                                                                      Integer.valueOf (aSendingReportData.getReportPeriod ()
                                                                                                                                                         .getMonthValue ()),
                                                                                                                      DBValueHelper.toTimestamp (PDTFactory.getWithMillisOnly (aSendingReportData.getReportCreationDT ())),
                                                                                                                      aSendingReportData.getSendingReportContent ()),
                                                                           "id",
                                                                           null);
      aID.set (_getInsertedID (aCAK));
    });
    if (eSuccess.isFailure ())
    {
      LOGGER.error ("Failed to insert Peppol Report Sending Report into SQL DB");
      return null;
    }

    if (LOGGER.isDebugEnabled ())
      LOGGER.debug ("Successfully stored Peppol Report Sending Report in SQL DB with ID " + aID.get ());

    return aID.get ();
  }

  @NonNull
  public ESuccess forEachPeppolReportInfo (@NonNull final YearMonth aReportPeriod,
                                           @NonNull final EPeppolReportType eReportType,
                                           @NonNull final Consumer <? super PeppolReportInfo> aConsumer)
  {
    ValueEnforcer.notNull (aReportPeriod, "ReportPeriod");
    ValueEnforcer.notNull (eReportType, "ReportType");
    ValueEnforcer.notNull (aConsumer, "Consumer");

    final DBExecutor aExecutor = m_aDBExecutorSupplier.get ();
    // Don't select the report itself
    final ESuccess eSuccess = aExecutor.queryAll ("SELECT id, repcreatedt, repvalid FROM " +
                                                  m_sTableNamePrefix +
                                                  "peppol_report" +
                                                  " WHERE reptype=? AND repyear=? AND repmonth=?" +
                                                  " ORDER BY repcreatedt DESC, id DESC",
                                                  new ConstantPreparedStatementDataProvider (eReportType.getID (),
                                                                        Integer.valueOf (aReportPeriod.getYear ()),
                                                                        Integer.valueOf (aReportPeriod.getMonthValue ())),
                                                  aRow -> aConsumer.accept (new PeppolReportInfo (aRow.getAsString (0),
                                                                                                  eReportType,
                                                                                                  aReportPeriod,
                                                                                                  aRow.getAsLocalDateTime (1),
                                                                                                  aRow.getAsBoolean (2))));
    if (eSuccess.isFailure ())
      LOGGER.error ("Failed to read Peppol Reports from SQL DB");
    return eSuccess;
  }

  @NonNull
  public ESuccess forEachPeppolReport (@NonNull final YearMonth aReportPeriod,
                                       @NonNull final EPeppolReportType eReportType,
                                       @NonNull final BiConsumer <? super String, ? super PeppolReportData> aConsumer)
  {
    ValueEnforcer.notNull (aReportPeriod, "ReportPeriod");
    ValueEnforcer.notNull (eReportType, "ReportType");
    ValueEnforcer.notNull (aConsumer, "Consumer");

    final DBExecutor aExecutor = m_aDBExecutorSupplier.get ();
    final ESuccess eSuccess = aExecutor.queryAll ("SELECT id, repcreatedt, report, repvalid FROM " +
                                                  m_sTableNamePrefix +
                                                  "peppol_report" +
                                                  " WHERE reptype=? AND repyear=? AND repmonth=?" +
                                                  " ORDER BY repcreatedt DESC, id DESC",
                                                  new ConstantPreparedStatementDataProvider (eReportType.getID (),
                                                                        Integer.valueOf (aReportPeriod.getYear ()),
                                                                        Integer.valueOf (aReportPeriod.getMonthValue ())),
                                                  aRow -> aConsumer.accept (aRow.getAsString (0),
                                                                            new PeppolReportData (eReportType,
                                                                                                  aReportPeriod,
                                                                                                  aRow.getAsLocalDateTime (1),
                                                                                                  aRow.getAsString (2),
                                                                                                  aRow.getAsBoolean (3))));
    if (eSuccess.isFailure ())
      LOGGER.error ("Failed to read Peppol Reports from SQL DB");
    return eSuccess;
  }

  @Nullable
  public PeppolReportData getPeppolReport (@Nullable final String sID)
  {
    final long nID = _parseID (sID);
    if (nID <= 0)
      return null;

    final DBExecutor aExecutor = m_aDBExecutorSupplier.get ();
    final ICommonsList <DBResultRow> aRows = aExecutor.queryAll ("SELECT reptype, repyear, repmonth, repcreatedt, report, repvalid FROM " +
                                                                 m_sTableNamePrefix +
                                                                 "peppol_report" +
                                                                 " WHERE id=?",
                                                                 new ConstantPreparedStatementDataProvider (Long.valueOf (nID)));
    if (aRows == null)
    {
      LOGGER.error ("Failed to read Peppol Report '" + sID + "' from SQL DB");
      return null;
    }

    final DBResultRow aRow = aRows.getFirstOrNull ();
    if (aRow == null)
      return null;

    final EPeppolReportType eReportType = EPeppolReportType.getFromIDOrNull (aRow.getAsString (0));
    if (eReportType == null)
    {
      LOGGER.error ("Peppol Report '" + sID + "' has the unsupported report type '" + aRow.getAsString (0) + "'");
      return null;
    }

    return new PeppolReportData (eReportType,
                                 _getReportPeriod (aRow, 1, 2),
                                 aRow.getAsLocalDateTime (3),
                                 aRow.getAsString (4),
                                 aRow.getAsBoolean (5));
  }

  @NonNull
  public ESuccess forEachPeppolReportingSendingReportInfo (@NonNull final YearMonth aReportPeriod,
                                                           @NonNull final EPeppolReportType eReportType,
                                                           @NonNull final Consumer <? super PeppolReportSendingReportInfo> aConsumer)
  {
    ValueEnforcer.notNull (aReportPeriod, "ReportPeriod");
    ValueEnforcer.notNull (eReportType, "ReportType");
    ValueEnforcer.notNull (aConsumer, "Consumer");

    final DBExecutor aExecutor = m_aDBExecutorSupplier.get ();
    // Don't select the content itself - just check if it is present
    final ESuccess eSuccess = aExecutor.queryAll ("SELECT id, repcreatedt, CASE WHEN sendingreport IS NULL THEN 0 ELSE 1 END FROM " +
                                                  m_sTableNamePrefix +
                                                  "peppol_sending_report" +
                                                  " WHERE reptype=? AND repyear=? AND repmonth=?" +
                                                  " ORDER BY repcreatedt DESC, id DESC",
                                                  new ConstantPreparedStatementDataProvider (eReportType.getID (),
                                                                        Integer.valueOf (aReportPeriod.getYear ()),
                                                                        Integer.valueOf (aReportPeriod.getMonthValue ())),
                                                  aRow -> aConsumer.accept (new PeppolReportSendingReportInfo (aRow.getAsString (0),
                                                                                                               eReportType,
                                                                                                               aReportPeriod,
                                                                                                               aRow.getAsLocalDateTime (1),
                                                                                                               aRow.getAsInt (2) != 0)));
    if (eSuccess.isFailure ())
      LOGGER.error ("Failed to read Peppol Report Sending Reports from SQL DB");
    return eSuccess;
  }

  @NonNull
  public ESuccess forEachPeppolReportingSendingReport (@NonNull final YearMonth aReportPeriod,
                                                       @NonNull final EPeppolReportType eReportType,
                                                       @NonNull final BiConsumer <? super String, ? super PeppolReportSendingReportData> aConsumer)
  {
    ValueEnforcer.notNull (aReportPeriod, "ReportPeriod");
    ValueEnforcer.notNull (eReportType, "ReportType");
    ValueEnforcer.notNull (aConsumer, "Consumer");

    final DBExecutor aExecutor = m_aDBExecutorSupplier.get ();
    final ESuccess eSuccess = aExecutor.queryAll ("SELECT id, repcreatedt, sendingreport FROM " +
                                                  m_sTableNamePrefix +
                                                  "peppol_sending_report" +
                                                  " WHERE reptype=? AND repyear=? AND repmonth=?" +
                                                  " ORDER BY repcreatedt DESC, id DESC",
                                                  new ConstantPreparedStatementDataProvider (eReportType.getID (),
                                                                        Integer.valueOf (aReportPeriod.getYear ()),
                                                                        Integer.valueOf (aReportPeriod.getMonthValue ())),
                                                  aRow -> aConsumer.accept (aRow.getAsString (0),
                                                                            new PeppolReportSendingReportData (eReportType,
                                                                                                               aReportPeriod,
                                                                                                               aRow.getAsLocalDateTime (1),
                                                                                                               aRow.getAsString (2))));
    if (eSuccess.isFailure ())
      LOGGER.error ("Failed to read Peppol Report Sending Reports from SQL DB");
    return eSuccess;
  }

  @Nullable
  public PeppolReportSendingReportData getPeppolReportingSendingReport (@Nullable final String sID)
  {
    final long nID = _parseID (sID);
    if (nID <= 0)
      return null;

    final DBExecutor aExecutor = m_aDBExecutorSupplier.get ();
    final ICommonsList <DBResultRow> aRows = aExecutor.queryAll ("SELECT reptype, repyear, repmonth, repcreatedt, sendingreport FROM " +
                                                                 m_sTableNamePrefix +
                                                                 "peppol_sending_report" +
                                                                 " WHERE id=?",
                                                                 new ConstantPreparedStatementDataProvider (Long.valueOf (nID)));
    if (aRows == null)
    {
      LOGGER.error ("Failed to read Peppol Report Sending Report '" + sID + "' from SQL DB");
      return null;
    }

    final DBResultRow aRow = aRows.getFirstOrNull ();
    if (aRow == null)
      return null;

    final EPeppolReportType eReportType = EPeppolReportType.getFromIDOrNull (aRow.getAsString (0));
    if (eReportType == null)
    {
      LOGGER.error ("Peppol Report Sending Report '" +
                    sID +
                    "' has the unsupported report type '" +
                    aRow.getAsString (0) +
                    "'");
      return null;
    }

    return new PeppolReportSendingReportData (eReportType,
                                              _getReportPeriod (aRow, 1, 2),
                                              aRow.getAsLocalDateTime (3),
                                              aRow.getAsString (4));
  }
}
