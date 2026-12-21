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

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.Locale;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.helger.annotation.Nonempty;
import com.helger.annotation.concurrent.NotThreadSafe;
import com.helger.annotation.misc.ChangeNextMajorRelease;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.base.log.ILogHandler;
import com.helger.base.state.ESuccess;
import com.helger.base.string.StringHelper;
import com.helger.collection.commons.ICommonsList;
import com.helger.datetime.helper.PDTFactory;
import com.helger.diagnostics.error.IError;
import com.helger.diagnostics.error.list.ErrorList;
import com.helger.peppol.reporting.eusr.EndUserStatisticsReportValidator;
import com.helger.peppol.reporting.jaxb.eusr.EndUserStatisticsReport110Marshaller;
import com.helger.peppol.reporting.jaxb.eusr.v110.EndUserStatisticsReportType;
import com.helger.peppol.reporting.jaxb.tsr.TransactionStatisticsReport101Marshaller;
import com.helger.peppol.reporting.jaxb.tsr.v101.TransactionStatisticsReportType;
import com.helger.peppol.reporting.tsr.TransactionStatisticsReportValidator;
import com.helger.peppol.reportingsupport.domain.PeppolReportData;
import com.helger.peppol.reportingsupport.domain.PeppolReportSendingReportData;
import com.helger.peppolid.IDocumentTypeIdentifier;
import com.helger.peppolid.IProcessIdentifier;
import com.helger.peppolid.peppol.doctype.EPredefinedDocumentTypeIdentifier;
import com.helger.peppolid.peppol.process.EPredefinedProcessIdentifier;
import com.helger.schematron.svrl.SVRLFailedAssert;
import com.helger.schematron.svrl.SVRLHelper;
import com.helger.schematron.svrl.jaxb.SchematronOutputType;
import com.helger.xml.transform.TransformSourceFactory;

/**
 * The main Peppol Reporting support class. This class offers to validate and store all kind of
 * Peppol reports as well as it allows you to send reports to OpenPeppol.
 *
 * @author Philip Helger
 */
@NotThreadSafe
public final class PeppolReportingSupport
{
  private static final Logger LOGGER = LoggerFactory.getLogger (PeppolReportingSupport.class);

  /**
   * A log handler that redirects the warning or the error level to a legacy handler and delegates
   * everything else to another log handler. Needed for the deprecated separate setters only.
   */
  @ChangeNextMajorRelease ("Remove again")
  private static final class LegacyLevelLogHandler implements ILogHandler
  {
    private final ILogHandler m_aDelegate;
    private final Consumer <? super String> m_aWarnHdl;
    private final BiConsumer <? super String, ? super Exception> m_aErrorHdl;

    LegacyLevelLogHandler (@NonNull final ILogHandler aDelegate,
                           @Nullable final Consumer <? super String> aWarnHdl,
                           @Nullable final BiConsumer <? super String, ? super Exception> aErrorHdl)
    {
      m_aDelegate = aDelegate;
      m_aWarnHdl = aWarnHdl;
      m_aErrorHdl = aErrorHdl;
    }

    @Override
    public void trace (@NonNull final String sMsg, @Nullable final Throwable aThrowable)
    {
      m_aDelegate.trace (sMsg, aThrowable);
    }

    @Override
    public void debug (@NonNull final String sMsg, @Nullable final Throwable aThrowable)
    {
      m_aDelegate.debug (sMsg, aThrowable);
    }

    @Override
    public void info (@NonNull final String sMsg, @Nullable final Throwable aThrowable)
    {
      m_aDelegate.info (sMsg, aThrowable);
    }

    @Override
    public void warn (@NonNull final String sMsg, @Nullable final Throwable aThrowable)
    {
      if (m_aWarnHdl != null)
        m_aWarnHdl.accept (sMsg);
      else
        m_aDelegate.warn (sMsg, aThrowable);
    }

    @Override
    public void error (@NonNull final String sMsg, @Nullable final Throwable aThrowable)
    {
      if (m_aErrorHdl != null)
        m_aErrorHdl.accept (sMsg,
                            aThrowable == null ? null
                                               : aThrowable instanceof final Exception aEx ? aEx
                                                                                           : new Exception (aThrowable));
      else
        m_aDelegate.error (sMsg, aThrowable);
    }
  }

