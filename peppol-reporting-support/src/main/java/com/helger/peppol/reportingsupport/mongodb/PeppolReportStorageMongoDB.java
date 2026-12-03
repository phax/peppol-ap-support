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
package com.helger.peppol.reportingsupport.mongodb;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.Date;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

import org.bson.BsonValue;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.bson.types.ObjectId;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.helger.annotation.Nonempty;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.base.state.ESuccess;
import com.helger.peppol.reporting.backend.mongodb.MongoClientWrapper;
import com.helger.peppol.reportingsupport.EPeppolReportType;
import com.helger.peppol.reportingsupport.IPeppolReportStorage;
import com.helger.peppol.reportingsupport.IPeppolReportStorageReader;
import com.helger.peppol.reportingsupport.domain.PeppolReportData;
import com.helger.peppol.reportingsupport.domain.PeppolReportInfo;
import com.helger.peppol.reportingsupport.domain.PeppolReportSendingReportData;
import com.helger.peppol.reportingsupport.domain.PeppolReportSendingReportInfo;
import com.helger.typeconvert.impl.TypeConverter;
import com.mongodb.MongoException;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Projections;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.result.InsertOneResult;

/**
 * Implementation of {@link IPeppolReportStorage} and {@link IPeppolReportStorageReader} for MongoDB
 * backend. The IDs used for reading are the hex representations of the MongoDB object IDs.
 */
public class PeppolReportStorageMongoDB implements IPeppolReportStorage, IPeppolReportStorageReader
{
  /** Default collection name */
  public static final String DEFAULT_COLLECTION_NAME_PEPPOL_REPORTS = "peppol-reports";
  /** Default collection name */
  public static final String DEFAULT_COLLECTION_NAME_PEPPOL_REPORTING_SENDING_REPORTS = "peppol-reporting-sending-reports";

  /**
   * BSON field object ID
   *
   * @since 2.6.0
   */
  public static final String BSON_ID = "_id";
  /** BSON field report type */
  public static final String BSON_REPORT_TYPE = "reporttype";
  /** BSON field report year */
  public static final String BSON_YEAR = "year";
  /** BSON field report month */
  public static final String BSON_MONTH = "month";
  /** BSON field report creation date and time */
  public static final String BSON_CREATION_DT = "creationdt";
  /** BSON field report payload */
  public static final String BSON_PAYLOAD = "payload";
  /** BSON field report validity */
  public static final String BSON_PAYLOAD_VALID = "payloadvalid";

  private static final Logger LOGGER = LoggerFactory.getLogger (PeppolReportStorageMongoDB.class);

  private final Supplier <? extends MongoClientWrapper> m_aMongoClientSupplier;
  private String m_sCollectionNamePeppolReports;
  private String m_sCollectionNamePeppolReportingSendingReports;

  /**
   * Constructor
   *
   * @param aMongoClientSupplier
   *        The support for the MongoDB client wrapper. May not be <code>null</code>.
   */
  public PeppolReportStorageMongoDB (@NonNull final Supplier <? extends MongoClientWrapper> aMongoClientSupplier)
  {
    ValueEnforcer.notNull (aMongoClientSupplier, "MongoClientSupplier");
    m_aMongoClientSupplier = aMongoClientSupplier;
    m_sCollectionNamePeppolReports = DEFAULT_COLLECTION_NAME_PEPPOL_REPORTS;
    m_sCollectionNamePeppolReportingSendingReports = DEFAULT_COLLECTION_NAME_PEPPOL_REPORTING_SENDING_REPORTS;
  }

  @Nullable
  private MongoClientWrapper _getReadableClient ()
  {
    final MongoClientWrapper aMongoDBClient = m_aMongoClientSupplier.get ();
    if (aMongoDBClient == null)
      LOGGER.error ("Failed to init MongoDB client - cannot read Peppol Reports");
    return aMongoDBClient;
  }

  @Nullable
  private static ObjectId _parseID (@Nullable final String sID)
  {
    return sID != null && ObjectId.isValid (sID) ? new ObjectId (sID) : null;
  }

