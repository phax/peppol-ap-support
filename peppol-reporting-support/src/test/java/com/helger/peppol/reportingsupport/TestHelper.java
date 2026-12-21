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
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.Random;

import org.jspecify.annotations.NonNull;

import com.helger.base.string.StringHelper;
import com.helger.collection.commons.CommonsArrayList;
import com.helger.collection.commons.CommonsHashSet;
import com.helger.collection.commons.ICommonsList;
import com.helger.datetime.helper.PDTFactory;
import com.helger.peppol.reportingsupport.domain.PeppolReportData;
import com.helger.peppol.reportingsupport.domain.PeppolReportInfo;
import com.helger.peppol.reportingsupport.domain.PeppolReportSendingReportData;
import com.helger.peppol.reportingsupport.domain.PeppolReportSendingReportInfo;

public final class TestHelper
{
  /** The size every storage must accept: 100 MB */
  public static final int LARGE_PAYLOAD_CHARS = 100 * 1024 * 1024;
  /** The period used for the large reports */
  public static final YearMonth LARGE_PERIOD = YearMonth.of (2020, 2);

  private TestHelper ()
  {}

  /**
   * Create a TSR like report that is about as repetitive as a real one.
   *
   * @param nMinChars
   *        The minimum number of chars.
   * @return The report. Never <code>null</code>.
   */
  @NonNull
  public static String createLargeReport (final int nMinChars)
  {
    final StringBuilder aSB = new StringBuilder (nMinChars + 1024);
    aSB.append ("<TransactionStatisticsReport xmlns=\"urn:fdc:peppol:transaction-statistics-report:1.0\">");
    int i = 0;
    while (aSB.length () < nMinChars)
    {
      aSB.append ("<Subtotal type=\"PerSP-DT-PR-CC\"><Key metaSchemeID=\"SP\" schemeID=\"CertSubjectCN\">POP")
         .append (StringHelper.getLeadingZero (i % 500, 6))
         .append ("</Key><Key metaSchemeID=\"DT\" schemeID=\"busdox-docid-qns\">urn:oasis:names:specification:ubl:schema:xsd:Invoice-2::Invoice##urn:cen.eu:en16931:2017#compliant#urn:fdc:peppol.eu:2017:poacc:billing:3.0::2.1</Key>")
         .append ("<Key metaSchemeID=\"PR\" schemeID=\"cenbii-procid-ubl\">urn:fdc:peppol.eu:2017:poacc:billing:01:1.0</Key><Key metaSchemeID=\"CC\" schemeID=\"EndUserCountry\">C")
         .append (i % 20)
         .append ("</Key><Incoming>")
         .append (i % 9973)
         .append ("</Incoming><Outgoing>")
         .append (i % 7919)
         .append ("</Outgoing></Subtotal>");
      i++;
    }
    aSB.append ("</TransactionStatisticsReport>");
    return aSB.toString ();
  }

  /**
   * Create a payload that cannot be compressed well.
   *
   * @param nChars
   *        The number of chars.
   * @return The payload. Never <code>null</code>.
   */
  @NonNull
  public static String createIncompressiblePayload (final int nChars)
  {
    final String sAlphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/";
    final Random aRandom = new SecureRandom ();
    final char [] aChars = new char [nChars];
    for (int i = 0; i < nChars; ++i)
      aChars[i] = sAlphabet.charAt (aRandom.nextInt (sAlphabet.length ()));
    return new String (aChars);
  }

  @NonNull
  private static PeppolReportInfo _findReport (@NonNull final ICommonsList <PeppolReportInfo> aList,
                                               @NonNull final LocalDateTime aCreationDT)
  {
    final PeppolReportInfo ret = aList.findFirst (x -> x.getReportCreationDT ().equals (aCreationDT));
    assertNotNull ("No report created at " + aCreationDT + " in " + aList, ret);
    return ret;
  }

  @NonNull
  private static PeppolReportSendingReportInfo _findSendingReport (@NonNull final ICommonsList <PeppolReportSendingReportInfo> aList,
                                                                   @NonNull final LocalDateTime aCreationDT)
  {
    final PeppolReportSendingReportInfo ret = aList.findFirst (x -> x.getReportCreationDT ().equals (aCreationDT));
    assertNotNull ("No sending report created at " + aCreationDT + " in " + aList, ret);
    return ret;
  }

