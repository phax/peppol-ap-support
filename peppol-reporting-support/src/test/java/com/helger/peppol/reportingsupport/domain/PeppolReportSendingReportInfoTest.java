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

import java.time.LocalDateTime;
import java.time.YearMonth;

import org.junit.Test;

import com.helger.peppol.reportingsupport.EPeppolReportType;
import com.helger.unittest.support.TestHelper;

/**
 * Test class for class {@link PeppolReportSendingReportInfo}.
 *
 * @author Philip Helger
 */
public final class PeppolReportSendingReportInfoTest
{
  @Test
  public void testEqualsHashCode ()
  {
    final YearMonth aPeriod = YearMonth.of (2026, 11);
    final LocalDateTime aDT = LocalDateTime.of (2026, 12, 3, 10, 15, 30);
    final PeppolReportSendingReportInfo aInfo = new PeppolReportSendingReportInfo ("1", EPeppolReportType.TSR_V10, aPeriod, aDT, true);
    TestHelper.testDefaultImplementationWithEqualContentObject (aInfo,
                                                                new PeppolReportSendingReportInfo ("1",
                                                                                                   EPeppolReportType.TSR_V10,
                                                                                                   aPeriod,
                                                                                                   aDT,
                                                                                                   true));
    TestHelper.testDefaultImplementationWithDifferentContentObject (aInfo,
                                                                    new PeppolReportSendingReportInfo ("2",
                                                                                                       EPeppolReportType.TSR_V10,
                                                                                                       aPeriod,
                                                                                                       aDT,
                                                                                                       true));
    TestHelper.testDefaultImplementationWithDifferentContentObject (aInfo,
                                                                    new PeppolReportSendingReportInfo ("1",
                                                                                                       EPeppolReportType.EUSR_V11,
                                                                                                       aPeriod,
                                                                                                       aDT,
                                                                                                       true));
    TestHelper.testDefaultImplementationWithDifferentContentObject (aInfo,
                                                                    new PeppolReportSendingReportInfo ("1",
                                                                                                       EPeppolReportType.TSR_V10,
                                                                                                       aPeriod.plusMonths (1),
                                                                                                       aDT,
                                                                                                       true));
    TestHelper.testDefaultImplementationWithDifferentContentObject (aInfo,
                                                                    new PeppolReportSendingReportInfo ("1",
                                                                                                       EPeppolReportType.TSR_V10,
                                                                                                       aPeriod,
                                                                                                       aDT.plusSeconds (1),
                                                                                                       true));
    TestHelper.testDefaultImplementationWithDifferentContentObject (aInfo,
                                                                    new PeppolReportSendingReportInfo ("1",
                                                                                                       EPeppolReportType.TSR_V10,
                                                                                                       aPeriod,
                                                                                                       aDT,
                                                                                                       false));
  }
}
