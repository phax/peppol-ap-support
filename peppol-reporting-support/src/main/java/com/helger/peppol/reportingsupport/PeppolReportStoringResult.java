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

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.annotation.concurrent.Immutable;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.base.equals.EqualsHelper;
import com.helger.base.hashcode.HashCodeGenerator;
import com.helger.base.state.ISuccessIndicator;
import com.helger.base.string.StringHelper;
import com.helger.base.tostring.ToStringGenerator;

/**
 * The result of validating and storing a Peppol Report with {@link PeppolReportingSupport}. It
 * contains the outcome and the storage specific ID of the stored report.
 *
 * @author Philip Helger
 * @since 3.0.0
 */
@Immutable
public class PeppolReportStoringResult implements ISuccessIndicator
{
  private final EPeppolReportStoringState m_eState;
  private final String m_sReportID;

  /**
   * Constructor
   *
   * @param eState
   *        The outcome. May not be <code>null</code>.
   * @param sReportID
   *        The storage specific ID of the stored report. Must be present if the state indicates
   *        that the report was stored, and must be <code>null</code> otherwise.
   */
  public PeppolReportStoringResult (@NonNull final EPeppolReportStoringState eState, @Nullable final String sReportID)
  {
    ValueEnforcer.notNull (eState, "State");
    if (eState.isStored ())
      ValueEnforcer.notEmpty (sReportID, "ReportID");
    else
      ValueEnforcer.isTrue (sReportID == null, "ReportID must be null if the report was not stored");
    m_eState = eState;
    m_sReportID = sReportID;
  }

  /**
   * @return The outcome. Never <code>null</code>.
   */
  @NonNull
  public final EPeppolReportStoringState getState ()
  {
    return m_eState;
  }

  /**
   * @return <code>true</code> only if the report is valid and was stored.
   */
  public final boolean isSuccess ()
  {
    return m_eState.isSuccess ();
  }

  /**
   * @return <code>true</code> if the report was stored, independent of its validity.
   */
  public final boolean isStored ()
  {
    return m_eState.isStored ();
  }

  /**
   * @return The storage specific ID of the stored report (the same ID as used by
   *         {@link IPeppolReportStorageReader}). Only present if {@link #isStored()} is
   *         <code>true</code>.
   */
  @Nullable
  public final String getReportID ()
  {
    return m_sReportID;
  }

  /**
   * @return <code>true</code> if a report ID is present, <code>false</code> if not.
   */
  public final boolean hasReportID ()
  {
    return StringHelper.isNotEmpty (m_sReportID);
  }

  @Override
  public boolean equals (final Object o)
  {
    if (o == this)
      return true;
    if (o == null || !o.getClass ().equals (getClass ()))
      return false;

    final PeppolReportStoringResult rhs = (PeppolReportStoringResult) o;
    return m_eState.equals (rhs.m_eState) && EqualsHelper.equals (m_sReportID, rhs.m_sReportID);
  }

  @Override
  public int hashCode ()
  {
    return new HashCodeGenerator (this).append (m_eState).append (m_sReportID).getHashCode ();
  }

  @Override
  public String toString ()
  {
    return new ToStringGenerator (this).append ("State", m_eState)
                                       .appendIfNotNull ("ReportID", m_sReportID)
                                       .getToString ();
  }
}