  @NonNull
  private static Bson _getFilter (@NonNull final YearMonth aReportPeriod, @NonNull final EPeppolReportType eReportType)
  {
    return Filters.and (Filters.eq (BSON_REPORT_TYPE, eReportType.getID ()),
                        Filters.eq (BSON_YEAR, Integer.valueOf (aReportPeriod.getYear ())),
                        Filters.eq (BSON_MONTH, Integer.valueOf (aReportPeriod.getMonthValue ())));
  }

  @NonNull
  private static Bson _getSortNewestFirst ()
  {
    return Sorts.descending (BSON_CREATION_DT, BSON_ID);
  }

  @Nullable
  private static LocalDateTime _getCreationDT (@NonNull final Document aDoc)
  {
    return TypeConverter.convert (aDoc.getDate (BSON_CREATION_DT), LocalDateTime.class);
  }

  @NonNull
  private static YearMonth _getReportPeriod (@NonNull final Document aDoc)
  {
    return YearMonth.of (aDoc.getInteger (BSON_YEAR).intValue (), aDoc.getInteger (BSON_MONTH).intValue ());
  }

  /**
   * Get the collection name for Peppol Reports
   *
   * @return The collection name for Peppol Reports. Neither <code>null</code> nor empty.
   */
  @NonNull
  @Nonempty
  public String getCollectionNamePeppolReports ()
  {
    return m_sCollectionNamePeppolReports;
  }

  /**
   * Change the collection name for Peppol Reports
   *
   * @param s
   *        Collection name to use. May neither be <code>null</code> nor empty.
   * @return this for chaining
   */
  @NonNull
  public PeppolReportStorageMongoDB setCollectionNamePeppolReports (@NonNull @Nonempty final String s)
  {
    ValueEnforcer.notEmpty (s, "CollectionNamePeppolReports");

    if (!m_sCollectionNamePeppolReports.equals (s))
    {
      LOGGER.info ("Using MongoDB collection name '" + s + "' to store Peppol Reports");
      m_sCollectionNamePeppolReports = s;
    }
    return this;
  }

  /**
   * Get the collection name for Peppol Reporting Sending Reports
   *
   * @return The collection name for Peppol Reporting Sending Reports. Neither <code>null</code> nor
   *         empty.
   */
  @NonNull
  @Nonempty
  public String getCollectionNamePeppolReportingSendingReports ()
  {
    return m_sCollectionNamePeppolReportingSendingReports;
  }

  /**
   * Change the collection name for Peppol Reporting Sending Reports
   *
   * @param s
   *        Collection name to use. May neither be <code>null</code> nor empty.
   * @return this for chaining
   */
  @NonNull
  public PeppolReportStorageMongoDB setCollectionNamePeppolReportingSendingReports (@NonNull @Nonempty final String s)
  {
    ValueEnforcer.notEmpty (s, "CollectionPeppolReportingSendingReports");

    if (!m_sCollectionNamePeppolReportingSendingReports.equals (s))
    {
      LOGGER.info ("Using MongoDB collection name '" + s + "' to store Peppol Reporting Sending Reports");
      m_sCollectionNamePeppolReportingSendingReports = s;
    }
    return this;
  }

  /**
   * Convert the object to BSON
   *
   * @param aReportData
   *        Object to convert. May not be <code>null</code>.
   * @return The MongoDB document and never <code>null</code>.
   */
  @NonNull
  static Document toBson (@NonNull final PeppolReportData aReportData)
  {
    return new Document ().append (BSON_REPORT_TYPE, aReportData.getReportType ().getID ())
                          .append (BSON_YEAR, Integer.valueOf (aReportData.getReportPeriod ().getYear ()))
                          .append (BSON_MONTH, Integer.valueOf (aReportData.getReportPeriod ().getMonthValue ()))
                          .append (BSON_CREATION_DT,
                                   TypeConverter.convert (aReportData.getReportCreationDT (), Date.class))
                          .append (BSON_PAYLOAD, aReportData.getReportXMLString ())
                          .append (BSON_PAYLOAD_VALID, Boolean.valueOf (aReportData.isReportValid ()));
  }

  /**
   * Get the ID of the inserted document.
   *
   * @param aResult
   *        The insert result. May not be <code>null</code>.
   * @return <code>null</code> if the write was not acknowledged or no ObjectId was created.
   */
  @Nullable
  private static String _getInsertedID (@NonNull final InsertOneResult aResult)
  {
    if (!aResult.wasAcknowledged ())
      return null;
    final BsonValue aInsertedID = aResult.getInsertedId ();
    if (aInsertedID == null || !aInsertedID.isObjectId ())
      return null;
    return aInsertedID.asObjectId ().getValue ().toHexString ();
  }

