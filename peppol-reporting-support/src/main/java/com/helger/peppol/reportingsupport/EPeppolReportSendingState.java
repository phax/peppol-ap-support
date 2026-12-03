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

import com.helger.base.state.ISuccessIndicator;

/**
 * The outcome of sending a Peppol Report with {@link PeppolReportingSupport}.
 *
 * @author Philip Helger
 * @since 3.0.0
 */
public enum EPeppolReportSendingState implements ISuccessIndicator
{
  /**
   * The report was handed over to the sender callback and the sending report was stored.
   */
  SENT_STORED,
  /**
   * The sender callback failed. Nothing was stored. Sending may be retried.
   */
  SENDING_FAILED,
  /**
   * The report was handed over to the sender callback, but storing the sending report failed. The
   * report must not be sent again.
   */
  SENT_STORAGE_FAILED;

  /**
   * @return <code>true</code> only for {@link #SENT_STORED}.
   */
  public boolean isSuccess ()
  {
    return this == SENT_STORED;
  }

  /**
   * @return <code>true</code> if the report was handed over to the sender callback, independent of
   *         the storage of the sending report.
   */
  public boolean isSent ()
  {
    return this == SENT_STORED || this == SENT_STORAGE_FAILED;
  }
}
