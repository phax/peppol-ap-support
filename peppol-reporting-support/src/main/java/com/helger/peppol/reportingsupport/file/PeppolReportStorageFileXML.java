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
package com.helger.peppol.reportingsupport.file;

import java.io.File;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.helger.annotation.Nonempty;
import com.helger.annotation.concurrent.NotThreadSafe;
import com.helger.annotation.style.ReturnsMutableCopy;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.base.state.ESuccess;
import com.helger.base.string.StringHelper;
import com.helger.base.string.StringParser;
import com.helger.collection.commons.CommonsArrayList;
import com.helger.collection.commons.ICommonsList;
import com.helger.datetime.web.PDTWebDateHelper;
import com.helger.io.file.FileHelper;
import com.helger.io.file.FileSystemRecursiveIterator;
import com.helger.io.file.FilenameHelper;
import com.helger.peppol.reportingsupport.EPeppolReportType;
import com.helger.peppol.reportingsupport.IPeppolReportStorage;
import com.helger.peppol.reportingsupport.IPeppolReportStorageReader;
import com.helger.peppol.reportingsupport.PeppolReportPayloadHelper;
import com.helger.peppol.reportingsupport.domain.PeppolReportData;
import com.helger.peppol.reportingsupport.domain.PeppolReportInfo;
import com.helger.peppol.reportingsupport.domain.PeppolReportSendingReportData;
import com.helger.peppol.reportingsupport.domain.PeppolReportSendingReportInfo;
import com.helger.xml.microdom.IMicroDocument;
import com.helger.xml.microdom.IMicroElement;
import com.helger.xml.microdom.MicroDocument;
import com.helger.xml.microdom.serialize.MicroReader;
import com.helger.xml.microdom.serialize.MicroWriter;

/**
 * Implementation of {@link IPeppolReportStorage} and {@link IPeppolReportStorageReader} to write
 * the data as XML on disk. The IDs used for reading are the file paths relative to the base
 * directory. Reading needs to parse all files below the base directory, so it is meant for small
 * amounts of data only. The <code>forEach</code> methods keep the metadata of all matching entries
 * in memory to determine the order, but not the payloads.<br>
 * Since v3.0.0 payloads reaching the compression threshold are stored GZip compressed and Base64
 * encoded, with the attribute <code>encoding="gzip"</code> on the payload element.
 *
 * @author Philip Helger
 */
@NotThreadSafe
public class PeppolReportStorageFileXML implements IPeppolReportStorage, IPeppolReportStorageReader
{
  /**
   * The filename suffix of the Peppol Report files
   *
   * @since 3.0.0
   */
  public static final String FILENAME_SUFFIX_PEPPOL_REPORT = "peppol-report.xml";
  /**
   * The filename suffix of the Peppol Report Sending Report files
   *
   * @since 3.0.0
   */
  public static final String FILENAME_SUFFIX_SENDING_REPORT = "sending-report.xml";

  private static final Logger LOGGER = LoggerFactory.getLogger (PeppolReportStorageFileXML.class);

  private final File m_aBaseDir;
  private final IPeppolReportStorageFilenameProvider m_aFilenameProvider;
  private long m_nCompressionThresholdBytes = PeppolReportPayloadHelper.DEFAULT_COMPRESSION_THRESHOLD_BYTES;

  /**
   * Constructor
   *
   * @param aBaseDir
   *        The base directory to store all files. May not be <code>null</code>.
   * @param aFilenameProvider
   *        The dynamic filename provider. May not be <code>null</code>.
   */
  public PeppolReportStorageFileXML (@NonNull final File aBaseDir,
                                     @NonNull final IPeppolReportStorageFilenameProvider aFilenameProvider)
  {
    ValueEnforcer.notNull (aBaseDir, "BaseDir");
    ValueEnforcer.notNull (aFilenameProvider, "FilenameProvider");
    m_aBaseDir = aBaseDir;
    m_aFilenameProvider = aFilenameProvider;
  }

