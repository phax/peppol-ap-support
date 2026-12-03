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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import java.time.LocalDateTime;

import org.jspecify.annotations.NonNull;
import org.junit.Test;

import com.helger.collection.commons.ICommonsList;
import com.helger.config.Config;
import com.helger.config.IConfig;
import com.helger.config.source.resource.properties.ConfigurationSourceProperties;
import com.helger.datetime.helper.PDTFactory;
import com.helger.db.api.helper.DBValueHelper;
import com.helger.db.jdbc.callback.ConstantPreparedStatementDataProvider;
import com.helger.db.jdbc.executor.DBExecutor.CountAndKey;
import com.helger.db.jdbc.executor.DBResultRow;
import com.helger.io.resource.ClassPathResource;
import com.helger.peppol.reportingsupport.EPeppolReportPayloadEncoding;
import com.helger.peppol.reportingsupport.EPeppolReportType;
import com.helger.peppol.reportingsupport.PeppolReportPayloadHelper;
import com.helger.peppol.reportingsupport.TestHelper;
import com.helger.peppol.reportingsupport.domain.PeppolReportData;
import com.helger.peppol.reportingsupport.domain.PeppolReportSendingReportData;

/**
 * Test class for class {@link PeppolReportStorageSQL}.
 *
 * @author Philip Helger
 */
public final class PeppolReportStorageSQLTest
{
  @NonNull
  private static String _getStoredEncoding (@NonNull final PeppolReportSQLHandler aHdl,
                                            @NonNull final String sTableName,
                                            @NonNull final String sID)
  {
    final ICommonsList <DBResultRow> aRows = aHdl.get ()
                                                 .queryAll ("SELECT repencoding FROM " +
                                                            aHdl.getTableNamePrefix () +
                                                            sTableName +
                                                            " WHERE id=?",
                                                            new ConstantPreparedStatementDataProvider (Long.valueOf (sID)));
    assertNotNull (aRows);
    assertEquals (1, aRows.size ());
    return aRows.getFirstOrNull ().getAsString (0);
  }

  private static void _runEncodingCases (@NonNull final PeppolReportSQLHandler aHdl,
                                         @NonNull final PeppolReportStorageSQL aStorage)
  {
    final LocalDateTime aNow = PDTFactory.getCurrentLocalDateTimeMillisOnly ();
    final PeppolReportData aReport = new PeppolReportData (EPeppolReportType.TSR_V10,
                                                           TestHelper.LARGE_PERIOD,
                                                           aNow,
                                                           "<SmallReport />",
                                                           true);
    final PeppolReportSendingReportData aSendingReport = new PeppolReportSendingReportData (EPeppolReportType.TSR_V10,
                                                                                           TestHelper.LARGE_PERIOD,
                                                                                           aNow,
                                                                                           "<SmallSendingReport />");

    // Below the default threshold
    String sID = aStorage.storePeppolReport (aReport);
    assertEquals (EPeppolReportPayloadEncoding.PLAIN.getID (), _getStoredEncoding (aHdl, "peppol_report", sID));
    assertEquals (aReport, aStorage.getPeppolReport (sID));
    sID = aStorage.storePeppolReportingSendingReport (aSendingReport);
    assertEquals (EPeppolReportPayloadEncoding.PLAIN.getID (),
                  _getStoredEncoding (aHdl, "peppol_sending_report", sID));
    assertEquals (aSendingReport, aStorage.getPeppolReportingSendingReport (sID));

    // Always compress
    aStorage.setCompressionThresholdBytes (0);
    try
    {
      sID = aStorage.storePeppolReport (aReport);
      assertEquals (EPeppolReportPayloadEncoding.GZIP.getID (), _getStoredEncoding (aHdl, "peppol_report", sID));
      assertEquals (aReport, aStorage.getPeppolReport (sID));
      sID = aStorage.storePeppolReportingSendingReport (aSendingReport);
      assertEquals (EPeppolReportPayloadEncoding.GZIP.getID (),
                    _getStoredEncoding (aHdl, "peppol_sending_report", sID));
      assertEquals (aSendingReport, aStorage.getPeppolReportingSendingReport (sID));
    }
    finally
    {
      aStorage.setCompressionThresholdBytes (PeppolReportPayloadHelper.DEFAULT_COMPRESSION_THRESHOLD_BYTES);
    }

    // Rows written before v3.0.0 have no encoding - the column default applies
    final PeppolReportDBExecutor aExecutor = aHdl.get ();
    final CountAndKey aCAK = aExecutor.insertOrUpdateAndGetGeneratedKey ("INSERT INTO " +
                                                                         aHdl.getTableNamePrefix () +
                                                                         "peppol_report (reptype, repyear, repmonth, repcreatedt, report, repvalid)" +
                                                                         " VALUES (?, ?, ?, ?, ?, ?)",
                                                                         new ConstantPreparedStatementDataProvider (EPeppolReportType.TSR_V10.getID (),
                                                                                                                    Integer.valueOf (TestHelper.LARGE_PERIOD.getYear ()),
                                                                                                                    Integer.valueOf (TestHelper.LARGE_PERIOD.getMonthValue ()),
                                                                                                                    DBValueHelper.toTimestamp (aNow),
                                                                                                                    "<LegacyReport />",
                                                                                                                    Boolean.FALSE),
                                                                         "id",
                                                                         null);
    assertEquals (1, aCAK.getUpdateCount ());
    sID = Long.toString (((Number) aCAK.getGeneratedKey ()).longValue ());
    assertEquals (EPeppolReportPayloadEncoding.PLAIN.getID (), _getStoredEncoding (aHdl, "peppol_report", sID));
    assertEquals (new PeppolReportData (EPeppolReportType.TSR_V10,
                                        TestHelper.LARGE_PERIOD,
                                        aNow,
                                        "<LegacyReport />",
                                        false),
                  aStorage.getPeppolReport (sID));
  }

