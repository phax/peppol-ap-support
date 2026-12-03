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

import java.nio.charset.StandardCharsets;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.helger.annotation.concurrent.Immutable;
import com.helger.base.codec.DecodeException;
import com.helger.base.codec.base64.Base64;
import com.helger.base.codec.impl.GZIPCodec;
import com.helger.base.enforce.ValueEnforcer;

/**
 * Helper class to encode and decode the payloads of reports and sending reports for storage. Payloads
 * with a UTF-8 representation of at least the compression threshold are GZip compressed, smaller
 * payloads are stored as is.
 *
 * @author Philip Helger
 * @since 3.0.0
 */
@Immutable
public final class PeppolReportPayloadHelper
{
  /**
   * The default compression threshold in bytes (1 MiB). Payloads with a UTF-8 representation of at
   * least this size are compressed.
   */
  public static final long DEFAULT_COMPRESSION_THRESHOLD_BYTES = 1024L * 1024L;

  private static final Logger LOGGER = LoggerFactory.getLogger (PeppolReportPayloadHelper.class);

  private PeppolReportPayloadHelper ()
  {}

  /**
   * Get the GZip compressed UTF-8 bytes of the payload if the payload reaches the compression
   * threshold.
   *
   * @param sPayload
   *        The payload to check. May not be <code>null</code>.
   * @param nCompressionThresholdBytes
   *        The compression threshold in bytes. Must be &ge; 0. A value of 0 means that every payload
   *        is compressed.
   * @return <code>null</code> if the payload is smaller than the threshold and should be stored as
   *         is ({@link EPeppolReportPayloadEncoding#PLAIN}), the GZip compressed bytes otherwise
   *         ({@link EPeppolReportPayloadEncoding#GZIP}).
   */
  public static byte @Nullable [] getCompressedIfNeeded (@NonNull final String sPayload,
                                                         final long nCompressionThresholdBytes)
  {
    ValueEnforcer.notNull (sPayload, "Payload");
    ValueEnforcer.isGE0 (nCompressionThresholdBytes, "CompressionThresholdBytes");

    // Every char needs at least one UTF-8 byte
    if (sPayload.length () >= nCompressionThresholdBytes)
      return new GZIPCodec ().getEncoded (sPayload.getBytes (StandardCharsets.UTF_8));

    final byte [] aBytes = sPayload.getBytes (StandardCharsets.UTF_8);
    if (aBytes.length < nCompressionThresholdBytes)
      return null;
    return new GZIPCodec ().getEncoded (aBytes);
  }

  /**
   * Decompress GZip compressed UTF-8 bytes.
   *
   * @param aCompressed
   *        The compressed bytes. May not be <code>null</code>.
   * @return <code>null</code> if the bytes cannot be decompressed.
   */
  @Nullable
  public static String getDecompressed (final byte @NonNull [] aCompressed)
  {
    ValueEnforcer.notNull (aCompressed, "Compressed");

    try
    {
      return new String (new GZIPCodec ().getDecoded (aCompressed), StandardCharsets.UTF_8);
    }
    catch (final DecodeException ex)
    {
      LOGGER.error ("Failed to decompress a GZip compressed payload of " + aCompressed.length + " bytes", ex);
      return null;
    }
  }

  /**
   * Get the text representation of an encoded payload, for storages that only support text. The
   * compressed bytes are Base64 encoded.
   *
   * @param sPayload
   *        The payload to encode. May be <code>null</code>.
   * @param aCompressed
   *        The result of {@link #getCompressedIfNeeded(String, long)}. May be <code>null</code>.
   * @return The payload itself if no compressed bytes are present, the Base64 encoded compressed
   *         bytes otherwise.
   */
  @Nullable
  public static String getAsText (@Nullable final String sPayload, final byte @Nullable [] aCompressed)
  {
    return aCompressed == null ? sPayload : Base64.encodeBytes (aCompressed);
  }

  /**
   * Decode the text representation of a stored payload, as created by
   * {@link #getAsText(String, byte[])}.
   *
   * @param sStoredPayload
   *        The stored text. May be <code>null</code>.
   * @param sEncodingID
   *        The stored encoding ID. If it is <code>null</code>,
   *        {@link EPeppolReportPayloadEncoding#PLAIN} is assumed (entries created before v3.0.0).
   * @return <code>null</code> if the stored text is <code>null</code> or if it cannot be decoded.
   */
  @Nullable
  public static String getDecodedFromText (@Nullable final String sStoredPayload, @Nullable final String sEncodingID)
  {
    if (sStoredPayload == null)
      return null;

    final EPeppolReportPayloadEncoding eEncoding = sEncodingID == null ? EPeppolReportPayloadEncoding.PLAIN
                                                                       : EPeppolReportPayloadEncoding.getFromIDOrNull (sEncodingID);
    if (eEncoding == null)
    {
      LOGGER.error ("The payload encoding '" + sEncodingID + "' is not supported");
      return null;
    }

    return switch (eEncoding)
    {
      case PLAIN -> sStoredPayload;
      case GZIP ->
      {
        final byte [] aCompressed = Base64.safeDecode (sStoredPayload);
        if (aCompressed == null)
        {
          LOGGER.error ("Failed to Base64 decode a GZip compressed payload of " + sStoredPayload.length () + " chars");
          yield null;
        }
        yield getDecompressed (aCompressed);
      }
    };
  }

  /**
   * Get the encoding matching the result of {@link #getCompressedIfNeeded(String, long)}.
   *
   * @param aCompressed
   *        The compressed bytes. May be <code>null</code>.
   * @return {@link EPeppolReportPayloadEncoding#PLAIN} if the parameter is <code>null</code>,
   *         {@link EPeppolReportPayloadEncoding#GZIP} otherwise.
   */
  @NonNull
  public static EPeppolReportPayloadEncoding getEncoding (final byte @Nullable [] aCompressed)
  {
    return aCompressed == null ? EPeppolReportPayloadEncoding.PLAIN : EPeppolReportPayloadEncoding.GZIP;
  }
}
