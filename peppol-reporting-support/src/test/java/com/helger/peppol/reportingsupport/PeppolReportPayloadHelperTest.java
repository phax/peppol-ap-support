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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.helger.base.codec.base64.Base64;
import com.helger.base.string.StringHelper;

/**
 * Test class for class {@link PeppolReportPayloadHelper}.
 *
 * @author Philip Helger
 */
public final class PeppolReportPayloadHelperTest
{
  @Test
  public void testThreshold ()
  {
    // 10 chars, 10 UTF-8 bytes
    final String sASCII = "<Report />";
    assertNull (PeppolReportPayloadHelper.getCompressedIfNeeded (sASCII, 11));
    assertNotNull (PeppolReportPayloadHelper.getCompressedIfNeeded (sASCII, 10));
    assertNotNull (PeppolReportPayloadHelper.getCompressedIfNeeded (sASCII, 0));

    // 4 chars, 8 UTF-8 bytes
    final String sUmlauts = "äöüß";
    assertNull (PeppolReportPayloadHelper.getCompressedIfNeeded (sUmlauts, 9));
    assertNotNull (PeppolReportPayloadHelper.getCompressedIfNeeded (sUmlauts, 8));
    assertNotNull (PeppolReportPayloadHelper.getCompressedIfNeeded (sUmlauts, 5));

    assertNull (PeppolReportPayloadHelper.getCompressedIfNeeded ("",
                                                                 PeppolReportPayloadHelper.DEFAULT_COMPRESSION_THRESHOLD_BYTES));
    assertSame (EPeppolReportPayloadEncoding.PLAIN, PeppolReportPayloadHelper.getEncoding (null));
    assertSame (EPeppolReportPayloadEncoding.GZIP, PeppolReportPayloadHelper.getEncoding (new byte [0]));
  }

  @Test
  public void testRoundTrip ()
  {
    final String sPayload = "<Report>" + StringHelper.getRepeated ("äbc", 100_000) + "</Report>";
    final byte [] aCompressed = PeppolReportPayloadHelper.getCompressedIfNeeded (sPayload, 0);
    assertNotNull (aCompressed);
    assertTrue (aCompressed.length < sPayload.length () / 100);
    assertEquals (sPayload, PeppolReportPayloadHelper.getDecompressed (aCompressed));

    // Text representation
    final String sText = PeppolReportPayloadHelper.getAsText (sPayload, aCompressed);
    assertEquals (Base64.encodeBytes (aCompressed), sText);
    assertEquals (sPayload, PeppolReportPayloadHelper.getDecodedFromText (sText, "gzip"));

    // Plain
    assertEquals (sPayload, PeppolReportPayloadHelper.getAsText (sPayload, null));
    assertEquals (sPayload, PeppolReportPayloadHelper.getDecodedFromText (sPayload, "plain"));
    // No encoding means plain (entries stored before v3.0.0)
    assertEquals (sPayload, PeppolReportPayloadHelper.getDecodedFromText (sPayload, null));
    assertNull (PeppolReportPayloadHelper.getAsText (null, null));
    assertNull (PeppolReportPayloadHelper.getDecodedFromText (null, "gzip"));
  }

  @Test
  public void testInvalid ()
  {
    // Unsupported encoding
    assertNull (PeppolReportPayloadHelper.getDecodedFromText ("<Report />", "zstd"));
    // No Base64
    assertNull (PeppolReportPayloadHelper.getDecodedFromText ("<Report />", "gzip"));
    // Base64 but no GZip
    assertNull (PeppolReportPayloadHelper.getDecodedFromText (Base64.encodeBytes (new byte [] { 1, 2, 3, 4 }),
                                                              "gzip"));
    assertNull (PeppolReportPayloadHelper.getDecompressed (new byte [] { 1, 2, 3, 4 }));
  }
}