  @Nullable
  private static String _getChildText (@NonNull final IMicroElement eRoot, @NonNull final String sElementName)
  {
    final IMicroElement e = eRoot.getFirstChildElement (sElementName);
    return e == null ? null : e.getTextContent ();
  }

  /**
   * Get the decoded payload of a child element.
   *
   * @param eRoot
   *        The root element. May not be <code>null</code>.
   * @param sElementName
   *        The name of the payload element. May not be <code>null</code>.
   * @return <code>null</code> if the element is not present or the payload cannot be decoded.
   */
  @Nullable
  private static String _getDecodedChildText (@NonNull final IMicroElement eRoot, @NonNull final String sElementName)
  {
    final IMicroElement e = eRoot.getFirstChildElement (sElementName);
    if (e == null)
      return null;
    return PeppolReportPayloadHelper.getDecodedFromText (e.getTextContent (),
                                                         e.getAttributeValue (PeppolReportData.XML_ATTR_ENCODING));
  }

  /**
   * Read the report period from the root element.
   *
   * @param eRoot
   *        The root element. May not be <code>null</code>.
   * @return <code>null</code> if the period cannot be determined.
   */
  @Nullable
  private static YearMonth _getReportPeriod (@NonNull final IMicroElement eRoot)
  {
    final int nYear = StringParser.parseInt (_getChildText (eRoot, "ReportYear"), -1);
    String sMonth = _getChildText (eRoot, "ReportMonth");
    if (sMonth == null)
    {
      // Files written before v3.0.0 contain the month as a second "ReportType" element
      final ICommonsList <IMicroElement> aReportTypes = eRoot.getAllChildElements ("ReportType");
      if (aReportTypes.size () == 2)
        sMonth = aReportTypes.get (1).getTextContent ();
    }
    final int nMonth = StringParser.parseInt (sMonth, -1);
    if (nYear < 0 || nMonth < 1 || nMonth > 12)
      return null;
    return YearMonth.of (nYear, nMonth);
  }

  /**
   * Read a single file into a report.
   *
   * @param aFile
   *        The file to read. May not be <code>null</code>.
   * @return <code>null</code> if the file is not a valid Peppol Report.
   */
  @Nullable
  private static PeppolReportData _readPeppolReport (@NonNull final File aFile)
  {
    final IMicroDocument aDoc = MicroReader.readMicroXML (aFile);
    if (aDoc == null || aDoc.getDocumentElement () == null)
    {
      LOGGER.warn ("Failed to read Peppol Report file '" + aFile.getAbsolutePath () + "' as XML");
      return null;
    }
    final IMicroElement eRoot = aDoc.getDocumentElement ();
    final EPeppolReportType eReportType = EPeppolReportType.getFromIDOrNull (_getChildText (eRoot, "ReportType"));
    final YearMonth aReportPeriod = _getReportPeriod (eRoot);
    final LocalDateTime aCreationDT = PDTWebDateHelper.getLocalDateTimeFromXSD (_getChildText (eRoot,
                                                                                               "ReportCreationDT"));
    final IMicroElement eReportXML = eRoot.getFirstChildElement ("ReportXML");
    final String sReportXML = _getDecodedChildText (eRoot, "ReportXML");
    if (eReportType == null || aReportPeriod == null || aCreationDT == null || StringHelper.isEmpty (sReportXML))
    {
      LOGGER.warn ("The file '" + aFile.getAbsolutePath () + "' is not a valid Peppol Report file");
      return null;
    }
    return new PeppolReportData (eReportType,
                                 aReportPeriod,
                                 aCreationDT,
                                 sReportXML,
                                 eReportXML.getAttributeValueAsBool ("valid", false));
  }

