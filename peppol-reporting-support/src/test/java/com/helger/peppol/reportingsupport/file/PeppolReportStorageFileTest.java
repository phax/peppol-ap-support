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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.YearMonth;

import org.junit.Test;

import com.helger.collection.commons.ICommonsList;
import com.helger.io.file.FileOperations;
import com.helger.io.file.SimpleFileIO;
import com.helger.peppol.reportingsupport.EPeppolReportType;
import com.helger.peppol.reportingsupport.TestHelper;
import com.helger.peppol.reportingsupport.domain.PeppolReportData;
import com.helger.peppol.reportingsupport.domain.PeppolReportInfo;

/**
 * Test class for class {@link PeppolReportStorageFileXML}.
 *
 * @author Philip Helger
 */
public final class PeppolReportStorageFileTest
{
  @Test
  public void testBasic ()
  {
    final PeppolReportStorageFileXML aStorage = new PeppolReportStorageFileXML (new File ("generated/"),
                                                                                IPeppolReportStorageFilenameProvider.DEFAULT);
    TestHelper.runCases (aStorage);
  }

  @Test
  public void testReadLegacyFormat ()
  {
    final File aBaseDir = new File ("target/legacy-reports/");
    FileOperations.deleteDirRecursiveIfExisting (aBaseDir);

    // Files written before v2.6.0 contain the month as a second "ReportType" element
    final String sID = "2020/03/tsr10-legacy-" + PeppolReportStorageFileXML.FILENAME_SUFFIX_PEPPOL_REPORT;
    final String sXML = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n" +
                        "<PeppolReportData>\n" +
                        "  <ReportType>tsr10</ReportType>\n" +
                        "  <ReportYear>2020</ReportYear>\n" +
                        "  <ReportType>3</ReportType>\n" +
                        "  <ReportCreationDT>2020-04-01T10:11:12.345</ReportCreationDT>\n" +
                        "  <ReportXML valid=\"false\">&lt;Legacy /&gt;</ReportXML>\n" +
                        "</PeppolReportData>\n";
    assertTrue (SimpleFileIO.writeFile (new File (aBaseDir, sID), sXML, StandardCharsets.UTF_8).isSuccess ());

    final PeppolReportStorageFileXML aStorage = new PeppolReportStorageFileXML (aBaseDir,
                                                                                IPeppolReportStorageFilenameProvider.DEFAULT);
    final YearMonth aPeriod = YearMonth.of (2020, 3);
    final LocalDateTime aCreationDT = LocalDateTime.of (2020, 4, 1, 10, 11, 12, 345_000_000);
    final ICommonsList <PeppolReportInfo> aList = aStorage.getAllPeppolReports (aPeriod, EPeppolReportType.TSR_V10);
    assertEquals (1, aList.size ());
    assertEquals (new PeppolReportInfo (sID, EPeppolReportType.TSR_V10, aPeriod, aCreationDT, false), aList.get (0));
    assertEquals (new PeppolReportData (EPeppolReportType.TSR_V10, aPeriod, aCreationDT, "<Legacy />", false),
                  aStorage.getPeppolReport (sID));

    // Other type or period
    assertTrue (aStorage.getAllPeppolReports (aPeriod, EPeppolReportType.EUSR_V11).isEmpty ());
    assertTrue (aStorage.getAllPeppolReports (YearMonth.of (2020, 4), EPeppolReportType.TSR_V10).isEmpty ());

    // No access outside of the base directory, even if the file exists
    final String sOutside = "outside-" + PeppolReportStorageFileXML.FILENAME_SUFFIX_PEPPOL_REPORT;
    final File aOutsideFile = new File (aBaseDir.getParentFile (), sOutside);
    assertTrue (SimpleFileIO.writeFile (aOutsideFile, sXML, StandardCharsets.UTF_8).isSuccess ());
    assertTrue (aOutsideFile.isFile ());
    assertNull (aStorage.getPeppolReport ("../" + sOutside));
  }
}