  private static void _runReaderCases (@NonNull final IPeppolReportStorageReader aReader,
                                       @NonNull final EPeppolReportType eReportType,
                                       @NonNull final YearMonth aPeriod,
                                       @NonNull final LocalDateTime aNow,
                                       @NonNull final String sLargeReport)
  {
    // Reports of the period
    final ICommonsList <PeppolReportInfo> aReports = aReader.getAllPeppolReports (aPeriod, eReportType);
    assertNotNull (aReports);
    assertTrue (aReports.size () >= 3);
    for (int i = 1; i < aReports.size (); ++i)
      assertFalse ("Not newest first: " + aReports,
                   aReports.get (i).getReportCreationDT ().isAfter (aReports.get (i - 1).getReportCreationDT ()));
    for (final PeppolReportInfo aInfo : aReports)
    {
      assertEquals (eReportType, aInfo.getReportType ());
      assertEquals (aPeriod, aInfo.getReportPeriod ());
    }

    PeppolReportInfo aInfo = _findReport (aReports, aNow);
    assertTrue (aInfo.isReportValid ());
    assertEquals (new PeppolReportData (eReportType, aPeriod, aNow, "<DummyReport />", true),
                  aReader.getPeppolReport (aInfo.getID ()));

    aInfo = _findReport (aReports, aNow.plusSeconds (1));
    assertFalse (aInfo.isReportValid ());
    assertEquals (new PeppolReportData (eReportType, aPeriod, aNow.plusSeconds (1), "<InvalidReport />", false),
                  aReader.getPeppolReport (aInfo.getID ()));

    aInfo = _findReport (aReports, aNow.plusSeconds (2));
    assertEquals (new PeppolReportData (eReportType, aPeriod, aNow.plusSeconds (2), sLargeReport, true),
                  aReader.getPeppolReport (aInfo.getID ()));

    // Iterate with full data - same IDs in the same order as the metadata
    final ICommonsList <String> aIDs = new CommonsArrayList <> ();
    assertTrue (aReader.forEachPeppolReport (aPeriod, eReportType, (sID, aData) -> {
      aIDs.add (sID);
      assertEquals (aData, aReader.getPeppolReport (sID));
    }).isSuccess ());
    assertEquals (aReports.getAllMapped (PeppolReportInfo::getID), aIDs);

    // Reports of the old period
    final YearMonth aOldPeriod = YearMonth.of (2020, 1);
    aInfo = _findReport (aReader.getAllPeppolReports (aOldPeriod, eReportType), aNow.plusSeconds (3));
    assertEquals (new PeppolReportData (eReportType, aOldPeriod, aNow.plusSeconds (3), "<OldReport />", true),
                  aReader.getPeppolReport (aInfo.getID ()));

    // Sending reports
    final ICommonsList <PeppolReportSendingReportInfo> aSendingReports = aReader.getAllPeppolReportingSendingReports (aPeriod,
                                                                                                                       eReportType);
    assertNotNull (aSendingReports);
    assertTrue (aSendingReports.size () >= 2);
    for (int i = 1; i < aSendingReports.size (); ++i)
      assertFalse ("Not newest first: " + aSendingReports,
                   aSendingReports.get (i)
                                  .getReportCreationDT ()
                                  .isAfter (aSendingReports.get (i - 1).getReportCreationDT ()));

    final ICommonsList <String> aSendingIDs = new CommonsArrayList <> ();
    assertTrue (aReader.forEachPeppolReportingSendingReport (aPeriod, eReportType, (sID, aData) -> {
      aSendingIDs.add (sID);
      assertEquals (aData, aReader.getPeppolReportingSendingReport (sID));
    }).isSuccess ());
    assertEquals (aSendingReports.getAllMapped (PeppolReportSendingReportInfo::getID), aSendingIDs);

    PeppolReportSendingReportInfo aSendingInfo = _findSendingReport (aSendingReports, aNow);
    assertTrue (aSendingInfo.hasSendingReportContent ());
    assertEquals (new PeppolReportSendingReportData (eReportType, aPeriod, aNow, "<DummySendingReport />"),
                  aReader.getPeppolReportingSendingReport (aSendingInfo.getID ()));

    aSendingInfo = _findSendingReport (aSendingReports, aNow.plusSeconds (1));
    assertFalse (aSendingInfo.hasSendingReportContent ());
    assertEquals (new PeppolReportSendingReportData (eReportType, aPeriod, aNow.plusSeconds (1), null),
                  aReader.getPeppolReportingSendingReport (aSendingInfo.getID ()));

    // Invalid IDs
    assertNull (aReader.getPeppolReport (null));
    assertNull (aReader.getPeppolReport (""));
    assertNull (aReader.getPeppolReport ("does-not-exist"));
    assertNull (aReader.getPeppolReport ("../pom.xml"));
    assertNull (aReader.getPeppolReportingSendingReport (null));
    assertNull (aReader.getPeppolReportingSendingReport ("does-not-exist"));
  }

  @NonNull
  private static String _store (@NonNull final IPeppolReportStorage aStorage, @NonNull final PeppolReportData aData)
  {
    final String sID = aStorage.storePeppolReport (aData);
    assertTrue (StringHelper.isNotEmpty (sID));

    // The returned ID is the one of the reader
    if (aStorage instanceof final IPeppolReportStorageReader aReader)
    {
      assertEquals (aData, aReader.getPeppolReport (sID));
      assertEquals (sID,
                    _findReport (aReader.getAllPeppolReports (aData.getReportPeriod (), aData.getReportType ()),
                                 aData.getReportCreationDT ()).getID ());
    }
    return sID;
  }