  /**
   * Read a single file into a sending report.
   *
   * @param aFile
   *        The file to read. May not be <code>null</code>.
   * @return <code>null</code> if the file is not a valid Peppol Report Sending Report.
   */
  @Nullable
  private static PeppolReportSendingReportData _readSendingReport (@NonNull final File aFile)
  {
    final IMicroDocument aDoc = MicroReader.readMicroXML (aFile);
    if (aDoc == null || aDoc.getDocumentElement () == null)
    {
      LOGGER.warn ("Failed to read Peppol Report Sending Report file '" + aFile.getAbsolutePath () + "' as XML");
      return null;
    }
    final IMicroElement eRoot = aDoc.getDocumentElement ();
    final EPeppolReportType eReportType = EPeppolReportType.getFromIDOrNull (_getChildText (eRoot, "ReportType"));
    final YearMonth aReportPeriod = _getReportPeriod (eRoot);
    final LocalDateTime aCreationDT = PDTWebDateHelper.getLocalDateTimeFromXSD (_getChildText (eRoot,
                                                                                               "ReportCreationDT"));
    final String sContent = _getDecodedChildText (eRoot, "SendingReport");
    if (eReportType == null ||
        aReportPeriod == null ||
        aCreationDT == null ||
        (sContent == null && StringHelper.isNotEmpty (_getChildText (eRoot, "SendingReport"))))
    {
      LOGGER.warn ("The file '" + aFile.getAbsolutePath () + "' is not a valid Peppol Report Sending Report file");
      return null;
    }
    return new PeppolReportSendingReportData (eReportType,
                                              aReportPeriod,
                                              aCreationDT,
                                              sContent);
  }

  /**
   * Get all files below the base directory with the provided filename suffix.
   *
   * @param sFilenameSuffix
   *        The filename suffix to search. May neither be <code>null</code> nor empty.
   * @return Never <code>null</code>.
   */
  @NonNull
  @ReturnsMutableCopy
  private ICommonsList <File> _getAllFiles (@NonNull @Nonempty final String sFilenameSuffix)
  {
    final ICommonsList <File> ret = new CommonsArrayList <> ();
    if (m_aBaseDir.isDirectory ())
      for (final File aFile : new FileSystemRecursiveIterator (m_aBaseDir))
        if (aFile.isFile () && aFile.getName ().endsWith (sFilenameSuffix))
          ret.add (aFile);
    return ret;
  }

  /**
   * Resolve an ID to a file, making sure it is located inside the base directory.
   *
   * @param sID
   *        The ID to resolve. May be <code>null</code>.
   * @param sFilenameSuffix
   *        The required filename suffix. May neither be <code>null</code> nor empty.
   * @return <code>null</code> if the ID does not denote an existing file of the requested kind.
   */
  @Nullable
  private File _getFileOfID (@Nullable final String sID, @NonNull @Nonempty final String sFilenameSuffix)
  {
    if (StringHelper.isEmpty (sID) || !sID.endsWith (sFilenameSuffix))
      return null;

    final File aFile = new File (m_aBaseDir, sID);
    if (!aFile.isFile () || !FileHelper.isParentDirectory (m_aBaseDir, aFile))
      return null;
    return aFile;
  }

  /**
   * Get the compression threshold in bytes.
   *
   * @return The compression threshold in bytes. Always &ge; 0.
   * @since 3.0.0
   */
  public final long getCompressionThresholdBytes ()
  {
    return m_nCompressionThresholdBytes;
  }

  /**
   * Set the compression threshold. Payloads with a UTF-8 representation of at least this number of
   * bytes are stored GZip compressed and Base64 encoded. Defaults to
   * {@link PeppolReportPayloadHelper#DEFAULT_COMPRESSION_THRESHOLD_BYTES}.
   *
   * @param nCompressionThresholdBytes
   *        The compression threshold in bytes. Must be &ge; 0. 0 means that every payload is
   *        compressed.
   * @return this for chaining
   * @since 3.0.0
   */
  @NonNull
  public final PeppolReportStorageFileXML setCompressionThresholdBytes (final long nCompressionThresholdBytes)
  {
    ValueEnforcer.isGE0 (nCompressionThresholdBytes, "CompressionThresholdBytes");
    m_nCompressionThresholdBytes = nCompressionThresholdBytes;
    return this;
  }

