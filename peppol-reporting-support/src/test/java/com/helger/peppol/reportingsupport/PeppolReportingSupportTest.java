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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.time.OffsetDateTime;
import java.time.YearMonth;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.junit.Test;

import com.helger.collection.commons.CommonsArrayList;
import com.helger.datetime.helper.PDTFactory;
import com.helger.peppol.reporting.api.PeppolReportingItem;
import com.helger.peppol.reporting.eusr.EndUserStatisticsReport;
import com.helger.peppol.reporting.jaxb.eusr.v110.EndUserStatisticsReportType;
import com.helger.peppol.reporting.jaxb.tsr.v101.TransactionStatisticsReportType;
import com.helger.peppol.reporting.tsr.TransactionStatisticsReport;
import com.helger.peppol.reportingsupport.domain.PeppolReportData;
import com.helger.peppol.reportingsupport.domain.PeppolReportSendingReportData;
import com.helger.peppolid.peppol.doctype.EPredefinedDocumentTypeIdentifier;
import com.helger.peppolid.peppol.process.EPredefinedProcessIdentifier;

/**
 * Test class for class {@link PeppolReportingSupport}.
 *
 * @author Philip Helger
 */
public final class PeppolReportingSupportTest
{
  private static final String MY_SPID = "PDE000001";

  @NonNull
  private static PeppolReportingItem _createItem (@NonNull final OffsetDateTime aNow)
  {
    return PeppolReportingItem.builder ()
                              .exchangeDateTime (aNow)
                              .directionSending ()
                              .c2ID (MY_SPID)
                              .c3ID ("POP000002")
                              .docTypeID (EPredefinedDocumentTypeIdentifier.INVOICE_EN16931_PEPPOL_V30)
                              .processID (EPredefinedProcessIdentifier.BIS3_BILLING)
                              .transportProtocolPeppolAS4v2 ()
                              .c1CountryCode ("FI")
                              .endUserID ("abc")
                              .build ();
  }

  @Test
  public void testEUSR ()
  {
    final OffsetDateTime aNow = PDTFactory.getCurrentOffsetDateTime ();
    final PeppolReportingItem aItem = _createItem (aNow);

    final TransactionStatisticsReportType aTSR = TransactionStatisticsReport.builder ()
                                                                            .monthOf (aNow)
                                                                            .reportingServiceProviderID (MY_SPID)
                                                                            .reportingItemList (new CommonsArrayList <> (aItem))
                                                                            .build ();
    final EndUserStatisticsReportType aEUSR = EndUserStatisticsReport.builder ()
                                                                     .monthOf (aNow)
                                                                     .reportingServiceProviderID (MY_SPID)
                                                                     .reportingItemList (new CommonsArrayList <> (aItem))
                                                                     .build ();

    // Handler that doesn't store anything
    final IPeppolReportStorage aStorage = new IPeppolReportStorage ()
    {
      @NonNull
      public String storePeppolReport (@NonNull final PeppolReportData aReportData)
      {
        return "report-" + aReportData.getReportType ().getID ();
      }

      @NonNull
      public String storePeppolReportingSendingReport (@NonNull final PeppolReportSendingReportData aSendingReportData)
      {
        return "sending-" + aSendingReportData.getReportType ().getID ();
      }
    };
    final PeppolReportingSupport aPRS = new PeppolReportingSupport (aStorage);

    // TSR
    PeppolReportStoringResult aResult = aPRS.validateAndStorePeppolTSR10 (aTSR, x -> {});
    assertTrue (aResult.isSuccess ());
    assertEquals (EPeppolReportStoringState.VALID_STORED, aResult.getState ());
    assertEquals ("report-tsr10", aResult.getReportID ());

    // EUSR
    aResult = aPRS.validateAndStorePeppolEUSR11 (aEUSR, x -> {});
    assertTrue (aResult.isSuccess ());
    assertEquals (EPeppolReportStoringState.VALID_STORED, aResult.getState ());
    assertEquals ("report-eusr11", aResult.getReportID ());

    // Sending
    final YearMonth aPeriod = YearMonth.from (aNow);
    PeppolReportSendingResult aSendingResult = aPRS.sendPeppolReport (aPeriod,
                                                                      EPeppolReportType.TSR_V10,
                                                                      "<TSR />",
                                                                      (aDocTypeID, aProcessID, sPayload) -> "<SendingReport />");
    assertTrue (aSendingResult.isSuccess ());
    assertTrue (aSendingResult.isSent ());
    assertEquals (EPeppolReportSendingState.SENT_STORED, aSendingResult.getState ());
    assertEquals ("sending-tsr10", aSendingResult.getSendingReportID ());

    aSendingResult = aPRS.sendPeppolReport (aPeriod, EPeppolReportType.TSR_V10, "<TSR />", (aDocTypeID, aProcessID, sPayload) -> {
      throw new IllegalStateException ("Test sending failure");
    });
    assertTrue (aSendingResult.isFailure ());
    assertFalse (aSendingResult.isSent ());
    assertEquals (EPeppolReportSendingState.SENDING_FAILED, aSendingResult.getState ());
    assertNull (aSendingResult.getSendingReportID ());
  }

  @Test
  public void testStorageFailure ()
  {
    final OffsetDateTime aNow = PDTFactory.getCurrentOffsetDateTime ();
    final TransactionStatisticsReportType aTSR = TransactionStatisticsReport.builder ()
                                                                            .monthOf (aNow)
                                                                            .reportingServiceProviderID (MY_SPID)
                                                                            .reportingItemList (new CommonsArrayList <> (_createItem (aNow)))
                                                                            .build ();

    // Handler that always fails
    final IPeppolReportStorage aStorage = new IPeppolReportStorage ()
    {
      @Nullable
      public String storePeppolReport (@NonNull final PeppolReportData aReportData)
      {
        return null;
      }

      @Nullable
      public String storePeppolReportingSendingReport (@NonNull final PeppolReportSendingReportData aSendingReportData)
      {
        return null;
      }
    };
    final PeppolReportingSupport aPRS = new PeppolReportingSupport (aStorage);

    final PeppolReportStoringResult aResult = aPRS.validateAndStorePeppolTSR10 (aTSR, x -> {});
    assertTrue (aResult.isFailure ());
    assertFalse (aResult.isStored ());
    assertEquals (EPeppolReportStoringState.STORAGE_FAILED, aResult.getState ());
    assertNull (aResult.getReportID ());

    final PeppolReportSendingResult aSendingResult = aPRS.sendPeppolReport (YearMonth.from (aNow),
                                                                            EPeppolReportType.TSR_V10,
                                                                            "<TSR />",
                                                                            (aDocTypeID, aProcessID, sPayload) -> "<SendingReport />");
    assertTrue (aSendingResult.isFailure ());
    assertTrue (aSendingResult.isSent ());
    assertEquals (EPeppolReportSendingState.SENT_STORAGE_FAILED, aSendingResult.getState ());
    assertNull (aSendingResult.getSendingReportID ());
  }
}
