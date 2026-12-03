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
package com.helger.peppol.reportingsupport.mongodb;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.time.LocalDateTime;
import java.util.Date;

import org.bson.Document;
import org.bson.types.Binary;
import org.bson.types.ObjectId;
import org.jspecify.annotations.NonNull;
import org.junit.Test;

import com.helger.base.concurrent.ThreadHelper;
import com.helger.config.Config;
import com.helger.config.IConfig;
import com.helger.config.source.resource.properties.ConfigurationSourceProperties;
import com.helger.datetime.helper.PDTFactory;
import com.helger.io.resource.ClassPathResource;
import com.helger.peppol.reporting.api.backend.PeppolReportingBackendException;
import com.helger.peppol.reportingsupport.EPeppolReportPayloadEncoding;
import com.helger.peppol.reportingsupport.EPeppolReportType;
import com.helger.peppol.reportingsupport.PeppolReportPayloadHelper;
import com.helger.peppol.reportingsupport.TestHelper;
import com.helger.peppol.reportingsupport.domain.PeppolReportData;
import com.helger.peppol.reportingsupport.domain.PeppolReportSendingReportData;
import com.helger.typeconvert.impl.TypeConverter;
import com.mongodb.client.model.Filters;

/**
 * Test class for class {@link PeppolReportStorageMongoDB}.
 *
 * @author Philip Helger
 */
public final class PeppolReportStorageMongoDBTest
{
  @NonNull
  private static Document _getRawDocument (@NonNull final PeppolReportMongoDBHandler aHdl,
                                           @NonNull final String sCollectionName,
                                           @NonNull final String sID)
  {
    final Document ret = aHdl.get ().getCollection (sCollectionName).find (Filters.eq ("_id", new ObjectId (sID))).first ();
    assertNotNull (ret);
    return ret;
  }

  private static void _runEncodingCases (@NonNull final PeppolReportMongoDBHandler aHdl,
                                         @NonNull final PeppolReportStorageMongoDB aStorage)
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
    final String sReports = aStorage.getCollectionNamePeppolReports ();
    final String sSendingReports = aStorage.getCollectionNamePeppolReportingSendingReports ();

    // Below the default threshold
    String sID = aStorage.storePeppolReport (aReport);
    Document aDoc = _getRawDocument (aHdl, sReports, sID);
    assertEquals (EPeppolReportPayloadEncoding.PLAIN.getID (),
                  aDoc.getString (PeppolReportStorageMongoDB.BSON_PAYLOAD_ENCODING));
    assertTrue (aDoc.get (PeppolReportStorageMongoDB.BSON_PAYLOAD) instanceof String);
    assertEquals (aReport, aStorage.getPeppolReport (sID));
    sID = aStorage.storePeppolReportingSendingReport (aSendingReport);
    aDoc = _getRawDocument (aHdl, sSendingReports, sID);
    assertEquals (EPeppolReportPayloadEncoding.PLAIN.getID (),
                  aDoc.getString (PeppolReportStorageMongoDB.BSON_PAYLOAD_ENCODING));
    assertEquals (aSendingReport, aStorage.getPeppolReportingSendingReport (sID));

    // Always compress
    aStorage.setCompressionThresholdBytes (0);
    try
    {
      sID = aStorage.storePeppolReport (aReport);
      aDoc = _getRawDocument (aHdl, sReports, sID);
      assertEquals (EPeppolReportPayloadEncoding.GZIP.getID (),
                    aDoc.getString (PeppolReportStorageMongoDB.BSON_PAYLOAD_ENCODING));
      assertTrue (aDoc.get (PeppolReportStorageMongoDB.BSON_PAYLOAD) instanceof Binary);
      assertEquals (aReport, aStorage.getPeppolReport (sID));
      sID = aStorage.storePeppolReportingSendingReport (aSendingReport);
      aDoc = _getRawDocument (aHdl, sSendingReports, sID);
      assertEquals (EPeppolReportPayloadEncoding.GZIP.getID (),
                    aDoc.getString (PeppolReportStorageMongoDB.BSON_PAYLOAD_ENCODING));
      assertEquals (aSendingReport, aStorage.getPeppolReportingSendingReport (sID));
    }
    finally
    {
      aStorage.setCompressionThresholdBytes (PeppolReportPayloadHelper.DEFAULT_COMPRESSION_THRESHOLD_BYTES);
    }

    // Documents written before v3.0.0 have no encoding
    final ObjectId aLegacyID = new ObjectId ();
    aHdl.get ()
        .getCollection (sReports)
        .insertOne (new Document ().append (PeppolReportStorageMongoDB.BSON_ID, aLegacyID)
                                   .append (PeppolReportStorageMongoDB.BSON_REPORT_TYPE,
                                            EPeppolReportType.TSR_V10.getID ())
                                   .append (PeppolReportStorageMongoDB.BSON_YEAR,
                                            Integer.valueOf (TestHelper.LARGE_PERIOD.getYear ()))
                                   .append (PeppolReportStorageMongoDB.BSON_MONTH,
                                            Integer.valueOf (TestHelper.LARGE_PERIOD.getMonthValue ()))
                                   .append (PeppolReportStorageMongoDB.BSON_CREATION_DT,
                                            TypeConverter.convert (aNow, Date.class))
                                   .append (PeppolReportStorageMongoDB.BSON_PAYLOAD, "<LegacyReport />")
                                   .append (PeppolReportStorageMongoDB.BSON_PAYLOAD_VALID, Boolean.FALSE));
    assertEquals (new PeppolReportData (EPeppolReportType.TSR_V10,
                                        TestHelper.LARGE_PERIOD,
                                        aNow,
                                        "<LegacyReport />",
                                        false),
                  aStorage.getPeppolReport (aLegacyID.toHexString ()));

    // A compressed payload exceeding the BSON document limit of 16MB must fail gracefully
    assertNull (aStorage.storePeppolReport (new PeppolReportData (EPeppolReportType.TSR_V10,
                                                                  TestHelper.LARGE_PERIOD,
                                                                  aNow,
                                                                  TestHelper.createIncompressiblePayload (24 *
                                                                                                          1024 *
                                                                                                          1024),
                                                                  true)));
  }

  @Test
  public void testBasic () throws PeppolReportingBackendException
  {
    // Use Test specific configuration
    final IConfig aConfig = new Config (new ConfigurationSourceProperties (new ClassPathResource ("application-mongodb.properties")));

    try (final PeppolReportMongoDBHandler aHdl = PeppolReportMongoDBHandler.createPeppolReportingConfigured (aConfig))
    {
      // Required in some cases
      ThreadHelper.sleep (100);

      final PeppolReportStorageMongoDB aStorage = new PeppolReportStorageMongoDB (aHdl);
      TestHelper.runCases (aStorage);
      TestHelper.runLargeCases (aStorage);
      _runEncodingCases (aHdl, aStorage);
    }
  }
}