  @NonNull
  @Nonempty
  private String _getID (@NonNull final File aFile)
  {
    return FilenameHelper.getRelativeToParentDirectory (aFile, m_aBaseDir);
  }

  @NonNull
  @ReturnsMutableCopy
  private ICommonsList <PeppolReportInfo> _getAllPeppolReportInfos (@NonNull final YearMonth aReportPeriod,
                                                                    @NonNull final EPeppolReportType eReportType)
  {
    final ICommonsList <PeppolReportInfo> ret = new CommonsArrayList <> ();
    for (final File aFile : _getAllFiles (FILENAME_SUFFIX_PEPPOL_REPORT))
    {
      final PeppolReportData aData = _readPeppolReport (aFile);
      if (aData != null && aData.getReportType () == eReportType && aData.getReportPeriod ().equals (aReportPeriod))
        ret.add (new PeppolReportInfo (_getID (aFile),
                                       eReportType,
                                       aReportPeriod,
                                       aData.getReportCreationDT (),
                                       aData.isReportValid ()));
    }
    return ret.getSortedInline (Comparator.comparing (PeppolReportInfo::getReportCreationDT)
                                          .thenComparing (PeppolReportInfo::getID)
                                          .reversed ());
  }

  @NonNull
  @ReturnsMutableCopy
  private ICommonsList <PeppolReportSendingReportInfo> _getAllSendingReportInfos (@NonNull final YearMonth aReportPeriod,
                                                                                  @NonNull final EPeppolReportType eReportType)
  {
    final ICommonsList <PeppolReportSendingReportInfo> ret = new CommonsArrayList <> ();
    for (final File aFile : _getAllFiles (FILENAME_SUFFIX_SENDING_REPORT))
    {
      final PeppolReportSendingReportData aData = _readSendingReport (aFile);
      if (aData != null && aData.getReportType () == eReportType && aData.getReportPeriod ().equals (aReportPeriod))
        ret.add (new PeppolReportSendingReportInfo (_getID (aFile),
                                                    eReportType,
                                                    aReportPeriod,
                                                    aData.getReportCreationDT (),
                                                    aData.hasSendingReportContent ()));
    }
    return ret.getSortedInline (Comparator.comparing (PeppolReportSendingReportInfo::getReportCreationDT)
                                          .thenComparing (PeppolReportSendingReportInfo::getID)
                                          .reversed ());
  }

  @Nullable
  public String storePeppolReport (@NonNull final PeppolReportData aReportData)
  {
    final IMicroDocument aDoc = new MicroDocument ();
    aDoc.addChild (aReportData.getAsMicroElement (null, "PeppolReportData", m_nCompressionThresholdBytes));
    final File aTarget = new File (m_aBaseDir,
                                   m_aFilenameProvider.getFilename (aReportData.getReportPeriod (),
                                                                    aReportData.getReportType (),
                                                                    aReportData.getReportCreationDT (),
                                                                    FILENAME_SUFFIX_PEPPOL_REPORT));
    if (MicroWriter.writeToFile (aDoc, aTarget).isFailure ())
    {
      LOGGER.error ("Failed to write file '" + aTarget.getAbsolutePath () + "'");
      return null;
    }
    return _getID (aTarget);
  }

  @Nullable
  public String storePeppolReportingSendingReport (@NonNull final PeppolReportSendingReportData aSendingReportData)
  {
    final IMicroDocument aDoc = new MicroDocument ();
    aDoc.addChild (aSendingReportData.getAsMicroElement (null, "SendingReportData", m_nCompressionThresholdBytes));
    final File aTarget = new File (m_aBaseDir,
                                   m_aFilenameProvider.getFilename (aSendingReportData.getReportPeriod (),
                                                                    aSendingReportData.getReportType (),
                                                                    aSendingReportData.getReportCreationDT (),
                                                                    FILENAME_SUFFIX_SENDING_REPORT));
    if (MicroWriter.writeToFile (aDoc, aTarget).isFailure ())
    {
      LOGGER.error ("Failed to write file '" + aTarget.getAbsolutePath () + "'");
      return null;
    }
    return _getID (aTarget);
  }