  private final IPeppolReportStorage m_aStorage;
  private Locale m_aDisplayLocale = Locale.ROOT;
  private ILogHandler m_aLogHandler = ILogHandler.createForLogger (LOGGER);

  /**
   * Constructor
   *
   * @param aStorage
   *        The storage backend handler. May not be <code>null</code>.
   */
  public PeppolReportingSupport (@NonNull final IPeppolReportStorage aStorage)
  {
    ValueEnforcer.notNull (aStorage, "Storage");
    m_aStorage = aStorage;
  }

  /**
   * Get the configured display locale.
   *
   * @return The configured display locale for error message retrieval. Never <code>null</code>.
   */
  @NonNull
  public Locale getDisplayLocale ()
  {
    return m_aDisplayLocale;
  }

  /**
   * Set the display locale to be used for error message retrieval.
   *
   * @param aDisplayLocale
   *        The display locale to be used. May not be <code>null</code>.
   * @return this for chaining
   */
  @NonNull
  public PeppolReportingSupport setDisplayLocale (@NonNull final Locale aDisplayLocale)
  {
    ValueEnforcer.notNull (aDisplayLocale, "DisplayLocale");
    m_aDisplayLocale = aDisplayLocale;
    return this;
  }

  /**
   * Set the warning handler to be used. By default warnings are logged to the console.
   *
   * @param aWarnHdl
   *        The warning handler to be used. May not be <code>null</code>.
   * @return this for chaining
   * @deprecated Since 2.4.1; use {@link #setLogHandler(ILogHandler)} instead.
   */
  @Deprecated (forRemoval = false, since = "2.4.1")
  @NonNull
  public PeppolReportingSupport setWarningHandler (@NonNull final Consumer <? super String> aWarnHdl)
  {
    ValueEnforcer.notNull (aWarnHdl, "WarnHdl");
    m_aLogHandler = new LegacyLevelLogHandler (m_aLogHandler, aWarnHdl, null);
    return this;
  }

  /**
   * Set the error handler to be used. By default warnings are logged to the console.
   *
   * @param aErrorHdl
   *        The error handler to be used. May not be <code>null</code>.
   * @return this for chaining
   * @deprecated Since 2.4.1; use {@link #setLogHandler(ILogHandler)} instead.
   */
  @Deprecated (forRemoval = false, since = "2.4.1")
  @NonNull
  public PeppolReportingSupport setErrorHandler (@NonNull final BiConsumer <? super String, ? super Exception> aErrorHdl)
  {
    ValueEnforcer.notNull (aErrorHdl, "ErrorHdl");
    m_aLogHandler = new LegacyLevelLogHandler (m_aLogHandler, null, aErrorHdl);
    return this;
  }

  /**
   * Set the log handler that receives all warnings and errors. This replaces any handler set by the
   * deprecated {@link #setWarningHandler(Consumer)} and {@link #setErrorHandler(BiConsumer)}. By
   * default the messages are logged to the logger of this class.
   *
   * @param aLogHandler
   *        The log handler to be used for warnings and errors. May not be <code>null</code>.
   * @return this for chaining
   * @since 2.4.1
   */
  @NonNull
  public PeppolReportingSupport setLogHandler (@NonNull final ILogHandler aLogHandler)
  {
    ValueEnforcer.notNull (aLogHandler, "LogHandler");
    m_aLogHandler = aLogHandler;
    return this;
  }