  private void _runTests (@NonNull final IConfig aConfig)
  {
    try (final PeppolReportSQLHandler aHdl = new PeppolReportSQLHandler (aConfig))
    {
      final PeppolReportStorageSQL aStorage = new PeppolReportStorageSQL (aHdl, aHdl.getTableNamePrefix ());
      TestHelper.runCases (aStorage);
      TestHelper.runLargeCases (aStorage);
      _runEncodingCases (aHdl, aStorage);

      // Storing into a non-existing schema must fail gracefully
      final PeppolReportStorageSQL aBrokenStorage = new PeppolReportStorageSQL (aHdl, "nonexistingschema.");
      TestHelper.runFailureCases (aBrokenStorage);
    }
  }

  @Test
  public void testMySQL ()
  {
    final IConfig aConfig = new Config (new ConfigurationSourceProperties (new ClassPathResource ("application-mysql.properties")));
    _runTests (aConfig);

    // A compressed payload exceeding "max_allowed_packet" (64MB by default) must fail gracefully
    try (final PeppolReportSQLHandler aHdl = new PeppolReportSQLHandler (aConfig))
    {
      final PeppolReportStorageSQL aStorage = new PeppolReportStorageSQL (aHdl, aHdl.getTableNamePrefix ());
      assertNull (aStorage.storePeppolReport (new PeppolReportData (EPeppolReportType.TSR_V10,
                                                                    TestHelper.LARGE_PERIOD,
                                                                    PDTFactory.getCurrentLocalDateTimeMillisOnly (),
                                                                    TestHelper.createIncompressiblePayload (70 *
                                                                                                            1024 *
                                                                                                            1024),
                                                                    true)));
    }
  }

  @Test
  public void testPostgreSQL ()
  {
    _runTests (new Config (new ConfigurationSourceProperties (new ClassPathResource ("application-postgresql.properties"))));
  }

  @Test
  public void testSQLServer ()
  {
    _runTests (new Config (new ConfigurationSourceProperties (new ClassPathResource ("application-sqlserver.properties"))));
  }

  @Test
  public void testDB2 ()
  {
    _runTests (new Config (new ConfigurationSourceProperties (new ClassPathResource ("application-db2.properties"))));
  }

  @Test
  public void testOracle ()
  {
    _runTests (new Config (new ConfigurationSourceProperties (new ClassPathResource ("application-oracle.properties"))));
  }
}
