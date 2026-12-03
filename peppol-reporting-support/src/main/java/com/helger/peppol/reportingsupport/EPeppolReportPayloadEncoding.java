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

import com.helger.annotation.Nonempty;
import com.helger.base.id.IHasID;
import com.helger.base.lang.EnumHelper;

/**
 * Contains the encodings of a stored report or sending report payload.<br>
 * Each ID must not be longer than 10 characters, due to database column length constraint.
 *
 * @author Philip Helger
 * @since 3.0.0
 */
public enum EPeppolReportPayloadEncoding implements IHasID <String>
{
  /**
   * The payload is stored as is. This is also the encoding of all entries stored before v3.0.0.
   */
  PLAIN ("plain"),
  /**
   * The payload is stored as the GZip compressed UTF-8 bytes. Storages that only support text
   * store the Base64 encoded representation of the compressed bytes.
   */
  GZIP ("gzip");

  /** The maximum length an encoding ID may use. This is required for DB column length */
  public static final int MAX_LEN_ID = 10;

  private final String m_sID;

  EPeppolReportPayloadEncoding (@NonNull @Nonempty final String sID)
  {
    m_sID = sID;
  }

  @NonNull
  @Nonempty
  public String getID ()
  {
    return m_sID;
  }

  /**
   * Get the {@link EPeppolReportPayloadEncoding} matching the provided ID.
   *
   * @param sID
   *        The ID to search. May be <code>null</code>.
   * @return <code>null</code> if no hit was found
   */
  @Nullable
  public static EPeppolReportPayloadEncoding getFromIDOrNull (@Nullable final String sID)
  {
    return EnumHelper.getFromIDOrNull (EPeppolReportPayloadEncoding.class, sID);
  }
}