  @NonNull
  public ESuccess forEachPeppolReportInfo (@NonNull final YearMonth aReportPeriod,
                                           @NonNull final EPeppolReportType eReportType,
                                           @NonNull final Consumer <? super PeppolReportInfo> aConsumer)
  {
    ValueEnforcer.notNull (aReportPeriod, "ReportPeriod");
    ValueEnforcer.notNull (eReportType, "ReportType");
    ValueEnforcer.notNull (aConsumer, "Consumer");

    _getAllPeppolReportInfos (aReportPeriod, eReportType).forEach (aConsumer);
    return ESuccess.SUCCESS;
  }

  @Nullable
  public PeppolReportData getPeppolReport (@Nullable final String sID)
  {
    final File aFile = _getFileOfID (sID, FILENAME_SUFFIX_PEPPOL_REPORT);
    return aFile == null ? null : _readPeppolReport (aFile);
  }

  @NonNull
  public ESuccess forEachPeppolReport (@NonNull final YearMonth aReportPeriod,
                                       @NonNull final EPeppolReportType eReportType,
                                       @NonNull final BiConsumer <? super String, ? super PeppolReportData> aConsumer)
  {
    ValueEnforcer.notNull (aReportPeriod, "ReportPeriod");
    ValueEnforcer.notNull (eReportType, "ReportType");
    ValueEnforcer.notNull (aConsumer, "Consumer");

    // Determine the order first, and read each file again when it is needed
    for (final PeppolReportInfo aInfo : _getAllPeppolReportInfos (aReportPeriod, eReportType))
    {
      final PeppolReportData aData = getPeppolReport (aInfo.getID ());
      if (aData != null)
        aConsumer.accept (aInfo.getID (), aData);
    }
    return ESuccess.SUCCESS;
  }

  @NonNull
  public ESuccess forEachPeppolReportingSendingReportInfo (@NonNull final YearMonth aReportPeriod,
                                                           @NonNull final EPeppolReportType eReportType,
                                                           @NonNull final Consumer <? super PeppolReportSendingReportInfo> aConsumer)
  {
    ValueEnforcer.notNull (aReportPeriod, "ReportPeriod");
    ValueEnforcer.notNull (eReportType, "ReportType");
    ValueEnforcer.notNull (aConsumer, "Consumer");

    _getAllSendingReportInfos (aReportPeriod, eReportType).forEach (aConsumer);
    return ESuccess.SUCCESS;
  }

  @Nullable
  public PeppolReportSendingReportData getPeppolReportingSendingReport (@Nullable final String sID)
  {
    final File aFile = _getFileOfID (sID, FILENAME_SUFFIX_SENDING_REPORT);
    return aFile == null ? null : _readSendingReport (aFile);
  }

  @NonNull
  public ESuccess forEachPeppolReportingSendingReport (@NonNull final YearMonth aReportPeriod,
                                                       @NonNull final EPeppolReportType eReportType,
                                                       @NonNull final BiConsumer <? super String, ? super PeppolReportSendingReportData> aConsumer)
  {
    ValueEnforcer.notNull (aReportPeriod, "ReportPeriod");
    ValueEnforcer.notNull (eReportType, "ReportType");
    ValueEnforcer.notNull (aConsumer, "Consumer");

    // Determine the order first, and read each file again when it is needed
    for (final PeppolReportSendingReportInfo aInfo : _getAllSendingReportInfos (aReportPeriod, eReportType))
    {
      final PeppolReportSendingReportData aData = getPeppolReportingSendingReport (aInfo.getID ());
      if (aData != null)
        aConsumer.accept (aInfo.getID (), aData);
    }
    return ESuccess.SUCCESS;
  }
}
