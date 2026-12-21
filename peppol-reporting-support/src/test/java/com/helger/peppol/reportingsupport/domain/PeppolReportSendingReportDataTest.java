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
package com.helger.peppol.reportingsupport.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import java.time.LocalDateTime;
import java.time.YearMonth;

import org.junit.Test;

import com.helger.peppol.reportingsupport.EPeppolReportType;
import com.helger.unittest.support.TestHelper;
import com.helger.xml.microdom.IMicroElement;

/**
 * Test class for class {@link PeppolReportSendingReportData}.
 *
 * @author Philip Helger
 */
public final class PeppolReportSendingReportDataTest
{
  @Test
  public void testGetAsMicroElement ()
  {
    final PeppolReportSendingReportData aData = new PeppolReportSendingReportData (EPeppolReportType.TSR_V10,
                                                                                   YearMonth.of (2026, 2),
                                                                                   LocalDateTime.of (2026,
                                                                                                     3,
                                                                                                     1,
                                                                                                     8,
                                                                                                     0,
                                                                                                     0),
                                                                                   "<SendingReport />");
    final IMicroElement eRoot = aData.getAsMicroElement (null, "SendingReportData");
    assertEquals (1, eRoot.getAllChildElements ("ReportType").size ());
    assertEquals ("tsr10", eRoot.getFirstChildElement ("ReportType").getTextContent ());
    assertEquals ("2026", eRoot.getFirstChildElement ("ReportYear").getTextContent ());
    assertNotNull (eRoot.getFirstChildElement ("ReportMonth"));
    assertEquals ("2", eRoot.getFirstChildElement ("ReportMonth").getTextContent ());
    assertEquals ("<SendingReport />", eRoot.getFirstChildElement ("SendingReport").getTextContent ());
  }

  @Test
  public void testEqualsHashCode ()
  {
    final YearMonth aPeriod = YearMonth.of (2026, 11);
    final LocalDateTime aDT = LocalDateTime.of (2026, 12, 3, 10, 15, 30);
    final PeppolReportSendingReportData aData = new PeppolReportSendingReportData (EPeppolReportType.TSR_V10,
                                                                                   aPeriod,
                                                                                   aDT,
                                                                                   "<SendingReport />");
    TestHelper.testDefaultImplementationWithEqualContentObject (aData,
                                                                new PeppolReportSendingReportData (EPeppolReportType.TSR_V10,
                                                                                                   aPeriod,
                                                                                                   aDT,
                                                                                                   "<SendingReport />"));
    TestHelper.testDefaultImplementationWithDifferentContentObject (aData,
                                                                    new PeppolReportSendingReportData (EPeppolReportType.EUSR_V11,
                                                                                                       aPeriod,
                                                                                                       aDT,
                                                                                                       "<SendingReport />"));
    TestHelper.testDefaultImplementationWithDifferentContentObject (aData,
                                                                    new PeppolReportSendingReportData (EPeppolReportType.TSR_V10,
                                                                                                       aPeriod.plusMonths (1),
                                                                                                       aDT,
                                                                                                       "<SendingReport />"));
    TestHelper.testDefaultImplementationWithDifferentContentObject (aData,
                                                                    new PeppolReportSendingReportData (EPeppolReportType.TSR_V10,
                                                                                                       aPeriod,
                                                                                                       aDT.plusSeconds (1),
                                                                                                       "<SendingReport />"));
    TestHelper.testDefaultImplementationWithDifferentContentObject (aData,
                                                                    new PeppolReportSendingReportData (EPeppolReportType.TSR_V10,
                                                                                                       aPeriod,
                                                                                                       aDT,
                                                                                                       null));
  }
}
