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
 * Test class for class {@link PeppolReportData}.
 *
 * @author Philip Helger
 */
public final class PeppolReportDataTest
{
  @Test
  public void testGetAsMicroElement ()
  {
    final PeppolReportData aData = new PeppolReportData (EPeppolReportType.EUSR_V11,
                                                         YearMonth.of (2026, 11),
                                                         LocalDateTime.of (2026, 12, 3, 10, 15, 30),
                                                         "<Report />",
                                                         true);
    final IMicroElement eRoot = aData.getAsMicroElement (null, "PeppolReportData");
    assertEquals (1, eRoot.getAllChildElements ("ReportType").size ());
    assertEquals ("eusr11", eRoot.getFirstChildElement ("ReportType").getTextContent ());
    assertEquals ("2026", eRoot.getFirstChildElement ("ReportYear").getTextContent ());
    assertNotNull (eRoot.getFirstChildElement ("ReportMonth"));
    assertEquals ("11", eRoot.getFirstChildElement ("ReportMonth").getTextContent ());
    assertEquals ("<Report />", eRoot.getFirstChildElement ("ReportXML").getTextContent ());
  }

  @Test
  public void testEqualsHashCode ()
  {
    final YearMonth aPeriod = YearMonth.of (2026, 11);
    final LocalDateTime aDT = LocalDateTime.of (2026, 12, 3, 10, 15, 30);
    final PeppolReportData aData = new PeppolReportData (EPeppolReportType.TSR_V10, aPeriod, aDT, "<Report />", true);
    TestHelper.testDefaultImplementationWithEqualContentObject (aData,
                                                                new PeppolReportData (EPeppolReportType.TSR_V10,
                                                                                      aPeriod,
                                                                                      aDT,
                                                                                      "<Report />",
                                                                                      true));
    TestHelper.testDefaultImplementationWithDifferentContentObject (aData,
                                                                    new PeppolReportData (EPeppolReportType.EUSR_V11,
                                                                                          aPeriod,
                                                                                          aDT,
                                                                                          "<Report />",
                                                                                          true));
    TestHelper.testDefaultImplementationWithDifferentContentObject (aData,
                                                                    new PeppolReportData (EPeppolReportType.TSR_V10,
                                                                                          aPeriod.plusMonths (1),
                                                                                          aDT,
                                                                                          "<Report />",
                                                                                          true));
    TestHelper.testDefaultImplementationWithDifferentContentObject (aData,
                                                                    new PeppolReportData (EPeppolReportType.TSR_V10,
                                                                                          aPeriod,
                                                                                          aDT.plusSeconds (1),
                                                                                          "<Report />",
                                                                                          true));
    TestHelper.testDefaultImplementationWithDifferentContentObject (aData,
                                                                    new PeppolReportData (EPeppolReportType.TSR_V10,
                                                                                          aPeriod,
                                                                                          aDT,
                                                                                          "<Report2 />",
                                                                                          true));
    TestHelper.testDefaultImplementationWithDifferentContentObject (aData,
                                                                    new PeppolReportData (EPeppolReportType.TSR_V10,
                                                                                          aPeriod,
                                                                                          aDT,
                                                                                          "<Report />",
                                                                                          false));
  }
}
