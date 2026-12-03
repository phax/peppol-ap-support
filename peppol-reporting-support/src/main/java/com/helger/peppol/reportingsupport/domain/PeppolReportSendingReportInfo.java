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

import org.jspecify.annotations.NonNull;

import com.helger.annotation.Nonempty;
import com.helger.annotation.concurrent.Immutable;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.base.hashcode.HashCodeGenerator;
import com.helger.base.id.IHasID;
import com.helger.base.tostring.ToStringGenerator;
import com.helger.peppol.reportingsupport.EPeppolReportType;

/**
 * Contains the metadata of a single stored Peppol Network Report Sending Report, without the
 * sending report content itself. Used to list the stored sending reports.
 *
 * @author Philip Helger
 * @since 2.6.0
 */
@Immutable
public class PeppolReportSendingReportInfo implements IHasID <String>
{
  private final String m_sID;
  private final EPeppolReportType m_eReportType;
  private final YearMonth m_aReportPeriod;
  private final LocalDateTime m_aReportCreationDT;
  private final boolean m_bHasSendingReportContent;

  /**
   * Constructor
   *
   * @param sID
   *        The storage specific ID of the sending report. May neither be <code>null</code> nor
   *        empty.
   * @param eReportType
   *        The report type. May not be <code>null</code>.
   * @param aReportPeriod
   *        The year and month for which the report was created. May not be <code>null</code>.
   * @param aReportCreationDT
   *        The date and time, when the sending report was created. May not be <code>null</code>.
   * @param bHasSendingReportContent
   *        <code>true</code> if the stored sending report has a content, <code>false</code> if
   *        not.
   */
  public PeppolReportSendingReportInfo (@NonNull @Nonempty final String sID,
                                        @NonNull final EPeppolReportType eReportType,
                                        @NonNull final YearMonth aReportPeriod,
                                        @NonNull final LocalDateTime aReportCreationDT,
                                        final boolean bHasSendingReportContent)
  {
    ValueEnforcer.notEmpty (sID, "ID");
    ValueEnforcer.notNull (eReportType, "ReportType");
    ValueEnforcer.notNull (aReportPeriod, "ReportPeriod");
    ValueEnforcer.notNull (aReportCreationDT, "ReportCreationDT");

    m_sID = sID;
    m_eReportType = eReportType;
    m_aReportPeriod = aReportPeriod;
    m_aReportCreationDT = aReportCreationDT;
    m_bHasSendingReportContent = bHasSendingReportContent;
  }

  /**
   * @return The storage specific ID of the sending report. Use it to read the whole sending report.
   *         Neither <code>null</code> nor empty.
   */
  @NonNull
  @Nonempty
  public final String getID ()
  {
    return m_sID;
  }

  /**
   * Get the report type
   *
   * @return The report type. Never <code>null</code>.
   */
  @NonNull
  public final EPeppolReportType getReportType ()
  {
    return m_eReportType;
  }

  /**
   * Get the report period
   *
   * @return The report period. Never <code>null</code>.
   */
  @NonNull
  public final YearMonth getReportPeriod ()
  {
    return m_aReportPeriod;
  }

  /**
   * Get the sending report creation date and time (with millisecond precision)
   *
   * @return The sending report creation date and time. Never <code>null</code>.
   */
  @NonNull
  public final LocalDateTime getReportCreationDT ()
  {
    return m_aReportCreationDT;
  }

  /**
   * Check if a sending report content is present
   *
   * @return <code>true</code> if a sending report content is present, <code>false</code> if not.
   */
  public final boolean hasSendingReportContent ()
  {
    return m_bHasSendingReportContent;
  }

  @Override
  public boolean equals (final Object o)
  {
    if (o == this)
      return true;
    if (o == null || !o.getClass ().equals (getClass ()))
      return false;

    final PeppolReportSendingReportInfo rhs = (PeppolReportSendingReportInfo) o;
    return m_sID.equals (rhs.m_sID) &&
           m_eReportType.equals (rhs.m_eReportType) &&
           m_aReportPeriod.equals (rhs.m_aReportPeriod) &&
           m_aReportCreationDT.equals (rhs.m_aReportCreationDT) &&
           m_bHasSendingReportContent == rhs.m_bHasSendingReportContent;
  }

  @Override
  public int hashCode ()
  {
    return new HashCodeGenerator (this).append (m_sID)
                                       .append (m_eReportType)
                                       .append (m_aReportPeriod)
                                       .append (m_aReportCreationDT)
                                       .append (m_bHasSendingReportContent)
                                       .getHashCode ();
  }

  @Override
  public String toString ()
  {
    return new ToStringGenerator (this).append ("ID", m_sID)
                                       .append ("ReportType", m_eReportType)
                                       .append ("ReportPeriod", m_aReportPeriod)
                                       .append ("ReportCreationDT", m_aReportCreationDT)
                                       .append ("HasSendingReportContent", m_bHasSendingReportContent)
                                       .getToString ();
  }
}