  @Nullable
  public String storePeppolReport (@NonNull final PeppolReportData aReportData)
  {
    ValueEnforcer.notNull (aReportData, "ReportData");

    final MongoClientWrapper aMongoDBClient = m_aMongoClientSupplier.get ();
    if (aMongoDBClient == null)
    {
      LOGGER.error ("Failed to init MongoDB client - not storing Peppol Report");
      return null;
    }
    if (!aMongoDBClient.isDBWritable ())
    {
      LOGGER.error ("MongoDB is not writable - not storing Peppol Report");
      return null;
    }

    // Create MongoDB document
    final Document aBson = toBson (aReportData);

    // Write to collection
    final InsertOneResult aResult;
    try
    {
      aResult = aMongoDBClient.getCollection (m_sCollectionNamePeppolReports).insertOne (aBson);
    }
    catch (final MongoException ex)
    {
      LOGGER.error ("Failed to insert into Peppol Reports MongoDB Collection", ex);
      return null;
    }

    final String ret = _getInsertedID (aResult);
    if (ret == null)
      LOGGER.error ("Failed to insert into Peppol Reports MongoDB Collection - write was not acknowledged or no ID was created");
    return ret;
  }

  /**
   * Convert the object to BSON
   *
   * @param aSendingReportData
   *        Object to convert. May not be <code>null</code>.
   * @return The MongoDB document and never <code>null</code>.
   */
  @NonNull
  static Document toBson (@NonNull final PeppolReportSendingReportData aSendingReportData)
  {
    final Document ret = new Document ().append (BSON_REPORT_TYPE, aSendingReportData.getReportType ().getID ())
                                        .append (BSON_YEAR,
                                                 Integer.valueOf (aSendingReportData.getReportPeriod ().getYear ()))
                                        .append (BSON_MONTH,
                                                 Integer.valueOf (aSendingReportData.getReportPeriod ()
                                                                                    .getMonthValue ()))
                                        .append (BSON_CREATION_DT,
                                                 TypeConverter.convert (aSendingReportData.getReportCreationDT (),
                                                                        Date.class));
    if (aSendingReportData.hasSendingReportContent ())
      ret.append (BSON_PAYLOAD, aSendingReportData.getSendingReportContent ());
    return ret;
  }

  @Nullable
  public String storePeppolReportingSendingReport (@NonNull final PeppolReportSendingReportData aSendingReportData)
  {
    ValueEnforcer.notNull (aSendingReportData, "aSendingReportData");

    final MongoClientWrapper aMongoDBClient = m_aMongoClientSupplier.get ();
    if (aMongoDBClient == null)
    {
      LOGGER.error ("Failed to init MongoDB client - not storing Peppol Reporting Sending Report");
      return null;
    }
    if (!aMongoDBClient.isDBWritable ())
    {
      LOGGER.error ("MongoDB is not writable - not storing Peppol Reporting Sending Report");
      return null;
    }

    // Create MongoDB document
    final Document aBson = toBson (aSendingReportData);

    // Write to collection
    final InsertOneResult aResult;
    try
    {
      aResult = aMongoDBClient.getCollection (m_sCollectionNamePeppolReportingSendingReports).insertOne (aBson);
    }
    catch (final MongoException ex)
    {
      LOGGER.error ("Failed to insert into Peppol Reporting Sending Reports MongoDB Collection", ex);
      return null;
    }

    final String ret = _getInsertedID (aResult);
    if (ret == null)
      LOGGER.error ("Failed to insert into Peppol Reporting Sending Reports MongoDB Collection - write was not acknowledged or no ID was created");
    return ret;
  }

