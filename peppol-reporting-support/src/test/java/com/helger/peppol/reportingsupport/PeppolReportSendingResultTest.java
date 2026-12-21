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

import static com.helger.unittest.support.TestHelper.testDefaultImplementationWithDifferentContentObject;
import static com.helger.unittest.support.TestHelper.testDefaultImplementationWithEqualContentObject;

import org.junit.Test;

/**
 * Test class for class {@link PeppolReportSendingResult}.
 *
 * @author Philip Helger
 */
public final class PeppolReportSendingResultTest
{
  @Test
  public void testEqualsHashCode ()
  {
    final PeppolReportSendingResult aRes = new PeppolReportSendingResult (EPeppolReportSendingState.SENT_STORED, "1");
    testDefaultImplementationWithEqualContentObject (aRes,
                                                     new PeppolReportSendingResult (EPeppolReportSendingState.SENT_STORED,
                                                                                    "1"));
    testDefaultImplementationWithDifferentContentObject (aRes,
                                                         new PeppolReportSendingResult (EPeppolReportSendingState.SENT_STORAGE_FAILED,
                                                                                        null));
    testDefaultImplementationWithDifferentContentObject (aRes,
                                                         new PeppolReportSendingResult (EPeppolReportSendingState.SENT_STORED,
                                                                                        "2"));
    testDefaultImplementationWithDifferentContentObject (aRes,
                                                         new PeppolReportSendingResult (EPeppolReportSendingState.SENDING_FAILED,
                                                                                        null));
  }
}