  /**
   * Validate and store a Peppol Transaction Statistics Report.
   *
   * @param aTSR
   *        The TSR to be stored. May not be <code>null</code>.
   * @param aTSRStringConsumer
   *        The consumer to be invoked on the serialized report. May not be <code>null</code>.
   * @return The result with the outcome and the storage specific ID of the stored report. Never
   *         <code>null</code>. Before v3.0.0 an {@link ESuccess} was returned.
   */
  @NonNull
  public PeppolReportStoringResult validateAndStorePeppolTSR10 (@NonNull final TransactionStatisticsReportType aTSR,
                                                                @NonNull final Consumer <String> aTSRStringConsumer)
  {
    ValueEnforcer.notNull (aTSR, "TSR");
    ValueEnforcer.notNull (aTSRStringConsumer, "TSRStringConsumer");

    final YearMonth aYearMonth = YearMonth.of (aTSR.getHeader ().getReportPeriod ().getStartDate ().getYear (),
                                               aTSR.getHeader ().getReportPeriod ().getStartDate ().getMonth ());
    ESuccess eReportSuccessState = ESuccess.SUCCESS;
    final LocalDateTime aReportCreationDT = PDTFactory.getCurrentLocalDateTimeMillisOnly ();

    // Convert to XML
    final ErrorList aErrorList = new ErrorList ();
    final String sTSR = new TransactionStatisticsReport101Marshaller ().setCollectErrors (aErrorList)
                                                                       .setFormattedOutput (true)
                                                                       .getAsString (aTSR);
    for (final IError aError : aErrorList)
      if (aError.isError ())
        m_aLogHandler.error ("TSR XSD error: " + aError.getAsString (m_aDisplayLocale));
      else
        m_aLogHandler.warn ("TSR XSD warning: " + aError.getAsString (m_aDisplayLocale));

    if (StringHelper.isEmpty (sTSR))
    {
      m_aLogHandler.error ("Failed to serialise TSR " + aYearMonth + " to XML");
      return new PeppolReportStoringResult (EPeppolReportStoringState.SERIALISATION_FAILED, null);
    }

    // Call callback to avoid double serialization
    aTSRStringConsumer.accept (sTSR);

    // Validate if TSR is correct or not
    LOGGER.info ("Starting TSR " + aYearMonth + " Schematron validation");
    try
    {
      final SchematronOutputType aSVRL = TransactionStatisticsReportValidator.getSchematronTSR_1 ()
                                                                             .applySchematronValidationToSVRL (TransformSourceFactory.create (sTSR));
      final ICommonsList <SVRLFailedAssert> aFailedAsserts = SVRLHelper.getAllFailedAssertions (aSVRL);
      int nErrors = 0;
      for (final SVRLFailedAssert aFailedAssert : aFailedAsserts)
      {
        final String sErrText = aFailedAssert.getAsResourceError ("in-memory").getAsString (m_aDisplayLocale);
        if (aFailedAssert.getFlag ().isError ())
        {
          nErrors++;
          m_aLogHandler.error ("TSR Schematron error: " + sErrText);
        }
        else
        {
          m_aLogHandler.warn ("TSR Schematron warning: " + sErrText);
        }
      }

      if (nErrors > 0)
      {
        // Overwrite Status
        eReportSuccessState = ESuccess.FAILURE;
      }
    }
    catch (final Exception ex)
    {
      LOGGER.error ("Error in TSR " + aYearMonth + " Schematron validation", ex);
      m_aLogHandler.error ("Error in TSR Schematron validation", ex);

      // Overwrite Status
      eReportSuccessState = ESuccess.FAILURE;
    }

    // Finally store in storage
    LOGGER.info ("Now storing TSR " + aYearMonth + " in state " + eReportSuccessState);
    final PeppolReportData aReportData = new PeppolReportData (EPeppolReportType.TSR_V10,
                                                               aYearMonth,
                                                               aReportCreationDT,
                                                               sTSR,
                                                               eReportSuccessState.isSuccess ());
    final String sReportID = m_aStorage.storePeppolReport (aReportData);
    if (sReportID == null)
    {
      m_aLogHandler.error ("Error storing TSR " + aYearMonth);
      return new PeppolReportStoringResult (EPeppolReportStoringState.STORAGE_FAILED, null);
    }

    return new PeppolReportStoringResult (eReportSuccessState.isSuccess () ? EPeppolReportStoringState.VALID_STORED
                                                                           : EPeppolReportStoringState.INVALID_STORED,
                                          sReportID);
  }