  @NonNull
  public ESuccess forEachPeppolReportInfo (@NonNull final YearMonth aReportPeriod,
                                           @NonNull final EPeppolReportType eReportType,
                                           @NonNull final Consumer <? super PeppolReportInfo> aConsumer)
  {
    ValueEnforcer.notNull (aReportPeriod, "ReportPeriod");
    ValueEnforcer.notNull (eReportType, "ReportType");
    ValueEnforcer.notNull (aConsumer, "Consumer");

    final MongoClientWrapper aMongoDBClient = _getReadableClient ();
    if (aMongoDBClient == null)
      return ESuccess.FAILURE;

    try
    {
      // Don't read the payload itself
      aMongoDBClient.getCollection (m_sCollectionNamePeppolReports)
                    .find (_getFilter (aReportPeriod, eReportType))
                    .projection (Projections.exclude (BSON_PAYLOAD))
                    .sort (_getSortNewestFirst ())
                    .forEach (aDoc -> aConsumer.accept (new PeppolReportInfo (aDoc.getObjectId (BSON_ID).toHexString (),
                                                                              eReportType,
                                                                              aReportPeriod,
                                                                              _getCreationDT (aDoc),
                                                                              aDoc.getBoolean (BSON_PAYLOAD_VALID,
                                                                                               false))));
    }
    catch (final MongoException ex)
    {
      LOGGER.error ("Failed to read from Peppol Reports MongoDB Collection", ex);
      return ESuccess.FAILURE;
    }
    return ESuccess.SUCCESS;
  }

  @NonNull
  public ESuccess forEachPeppolReport (@NonNull final YearMonth aReportPeriod,
                                       @NonNull final EPeppolReportType eReportType,
                                       @NonNull final BiConsumer <? super String, ? super PeppolReportData> aConsumer)
  {
    ValueEnforcer.notNull (aReportPeriod, "ReportPeriod");
    ValueEnforcer.notNull (eReportType, "ReportType");
    ValueEnforcer.notNull (aConsumer, "Consumer");

    final MongoClientWrapper aMongoDBClient = _getReadableClient ();
    if (aMongoDBClient == null)
      return ESuccess.FAILURE;

    try
    {
      aMongoDBClient.getCollection (m_sCollectionNamePeppolReports)
                    .find (_getFilter (aReportPeriod, eReportType))
                    .sort (_getSortNewestFirst ())
                    .forEach (aDoc -> aConsumer.accept (aDoc.getObjectId (BSON_ID).toHexString (),
                                                        new PeppolReportData (eReportType,
                                                                              aReportPeriod,
                                                                              _getCreationDT (aDoc),
                                                                              aDoc.getString (BSON_PAYLOAD),
                                                                              aDoc.getBoolean (BSON_PAYLOAD_VALID,
                                                                                               false))));
    }
    catch (final MongoException ex)
    {
      LOGGER.error ("Failed to read from Peppol Reports MongoDB Collection", ex);
      return ESuccess.FAILURE;
    }
    return ESuccess.SUCCESS;
  }

  @Nullable
  public PeppolReportData getPeppolReport (@Nullable final String sID)
  {
    final ObjectId aID = _parseID (sID);
    if (aID == null)
      return null;

    final MongoClientWrapper aMongoDBClient = _getReadableClient ();
    if (aMongoDBClient == null)
      return null;

    final Document aDoc;
    try
    {
      aDoc = aMongoDBClient.getCollection (m_sCollectionNamePeppolReports).find (Filters.eq (BSON_ID, aID)).first ();
    }
    catch (final MongoException ex)
    {
      LOGGER.error ("Failed to read Peppol Report '" + sID + "' from MongoDB Collection", ex);
      return null;
    }
    if (aDoc == null)
      return null;

    final EPeppolReportType eReportType = EPeppolReportType.getFromIDOrNull (aDoc.getString (BSON_REPORT_TYPE));
    if (eReportType == null)
    {
      LOGGER.error ("Peppol Report '" +
                    sID +
                    "' has the unsupported report type '" +
                    aDoc.getString (BSON_REPORT_TYPE) +
                    "'");
      return null;
    }

    return new PeppolReportData (eReportType,
                                 _getReportPeriod (aDoc),
                                 _getCreationDT (aDoc),
                                 aDoc.getString (BSON_PAYLOAD),
                                 aDoc.getBoolean (BSON_PAYLOAD_VALID, false));
  }

