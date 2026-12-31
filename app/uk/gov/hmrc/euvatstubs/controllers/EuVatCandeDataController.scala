/*
 * Copyright 2025 HM Revenue & Customs
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package uk.gov.hmrc.euvatstubs.controllers

import play.api.Logging
import play.api.libs.json.{JsValue, Json}
import play.api.mvc.{Action, AnyContent, ControllerComponents}
import uk.gov.hmrc.euvatstubs.models.requests.*
import uk.gov.hmrc.euvatstubs.models.responses.*
import uk.gov.hmrc.euvatstubs.models.{Attachment, LatestApplication, PurchaseImport}
import uk.gov.hmrc.play.bootstrap.backend.controller.BackendController

import java.time.LocalDateTime
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.{Inject, Singleton}
import scala.collection.concurrent.TrieMap
import scala.concurrent.Future
import scala.util.control.NonFatal

@Singleton
class EuVatCandeDataController @Inject() (cc: ControllerComponents) extends BackendController(cc) with Logging:

  private val nextImportItemNumbers = TrieMap.empty[Long, AtomicInteger]
  private val submissionCorrelationId = "COR" + ("0" * 41)

  def addApplication(vrn: String): Action[AnyContent] = Action { implicit request =>
    logger.info(s"Stub: Creating refund application for vrn: $vrn")

    val submissionVrn = vrn.toUpperCase.stripPrefix("GB")
    val response = if (vrn.endsWith("111")) { ApplicationResponse(111, "GB123111", 1) }
    else if (vrn.endsWith("666")) { ApplicationResponse(666, "GB123666", 3) }
    else if (vrn.endsWith("999")) { ApplicationResponse(999, "GB123999", 2) }
    else if (submissionVrn == "999900001") { ApplicationResponse(810, "GB1234810", 30) }
    else if (submissionVrn == "999900107") { ApplicationResponse(811, "GB1234811", 30) }
    else if (submissionVrn == "999900108") { ApplicationResponse(812, "GB1234812", 30) }
    else if (vrn.endsWith("880")) { ApplicationResponse(402, "GB123406", 4) }
    else { ApplicationResponse(660, "GB123100", 6) }

    nextImportItemNumbers.remove(response.applicationId)
    Ok(Json.toJson(response))
  }

  private def latestApplicationResponse: LatestApplicationResponse = LatestApplicationResponse(
    applications = List(
      LatestApplication(
        applicationId        = 101,
        refundingCountryCode = "LV",
        periodStartDate      = LocalDateTime.of(2026, 2, 1, 0, 0),
        periodEndDate        = LocalDateTime.of(2026, 5, 31, 23, 59),
        applicationNumber    = "GB0000000000000101",
        applicationStatus    = Some("D"),
        submissionStatus     = None,
        applicationVersion   = LocalDateTime.of(2026, 4, 22, 0, 0, 0, 0)
      ),
      LatestApplication(
        applicationId        = 102,
        refundingCountryCode = "DE",
        periodStartDate      = LocalDateTime.of(2024, 1, 1, 0, 0),
        periodEndDate        = LocalDateTime.of(2024, 3, 31, 23, 59),
        applicationNumber    = "GB0000000000000102",
        applicationStatus    = Some("A"),
        submissionStatus     = Some("S"),
        applicationVersion   = LocalDateTime.of(2026, 4, 22, 0, 0, 0, 0)
      ),
      LatestApplication(
        applicationId        = 103,
        refundingCountryCode = "IT",
        periodStartDate      = LocalDateTime.of(2024, 1, 1, 0, 0),
        periodEndDate        = LocalDateTime.of(2024, 3, 31, 23, 59),
        applicationNumber    = "GB0000000000000103",
        applicationStatus    = Some("A"),
        submissionStatus     = Some("S"),
        applicationVersion   = LocalDateTime.of(2026, 4, 22, 0, 0, 0, 0)
      ),
      LatestApplication(
        applicationId        = 104,
        refundingCountryCode = "CZ",
        periodStartDate      = LocalDateTime.of(2023, 1, 1, 0, 0),
        periodEndDate        = LocalDateTime.of(2023, 3, 31, 23, 59),
        applicationNumber    = "GB0000000000000104",
        applicationStatus    = Some("A"),
        submissionStatus     = Some("S"),
        applicationVersion   = LocalDateTime.of(2026, 4, 22, 0, 0, 0, 0)
      ),
      LatestApplication(
        applicationId        = 108,
        refundingCountryCode = "FI",
        periodStartDate      = LocalDateTime.of(2026, 1, 1, 0, 0),
        periodEndDate        = LocalDateTime.of(2026, 3, 31, 23, 59),
        applicationNumber    = "GB0000000000000108",
        applicationStatus    = Some("A"),
        submissionStatus     = Some("S"),
        applicationVersion   = LocalDateTime.of(2026, 4, 22, 0, 0, 0, 0)
      ),
      LatestApplication(
        applicationId        = 112,
        refundingCountryCode = "MC",
        periodStartDate      = LocalDateTime.of(2026, 2, 1, 0, 0),
        periodEndDate        = LocalDateTime.of(2026, 3, 31, 23, 59),
        applicationNumber    = "XI0000000001568048",
        applicationStatus    = None,
        submissionStatus     = Some("S"),
        applicationVersion   = LocalDateTime.of(2026, 4, 22, 0, 0, 0, 0)
      ),
      LatestApplication(
        applicationId        = 113,
        refundingCountryCode = "MC",
        periodStartDate      = LocalDateTime.of(2026, 2, 1, 0, 0),
        periodEndDate        = LocalDateTime.of(2026, 3, 31, 23, 59),
        applicationNumber    = "XI0000000001568048",
        applicationStatus    = Some("A"),
        submissionStatus     = None,
        applicationVersion   = LocalDateTime.of(2026, 4, 22, 0, 0, 0, 0)
      )
    ),
    totalApplication = 7
  )

  def getLatestApplications: Action[AnyContent] = Action.async { implicit request =>
    logger.info("Stub: returning latest Applications")
    request.body.asJson.flatMap(_.asOpt[LatestApplicationRequest]) match {
      case None => Future.successful(BadRequest("Invalid or missing request body"))
      case Some(req) =>
        req.applicantVatRegNumber match {
          case "444444444" => Future.successful(BadRequest("simulated 4xx"))
          case "111111115" => Future.successful(InternalServerError("simulated 5xx"))
          case "999900003" => // Duplicate found, returns record with one or more total applications
            Future.successful(Ok(Json.toJson(LatestApplicationResponse(latestApplicationResponse.applications.takeRight(1), 1))))
          case "222222222" | "333333333" => // No duplicate, returns no record with zero total application
            Future.successful(Ok(Json.toJson(LatestApplicationResponse(Nil, 0))))
          case "555555555" => Future.successful(Ok(Json.toJson(LatestApplicationResponse(latestApplicationResponse.applications.take(1), 1))))
          case _           => Future.successful(Ok(Json.toJson(LatestApplicationResponse(latestApplicationResponse.applications, 0))))
        }
    }
  }

  def addPurchase(): Action[AnyContent] = Action { implicit request =>
    logger.info("Stub: adding purchase")

    request.body.asJson.flatMap(_.asOpt[AddPurchaseRequest]) match {
      case None    => BadRequest("Invalid or missing request body")
      case Some(_) => Ok(Json.toJson(AddPurchaseResponse(itemNumber = 4, updateSequenceNumber = 1)))
    }
  }

  def addImport: Action[AnyContent] = Action { implicit request =>
    logger.info("Stub: adding import (rds-cande-proxy)")

    request.body.asJson.flatMap(_.asOpt[AddImportRequest]) match {
      case None => BadRequest("Invalid or missing request body")
      case Some(req) =>
        if (req.applicationId % 1000 == 500) InternalServerError("Simulated database connectivity failure")
        else {
          val itemNumber = nextImportItemNumbers.getOrElseUpdate(req.applicationId, new AtomicInteger(3)).incrementAndGet()
          Ok(Json.toJson(AddPurchaseResponse(itemNumber = itemNumber, updateSequenceNumber = req.updateSequenceNumber)))
        }
    }
  }

  private val purchaseDetailsResponse: GetPurchaseDetailsResponse = GetPurchaseDetailsResponse(
    goodsDescriptionCategory    = "7",
    goodsDescriptionSubCategory = Some("7.1.1"),
    goodsDescriptionText        = None,
    simplifiedInvoiceIndicator  = Some("N"),
    supplierName                = Some("Test Supplier Name"),
    supplierAddressLine1        = Some("Test address one"),
    supplierAddressLine2        = Some("Test address two"),
    supplierAddressLine3        = Some("Test address three"),
    supplierVatNumber           = Some("EE0000000111"),
    supplierTaxIdentifier       = None,
    invoiceDate                 = Some(LocalDateTime.of(2025, 12, 8, 0, 0)),
    invoiceNumber               = Some("1234567890"),
    currencyCode                = Some("EUR"),
    taxableAmount               = Some(BigDecimal("1000.01")),
    vatAmount                   = Some(BigDecimal("200.01")),
    deductibleVatAmount         = Some(BigDecimal("100.01")),
    updateSequenceNumber        = 1
  )

  def getPurchaseDetails: Action[AnyContent] = Action { implicit request =>
    logger.info("Stub: returning purchase details")

    request.body.asJson.flatMap(_.asOpt[GetPurchaseDetailsRequest]) match {
      case Some(_) => Ok(Json.toJson(purchaseDetailsResponse))
      case None    => BadRequest("Invalid or missing request body")
    }
  }

  private val importDetailsResponse: GetImportDetailsResponse = GetImportDetailsResponse(
    applicationId               = 404,
    itemNumber                  = 4,
    issuingDate                 = Some(LocalDateTime.of(2026, 1, 1, 0, 0)),
    supplierName                = Some("Test Supplier"),
    supplierAddressLine1        = Some("Test address one"),
    supplierAddressLine2        = Some("Test address two"),
    supplierAddressLine3        = Some("Test address three"),
    supplierCountryCode         = Some("HM"),
    goodsDescriptionCategory    = "7",
    goodsDescriptionSubCategory = Some("7.1.1"),
    goodsDescriptionText        = None,
    hasSadReferenceNumber       = Some("Y"),
    sadReferenceNumber          = Some("SAD123456789"),
    referenceInformation        = Some("Import declaration reference"),
    currencyCode                = Some("EUR"),
    taxableAmount               = Some(BigDecimal("1000.01")),
    vatAmount                   = Some(BigDecimal("2000.01")),
    deductibleVatAmount         = Some(BigDecimal("2500.01")),
    updateSequenceNumber        = 1,
    periodStartDate             = LocalDateTime.of(2026, 1, 1, 0, 0)
  )

  def getImportDetails(applicationId: Long, itemNumber: Int): Action[AnyContent] = Action { implicit request =>
    logger.info("Stub: returning import details")

    // Simulate backend/database connectivity failure when applicationId ends with 500
    if (applicationId % 1000 == 500) InternalServerError("Simulated database connectivity failure")
    else if (applicationId == 0) BadRequest(s"No import found for the requested applicationId: $applicationId")
    else Ok(Json.toJson(importDetailsResponse.copy(applicationId = applicationId, itemNumber = itemNumber)))
  }

  def updateImportDetails: Action[AnyContent] = Action { implicit request =>
    logger.info("Stub: updateImportDetails called")

    request.body.asJson.flatMap(_.asOpt[UpdateImportDetailsRequest]) match {
      case None => BadRequest("Invalid or missing request body")
      // Simulate backend/database connectivity failure when applicationId ends with 500
      case Some(req) if req.applicationId % 1000 == 500 => InternalServerError("Simulated database connectivity failure")
      case Some(req) if req.applicationId <= 0 || req.itemNumber <= 0 =>
        BadRequest(s"Invalid applicationId or itemNumber: applicationId=${req.applicationId} itemNumber=${req.itemNumber}")
      case Some(req) =>
        // mimic the proxy: the update stored procedure bumps the sequence number by 1
        val newSeq = req.updateSequenceNumber + 1
        logger.info(s"Stub updateImportDetails: applicationId=${req.applicationId}, itemNumber=${req.itemNumber}, newSeq=$newSeq")
        Ok(Json.toJson(UpdateImportDetailsResponse(newSeq)))
    }
  }

  def getSupplierTaxIdentifierCount: Action[AnyContent] = Action { implicit request =>
    logger.info("Stub: returning SupplierTaxIdentifierCount")

    request.body.asJson.flatMap(_.validate[SupplierTaxIdentifierCountRequest].asOpt) match {
      case None                                           => BadRequest("Invalid or missing request body")
      case Some(req) if req.taxIdentifier.endsWith("500") => InternalServerError("Simulated database connectivity failure")
      case Some(req) =>
        val count = (req.invoiceNumber, req.taxIdentifier) match {
          case ("INV-1", "TID-1") => 1 // triggers duplicate warning
          case ("INV-1", "TID-2") => 2 // triggers duplicate warning
          case _                  => 0 // no warning triggers
        }

        logger.info(s"Stub getSupplierTaxIdentifierCount: taxIdentifier=${req.taxIdentifier}, invoiceNumber=${req.invoiceNumber}, count=$count")
        Ok(Json.toJson(SupplierTaxIdentifierCountResponse(count)))
    }
  }

  def getSupplierVrnCount: Action[AnyContent] = Action { implicit request =>
    logger.info("Stub: returning supplier VRN count")

    request.body.asJson.flatMap(_.validate[SupplierVrnCountRequest].asOpt) match {
      case None                                       => BadRequest("Invalid or missing request body")
      case Some(req) if req.vatNumber.endsWith("500") => InternalServerError("Simulated database connectivity failure")
      case Some(req)                                  =>
        // Duplicate only when the VRN suffix triggers AND the invoice number is the "known duplicate" value.
        // Changing either the VRN (to a non-111/222 suffix) or the invoice (away from DUP) clears the warning.
        val count = (req.invoiceNumber, req.vatNumber.takeRight(3)) match {
          case ("DUP", "111") => 1
          case ("DUP", "222") => 2
          case _              => 0
        }

        logger.info(s"Stub getSupplierVrnCount: vatNumber=${req.vatNumber}, invoiceNumber=${req.invoiceNumber}, count=$count")
        Ok(Json.toJson(SupplierVrnCountResponse(count)))
    }
  }

  def updatePurchaseDetails(): Action[AnyContent] = Action { implicit request =>
    logger.info("Stub: updatePurchaseDetails called")
    val bodyOpt = request.body.asJson

    bodyOpt match {
      case None       => BadRequest("Invalid or missing request body")
      case Some(json) =>
        // invoice-only simulated errors
        (json \ "invoiceNumber").asOpt[String] match {
          case Some("INV-UP-500") => InternalServerError("simulated 5xx")
          case Some("INV-UP-400") => BadRequest("simulated 4xx")
          case _ =>
            json.asOpt[UpdatePurchaseDetailsRequest] match {
              case Some(req) => Ok(Json.obj("updateSequenceNumber" -> req.updateSequenceNumber))
              case None =>
                val applicationIdOpt: Option[Long] = (json \ "applicationId").asOpt[Long]
                val goodsDescriptionCategoryOpt: Option[String] = (json \ "goodsDescriptionCategory").asOpt[String]
                val goodsDescriptionTextOpt: Option[String] = (json \ "goodsDescriptionText").asOpt[String]
                val purchaseSubcategoryOpt: Option[String] = (json \ "goodsDescriptionSubCategory")
                  .asOpt[String]
                  .orElse((json \ "goodsDescriptionSubCategory").asOpt[String])
                val simplifiedInvoiceIndicatorOpt = (json \ "simplifiedInvoiceIndicator").asOpt[String]
                val supplierNameOpt = (json \ "supplierName").asOpt[String]
                val supplierAddress1Opt = (json \ "supplierAddressLine1")
                  .asOpt[String]
                  .orElse((json \ "supplierAddress1").asOpt[String])
                val supplierAddress2Opt = (json \ "supplierAddressLine2")
                  .asOpt[String]
                  .orElse((json \ "supplierAddress2").asOpt[String])
                val supplierAddress3Opt = (json \ "supplierAddressLine3")
                  .asOpt[String]
                  .orElse((json \ "supplierAddress3").asOpt[String])
                val supplierVatRegNumberOpt = (json \ "supplierVatNumber")
                  .asOpt[String]
                  .orElse((json \ "supplierVatRegNumber").asOpt[String])
                val supplierTaxIdentifierOpt = (json \ "supplierTaxIdentifier").asOpt[String]
                val invoiceDateOpt = (json \ "invoiceDate").asOpt[String].flatMap { s =>
                  try Some(LocalDateTime.parse(s.take(19)))
                  catch { case NonFatal(_) => None }
                }
                val invoiceNumberOpt = (json \ "invoiceNumber").asOpt[String]
                val currencyCodeOpt = (json \ "currencyCode").asOpt[String]
                val taxableAmountOpt = (json \ "taxableAmount").asOpt[BigDecimal]
                val vatAmountOpt = (json \ "vatAmount").asOpt[BigDecimal]
                val deductibleVatAmountOpt = (json \ "deductibleVatAmount").asOpt[BigDecimal]
                val updateSequenceNumberOpt = (json \ "updateSequenceNumber").asOpt[Int]
                // itemNumber is not used by the stub; read if present
                val itemNumberOpt = (json \ "itemNumber").asOpt[Int]

                (applicationIdOpt, goodsDescriptionCategoryOpt, updateSequenceNumberOpt) match {
                  case (Some(applicationId), Some(goodsDescriptionCategory), Some(updateSeq)) =>
                    val req = UpdatePurchaseDetailsRequest(
                      applicationId               = applicationId,
                      itemNumber                  = itemNumberOpt.getOrElse(0),
                      goodsDescriptionCategory    = goodsDescriptionCategory,
                      goodsDescriptionSubCategory = purchaseSubcategoryOpt,
                      goodsDescriptionText        = goodsDescriptionTextOpt,
                      simplifiedInvoiceIndicator  = simplifiedInvoiceIndicatorOpt,
                      supplierName                = supplierNameOpt,
                      supplierAddress1            = supplierAddress1Opt,
                      supplierAddress2            = supplierAddress2Opt,
                      supplierAddress3            = supplierAddress3Opt,
                      supplierVatRegNumber        = supplierVatRegNumberOpt,
                      supplierTaxIdentifier       = supplierTaxIdentifierOpt,
                      invoiceDate                 = invoiceDateOpt,
                      invoiceNumber               = invoiceNumberOpt,
                      currencyCode                = currencyCodeOpt,
                      taxableAmount               = taxableAmountOpt,
                      vatAmount                   = vatAmountOpt,
                      deductibleVatAmount         = deductibleVatAmountOpt,
                      updateSequenceNumber        = updateSeq
                    )

                    Ok(Json.obj("updateSequenceNumber" -> req.updateSequenceNumber))

                  case _ => BadRequest("Invalid or missing request body")
                }
            }
        }
    }
  }

  private val purchaseImport: PurchaseImport = PurchaseImport(
    itemNumber                  = 1,
    itemType                    = "P",
    goodsDescriptionCategory    = "1",
    goodsDescriptionSubCategory = Some("1.2"),
    currencyCode                = "EUR",
    taxableAmount               = 333,
    vatAmount                   = 222,
    deductibleVatAmount         = 111.11
  )

  def getPurchaseImportList: Action[AnyContent] = Action { implicit request =>
    logger.info("Stub: returning purchase and import list")

    request.body.asJson.flatMap(_.validate[PurchaseImportListRequest].asOpt).fold(BadRequest("Invalid or missing request body")) { request =>
      request.applicationId match {
        case 0 => BadRequest(s"No items found for the requested applicationId: ${request.applicationId}")
        case _ =>
          val response: List[PurchaseImport] =
            request.applicationId match {
              case 111 =>
                List(
                  purchaseImport,
                  purchaseImport.copy(itemType = "I", itemNumber = 2, deductibleVatAmount = 0)
                )
              case 999 => List(purchaseImport.copy(itemType = "I", itemNumber = 2, deductibleVatAmount = 0))
              case 402 =>
                List(
                  purchaseImport.copy(goodsDescriptionCategory = "3", itemType = "I", itemNumber = 4, deductibleVatAmount = 0),
                  purchaseImport,
                  purchaseImport.copy(goodsDescriptionCategory = "7", itemType   = "P", itemNumber        = 5, deductibleVatAmount = 0),
                  purchaseImport.copy(goodsDescriptionCategory = "9", itemNumber = 2, deductibleVatAmount = 123.45),
                  purchaseImport.copy(goodsDescriptionCategory = "10", itemType  = "I", itemNumber        = 6, deductibleVatAmount = 0),
                  purchaseImport.copy(goodsDescriptionCategory = "9", itemNumber = 3, deductibleVatAmount = 999)
                )
              case _ =>
                List(
                  purchaseImport.copy(goodsDescriptionCategory = "7", itemType = "P", itemNumber = 3, deductibleVatAmount = 111.11),
                  purchaseImport.copy(goodsDescriptionCategory = "7", itemType = "I", itemNumber = 4, deductibleVatAmount = 10)
                )
            }

          Ok(Json.toJson(PurchaseImportListResponse(totalItems = response.size, purchaseImportList = response, totalVatClaims = BigDecimal(456.78))))
      }
    }
  }

  def deleteApplication: Action[AnyContent] = Action { implicit request =>
    logger.info("Stub: deleteApplication called")
    val bodyOpt = request.body.asJson

    bodyOpt match {
      case None => BadRequest("Invalid or missing request body")
      case Some(json) =>
        json.asOpt[DeleteApplicationRequest] match {
          case None      => BadRequest("Invalid or missing request body")
          case Some(req) =>
            // Simulate a backend/database failure when applicationId ends with 500
            if (req.applicationId % 1000 == 500) InternalServerError("Simulated database connectivity failure")
            else Ok
        }
    }
  }

  def updateApplicationDetails: Action[AnyContent] = Action { implicit request =>
    logger.info("Stub: updateApplicationDetails called")

    request.body.asJson.flatMap(_.asOpt[UpdateApplicationDetailsRequest]) match {
      case None                                                          => BadRequest("Invalid or missing request body")
      case Some(req) if req.applicantEmailAddress == "error500@test.com" => InternalServerError("simulated 5xx")
      case Some(req) if req.applicantEmailAddress == "error400@test.com" => BadRequest("simulated 4xx")
      case Some(req)                                                     =>
        // mimic the proxy: language SP then details SP, each bumps seq by 1
        val newSeq = req.updateSequenceNumber + 2
        logger.info(s"Stub updateApplicationDetails: applicationId=${req.applicationId}, newSeq=$newSeq")
        Ok(Json.toJson(UpdateApplicationDetailsResponse(newSeq)))
    }
  }

  def updateApplicationVersion: Action[AnyContent] = Action { implicit request =>
    logger.info("Stub: updateApplicationVersion called")

    request.body.asJson.flatMap(_.asOpt[UpdateApplicationVersionRequest]) match {
      case None => BadRequest("Invalid or missing request body")
      case Some(req) if req.applicationId % 1000 == 500 =>
        InternalServerError("Simulated database connectivity failure")
      case Some(req) if req.applicationId <= 0 =>
        BadRequest(s"Invalid applicationId: ${req.applicationId}")
      case Some(req) =>
        val response = UpdateApplicationVersionResponse(
          applicationVersion   = LocalDateTime.now(),
          updateSequenceNumber = req.updateSequenceNumber + 1
        )
        logger.info(s"Stub updateApplicationVersion: applicationId=${req.applicationId}, newSeq=${response.updateSequenceNumber}")
        Ok(Json.toJson(response))
    }
  }

  def deletePurchase: Action[AnyContent] = Action { implicit request =>
    logger.info("Stub: deletePurchase called")

    request.body.asJson.flatMap(_.asOpt[DeletePurchaseRequest]) match {
      case None                               => BadRequest("Invalid or missing request body")
      case Some(req) if req.itemNumber == 500 => InternalServerError("Simulated database connectivity failure")
      case Some(req)                          =>
        // mimic the proxy: deletePurchaseDetails bumps seq by 1
        val newSeq = req.updateSequenceNumber + 1
        logger.info(s"Stub deletePurchase: applicationId=${req.applicationId}, itemNumber=${req.itemNumber}, newSeq=$newSeq")
        Ok(Json.toJson(DeletePurchaseResponse(newSeq)))
    }
  }

  def getSadReferenceCount: Action[AnyContent] = Action { implicit request =>
    logger.info("Stub: returning SAD reference count")

    request.body.asJson.flatMap(_.validate[SadReferenceCountRequest].asOpt) match {
      case None                                                => BadRequest("Invalid or missing request body")
      case Some(req) if req.sadReferenceNumber.endsWith("500") => InternalServerError("Simulated database connectivity failure")
      case Some(req) =>
        val count = req.sadReferenceNumber.takeRight(3) match {
          case "111" => 1
          case "222" => 2
          case _     => 0
        }

        logger.info(s"Stub getSadReferenceCount: sadReferenceNumber=${req.sadReferenceNumber},count=$count")
        Ok(Json.toJson(SadReferenceCountResponse(count)))
    }
  }

  def deleteImport(): Action[AnyContent] = Action { implicit request =>
    logger.info("Stub: deleteImport called")

    request.body.asJson.flatMap(_.asOpt[DeleteImportRequest]) match {
      case None => BadRequest("Invalid or missing request body")
      case Some(req) =>
        val newSeq = req.updateSequenceNumber
        logger.info(s"Stub deleteImport: applicationId=${req.applicationId}, itemNumber=${req.itemNumber}, newSeq=$newSeq")
        Ok(Json.obj("updateSequenceNumber" -> newSeq))
    }
  }

  def getReferenceInformationCount: Action[AnyContent] = Action { implicit request =>
    logger.info("Stub: getReferenceInformationCount called")

    request.body.asJson.flatMap(_.validate[ReferenceInfoCountRequest].asOpt) match {
      case None => BadRequest("Invalid or missing request body")
      case Some(req) =>
        val count = math.max(req.itemNumber - 4, 0)

        logger.info(s"Stub getReferenceInformationCount: applicationId=${req.applicationId}, itemNumber=${req.itemNumber}, count=$count")
        Ok(Json.toJson(ReferenceInfoCountResponse(count)))
    }
  }

  private def applicationDetails(applicationId: Long): ApplicationDetails =
    ApplicationDetails(
      applicationId              = applicationId,
      applicationNumber          = Some("GB0000000000000108"),
      refundingCountryCode       = Some("FI"),
      applicationVersion         = Some(LocalDateTime.of(2026, 1, 1, 0, 0, 0, 0)),
      periodStartDate            = Some(LocalDateTime.of(2026, 1, 1, 0, 0, 0, 0)),
      periodEndDate              = Some(LocalDateTime.of(2026, 3, 31, 23, 59, 59, 999000000)),
      applicantVatRegNumber      = Some("GB123456789"),
      applicantEmailAddress      = Some("applicant@example.com"),
      applicantTelephoneNumber   = Some("01952233248"),
      representativeId           = Some("REP123456"),
      representativeIdType       = Some("VAT"),
      representativeCountry      = Some("GB"),
      representativeEmailAddress = Some("representative@example.com"),
      representativeTelephoneNum = Some("01952233249"),
      applicationLanguage        = Some("en"),
      bankAccountOwnerName       = Some("Example Applicant"),
      bankAccountOwnerType       = Some("applicant"),
      ibanCode                   = Some("GB29NWBK60161331926819"),
      bicCode                    = Some("NWBKGB2L"),
      bankAccountCurrencyCode    = Some("EUR"),
      businessActivityCode1      = Some("2345"),
      businessActivityCode2      = Some("6789"),
      businessActivityCode3      = Some("1234"),
      messageId                  = Some("MSG123456"),
      correlationId              = Some(submissionCorrelationId),
      cipherText                 = Some("stub-cipher-text"),
      encryptionStatus           = Some("N"),
      updateSeqNumber            = 30,
      applicationStatus          = Some("D"),
      submissionStatus           = Some("S")
    )

  def getApplicationDetails(applicationId: Long): Action[AnyContent] = Action { implicit request =>
    logger.info(s"Stub: returning application for submission: $applicationId")

    if (applicationId % 1000 == 400) BadRequest("Simulated invalid application request")
    else if (applicationId % 1000 == 500) InternalServerError("Simulated database connectivity failure")
    else if (applicationId == 112) Ok(Json.toJson(ApplicationDetailsResponse(List(submittedApplicationDetails(applicationId)))))
    else if (applicationId == 102)
      Ok(
        Json.toJson(
          ApplicationDetailsResponse(List(submittedApplicationDetails(applicationId).copy(bankAccountOwnerType = Some("representative"))))
        )
      )
    else Ok(Json.toJson(ApplicationDetailsResponse(List(applicationDetails(applicationId)))))
  }

  private def submittedApplicationDetails(applicationId: Long): ApplicationDetails =
    applicationDetails(applicationId).copy(
      applicationNumber        = Some("XI0000000001437940"),
      refundingCountryCode     = Some("EE"),
      applicantTelephoneNumber = None,
      businessActivityCode2    = None,
      businessActivityCode3    = None,
      bankAccountOwnerType     = Some("applicant"),
      bankAccountOwnerName     = Some("Joe bloggs"),
      ibanCode                 = Some("******************6819"),
      bicCode                  = Some("*******L25B"),
      bankAccountCurrencyCode  = Some("GBP")
    )

  private val getAttachmentDetailsResponse: GetAttachmentDetailsResponse = GetAttachmentDetailsResponse(
    attachmentNumber     = 11,
    fileName             = Some("test.pdf"),
    fileType             = Some("pdf"),
    fileDescription      = Some("pdf file attached"),
    fileSize             = Some(42),
    updateSequenceNumber = 10
  )

  def getAttachmentDetails(applicationId: Long, attachmentNumber: Int): Action[AnyContent] = Action { implicit request =>
    logger.info("Stub: returning attachment details")

    // Simulate backend/database connectivity failure when applicationId ends with 500
    if (applicationId % 1000 == 500) InternalServerError("Simulated database connectivity failure")
    else if (attachmentNumber == 500)
      InternalServerError(s"No attachment found for the requested applicationId: $applicationId, attachmentNumber: $attachmentNumber")
    else Ok(Json.toJson(getAttachmentDetailsResponse.copy(attachmentNumber = attachmentNumber)))
  }

  private val attachment: Attachment = Attachment(
    attachmentNumber = 1,
    fileName         = Some("invoice.pdf"),
    fileType         = Some("pdf"),
    fileDescription  = Some("Invoice description"),
    fileSize         = Some(1024)
  )

  def getAllAttachments: Action[AnyContent] = Action { implicit request =>
    logger.info("Stub: returning all attachments")

    request.body.asJson.flatMap(_.validate[GetAllAttachmentsRequest].asOpt).fold(BadRequest("Invalid or missing request body")) { request =>
      request.applicationId match {
        case 0 => BadRequest(s"No attachments found for the requested applicationId: ${request.applicationId}")
        // Simulate backend/database connectivity failure when applicationId ends with 500
        case applicationId if applicationId % 1000 == 500 => InternalServerError("Simulated database connectivity failure")
        case _ =>
          val allAttachments: List[Attachment] =
            request.applicationId match {
              case 666 => List.empty
              case 111 => List(attachment.copy(fileDescription = None))
              case 402 =>
                (1 to 12).toList.map { number =>
                  attachment.copy(
                    attachmentNumber = number,
                    fileName         = Some(s"invoice-$number.pdf"),
                    fileDescription  = Some(s"Invoice $number")
                  )
                }
              case _ =>
                List(
                  attachment,
                  attachment.copy(
                    attachmentNumber = 2,
                    fileName         = Some("fuel-receipt.jpg"),
                    fileType         = Some("jpg"),
                    fileDescription  = Some("Fuel receipt"),
                    fileSize         = Some(2048)
                  ),
                  attachment.copy(
                    attachmentNumber = 3,
                    fileName         = Some("train-ticket.png"),
                    fileType         = Some("png"),
                    fileDescription  = None,
                    fileSize         = Some(512)
                  )
                )
            }

          val startAt = request.startAt.getOrElse(0)
          val maxNumber = request.maxNumber.getOrElse(10)

          Ok(
            Json.toJson(
              GetAllAttachmentsResponse(
                attachments      = allAttachments.slice(startAt, startAt + maxNumber),
                totalAttachments = allAttachments.size
              )
            )
          )
      }
    }
  }

  private val stubPdfBase64: String =
    "JVBERi0xLjQKMSAwIG9iago8PCAvVHlwZSAvQ2F0YWxvZyAvUGFnZXMgMiAwIFIgPj4KZW5kb2JqCjIgMCBvYmoKPDwgL1R5cGUgL1BhZ2VzIC9LaWRzIFszIDAgUl0gL0NvdW50IDEgPj4KZW5kb2JqCjMgMCBvYmoKPDwgL1R5cGUgL1BhZ2UgL1BhcmVudCAyIDAgUiAvTWVkaWFCb3ggWzAgMCAzMDAgMTQ0XSAvQ29udGVudHMgNCAwIFIgL1Jlc291cmNlcyA8PCAvRm9udCA8PCAvRjEgNSAwIFIgPj4gPj4gPj4KZW5kb2JqCjQgMCBvYmoKPDwgL0xlbmd0aCA1MiA+PgpzdHJlYW0KQlQgL0YxIDE4IFRmIDQwIDcwIFRkIChFVSBWQVQgc3R1YiBhdHRhY2htZW50KSBUaiBFVAplbmRzdHJlYW0KZW5kb2JqCjUgMCBvYmoKPDwgL1R5cGUgL0ZvbnQgL1N1YnR5cGUgL1R5cGUxIC9CYXNlRm9udCAvSGVsdmV0aWNhID4+CmVuZG9iagp4cmVmCjAgNgowMDAwMDAwMDAwIDY1NTM1IGYgCjAwMDAwMDAwMDkgMDAwMDAgbiAKMDAwMDAwMDA1OCAwMDAwMCBuIAowMDAwMDAwMTE1IDAwMDAwIG4gCjAwMDAwMDAyNDEgMDAwMDAgbiAKMDAwMDAwMDM0MyAwMDAwMCBuIAp0cmFpbGVyCjw8IC9TaXplIDYgL1Jvb3QgMSAwIFIgPj4Kc3RhcnR4cmVmCjQxMwolJUVPRgo="

  private val getFullAttachmentDetailsResponse: GetFullAttachmentDetailsResponse = GetFullAttachmentDetailsResponse(
    attachmentNumber     = 11,
    fileName             = Some("test.pdf"),
    fileType             = Some("pdf"),
    fileDescription      = Some("pdf file attached"),
    fileSize             = Some(596),
    fileContent          = Some(stubPdfBase64),
    updateSequenceNumber = 10
  )

  def getFullAttachmentDetails(applicationId: Long, attachmentNumber: Int): Action[AnyContent] = Action { implicit request =>
    logger.info(s"Stub: returning full attachment details for applicationId: $applicationId, attachmentNumber: $attachmentNumber")

    if (applicationId % 1000 == 500) InternalServerError("Simulated database connectivity failure")
    else if (attachmentNumber == 500)
      InternalServerError(s"No attachment found for the requested applicationId: $applicationId, attachmentNumber: $attachmentNumber")
    else Ok(Json.toJson(getFullAttachmentDetailsResponse.copy(attachmentNumber = attachmentNumber)))
  }

  def deleteAttachment: Action[AnyContent] = Action { implicit request =>
    logger.info("Stub: deleteAttachment called")

    request.body.asJson.flatMap(_.asOpt[DeleteAttachmentRequest]) match {
      case None                                     => BadRequest("Invalid or missing request body")
      case Some(req) if req.attachmentNumber == 500 => InternalServerError("Simulated database connectivity failure")
      case Some(req)                                =>
        // mimic the proxy: deleteAttachment bumps seq by 1
        val newSeq: Int = req.updateSequenceNumber + 1
        logger.info(s"Stub deleteAttachment: applicationId=${req.applicationId}, attachmentNumber=${req.attachmentNumber}, newSeq=$newSeq")
        Ok(Json.toJson(DeleteAttachmentResponse(newSeq)))
    }
  }

  private val maxAddAttachmentBodySize: Long = 20 * 1024 * 1024

  def addAttachment: Action[JsValue] =
    Action(parse.json(maxAddAttachmentBodySize)) { implicit request =>
      logger.info("Stub: addAttachment called")

      request.body.asOpt[AddAttachmentRequest] match {
        case None =>
          BadRequest("Invalid or missing request body")

        case Some(req) if req.applicationId % 1000 == 500 =>
          InternalServerError("Simulated database connectivity failure")

        case Some(req) if req.applicationId <= 0 =>
          BadRequest(s"Invalid applicationId: ${req.applicationId}")

        case Some(req) =>
          val newSeq = req.updateSequenceNumber + 1
          val attachmentNumber = 1

          logger.info(
            s"Stub addAttachment: applicationId=${req.applicationId}, " +
              s"attachmentNumber=$attachmentNumber, newSeq=$newSeq"
          )

          Ok(
            Json.toJson(
              AddAttachmentResponse(
                attachmentNumber     = attachmentNumber,
                updateSequenceNumber = newSeq
              )
            )
          )
      }
    }

  private def submissionPeriodAndVrn(applicationId: Long): (Option[LocalDateTime], Option[LocalDateTime], Option[String]) =
    applicationId match {
      case 2021 => (Some(LocalDateTime.of(2021, 1, 1, 0, 0)), Some(LocalDateTime.of(2021, 3, 30, 23, 59, 59)), Some("GB100000101"))
      case 2022 => (Some(LocalDateTime.of(2021, 1, 1, 0, 0)), Some(LocalDateTime.of(2021, 3, 30, 23, 59, 59)), Some("GB100000102"))
      case 2020 => (Some(LocalDateTime.of(2020, 1, 1, 0, 0)), Some(LocalDateTime.of(2020, 12, 31, 23, 59, 59)), Some("GB123456789"))
      case _    => (Some(LocalDateTime.of(2011, 6, 1, 0, 0, 0, 0)), Some(LocalDateTime.of(2011, 10, 31, 23, 59, 59, 999000000)), Some("GB123456789"))
    }

  private def submissionApplicationDetails(applicationId: Long): SubmissionApplicationDetails = {
    val (periodStartDate, periodEndDate, defaultApplicantVatRegNumber) = submissionPeriodAndVrn(applicationId)
    val scenarioDetails = applicationId match {
      case 810 => (Some("999900001"), Some("LV"), Some("MSG123456"))
      case 811 => (Some("999900107"), Some("ZZ"), Some("MSG123456"))
      case 812 => (Some("999900108"), Some("LV"), None)
      case _   => (defaultApplicantVatRegNumber, Some("LV"), Some("MSG123456"))
    }
    val hasRepresentative = !Set(810L, 811L, 812L).contains(applicationId)

    SubmissionApplicationDetails(
      applicationId              = applicationId,
      applicationNumber          = Some(if (applicationId >= 810 && applicationId <= 812) s"GB1234$applicationId" else "GB123456789012345"),
      refundingCountryCode       = scenarioDetails._2,
      applicationVersion         = Some(LocalDateTime.of(2009, 2, 1, 0, 0, 0, 0)),
      periodStartDate            = periodStartDate,
      periodEndDate              = periodEndDate,
      applicantVatRegNumber      = scenarioDetails._1,
      applicantEmailAddress      = Some("applicant@example.com"),
      applicantTelephoneNumber   = Some("01952233248"),
      representativeId           = Option.when(hasRepresentative)("REP123456"),
      representativeIdType       = Option.when(hasRepresentative)("VAT"),
      representativeCountry      = Option.when(hasRepresentative)("GB"),
      representativeEmailAddress = Option.when(hasRepresentative)("representative@example.com"),
      representativeTelephoneNum = Option.when(hasRepresentative)("01952233249"),
      applicationLanguage        = Some("en"),
      bankAccountOwnerName       = Some("Example Applicant"),
      bankAccountOwnerType       = Some(if (hasRepresentative) "representative" else "applicant"),
      ibanCode                   = Some("GB29NWBK60161331926819"),
      bicCode                    = Some("NWBKGB2L"),
      bankAccountCurrencyCode    = Some("EUR"),
      businessActivityCode1      = Some("2345"),
      businessActivityCode2      = Some("6789"),
      businessActivityCode3      = Some("1234"),
      messageId                  = scenarioDetails._3,
      correlationId              = Some(submissionCorrelationId),
      cipherText                 = Some("stub-cipher-text"),
      encryptionStatus           = Some("M"),
      updateSeqNumber            = Some(30),
      applicationStatus          = Some("D"),
      submissionStatus           = Some("S")
    )
  }

  private val submissionImportationDetails: SubmissionImportationDetails = SubmissionImportationDetails(
    itemNumber                  = Some(1),
    goodsDescriptionCategory    = Some("1"),
    goodsDescriptionText        = Some("Fuel for company vehicles"),
    goodsDescriptionSubCategory = Some("1.1"),
    sadReferenceNumber          = Some("SAD123456789"),
    hasSadReferenceNumber       = Some("true"),
    referenceInformation        = Some("Import reference"),
    issuingDate                 = Some(LocalDateTime.of(2011, 7, 15, 0, 0)),
    supplierName                = Some("Import Supplier Ltd"),
    supplierAddressLine1        = Some("1 Import Street"),
    supplierAddressLine2        = Some("Riga"),
    supplierAddressLine3        = None,
    supplierCountryCode         = Some("LV"),
    currencyCode                = Some("EUR"),
    taxableAmount               = Some(BigDecimal("1000.00")),
    vatAmount                   = Some(BigDecimal("210.00")),
    deductibleVatAmount         = Some(BigDecimal("210.00"))
  )

  private val submissionPurchaseDetails: SubmissionPurchaseDetails = SubmissionPurchaseDetails(
    itemNumber                  = Some(2),
    goodsDescriptionCategory    = Some("2"),
    goodsDescriptionText        = Some("Hotel accommodation"),
    goodsDescriptionSubCategory = Some("2.1"),
    simplifiedInvoiceIndicator  = Some("false"),
    supplierName                = Some("Purchase Supplier Ltd"),
    supplierAddressLine1        = Some("2 Purchase Street"),
    supplierAddressLine2        = Some("Riga"),
    supplierAddressLine3        = None,
    supplierVatNumber           = Some("LV1234567890"),
    supplierTaxIdentifier       = None,
    invoiceDate                 = Some(LocalDateTime.of(2011, 8, 20, 0, 0)),
    invoiceNumber               = Some("INV-0001"),
    currencyCode                = Some("EUR"),
    taxableAmount               = Some(BigDecimal("500.00")),
    vatAmount                   = Some(BigDecimal("105.00")),
    deductibleVatAmount         = Some(BigDecimal("105.00"))
  )

  private val submissionAttachmentDetails: SubmissionAttachmentDetails = SubmissionAttachmentDetails(
    attachmentNumber = Some(1),
    fileName         = Some("test.pdf"),
    fileType         = Some("pdf"),
    fileDescription  = Some("pdf file attached"),
    fileSize         = Some(596),
    fileContent      = Some(stubPdfBase64)
  )

  // F7.4 Final Validation test data - IDs 810 and 7401 to 7411 (see EuVatDataCacheController for VRN fixtures)
  private val finalValidationScenarios: Map[Long, (String, LocalDateTime, LocalDateTime, Option[String], Boolean)] = Map(
    810L  -> ("999900001", LocalDateTime.of(2021, 1, 1, 0, 0), LocalDateTime.of(2021, 3, 30, 0, 0), None, true), // all checks pass
    7401L -> ("100000101", LocalDateTime.of(2021, 1, 1, 0, 0), LocalDateTime.of(2021, 3, 30, 0, 0), None, true), // all checks pass
    7402L -> ("100000101", LocalDateTime.of(2020, 12, 31, 0, 0), LocalDateTime.of(2021, 3, 30, 0, 0), None, true), // (a) Single Market date
    7403L -> ("123456789", LocalDateTime.of(2021, 1, 1, 0, 0), LocalDateTime.of(2021, 3, 30, 0, 0), None, true), // (a) not Single Market
    7404L -> ("123456789", LocalDateTime.of(2020, 1, 1, 0, 0), LocalDateTime.of(2020, 12, 31, 0, 0), None, true), // (a) Exempt GB path
    7405L -> ("100000101", LocalDateTime.of(2021, 1, 1, 0, 0), LocalDateTime.of(2021, 3, 30, 0, 0), None, false), // (b) no purchases or imports
    7406L -> ("100000101", LocalDateTime.of(2021, 1, 1, 0, 0), LocalDateTime.of(2021, 3, 30, 0, 0), Some("S"), true), // (c) already submitted
    7408L -> ("100000102", LocalDateTime.of(2021, 1, 1, 0, 0), LocalDateTime.of(2021, 3, 30, 0, 0), None, true), // (e) help desk trader
    7409L -> ("100000103", LocalDateTime.of(2021, 1, 1, 0, 0), LocalDateTime.of(2021, 3, 30, 0, 0), None, true) // (f) missing trader
  )

  private def finalValidationResponse(applicationId: Long): Option[GetApplicationForSubmissionResponse] =
    finalValidationScenarios.get(applicationId).map { case (vrn, start, end, submissionStatus, hasItems) =>
      GetApplicationForSubmissionResponse(
        applicationDetails = List(
          submissionApplicationDetails(applicationId).copy(
            periodStartDate            = Some(start),
            periodEndDate              = Some(end),
            applicantVatRegNumber      = Some(vrn),
            representativeId           = None,
            representativeIdType       = None,
            representativeCountry      = None,
            representativeEmailAddress = None,
            representativeTelephoneNum = None,
            encryptionStatus           = Some("M"),
            submissionStatus           = submissionStatus
          )
        ),
        importationDetails = if (hasItems) List(submissionImportationDetails) else List.empty,
        purchaseDetails    = if (hasItems) List(submissionPurchaseDetails) else List.empty,
        attachmentDetails  = List(submissionAttachmentDetails)
      )
    }

  private def getApplicationForSubmissionResponse(applicationId: Long): GetApplicationForSubmissionResponse =
    applicationId match {
      case 666 =>
        GetApplicationForSubmissionResponse(List(submissionApplicationDetails(applicationId)), List.empty, List.empty, List.empty)
      case _ =>
        GetApplicationForSubmissionResponse(
          applicationDetails = List(submissionApplicationDetails(applicationId)),
          importationDetails = List(submissionImportationDetails),
          purchaseDetails = List(
            submissionPurchaseDetails,
            submissionPurchaseDetails.copy(
              itemNumber                 = Some(3),
              goodsDescriptionText       = Some("Restaurant meals"),
              simplifiedInvoiceIndicator = Some("true"),
              invoiceNumber              = Some("INV-0002"),
              taxableAmount              = Some(BigDecimal("100.00")),
              vatAmount                  = Some(BigDecimal("21.00")),
              deductibleVatAmount        = Some(BigDecimal("21.00"))
            )
          ),
          attachmentDetails = List(submissionAttachmentDetails)
        )
    }

  def getApplicationForSubmission(applicationId: Long): Action[AnyContent] = Action { implicit request =>
    logger.info(s"Stub: returning application for submission for applicationId: $applicationId")

    if (applicationId % 1000 == 400) BadRequest("Simulated invalid application request")
    else if (applicationId % 1000 == 500) InternalServerError("Simulated database connectivity failure")
    else Ok(Json.toJson(finalValidationResponse(applicationId).getOrElse(getApplicationForSubmissionResponse(applicationId))))
  }

  def getApplicationCounts(applicationId: Long): Action[AnyContent] = Action { _ =>
    logger.info(s"Stub: returning application counts for applicationId: $applicationId")

    if (applicationId <= 0) BadRequest(s"Invalid applicationId: $applicationId")
    else if (applicationId % 1000 == 500) InternalServerError("Simulated database connectivity failure")
    else {
      val (purchaseCount, importCount, attachmentCount) =
        applicationId match {
          case 111 => (1, 1, 1)
          case 402 => (4, 2, 12)
          case 666 => (1, 1, 0)
          case 777 => (0, 0, 0)
          case 999 => (0, 1, 3)
          case _   => (1, 1, 3)
        }

      Ok(Json.toJson(ApplicationCountsResponse(purchaseCount, importCount, attachmentCount)))
    }
  }

  def getSubmissionDateTime(applicationId: Long): Action[AnyContent] = Action { implicit request =>
    logger.info(s"Stub: returning submission datetime for application: $applicationId")
    Ok(Json.obj("submissionDate" -> LocalDateTime.of(2026, 4, 22, 0, 0)))
  }

  private def applicationHeader(applicationId: Long, submissionStatus: Option[String]): ApplicationHeader =
    ApplicationHeader(
      applicationId        = applicationId,
      applicationNumber    = Some("1"),
      refundingCountryCode = Some("LV"),
      periodStartDate      = Some(LocalDateTime.of(2020, 1, 1, 0, 0)),
      periodEndDate        = Some(LocalDateTime.of(2020, 12, 31, 23, 59, 59)),
      applicationStatus    = Some("D"),
      submissionStatus     = submissionStatus,
      applicationVersion   = Some(LocalDateTime.of(2026, 12, 1, 10, 0)),
      updateSeqNumber      = Some(1)
    )

  def getApplicationHeader(applicationId: Long): Action[AnyContent] = Action { _ =>
    logger.info(s"Stub: returning application header for applicationId: $applicationId")

    if (applicationId <= 0) BadRequest(s"Invalid applicationId: $applicationId")
    else if (applicationId % 1000 == 500) InternalServerError("Simulated database connectivity failure")
    else {
      val headers =
        applicationId match {
          case 222 => List(applicationHeader(applicationId, Some("S"))) // already submitted - ERR5 browser back
          case 333 => List.empty // no header found
          case _   => List(applicationHeader(applicationId, None)) // draft - not yet submitted
        }

      Ok(Json.toJson(GetApplicationHeaderResponse(headers)))
    }
  }

  def updateSubmissionSuccess(): Action[AnyContent] = Action { implicit request =>
    logger.info("Stub: updateSubmissionSuccess called")

    request.body.asJson.flatMap(_.asOpt[UpdateSubmissionSuccessRequest]) match {
      case None                                                    => BadRequest("Invalid or missing request body")
      case Some(req) if req.applicationId.toString.endsWith("402") => InternalServerError("Simulated database connectivity failure")
      case Some(req) =>
        val newSequenceNumber: Int = req.updateSequenceNumber + 1
        logger.info(s"Stub updateSubmissionSuccess: applicationId=${req.applicationId}, newSequenceNumber=$newSequenceNumber")
        Ok(Json.toJson(UpdateSubmissionSuccessResponse(newSequenceNumber)))
    }
  }
  private def applicationHeader(applicationId: Long, submissionStatus: Option[String]): ApplicationHeader =
    ApplicationHeader(
      applicationId        = applicationId,
      applicationNumber    = Some("1"),
      refundingCountryCode = Some("LV"),
      periodStartDate      = Some(LocalDateTime.of(2020, 1, 1, 0, 0)),
      periodEndDate        = Some(LocalDateTime.of(2020, 12, 31, 23, 59, 59)),
      applicationStatus    = Some("D"),
      submissionStatus     = submissionStatus,
      applicationVersion   = Some(LocalDateTime.of(2026, 12, 1, 10, 0)),
      updateSeqNumber      = Some(1)
    )

  def getApplicationHeader(applicationId: Long): Action[AnyContent] = Action { _ =>
    logger.info(s"Stub: returning application header for applicationId: $applicationId")

    if (applicationId <= 0) BadRequest(s"Invalid applicationId: $applicationId")
    else if (applicationId % 1000 == 500) InternalServerError("Simulated database connectivity failure")
    else {
      val headers =
        applicationId match {
          case 222 => List(applicationHeader(applicationId, Some("S"))) // already submitted - ERR5 browser back
          case 333 => List.empty // no header found
          case _   => List(applicationHeader(applicationId, None)) // draft - not yet submitted
        }

      Ok(Json.toJson(GetApplicationHeaderResponse(headers)))
    }
  }
