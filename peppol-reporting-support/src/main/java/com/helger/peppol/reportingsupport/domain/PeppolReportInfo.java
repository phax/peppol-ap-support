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
 * Contains the metadata of a single stored Peppol Network Report, without the report XML itself.
 * Used to list the stored reports.
 *
 * @author Philip Helger
 * @since 2.6.0
 */
@Immutable
public class PeppolReportInfo implements IHasID <String>
{
  private final String m_sID;
  private final EPeppolReportType m_eReportType;
  private final YearMonth m_aReportPeriod;
  private final LocalDateTime m_aReportCreationDT;
  private final boolean m_bReportValid;

  /**
   * Constructor
   *
   * @param sID
   *        The storage specific ID of the report. May neither be <code>null</code> nor empty.
   * @param eReportType
   *        The report type. May not be <code>null</code>.
   * @param aReportPeriod
   *        The year and month for which the report was created. May not be <code>null</code>.
   * @param aReportCreationDT
   *        The date and time, when the report was created. May not be <code>null</code>.
   * @param bReportValid
   *        The indicator, if the report was valid or not.
   */
  public PeppolReportInfo (@NonNull @Nonempty final String sID,
                           @NonNull final EPeppolReportType eReportType,
                           @NonNull final YearMonth aReportPeriod,
                           @NonNull final LocalDateTime aReportCreationDT,
                           final boolean bReportValid)
  {
    ValueEnforcer.notEmpty (sID, "ID");
    ValueEnforcer.notNull (eReportType, "ReportType");
    ValueEnforcer.notNull (aReportPeriod, "ReportPeriod");
    ValueEnforcer.notNull (aReportCreationDT, "ReportCreationDT");

    m_sID = sID;
    m_eReportType = eReportType;
    m_aReportPeriod = aReportPeriod;
    m_aReportCreationDT = aReportCreationDT;
    m_bReportValid = bReportValid;
  }

  /**
   * @return The storage specific ID of the report. Use it to read the whole report. Neither
   *         <code>null</code> nor empty.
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
   * Get the report creation date and time (with millisecond precision)
   *
   * @return The report creation date and time. Never <code>null</code>.
   */
  @NonNull
  public final LocalDateTime getReportCreationDT ()
  {
    return m_aReportCreationDT;
  }

  /**
   * Is the report valid according to XSD and Schematron?
   *
   * @return <code>true</code> if the report is technically valid, <code>false</code> otherwise.
   */
  public final boolean isReportValid ()
  {
    return m_bReportValid;
  }

  @Override
  public boolean equals (final Object o)
  {
    if (o == this)
      return true;
    if (o == null || !o.getClass ().equals (getClass ()))
      return false;

    final PeppolReportInfo rhs = (PeppolReportInfo) o;
    return m_sID.equals (rhs.m_sID) &&
           m_eReportType.equals (rhs.m_eReportType) &&
           m_aReportPeriod.equals (rhs.m_aReportPeriod) &&
           m_aReportCreationDT.equals (rhs.m_aReportCreationDT) &&
           m_bReportValid == rhs.m_bReportValid;
  }

  @Override
  public int hashCode ()
  {
    return new HashCodeGenerator (this).append (m_sID)
                                       .append (m_eReportType)
                                       .append (m_aReportPeriod)
                                       .append (m_aReportCreationDT)
                                       .append (m_bReportValid)
                                       .getHashCode ();
  }

  @Override
  public String toString ()
  {
    return new ToStringGenerator (this).append ("ID", m_sID)
                                       .append ("ReportType", m_eReportType)
                                       .append ("ReportPeriod", m_aReportPeriod)
                                       .append ("ReportCreationDT", m_aReportCreationDT)
                                       .append ("ReportValid", m_bReportValid)
                                       .getToString ();
  }
}
