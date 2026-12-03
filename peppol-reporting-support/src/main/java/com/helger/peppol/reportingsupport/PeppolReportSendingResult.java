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
 * The result of sending a Peppol Report with {@link PeppolReportingSupport}. It contains the
 * outcome and the storage specific ID of the stored sending report.
 *
 * @author Philip Helger
 * @since 3.0.0
 */
@Immutable
public class PeppolReportSendingResult implements ISuccessIndicator
{
  private final EPeppolReportSendingState m_eState;
  private final String m_sSendingReportID;

  /**
   * Constructor
   *
   * @param eState
   *        The outcome. May not be <code>null</code>.
   * @param sSendingReportID
   *        The storage specific ID of the stored sending report. Must be present if the state is
   *        {@link EPeppolReportSendingState#SENT_STORED}, and must be <code>null</code> otherwise.
   */
  public PeppolReportSendingResult (@NonNull final EPeppolReportSendingState eState,
                                    @Nullable final String sSendingReportID)
  {
    ValueEnforcer.notNull (eState, "State");
    if (eState == EPeppolReportSendingState.SENT_STORED)
      ValueEnforcer.notEmpty (sSendingReportID, "SendingReportID");
    else
      ValueEnforcer.isTrue (sSendingReportID == null,
                            "SendingReportID must be null if the sending report was not stored");
    m_eState = eState;
    m_sSendingReportID = sSendingReportID;
  }

  /**
   * @return The outcome. Never <code>null</code>.
   */
  @NonNull
  public final EPeppolReportSendingState getState ()
  {
    return m_eState;
  }

  /**
   * @return <code>true</code> only if the report was sent and the sending report was stored.
   */
  public final boolean isSuccess ()
  {
    return m_eState.isSuccess ();
  }

  /**
   * @return <code>true</code> if the report was handed over to the sender callback, independent of
   *         the storage of the sending report. If <code>true</code>, the report must not be sent
   *         again.
   */
  public final boolean isSent ()
  {
    return m_eState.isSent ();
  }

  /**
   * @return The storage specific ID of the stored sending report (the same ID as used by
   *         {@link IPeppolReportStorageReader}). Only present if the state is
   *         {@link EPeppolReportSendingState#SENT_STORED}.
   */
  @Nullable
  public final String getSendingReportID ()
  {
    return m_sSendingReportID;
  }

  /**
   * @return <code>true</code> if a sending report ID is present, <code>false</code> if not.
   */
  public final boolean hasSendingReportID ()
  {
    return StringHelper.isNotEmpty (m_sSendingReportID);
  }

  @Override
  public boolean equals (final Object o)
  {
    if (o == this)
      return true;
    if (o == null || !o.getClass ().equals (getClass ()))
      return false;

    final PeppolReportSendingResult rhs = (PeppolReportSendingResult) o;
    return m_eState.equals (rhs.m_eState) && EqualsHelper.equals (m_sSendingReportID, rhs.m_sSendingReportID);
  }

  @Override
  public int hashCode ()
  {
    return new HashCodeGenerator (this).append (m_eState).append (m_sSendingReportID).getHashCode ();
  }

  @Override
  public String toString ()
  {
    return new ToStringGenerator (this).append ("State", m_eState)
                                       .appendIfNotNull ("SendingReportID", m_sSendingReportID)
                                       .getToString ();
  }
}
