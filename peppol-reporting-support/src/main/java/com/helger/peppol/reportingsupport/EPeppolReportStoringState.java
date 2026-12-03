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
 * The outcome of validating and storing a Peppol Report with {@link PeppolReportingSupport}.
 *
 * @author Philip Helger
 * @since 3.0.0
 */
public enum EPeppolReportStoringState implements ISuccessIndicator
{
  /**
   * The report is valid and was stored.
   */
  VALID_STORED,
  /**
   * The report is invalid (Schematron errors, or the Schematron validation itself failed) and was
   * stored as invalid. This is final: storing the same report again gives the same result.
   */
  INVALID_STORED,
  /**
   * The report could not be serialised to XML. Nothing was stored.
   */
  SERIALISATION_FAILED,
  /**
   * The report was serialised and validated, but storing it failed (e.g. because the backend is not
   * reachable). Storing may be retried.
   */
  STORAGE_FAILED;

  /**
   * @return <code>true</code> only for {@link #VALID_STORED}.
   */
  public boolean isSuccess ()
  {
    return this == VALID_STORED;
  }

  /**
   * @return <code>true</code> if the report was stored, independent of its validity.
   */
  public boolean isStored ()
  {
    return this == VALID_STORED || this == INVALID_STORED;
  }
}