  @NonNull
  private static String _store (@NonNull final IPeppolReportStorage aStorage,
                                @NonNull final PeppolReportSendingReportData aData)
  {
    final String sID = aStorage.storePeppolReportingSendingReport (aData);
    assertTrue (StringHelper.isNotEmpty (sID));

    // The returned ID is the one of the reader
    if (aStorage instanceof final IPeppolReportStorageReader aReader)
    {
      assertEquals (aData, aReader.getPeppolReportingSendingReport (sID));
      assertEquals (sID,
                    _findSendingReport (aReader.getAllPeppolReportingSendingReports (aData.getReportPeriod (),
                                                                                       aData.getReportType ()),
                                        aData.getReportCreationDT ()).getID ());
    }
    return sID;
  }

  public static void runCases (@NonNull final IPeppolReportStorage aStorage)
  {
    for (final EPeppolReportType e : EPeppolReportType.values ())
    {
      // Storages keep millisecond precision only
      final LocalDateTime aNow = PDTFactory.getCurrentLocalDateTimeMillisOnly ();
      final YearMonth aPeriod = YearMonth.from (aNow).minusMonths (1);
      final ICommonsList <String> aReportIDs = new CommonsArrayList <> ();

      // Test with valid report
      aReportIDs.add (_store (aStorage, new PeppolReportData (e, aPeriod, aNow, "<DummyReport />", true)));

      // Test with invalid report
      aReportIDs.add (_store (aStorage,
                              new PeppolReportData (e, aPeriod, aNow.plusSeconds (1), "<InvalidReport />", false)));

      // Test with a larger report payload (> 64KB to exceed MySQL "text" limits if misconfigured)
      final String sLargeReport = "<LargeReport>" + StringHelper.getRepeated ('X', 100_000) + "</LargeReport>";
      aReportIDs.add (_store (aStorage, new PeppolReportData (e, aPeriod, aNow.plusSeconds (2), sLargeReport, true)));

      // Test with a far-past period
      final YearMonth aOldPeriod = YearMonth.of (2020, 1);
      aReportIDs.add (_store (aStorage,
                              new PeppolReportData (e, aOldPeriod, aNow.plusSeconds (3), "<OldReport />", true)));

      // Test with non-null sending report
      _store (aStorage, new PeppolReportSendingReportData (e, aPeriod, aNow, "<DummySendingReport />"));

      // Test with null sending report
      _store (aStorage, new PeppolReportSendingReportData (e, aPeriod, aNow.plusSeconds (1), null));

      // All report IDs are different
      assertEquals (aReportIDs.size (), new CommonsHashSet <> (aReportIDs).size ());

      if (aStorage instanceof final IPeppolReportStorageReader aReader)
        _runReaderCases (aReader, e, aPeriod, aNow, sLargeReport);
    }
  }

  /**
   * Store and read back a report and a sending report of 100 MB each. Only the stored entries are
   * read back, so that the runtime does not depend on the entries of earlier test runs.
   *
   * @param aStorage
   *        The storage to use. May not be <code>null</code>.
   */
  public static void runLargeCases (@NonNull final IPeppolReportStorage aStorage)
  {
    final LocalDateTime aNow = PDTFactory.getCurrentLocalDateTimeMillisOnly ();
    final String sLargePayload = createLargeReport (LARGE_PAYLOAD_CHARS);

    final PeppolReportData aReportData = new PeppolReportData (EPeppolReportType.TSR_V10,
                                                               LARGE_PERIOD,
                                                               aNow,
                                                               sLargePayload,
                                                               true);
    final String sReportID = aStorage.storePeppolReport (aReportData);
    assertTrue (StringHelper.isNotEmpty (sReportID));

    final PeppolReportSendingReportData aSendingReportData = new PeppolReportSendingReportData (EPeppolReportType.TSR_V10,
                                                                                               LARGE_PERIOD,
                                                                                               aNow,
                                                                                               sLargePayload);
    final String sSendingReportID = aStorage.storePeppolReportingSendingReport (aSendingReportData);
    assertTrue (StringHelper.isNotEmpty (sSendingReportID));

    if (aStorage instanceof final IPeppolReportStorageReader aReader)
    {
      assertEquals (aReportData, aReader.getPeppolReport (sReportID));
      assertEquals (aSendingReportData, aReader.getPeppolReportingSendingReport (sSendingReportID));
    }
  }

  public static void runFailureCases (@NonNull final IPeppolReportStorage aStorage)
  {
    final LocalDateTime aNow = PDTFactory.getCurrentLocalDateTime ();
    final YearMonth aPeriod = YearMonth.from (aNow).minusMonths (1);

    assertNull (aStorage.storePeppolReport (new PeppolReportData (EPeppolReportType.TSR_V10,
                                                                  aPeriod,
                                                                  aNow,
                                                                  "<DummyReport />",
                                                                  true)));

    assertNull (aStorage.storePeppolReportingSendingReport (new PeppolReportSendingReportData (EPeppolReportType.TSR_V10,
                                                                                               aPeriod,
                                                                                               aNow,
                                                                                               "<DummySendingReport />")));
  }
}