  /**
   * Validate and store a Peppol End User Statistics Report.
   *
   * @param aEUSR
   *        The EUSR to be stored. May not be <code>null</code>.
   * @param aEUSRStringConsumer
   *        The consumer to be invoked on the serialized report. May not be <code>null</code>.
   * @return The result with the outcome and the storage specific ID of the stored report. Never
   *         <code>null</code>. Before v3.0.0 an {@link ESuccess} was returned.
   */
  @NonNull
  public PeppolReportStoringResult validateAndStorePeppolEUSR11 (@NonNull final EndUserStatisticsReportType aEUSR,
                                                                 @NonNull final Consumer <String> aEUSRStringConsumer)
  {
    ValueEnforcer.notNull (aEUSR, "EUSR");
    ValueEnforcer.notNull (aEUSRStringConsumer, "EUSRByteConsumer");

    final YearMonth aYearMonth = YearMonth.of (aEUSR.getHeader ().getReportPeriod ().getStartDate ().getYear (),
                                               aEUSR.getHeader ().getReportPeriod ().getStartDate ().getMonth ());
    ESuccess eReportSuccessState = ESuccess.SUCCESS;
    final LocalDateTime aReportCreationDT = PDTFactory.getCurrentLocalDateTimeMillisOnly ();

    // Convert to XML
    final ErrorList aErrorList = new ErrorList ();
    final String sEUSR = new EndUserStatisticsReport110Marshaller ().setCollectErrors (aErrorList)
                                                                    .setFormattedOutput (true)
                                                                    .getAsString (aEUSR);
    for (final IError aError : aErrorList)
      if (aError.isError ())
        m_aLogHandler.error ("EUSR XSD error: " + aError.getAsString (m_aDisplayLocale));
      else
        m_aLogHandler.warn ("EUSR XSD warning: " + aError.getAsString (m_aDisplayLocale));

    if (StringHelper.isEmpty (sEUSR))
    {
      m_aLogHandler.error ("Failed to serialise EUSR " + aYearMonth + " to XML");
      return new PeppolReportStoringResult (EPeppolReportStoringState.SERIALISATION_FAILED, null);
    }

    // Call callback to avoid double serialization
    aEUSRStringConsumer.accept (sEUSR);

    // Validate if EUSR is correct or not
    LOGGER.info ("Starting EUSR " + aYearMonth + " Schematron validation");
    try
    {
      final SchematronOutputType aSVRL = EndUserStatisticsReportValidator.getSchematronEUSR_1 ()
                                                                         .applySchematronValidationToSVRL (TransformSourceFactory.create (sEUSR));
      final ICommonsList <SVRLFailedAssert> aFailedAsserts = SVRLHelper.getAllFailedAssertions (aSVRL);
      int nErrors = 0;
      for (final SVRLFailedAssert aFailedAssert : aFailedAsserts)
      {
        final String sErrText = aFailedAssert.getAsResourceError ("in-memory").getAsString (m_aDisplayLocale);
        if (aFailedAssert.getFlag ().isError ())
        {
          nErrors++;
          m_aLogHandler.error ("EUSR Schematron error: " + sErrText);
        }
        else
        {
          m_aLogHandler.warn ("EUSR Schematron warning: " + sErrText);
        }
      }

      if (nErrors > 0)
      {
        // Overwrite Status
        eReportSuccessState = ESuccess.FAILURE;
      }
    }
    catch (final Exception ex)
    {
      LOGGER.error ("Error in EUSR " + aYearMonth + " Schematron validation", ex);
      m_aLogHandler.error ("Error in EUSR Schematron validation", ex);

      // Overwrite Status
      eReportSuccessState = ESuccess.FAILURE;
    }

    // Finally store in storage
    LOGGER.info ("Now storing EUSR " + aYearMonth + " in state " + eReportSuccessState);
    final PeppolReportData aReportData = new PeppolReportData (EPeppolReportType.EUSR_V11,
                                                               aYearMonth,
                                                               aReportCreationDT,
                                                               sEUSR,
                                                               eReportSuccessState.isSuccess ());
    final String sReportID = m_aStorage.storePeppolReport (aReportData);
    if (sReportID == null)
    {
      m_aLogHandler.error ("Error storing EUSR " + aYearMonth);
      return new PeppolReportStoringResult (EPeppolReportStoringState.STORAGE_FAILED, null);
    }

    return new PeppolReportStoringResult (eReportSuccessState.isSuccess () ? EPeppolReportStoringState.VALID_STORED
                                                                           : EPeppolReportStoringState.INVALID_STORED,
                                          sReportID);
  }

