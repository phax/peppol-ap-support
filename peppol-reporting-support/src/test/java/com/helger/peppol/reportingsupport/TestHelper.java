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

import java.time.LocalDateTime;
import java.time.YearMonth;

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
  private TestHelper ()
  {}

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
      final YearMonth aPeriod = YearMonth.now ().minusMonths (1);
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

  public static void runFailureCases (@NonNull final IPeppolReportStorage aStorage)
  {
    final LocalDateTime aNow = PDTFactory.getCurrentLocalDateTime ();
    final YearMonth aPeriod = YearMonth.now ().minusMonths (1);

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