  @NonNull
  public ESuccess forEachPeppolReportingSendingReportInfo (@NonNull final YearMonth aReportPeriod,
                                                           @NonNull final EPeppolReportType eReportType,
                                                           @NonNull final Consumer <? super PeppolReportSendingReportInfo> aConsumer)
  {
    ValueEnforcer.notNull (aReportPeriod, "ReportPeriod");
    ValueEnforcer.notNull (eReportType, "ReportType");
    ValueEnforcer.notNull (aConsumer, "Consumer");

    final MongoClientWrapper aMongoDBClient = _getReadableClient ();
    if (aMongoDBClient == null)
      return ESuccess.FAILURE;

    try
    {
      // The payload is only written if it is not empty
      aMongoDBClient.getCollection (m_sCollectionNamePeppolReportingSendingReports)
                    .find (_getFilter (aReportPeriod, eReportType))
                    .sort (_getSortNewestFirst ())
                    .forEach (aDoc -> aConsumer.accept (new PeppolReportSendingReportInfo (aDoc.getObjectId (BSON_ID)
                                                                                               .toHexString (),
                                                                                           eReportType,
                                                                                           aReportPeriod,
                                                                                           _getCreationDT (aDoc),
                                                                                           aDoc.containsKey (BSON_PAYLOAD))));
    }
    catch (final MongoException ex)
    {
      LOGGER.error ("Failed to read from Peppol Reporting Sending Reports MongoDB Collection", ex);
      return ESuccess.FAILURE;
    }
    return ESuccess.SUCCESS;
  }

  @NonNull
  public ESuccess forEachPeppolReportingSendingReport (@NonNull final YearMonth aReportPeriod,
                                                       @NonNull final EPeppolReportType eReportType,
                                                       @NonNull final BiConsumer <? super String, ? super PeppolReportSendingReportData> aConsumer)
  {
    ValueEnforcer.notNull (aReportPeriod, "ReportPeriod");
    ValueEnforcer.notNull (eReportType, "ReportType");
    ValueEnforcer.notNull (aConsumer, "Consumer");

    final MongoClientWrapper aMongoDBClient = _getReadableClient ();
    if (aMongoDBClient == null)
      return ESuccess.FAILURE;

    try
    {
      aMongoDBClient.getCollection (m_sCollectionNamePeppolReportingSendingReports)
                    .find (_getFilter (aReportPeriod, eReportType))
                    .sort (_getSortNewestFirst ())
                    .forEach (aDoc -> aConsumer.accept (aDoc.getObjectId (BSON_ID).toHexString (),
                                                        new PeppolReportSendingReportData (eReportType,
                                                                                           aReportPeriod,
                                                                                           _getCreationDT (aDoc),
                                                                                           aDoc.getString (BSON_PAYLOAD))));
    }
    catch (final MongoException ex)
    {
      LOGGER.error ("Failed to read from Peppol Reporting Sending Reports MongoDB Collection", ex);
      return ESuccess.FAILURE;
    }
    return ESuccess.SUCCESS;
  }

  @Nullable
  public PeppolReportSendingReportData getPeppolReportingSendingReport (@Nullable final String sID)
  {
    final ObjectId aID = _parseID (sID);
    if (aID == null)
      return null;

    final MongoClientWrapper aMongoDBClient = _getReadableClient ();
    if (aMongoDBClient == null)
      return null;

    final Document aDoc;
    try
    {
      aDoc = aMongoDBClient.getCollection (m_sCollectionNamePeppolReportingSendingReports)
                           .find (Filters.eq (BSON_ID, aID))
                           .first ();
    }
    catch (final MongoException ex)
    {
      LOGGER.error ("Failed to read Peppol Reporting Sending Report '" + sID + "' from MongoDB Collection", ex);
      return null;
    }
    if (aDoc == null)
      return null;

    final EPeppolReportType eReportType = EPeppolReportType.getFromIDOrNull (aDoc.getString (BSON_REPORT_TYPE));
    if (eReportType == null)
    {
      LOGGER.error ("Peppol Reporting Sending Report '" +
                    sID +
                    "' has the unsupported report type '" +
                    aDoc.getString (BSON_REPORT_TYPE) +
                    "'");
      return null;
    }

    return new PeppolReportSendingReportData (eReportType,
                                              _getReportPeriod (aDoc),
                                              _getCreationDT (aDoc),
                                              aDoc.getString (BSON_PAYLOAD));
  }
}