  /**
   * Send a Peppol Report to OpenPeppol and store the Sending Report in storage.<br>
   * Attention: this method does NOT implement the actual AS4 sending. This needs to be done via the
   * sending callback parameter.
   *
   * @param aYearMonth
   *        The year and month for which the report was created. May not be <code>null</code>.
   * @param eReportType
   *        The Peppol Reporting report type. May not be <code>null</code>.
   * @param sReportPayload
   *        The Peppol Reporting report in an XML serialized way. May neither be <code>null</code>
   *        nor empty.
   * @param aMainPeppolSender
   *        The callback interface that performs the actual Peppol sending and returns a sending
   *        report.
   * @return The result with the outcome and the storage specific ID of the stored sending report.
   *         Never <code>null</code>. Before v3.0.0 an {@link ESuccess} was returned.
   */
  @NonNull
  public PeppolReportSendingResult sendPeppolReport (@NonNull final YearMonth aYearMonth,
                                                     @NonNull final EPeppolReportType eReportType,
                                                     @NonNull @Nonempty final String sReportPayload,
                                                     @NonNull final IPeppolReportSenderCallback aMainPeppolSender)
  {
    ValueEnforcer.notNull (aYearMonth, "YearMonth");
    ValueEnforcer.notNull (eReportType, "ReportType");
    ValueEnforcer.notEmpty (sReportPayload, "ReportPayload");
    ValueEnforcer.notNull (aMainPeppolSender, "MainPeppolSender");

    // Determine parameters
    final IDocumentTypeIdentifier aDocTypeID;
    final IProcessIdentifier aProcessID = switch (eReportType)
    {
      case TSR_V10 ->
      {
        aDocTypeID = EPredefinedDocumentTypeIdentifier.TRANSACTIONSTATISTICSREPORT_FDC_PEPPOL_EU_EDEC_TRNS_TRANSACTION_STATISTICS_REPORTING_1_0;
        yield EPredefinedProcessIdentifier.urn_fdc_peppol_eu_edec_bis_reporting_1_0;
      }
      case EUSR_V11 ->
      {
        aDocTypeID = EPredefinedDocumentTypeIdentifier.ENDUSERSTATISTICSREPORT_FDC_PEPPOL_EU_EDEC_TRNS_END_USER_STATISTICS_REPORT_1_1;
        yield EPredefinedProcessIdentifier.urn_fdc_peppol_eu_edec_bis_reporting_1_0;
      }
      default -> throw new IllegalStateException ("Unsupported Peppol report type " + eReportType);
    };
    final LocalDateTime aSendingDT = PDTFactory.getCurrentLocalDateTimeMillisOnly ();
    final String sSendingReport;
    try
    {
      // This is the callback that triggers the external sending and requests back a sending report
      LOGGER.info ("Now sending Peppol Report " + eReportType + " for " + aYearMonth + " via Peppol Network");
      sSendingReport = aMainPeppolSender.sendPeppolMessage (aDocTypeID, aProcessID, sReportPayload);
    }
    catch (final Exception ex)
    {
      final String sMsg = "Failed to send Peppol Report " +
                          eReportType +
                          " for " +
                          aYearMonth +
                          " via the Peppol Network";
      m_aLogHandler.error (sMsg, ex);
      return new PeppolReportSendingResult (EPeppolReportSendingState.SENDING_FAILED, null);
    }

    // Finally store in storage
    LOGGER.info ("Now storing sending report of " + eReportType + " for " + aYearMonth);
    final PeppolReportSendingReportData aSendingReportData = new PeppolReportSendingReportData (eReportType,
                                                                                                aYearMonth,
                                                                                                aSendingDT,
                                                                                                sSendingReport);
    final String sSendingReportID = m_aStorage.storePeppolReportingSendingReport (aSendingReportData);
    if (sSendingReportID == null)
    {
      m_aLogHandler.error ("Error storing sending report of " +
                           eReportType +
                           " for " +
                           aYearMonth +
                           " - the report was sent and must not be sent again");
      return new PeppolReportSendingResult (EPeppolReportSendingState.SENT_STORAGE_FAILED, null);
    }

    return new PeppolReportSendingResult (EPeppolReportSendingState.SENT_STORED, sSendingReportID);
  }
}
