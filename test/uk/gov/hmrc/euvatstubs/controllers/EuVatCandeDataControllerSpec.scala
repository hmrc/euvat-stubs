/*
 * Copyright 2026 HM Revenue & Customs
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

import org.apache.pekko.actor.ActorSystem
import org.apache.pekko.stream.Materializer
import org.scalatest.BeforeAndAfterAll
import org.scalatest.matchers.should.Matchers.shouldBe
import org.scalatestplus.play.*
import play.api.libs.json.*
import play.api.mvc.Request
import play.api.test.*
import play.api.test.Helpers.*
import uk.gov.hmrc.euvatstubs.models.requests.{AddAttachmentRequest, UpdateSubmissionSuccessRequest}
import uk.gov.hmrc.euvatstubs.models.responses.*

import java.time.LocalDateTime
import scala.concurrent.ExecutionContext.Implicits.global

class EuVatCandeDataControllerSpec extends PlaySpec with BeforeAndAfterAll {

  implicit val system: ActorSystem =
    ActorSystem("EuVatCandeDataControllerSpec")

  implicit val mat: Materializer =
    Materializer(system)

  implicit val ec: scala.concurrent.ExecutionContext = global

  val controller: EuVatCandeDataController = new EuVatCandeDataController(stubControllerComponents())

  override protected def afterAll(): Unit = {
    try {
      system.terminate()
    } finally {
      super.afterAll()
    }
  }

  "EuVatCandeDataController.addApplication" should {
    val fakeRequest = FakeRequest("POST", s"/create-application")

    "save the refund application for vrn ending with 111" in {
      val result = controller.addApplication("111")(fakeRequest)

      status(result) mustBe OK

      val json: JsValue = contentAsJson(result)
      (json \ "applicationId").as[Int] mustBe 111
      (json \ "applicationNumber").as[String] mustBe "GB123111"
      (json \ "updateSeqNumber").as[Int] mustBe 1
    }

    "save the refund application for vrn ending with 999" in {
      val result = controller.addApplication("999")(fakeRequest)

      status(result) mustBe OK

      val json: JsValue = contentAsJson(result)
      (json \ "applicationId").as[Int] mustBe 999
      (json \ "applicationNumber").as[String] mustBe "GB123999"
      (json \ "updateSeqNumber").as[Int] mustBe 2
    }

    "save the refund application for vrn ending with 666" in {
      val result = controller.addApplication("666")(fakeRequest)

      status(result) mustBe OK

      val json: JsValue = contentAsJson(result)
      (json \ "applicationId").as[Int] mustBe 666
      (json \ "applicationNumber").as[String] mustBe "GB123666"
      (json \ "updateSeqNumber").as[Int] mustBe 3
    }

    "save the refund application for any other vrn" in {
      val result = controller.addApplication("333")(fakeRequest)

      status(result) mustBe OK

      val json: JsValue = contentAsJson(result)
      (json \ "applicationId").as[Int] mustBe 660
      (json \ "applicationNumber").as[String] mustBe "GB123100"
      (json \ "updateSeqNumber").as[Int] mustBe 6
    }

    "create distinct submission-test applications for the documented VRNs" in {
      Seq(
        "999900001" -> (810, "GB1234810"),
        "999900107" -> (811, "GB1234811"),
        "999900108" -> (812, "GB1234812")
      ).foreach { case (vrn, (applicationId, applicationNumber)) =>
        val result = controller.addApplication(vrn)(fakeRequest)
        val response = contentAsJson(result).as[ApplicationResponse]
        response.applicationId mustBe applicationId
        response.applicationNumber mustBe applicationNumber
        response.updateSeqNumber mustBe 30
      }
    }
  }

  "EuVatCandeDataController.getApplicationDetails" should {
    "return the requested application inside applicationDetails" in {
      val fakeRequest = FakeRequest("GET", "/getApplicationDetails/133")

      val result = controller.getApplicationDetails(133)(fakeRequest)

      status(result) mustBe OK
      val json = contentAsJson(result)
      val applicationDetails = (json \ "applicationDetails").as[JsArray]
      applicationDetails.value must have size 1
      (applicationDetails(0) \ "applicationId").as[Long] mustBe 133L
      (applicationDetails(0) \ "applicationNumber").as[String] mustBe "GB0000000000000108"
      (applicationDetails(0) \ "refundingCountryCode").as[String] mustBe "FI"
      (applicationDetails(0) \ "periodStartDate").as[String] mustBe "2026-01-01T00:00:00"
      (applicationDetails(0) \ "periodEndDate").as[String] mustBe "2026-03-31T23:59:59.999"
      (applicationDetails(0) \ "ibanCode").as[String] mustBe "GB29NWBK60161331926819"
      (applicationDetails(0) \ "bicCode").as[String] mustBe "NWBKGB2L"
      (applicationDetails(0) \ "updateSeqNumber").as[Int] mustBe 30
      (applicationDetails(0) \ "applicationStatus").as[String] mustBe "D"
      (applicationDetails(0) \ "submissionStatus").as[String] mustBe "S"
    }

    "return 400 when the application ID ends with 400" in {
      val fakeRequest = FakeRequest("GET", "/getApplicationDetails/1400")

      val result = controller.getApplicationDetails(1400)(fakeRequest)

      status(result) mustBe BAD_REQUEST
    }

    "return 500 when the application ID ends with 500" in {
      val fakeRequest = FakeRequest("GET", "/getApplicationDetails/1500")

      val result = controller.getApplicationDetails(1500)(fakeRequest)

      status(result) mustBe INTERNAL_SERVER_ERROR
    }

    "must return submitted-style application details with masked bank details for applicationId 112" in {
      val result = controller.getApplicationDetails(112)(FakeRequest())

      status(result) mustBe OK

      val details = contentAsJson(result).as[ApplicationDetailsResponse].applicationDetails.head
      details.applicationId mustBe 112
      details.ibanCode mustBe Some("******************6819")
      details.bicCode mustBe Some("*******L25B")
      details.bankAccountOwnerType mustBe Some("applicant")
      details.applicantTelephoneNumber mustBe None
      details.businessActivityCode2 mustBe None
      details.businessActivityCode3 mustBe None
    }

    "must return a representative account holder for applicationId 102" in {
      val result = controller.getApplicationDetails(102)(FakeRequest())

      status(result) mustBe OK

      val details = contentAsJson(result).as[ApplicationDetailsResponse].applicationDetails.head
      details.applicationId mustBe 102
      details.bankAccountOwnerType mustBe Some("representative")
      details.ibanCode mustBe Some("******************6819")
    }

    "must still return the default application details for other applicationIds" in {
      val result = controller.getApplicationDetails(123L)(FakeRequest())

      status(result) mustBe OK

      val details = contentAsJson(result).as[ApplicationDetailsResponse].applicationDetails.head
      details.applicationId mustBe 123L
      details.ibanCode mustBe Some("GB29NWBK60161331926819")
      details.bankAccountOwnerType mustBe Some("applicant")
    }
  }

  "EuVatCandeDataController.getLatestApplications" should {
    def requestWith(json: JsObject) =
      FakeRequest("POST", "/get-latest-applications")
        .withJsonBody(json)
        .withHeaders("Content-Type" -> "application/json")

    val fullJson = Json.obj(
      "applicantVatRegNumber" -> "500080811",
      "refundingCountry"      -> "SE",
      "startDate"             -> "2025-02-01T00:00:00",
      "endDate"               -> "2025-05-31T00:00:00",
      "representativeId"      -> None,
      "maxNumber"             -> 100,
      "orderBy"               -> None,
      "sortOrder"             -> None,
      "startAt"               -> None
    )

    "return 400 for missing JSON body" in {
      val fakeRequest = FakeRequest("POST", "/getLatestApplications")

      val result = controller.getLatestApplications()(fakeRequest)

      status(result) mustBe BAD_REQUEST
      contentAsString(result) shouldBe "Invalid or missing request body"
    }

    "return 400 for simulated 4xx" in {
      val fullJson = Json.obj(
        "applicantVatRegNumber" -> "444444444",
        "refundingCountry"      -> "SE",
        "startDate"             -> "2025-02-01T00:00:00",
        "endDate"               -> "2025-05-31T00:00:00",
        "representativeId"      -> None,
        "maxNumber"             -> 100,
        "orderBy"               -> None,
        "sortOrder"             -> None,
        "startAt"               -> None
      )
      val result = controller.getLatestApplications(requestWith(fullJson))

      status(result)          shouldBe BAD_REQUEST
      contentAsString(result) shouldBe "simulated 4xx"
    }

    "return 500 for simulated 5xx" in {
      val fullJson = Json.obj(
        "applicantVatRegNumber" -> "111111115",
        "refundingCountry"      -> "SE",
        "startDate"             -> "2025-02-01T00:00:00",
        "endDate"               -> "2025-05-31T00:00:00",
        "representativeId"      -> None,
        "maxNumber"             -> 100,
        "orderBy"               -> None,
        "sortOrder"             -> None,
        "startAt"               -> None
      )
      val result = controller.getLatestApplications(requestWith(fullJson))

      status(result)          shouldBe INTERNAL_SERVER_ERROR
      contentAsString(result) shouldBe "simulated 5xx"
    }

    "return Ok for request input" in {
      val result = controller.getLatestApplications(requestWith(fullJson))

      status(result) shouldBe OK
    }

    "return Ok for no duplicate input" in {
      val fullJson = Json.obj(
        "applicantVatRegNumber" -> "222222222",
        "refundingCountry"      -> "SE",
        "startDate"             -> "2025-02-01T00:00:00",
        "endDate"               -> "2025-05-31T00:00:00",
        "representativeId"      -> None,
        "maxNumber"             -> 100,
        "orderBy"               -> None,
        "sortOrder"             -> None,
        "startAt"               -> None
      )
      val result = controller.getLatestApplications(requestWith(fullJson))

      status(result) shouldBe OK
    }

  }

  "EuVatCandeDataController.getImportDetails" should {
    "return import details for valid request" in {
      val fakeRequest = FakeRequest("GET", "/rds-cande-proxy/get-import-details/404/4")

      val result = controller.getImportDetails(404, 4)(fakeRequest)

      status(result) mustBe OK
      val json = contentAsJson(result)
      (json \ "applicationId").as[Int] mustBe 404
      (json \ "itemNumber").as[Int] mustBe 4
      (json \ "supplierName").asOpt[String] mustBe Some("Test Supplier")
      (json \ "issuingDate").as[String] mustBe "2026-01-01T00:00:00"
      (json \ "periodStartDate").as[String] mustBe "2026-01-01T00:00:00"
      (json \ "supplierCountryCode").asOpt[String] mustBe Some("HM")
    }

    "simulate 5xx and return 500 for applicationId ending with 500" in {
      val fakeRequest = FakeRequest("GET", "/rds-cande-proxy/get-import-details/500/4")

      val result = controller.getImportDetails(500, 4)(fakeRequest)

      status(result) mustBe INTERNAL_SERVER_ERROR
    }
  }

  "EuVatCandeDataController.getSupplierTaxIdentifierCount" should {
    "return duplicateCount 1 for taxIdentifier ending TID-1" in {
      val fakeRequest = FakeRequest("POST", "/get-supplier-taxIdentifier-count")
        .withJsonBody(
          Json.obj(
            "applicationId" -> 1,
            "itemNumber"    -> 1,
            "taxIdentifier" -> "TID-1",
            "invoiceNumber" -> "INV-1"
          )
        )

      val result = controller.getSupplierTaxIdentifierCount()(fakeRequest)

      status(result) mustBe OK
      val json = contentAsJson(result)
      (json \ "duplicateCount").as[Int] mustBe 1
    }

    "return duplicateCount 2 for taxIdentifier ending TID-2" in {
      val fakeRequest = FakeRequest("POST", "/get-supplier-taxIdentifier-count")
        .withJsonBody(
          Json.obj(
            "applicationId" -> 1,
            "itemNumber"    -> 1,
            "taxIdentifier" -> "TID-2",
            "invoiceNumber" -> "INV-1"
          )
        )

      val result = controller.getSupplierTaxIdentifierCount()(fakeRequest)

      status(result) mustBe OK
      val json = contentAsJson(result)
      (json \ "duplicateCount").as[Int] mustBe 2
    }

    "return duplicateCount 0 for other taxIdentifier" in {
      val fakeRequest = FakeRequest("POST", "/get-supplier-taxIdentifier-count")
        .withJsonBody(
          Json.obj(
            "applicationId" -> 1,
            "itemNumber"    -> 1,
            "taxIdentifier" -> "NO_MATCH",
            "invoiceNumber" -> "INV-3"
          )
        )

      val result = controller.getSupplierTaxIdentifierCount()(fakeRequest)

      status(result) mustBe OK
      val json = contentAsJson(result)
      (json \ "duplicateCount").as[Int] mustBe 0
    }

    "return BadRequest when taxIdentifier is missing" in {
      val fakeRequest = FakeRequest("POST", "/get-supplier-taxIdentifier-count")
        .withJsonBody(
          Json.obj(
            "applicationId" -> 1,
            "itemNumber"    -> 1,
            "invoiceNumber" -> "INV-4"
          )
        )

      val result = controller.getSupplierTaxIdentifierCount()(fakeRequest)

      status(result) mustBe BAD_REQUEST
    }
  }

  "EuVatCandeDataController.addPurchase" should {

    val validRequest =
      FakeRequest("POST", "/add-purchase")
        .withJsonBody(
          Json.obj(
            "applicationId"            -> 123456,
            "goodsDescriptionCategory" -> "1",
            "updateSequenceNumber"     -> 1
          )
        )
        .withHeaders("Content-Type" -> "application/json")

    "return an item number and update sequence number for a valid request" in {
      val result = controller.addPurchase()(validRequest)

      status(result) mustBe OK
      val json = contentAsJson(result)
      (json \ "itemNumber").as[Int] mustBe 4
      (json \ "updateSequenceNumber").as[Int] mustBe 1
    }

    "return 400 when the request body is invalid" in {
      val fakeRequest = FakeRequest("POST", "/add-purchase")
        .withJsonBody(Json.obj("invalid" -> "body"))
        .withHeaders("Content-Type" -> "application/json")

      val result = controller.addPurchase()(fakeRequest)

      status(result) mustBe BAD_REQUEST
    }
  }

  "EuVatCandeDataController.addImport" should {

    val validImportRequest =
      FakeRequest("POST", "/add-import")
        .withJsonBody(
          Json.obj(
            "applicationId"            -> 123456,
            "goodsDescriptionCategory" -> "1",
            "updateSequenceNumber"     -> 5
          )
        )
        .withHeaders("Content-Type" -> "application/json")

    "return itemNumber and updateSequenceNumber for a valid request" in {
      val result = controller.addImport()(validImportRequest)

      status(result) mustBe OK
      val resp = contentAsJson(result).as[AddPurchaseResponse]
      resp.itemNumber mustBe 4
      resp.updateSequenceNumber mustBe 5
    }

    "return 400 when the request body is invalid" in {
      val fakeRequest = FakeRequest("POST", "/add-import")
        .withJsonBody(Json.obj("invalid" -> "body"))
        .withHeaders("Content-Type" -> "application/json")

      val result = controller.addImport()(fakeRequest)

      status(result) mustBe BAD_REQUEST
    }

    "simulate 5xx and return 500 when applicationId ends with 500" in {
      val fakeRequest = FakeRequest("POST", "/add-import")
        .withJsonBody(Json.obj("applicationId" -> 500, "itemNumber" -> 1, "goodsDescriptionCategory" -> "1", "updateSequenceNumber" -> 1))
        .withHeaders("Content-Type" -> "application/json")

      val result = controller.addImport()(fakeRequest)

      status(result) mustBe INTERNAL_SERVER_ERROR
    }
  }

  "EuVatCandeDataController.getReferenceInformationCount" should {
    def addImportRequest(applicationId: Long) =
      FakeRequest("POST", "/add-import")
        .withJsonBody(
          Json.obj(
            "applicationId"            -> applicationId,
            "goodsDescriptionCategory" -> "1",
            "updateSequenceNumber"     -> 1
          )
        )
        .withHeaders("Content-Type" -> "application/json")

    def countRequest(applicationId: Long, itemNumber: Int) =
      FakeRequest("POST", "/get-reference-information-count")
        .withJsonBody(Json.obj("applicationId" -> applicationId, "itemNumber" -> itemNumber))
        .withHeaders("Content-Type" -> "application/json")

    "return a positive count for a second import and reset for a new journey" in {
      val applicationId = 111L
      val createApplicationRequest = FakeRequest("POST", "/create-application")
      status(controller.addApplication("111")(createApplicationRequest)) mustBe OK

      val firstImport = contentAsJson(controller.addImport()(addImportRequest(applicationId))).as[AddPurchaseResponse]
      firstImport.itemNumber mustBe 4

      val secondImport = contentAsJson(controller.addImport()(addImportRequest(applicationId))).as[AddPurchaseResponse]
      secondImport.itemNumber mustBe 5

      val result = controller.getReferenceInformationCount()(countRequest(applicationId, secondImport.itemNumber))

      status(result) mustBe OK
      (contentAsJson(result) \ "count").as[Int] mustBe 1

      status(controller.addApplication("111")(createApplicationRequest)) mustBe OK
      val firstImportOfNewJourney = contentAsJson(controller.addImport()(addImportRequest(applicationId))).as[AddPurchaseResponse]
      firstImportOfNewJourney.itemNumber mustBe 4

      val firstImportCount = controller.getReferenceInformationCount()(countRequest(applicationId, firstImportOfNewJourney.itemNumber))
      status(firstImportCount) mustBe OK
      (contentAsJson(firstImportCount) \ "count").as[Int] mustBe 0
    }

    "return zero for the first import" in {
      val applicationId = 7654322L
      val firstImport = contentAsJson(controller.addImport()(addImportRequest(applicationId))).as[AddPurchaseResponse]
      val result = controller.getReferenceInformationCount()(countRequest(applicationId, firstImport.itemNumber))

      status(result) mustBe OK
      (contentAsJson(result) \ "count").as[Int] mustBe 0
    }
  }

  "EuVatCandeDataController.getPurchaseDetails" should {

    val validRequest =
      FakeRequest("POST", "/get-purchase-details")
        .withJsonBody(
          Json.obj(
            "applicationId" -> 123456,
            "itemNumber"    -> 4
          )
        )
        .withHeaders("Content-Type" -> "application/json")

    "return the purchase details for a valid request" in {
      val result = controller.getPurchaseDetails()(validRequest)

      status(result) mustBe OK
      val json = contentAsJson(result)
      (json \ "goodsDescriptionCategory").as[String] mustBe "7"
      (json \ "supplierName").as[String] mustBe "Test Supplier Name"
      (json \ "invoiceNumber").as[String] mustBe "1234567890"
      (json \ "updateSequenceNumber").as[Int] mustBe 1
    }

    "return 400 when the request body is invalid" in {
      val fakeRequest = FakeRequest("POST", "/get-purchase-details")
        .withJsonBody(Json.obj("invalid" -> "body"))
        .withHeaders("Content-Type" -> "application/json")

      val result = controller.getPurchaseDetails()(fakeRequest)

      status(result) mustBe BAD_REQUEST
    }
  }

  "EuVatCandeDataController.getSupplierVrnCount" should {
    def requestWith(vatNumber: String, invoiceNumber: String = "DUP") =
      FakeRequest("POST", "/get-supplier-vrn-count")
        .withJsonBody(
          Json.obj(
            "applicationId" -> 133,
            "itemNumber"    -> 4,
            "vatNumber"     -> vatNumber,
            "invoiceNumber" -> invoiceNumber
          )
        )
        .withHeaders("Content-Type" -> "application/json")

    "return a duplicate count of 1 for a vat number ending with 111" in {
      val result = controller.getSupplierVrnCount()(requestWith("500000111"))

      status(result) mustBe OK
      (contentAsJson(result) \ "duplicateCount").as[Int] mustBe 1
    }

    "return a duplicate count of 2 for a vat number ending with 222" in {
      val result = controller.getSupplierVrnCount()(requestWith("500000222"))

      status(result) mustBe OK
      (contentAsJson(result) \ "duplicateCount").as[Int] mustBe 2
    }

    "return a duplicate count of 0 for any other vat number" in {
      val result = controller.getSupplierVrnCount()(requestWith("500000881"))

      status(result) mustBe OK
      (contentAsJson(result) \ "duplicateCount").as[Int] mustBe 0
    }

    "return 500 for a vat number ending with 500" in {
      val result = controller.getSupplierVrnCount()(requestWith("500000500"))
      status(result) mustBe INTERNAL_SERVER_ERROR
    }

    "return 400 when the request body is invalid" in {
      val fakeRequest = FakeRequest("POST", "/get-supplier-vrn-count")
        .withJsonBody(Json.obj("invalid" -> "body"))
        .withHeaders("Content-Type" -> "application/json")

      val result = controller.getSupplierVrnCount()(fakeRequest)

      status(result) mustBe BAD_REQUEST
    }

    "return 0 when invoice is not DUP even if VRN suffix would duplicate" in {
      val result = controller.getSupplierVrnCount()(requestWith("500000111", "NOT_DUP"))

      status(result) mustBe OK
      (contentAsJson(result) \ "duplicateCount").as[Int] mustBe 0
    }
  }

  "EuVatCandeDataController.updatePurchaseDetails" should {
    "return updateSequenceNumber for valid UpdatePurchaseRequest" in {
      val fakeRequest = FakeRequest("PUT", "/rds-cande-proxy/update-purchase-details")
        .withJsonBody(
          Json.obj(
            "applicationId"            -> 123456,
            "goodsDescriptionCategory" -> "1",
            "updateSequenceNumber"     -> 7
          )
        )
        .withHeaders("Content-Type" -> "application/json")

      val result = controller.updatePurchaseDetails()(fakeRequest)

      status(result) mustBe OK
      val json = contentAsJson(result)
      json.as[JsObject].value("updateSequenceNumber").as[Int] mustBe 7
    }

    "accept full alternative request and return provided updateSequenceNumber" in {
      val fakeRequest = FakeRequest("PUT", "/rds-cande-proxy/update-purchase-details")
        .withJsonBody(
          Json.obj(
            "applicationId"               -> 777L,
            "itemNumber"                  -> 5,
            "goodsDescriptionCategory"    -> "2",
            "goodsDescriptionSubCategory" -> "sub",
            "goodsDescriptionText"        -> "desc",
            "simplifiedInvoiceIndicator"  -> "true",
            "supplierName"                -> "Acme Ltd",
            "supplierAddressLine1"        -> "1 Road",
            "supplierAddressLine2"        -> "Suite",
            "supplierAddressLine3"        -> "Area",
            "supplierVatNumber"           -> "500000111",
            "supplierTaxIdentifier"       -> "TAX111",
            "invoiceDate"                 -> "2025-03-10T12:34:56",
            "invoiceNumber"               -> "INV-99",
            "currencyCode"                -> "GBP",
            "taxableAmount"               -> 100.5,
            "vatAmount"                   -> 20.1,
            "deductibleVatAmount"         -> 20.1,
            "updateSequenceNumber"        -> 42
          )
        )
        .withHeaders("Content-Type" -> "application/json")

      val result = controller.updatePurchaseDetails()(fakeRequest)

      status(result) mustBe OK
      val json = contentAsJson(result)
      json.as[JsObject].value("updateSequenceNumber").as[Int] mustBe 42
    }

    "succeed when goodsDescriptionText is absent" in {
      val fakeRequest = FakeRequest("PUT", "/rds-cande-proxy/update-purchase-details")
        .withJsonBody(
          Json.obj(
            "applicationId"               -> 404,
            "itemNumber"                  -> 4,
            "goodsDescriptionCategory"    -> "10",
            "goodsDescriptionSubCategory" -> "10.4.1",
            "simplifiedInvoiceIndicator"  -> "false",
            "supplierName"                -> "Finnish International",
            "supplierAddressLine1"        -> "356 High Street",
            "invoiceNumber"               -> "a444",
            "currencyCode"                -> "EUR",
            "taxableAmount"               -> 1000,
            "vatAmount"                   -> 99,
            "deductibleVatAmount"         -> 40,
            "updateSequenceNumber"        -> 2
          )
        )
        .withHeaders("Content-Type" -> "application/json")

      val result = controller.updatePurchaseDetails()(fakeRequest)

      status(result) mustBe OK
      (contentAsJson(result) \ "updateSequenceNumber").as[Int] mustBe 2
    }

    "succeed when goodsDescriptionSubCategory is absent" in {
      val fakeRequest = FakeRequest("PUT", "/rds-cande-proxy/update-purchase-details")
        .withJsonBody(
          Json.obj(
            "applicationId"              -> 404,
            "itemNumber"                 -> 4,
            "goodsDescriptionCategory"   -> "10",
            "goodsDescriptionText"       -> "office stationery and consumables",
            "simplifiedInvoiceIndicator" -> "false",
            "supplierName"               -> "Finnish International",
            "supplierAddressLine1"       -> "356 High Street",
            "invoiceNumber"              -> "a444",
            "currencyCode"               -> "EUR",
            "taxableAmount"              -> 1000,
            "vatAmount"                  -> 99,
            "deductibleVatAmount"        -> 40,
            "updateSequenceNumber"       -> 3
          )
        )
        .withHeaders("Content-Type" -> "application/json")

      val result = controller.updatePurchaseDetails()(fakeRequest)

      status(result) mustBe OK
      (contentAsJson(result) \ "updateSequenceNumber").as[Int] mustBe 3
    }

    "return BadRequest when no JSON body provided" in {
      val fakeRequest = FakeRequest("PUT", "/rds-cande-proxy/update-purchase-details")
        .withHeaders("Content-Type" -> "application/json")

      val result = controller.updatePurchaseDetails()(fakeRequest)

      status(result) mustBe BAD_REQUEST
    }

    "accept null invoiceDate" in {
      val fakeRequest = FakeRequest("PUT", "/rds-cande-proxy/update-purchase-details")
        .withJsonBody(
          Json.obj(
            "applicationId"            -> 404,
            "goodsDescriptionCategory" -> "10",
            "invoiceDate"              -> JsNull,
            "updateSequenceNumber"     -> 5
          )
        )
        .withHeaders("Content-Type" -> "application/json")

      val result = controller.updatePurchaseDetails()(fakeRequest)

      status(result) mustBe OK
      (contentAsJson(result) \ "updateSequenceNumber").as[Int] mustBe 5
    }

    "simulate INV-UP-500 and return 500" in {
      val fakeRequest = FakeRequest("PUT", "/rds-cande-proxy/update-purchase-details")
        .withJsonBody(Json.obj("invoiceNumber" -> "INV-UP-500"))
        .withHeaders("Content-Type" -> "application/json")

      val result = controller.updatePurchaseDetails()(fakeRequest)

      status(result) mustBe INTERNAL_SERVER_ERROR
    }

    "accept and ignore an extra mode field" in {
      val fakeRequest = FakeRequest("PUT", "/rds-cande-proxy/update-purchase-details")
        .withJsonBody(
          Json.obj(
            "applicationId"            -> 123456,
            "goodsDescriptionCategory" -> "1",
            "updateSequenceNumber"     -> 9,
            "mode"                     -> "FULL"
          )
        )
        .withHeaders("Content-Type" -> "application/json")

      val result = controller.updatePurchaseDetails()(fakeRequest)

      status(result) mustBe OK
      (contentAsJson(result) \ "updateSequenceNumber").as[Int] mustBe 9
    }

    "return BadRequest when required fields are missing" in {
      val fakeRequest = FakeRequest("PUT", "/rds-cande-proxy/update-purchase-details")
        .withJsonBody(Json.obj())
        .withHeaders("Content-Type" -> "application/json")

      val result = controller.updatePurchaseDetails()(fakeRequest)

      status(result) mustBe BAD_REQUEST
    }

    "simulate INV-UP-400 and return 400" in {
      val fakeRequest = FakeRequest("PUT", "/rds-cande-proxy/update-purchase-details")
        .withJsonBody(Json.obj("invoiceNumber" -> "INV-UP-400"))
        .withHeaders("Content-Type" -> "application/json")

      val result = controller.updatePurchaseDetails()(fakeRequest)

      status(result) mustBe BAD_REQUEST
    }
  }

  "EuVatCandeDataController.updateImportDetails" should {

    def requestWith(json: JsObject) =
      FakeRequest("PUT", "/update-importation-details")
        .withJsonBody(json)
        .withHeaders("Content-Type" -> "application/json")

    val fullJson = Json.obj(
      "applicationId"               -> 404,
      "itemNumber"                  -> 4,
      "goodsDescriptionCategory"    -> "10",
      "goodsDescriptionSubCategory" -> "10.4.1",
      "goodsDescriptionText"        -> "office stationery and consumables",
      "hasSadReferenceNumber"       -> "true",
      "sadReferenceNumber"          -> "SAD123456789",
      "referenceInformation"        -> "Import declaration reference",
      "supplierName"                -> "Finnish International",
      "supplierAddressLine1"        -> "356 High Street",
      "supplierAddressLine2"        -> "Rochdale",
      "supplierAddressLine3"        -> "England",
      "supplierCountryCode"         -> "GB",
      "issuingDate"                 -> "2026-05-14T00:00:00",
      "currencyCode"                -> "EUR",
      "taxableAmount"               -> 1000,
      "vatAmount"                   -> 99,
      "deductibleVatAmount"         -> 40,
      "updateSequenceNumber"        -> 1
    )

    "return 200 with updateSequenceNumber + 1" in {
      val result = controller.updateImportDetails()(requestWith(fullJson))

      status(result) mustBe OK
      contentAsJson(result) mustBe Json.obj("updateSequenceNumber" -> 2)
    }

    "return 200 when only the mandatory fields are supplied" in {
      val mandatoryJson = Json.obj(
        "applicationId"            -> 404,
        "itemNumber"               -> 4,
        "goodsDescriptionCategory" -> "10",
        "updateSequenceNumber"     -> 7
      )

      val result = controller.updateImportDetails()(requestWith(mandatoryJson))

      status(result) mustBe OK
      (contentAsJson(result) \ "updateSequenceNumber").as[Int] mustBe 8
    }

    "simulate a database connectivity failure when applicationId ends with 500" in {
      val result = controller.updateImportDetails()(requestWith(fullJson + ("applicationId" -> JsNumber(1500))))

      status(result) mustBe INTERNAL_SERVER_ERROR
    }

    "return 400 when applicationId is 0" in {
      val result = controller.updateImportDetails()(requestWith(fullJson + ("applicationId" -> JsNumber(0))))

      status(result) mustBe BAD_REQUEST
    }

    "return 400 when itemNumber is 0" in {
      val result = controller.updateImportDetails()(requestWith(fullJson + ("itemNumber" -> JsNumber(0))))

      status(result) mustBe BAD_REQUEST
    }

    "return 400 when a mandatory field is missing" in {
      val result = controller.updateImportDetails()(requestWith(fullJson - "goodsDescriptionCategory"))

      status(result) mustBe BAD_REQUEST
    }

    "return 400 when no JSON body is provided" in {
      val fakeRequest = FakeRequest("PUT", "/update-importation-details")
        .withHeaders("Content-Type" -> "application/json")

      val result = controller.updateImportDetails()(fakeRequest)

      status(result) mustBe BAD_REQUEST
    }
  }

  "EuVatCandeDataController.getPurchaseImportList" should {
    def fakeRequest(appId: Long) = FakeRequest("GET", "/get-purchases-and-imports")
      .withJsonBody(Json.obj("applicationId" -> appId))
      .withHeaders("Content-Type" -> "application/json")

    "return one purchase and one import" in {
      val result = controller.getPurchaseImportList()(fakeRequest(111))
      status(result) mustBe OK

      val json = contentAsJson(result)
      (json \ "totalItems").as[Int] mustBe 2
      (json \ "purchaseImportList").as[Seq[JsObject]].map(item => (item \ "itemType").as[String]) must contain theSameElementsAs Seq("P", "I")
    }

    "return purchase import list with 1 item" in {
      val result = controller.getPurchaseImportList()(fakeRequest(999))
      status(result) mustBe OK

      val json = contentAsJson(result)
      (json \ "totalItems").as[Int] mustBe 1
    }

    "return one purchase and one import for other application IDs" in {
      val result = controller.getPurchaseImportList()(fakeRequest(23))
      status(result) mustBe OK

      val json = contentAsJson(result)
      (json \ "totalItems").as[Int] mustBe 2
      (json \ "purchaseImportList").as[Seq[JsObject]].map(item => (item \ "itemType").as[String]) must contain theSameElementsAs Seq("P", "I")
    }

    "return BadRequest for invalid appId" in {
      val result = controller.getPurchaseImportList()(fakeRequest(0))
      status(result) mustBe BAD_REQUEST
    }

    "return BadRequest for invalid request" in {
      def noRequest() = FakeRequest("GET", "/get-purchases-and-imports")
        .withJsonBody(Json.obj())
        .withHeaders("Content-Type" -> "application/json")

      val result = controller.getPurchaseImportList()(noRequest())
      status(result) mustBe BAD_REQUEST
    }
  }

  "EuVatCandeDataController.deleteApplication" should {
    "return 200 for a valid delete request" in {
      val fakeRequest = FakeRequest("DELETE", "/rds-cande-proxy/delete-application")
        .withJsonBody(Json.obj("applicationId" -> 123456L, "updateSequenceNumber" -> 1))
        .withHeaders("Content-Type" -> "application/json")

      val result = controller.deleteApplication()(fakeRequest)

      status(result) mustBe OK
      contentAsString(result) mustBe ""
    }

    "return 500 when backend failure is simulated" in {
      val fakeRequest = FakeRequest("DELETE", "/rds-cande-proxy/delete-application")
        .withJsonBody(Json.obj("applicationId" -> 500, "updateSequenceNumber" -> 1))
        .withHeaders("Content-Type" -> "application/json")

      val result = controller.deleteApplication()(fakeRequest)

      status(result) mustBe INTERNAL_SERVER_ERROR
    }

    "return 400 when the request body is invalid" in {
      val fakeRequest = FakeRequest("DELETE", "/rds-cande-proxy/delete-application")
        .withJsonBody(Json.obj("invalid" -> "body"))
        .withHeaders("Content-Type" -> "application/json")

      val result = controller.deleteApplication()(fakeRequest)

      status(result) mustBe BAD_REQUEST
    }
  }

  "EuVatCandeDataController.updateApplicationDetails" should {

    def requestWith(json: JsObject) =
      FakeRequest("PUT", "/rds-cande-proxy/update-application-details")
        .withJsonBody(json)
        .withHeaders("Content-Type" -> "application/json")

    val mandatoryJson = Json.obj(
      "applicationId"         -> 133,
      "applicationLanguage"   -> "en",
      "refundingCountry"      -> "LV",
      "periodStartDate"       -> "2011-06-01T00:00:00",
      "periodEndDate"         -> "2011-10-31T23:59:59",
      "applicantEmailAddress" -> "test@hotmail.com",
      "updateSequenceNumber"  -> 30
    )

    "return updateSequenceNumber + 2" in {
      val result = controller.updateApplicationDetails()(requestWith(mandatoryJson))

      status(result) mustBe OK
      (contentAsJson(result) \ "updateSequenceNumber").as[Int] mustBe 32
    }

    "simulate error500@test.com and return 500" in {
      val result = controller.updateApplicationDetails()(
        requestWith(mandatoryJson + ("applicantEmailAddress" -> JsString("error500@test.com")))
      )

      status(result) mustBe INTERNAL_SERVER_ERROR
    }

    "simulate error400@test.com and return 400" in {
      val result = controller.updateApplicationDetails()(
        requestWith(mandatoryJson + ("applicantEmailAddress" -> JsString("error400@test.com")))
      )

      status(result) mustBe BAD_REQUEST
    }

    "return BadRequest when applicationLanguage is missing" in {
      val result = controller.updateApplicationDetails()(requestWith(mandatoryJson - "applicationLanguage"))

      status(result) mustBe BAD_REQUEST
    }

    "return BadRequest when a mandatory field is missing" in {
      val result = controller.updateApplicationDetails()(requestWith(mandatoryJson - "refundingCountry"))

      status(result) mustBe BAD_REQUEST
    }

    "return BadRequest when no JSON body provided" in {
      val fakeRequest = FakeRequest("PUT", "/rds-cande-proxy/update-application-details")
        .withHeaders("Content-Type" -> "application/json")

      val result = controller.updateApplicationDetails()(fakeRequest)

      status(result) mustBe BAD_REQUEST
    }
  }

  "EuVatCandeDataController.updateApplicationVersion" should {

    def requestWith(json: JsObject) =
      FakeRequest("POST", "/rds-cande-proxy/update-application-version")
        .withJsonBody(json)
        .withHeaders("Content-Type" -> "application/json")

    val validJson = Json.obj(
      "applicationId"        -> 133,
      "updateSequenceNumber" -> 30
    )

    "return the new sequence number and application version" in {
      val result = controller.updateApplicationVersion()(requestWith(validJson))

      status(result) mustBe OK
      (contentAsJson(result) \ "updateSequenceNumber").as[Int] mustBe 31
      (contentAsJson(result) \ "applicationVersion").as[String] must not be empty
    }

    "return 500 when the backend failure is simulated" in {
      val result = controller.updateApplicationVersion()(requestWith(validJson + ("applicationId" -> JsNumber(500))))

      status(result) mustBe INTERNAL_SERVER_ERROR
    }

    "return 400 when the application ID is invalid" in {
      val result = controller.updateApplicationVersion()(requestWith(validJson + ("applicationId" -> JsNumber(0))))

      status(result) mustBe BAD_REQUEST
    }

    "return 400 when a mandatory field is missing" in {
      val result = controller.updateApplicationVersion()(requestWith(validJson - "updateSequenceNumber"))

      status(result) mustBe BAD_REQUEST
    }

    "return 400 when no JSON body is provided" in {
      val fakeRequest = FakeRequest("POST", "/rds-cande-proxy/update-application-version")
        .withHeaders("Content-Type" -> "application/json")

      val result = controller.updateApplicationVersion()(fakeRequest)

      status(result) mustBe BAD_REQUEST
    }
  }

  "EuVatCandeDataController.deletePurchase" should {

    def requestWith(json: JsObject) =
      FakeRequest("DELETE", "/rds-cande-proxy/delete-purchase")
        .withJsonBody(json)
        .withHeaders("Content-Type" -> "application/json")

    val validJson = Json.obj(
      "applicationId"        -> 123456L,
      "itemNumber"           -> 4,
      "updateSequenceNumber" -> 7
    )

    "return updateSequenceNumber + 1 for a valid delete request" in {
      val result = controller.deletePurchase()(requestWith(validJson))

      status(result) mustBe OK
      (contentAsJson(result) \ "updateSequenceNumber").as[Int] mustBe 8
    }

    "return 500 when backend failure is simulated with itemNumber 500" in {
      val result = controller.deletePurchase()(requestWith(validJson + ("itemNumber" -> JsNumber(500))))

      status(result) mustBe INTERNAL_SERVER_ERROR
    }

    "return 400 when a mandatory field is missing" in {
      val result = controller.deletePurchase()(requestWith(validJson - "itemNumber"))

      status(result) mustBe BAD_REQUEST
    }

    "return 400 when no JSON body provided" in {
      val fakeRequest = FakeRequest("DELETE", "/rds-cande-proxy/delete-purchase")
        .withHeaders("Content-Type" -> "application/json")

      val result = controller.deletePurchase()(fakeRequest)

      status(result) mustBe BAD_REQUEST
    }
  }

  "EuVatCandeDataController.getSadReferenceCount" should {
    def requestWith(sadReferenceNumber: String) =
      FakeRequest("POST", "/get-sad-reference-count")
        .withJsonBody(
          Json.obj(
            "applicationId"      -> 133,
            "itemNumber"         -> 4,
            "sadReferenceNumber" -> sadReferenceNumber
          )
        )
        .withHeaders("Content-Type" -> "application/json")

    "return a duplicate count of 1 for a SAD reference number ending with 111" in {
      val result = controller.getSadReferenceCount()(requestWith("500000111"))

      status(result) mustBe OK
      (contentAsJson(result) \ "duplicateCount").as[Int] mustBe 1
    }

    "return a duplicate count of 2 for a SAD reference number ending with 222" in {
      val result = controller.getSadReferenceCount()(requestWith("500000222"))

      status(result) mustBe OK
      (contentAsJson(result) \ "duplicateCount").as[Int] mustBe 2
    }

    "return a duplicate count of 0 for any other SAD reference number" in {
      val result = controller.getSadReferenceCount()(requestWith("500000881"))

      status(result) mustBe OK
      (contentAsJson(result) \ "duplicateCount").as[Int] mustBe 0
    }

    "return 500 for a SAD reference number ending with 500" in {
      val result = controller.getSadReferenceCount()(requestWith("500000500"))
      status(result) mustBe INTERNAL_SERVER_ERROR
    }

    "return 400 when the request body is invalid" in {
      val fakeRequest = FakeRequest("POST", "/get-sad-reference-count")
        .withJsonBody(Json.obj("invalid" -> "body"))
        .withHeaders("Content-Type" -> "application/json")

      val result = controller.getSadReferenceCount()(fakeRequest)

      status(result) mustBe BAD_REQUEST
    }
  }

  "EuVatCandeDataController.deleteImport" should {
    val fakeRequestJson = (path: String) =>
      FakeRequest("DELETE", path)
        .withJsonBody(
          Json.obj(
            "applicationId"        -> 123456L,
            "itemNumber"           -> 1,
            "updateSequenceNumber" -> 5
          )
        )
        .withHeaders("Content-Type" -> "application/json")

    "return updateSequenceNumber for a valid delete import request" in {
      val result = controller.deleteImport()(fakeRequestJson("/delete-import"))

      status(result) mustBe OK
      val json = contentAsJson(result)
      (json \ "updateSequenceNumber").as[Int] mustBe 5
    }

    "return BadRequest when the request body is invalid" in {
      val fakeRequest = FakeRequest("DELETE", "/delete-import")
        .withJsonBody(Json.obj("invalid" -> "body"))
        .withHeaders("Content-Type" -> "application/json")

      val result = controller.deleteImport()(fakeRequest)

      status(result) mustBe BAD_REQUEST
    }

    "return 400 when no JSON body provided" in {
      val fakeRequest = FakeRequest("DELETE", "/delete-import")
        .withHeaders("Content-Type" -> "application/json")

      val result = controller.deleteImport()(fakeRequest)

      status(result) mustBe BAD_REQUEST
    }
  }

  "EuVatCandeDataController.getReferenceInformationCount" should {

    def requestWith(json: JsObject) =
      FakeRequest("POST", "/rds-cande-proxy/get-reference-information-count")
        .withJsonBody(json)
        .withHeaders("Content-Type" -> "application/json")

    val mandatoryJson = Json.obj(
      "applicationId" -> 133,
      "itemNumber"    -> 0
    )

    "return 200 with reference info count 0" in {
      val result = controller.getReferenceInformationCount()(
        requestWith(mandatoryJson)
      )

      status(result) mustBe OK
      (contentAsJson(result) \ "count").as[Int] mustBe 0
    }
  }

  "EuVatCandeDataController.getAttachmentDetails" should {
    "return attachment details for valid request" in {
      val fakeRequest = FakeRequest("GET", "/rds-cande-proxy/get-attachment-details/404/4")

      val result = controller.getAttachmentDetails(404L, 4)(fakeRequest)

      status(result) mustBe OK
      val json = contentAsJson(result)

      (json \ "attachmentNumber").as[Int] mustBe 4
      (json \ "fileName").asOpt[String] mustBe Some("test.pdf")
      (json \ "fileType").asOpt[String] mustBe Some("pdf")
      (json \ "fileDescription").asOpt[String] mustBe Some("pdf file attached")
      (json \ "fileSize").asOpt[Int] mustBe Some(42)
      (json \ "updateSequenceNumber").as[Int] mustBe 10
    }

    "simulate 5xx and return 500 for applicationId ending with 500" in {
      val fakeRequest = FakeRequest("GET", "/rds-cande-proxy/get-attachment-details/500/4")

      val result = controller.getAttachmentDetails(500L, 4)(fakeRequest)

      status(result) mustBe INTERNAL_SERVER_ERROR
    }

    "simulate 5xx and return 500 for attachmentNumber is 500" in {
      val fakeRequest = FakeRequest("GET", "/rds-cande-proxy/get-attachment-details/404/500")

      val result = controller.getAttachmentDetails(404L, 500)(fakeRequest)

      status(result) mustBe INTERNAL_SERVER_ERROR
    }
  }

  "EuVatCandeDataController.getAllAttachments" should {
    def fakeRequest(body: JsObject) = FakeRequest("POST", "/get-all-attachments")
      .withJsonBody(body)
      .withHeaders("Content-Type" -> "application/json")

    "return three attachments by default" in {
      val result = controller.getAllAttachments()(fakeRequest(Json.obj("applicationId" -> 999)))
      status(result) mustBe OK

      val json = contentAsJson(result)
      (json \ "totalAttachments").as[Int] mustBe 3
      (json \ "attachments").as[Seq[JsObject]].size mustBe 3
    }

    "return no attachments for applicationId 666" in {
      val result = controller.getAllAttachments()(fakeRequest(Json.obj("applicationId" -> 666)))
      status(result) mustBe OK

      val json = contentAsJson(result)
      (json \ "totalAttachments").as[Int] mustBe 0
      (json \ "attachments").as[Seq[JsObject]] mustBe empty
    }

    "return one attachment without a description for applicationId 111" in {
      val result = controller.getAllAttachments()(fakeRequest(Json.obj("applicationId" -> 111)))
      status(result) mustBe OK

      val attachments = (contentAsJson(result) \ "attachments").as[Seq[JsObject]]
      attachments.size mustBe 1
      (attachments.head \ "fileDescription").toOption mustBe None
    }

    "return the first page of 10 attachments for applicationId 402" in {
      val result = controller.getAllAttachments()(fakeRequest(Json.obj("applicationId" -> 402)))
      status(result) mustBe OK

      val json = contentAsJson(result)
      (json \ "totalAttachments").as[Int] mustBe 12
      (json \ "attachments").as[Seq[JsObject]].size mustBe 10
    }

    "return the second page of attachments for applicationId 402" in {
      val result = controller.getAllAttachments()(
        fakeRequest(Json.obj("applicationId" -> 402, "startAt" -> 10, "maxNumber" -> 10))
      )
      status(result) mustBe OK

      val json = contentAsJson(result)
      (json \ "totalAttachments").as[Int] mustBe 12
      (json \ "attachments").as[Seq[JsObject]].map(a => (a \ "attachmentNumber").as[Int]) mustBe Seq(11, 12)
    }

    "return file sizes in KB" in {
      val result = controller.getAllAttachments()(fakeRequest(Json.obj("applicationId" -> 999)))
      status(result) mustBe OK

      (contentAsJson(result) \ "attachments").as[Seq[JsObject]].map(a => (a \ "fileSize").as[Int]) mustBe Seq(1024, 2048, 512)
    }

    "return BadRequest for applicationId 0" in {
      val result = controller.getAllAttachments()(fakeRequest(Json.obj("applicationId" -> 0)))
      status(result) mustBe BAD_REQUEST
    }

    "return InternalServerError when the applicationId ends with 500" in {
      val result = controller.getAllAttachments()(fakeRequest(Json.obj("applicationId" -> 1500)))
      status(result) mustBe INTERNAL_SERVER_ERROR
    }

    "return BadRequest for invalid request" in {
      val result = controller.getAllAttachments()(fakeRequest(Json.obj()))
      status(result) mustBe BAD_REQUEST
    }
  }

  "EuVatCandeDataController.getFullAttachmentDetails" should {
    "return full attachment details including Base64 file content for a valid request" in {
      val fakeRequest = FakeRequest("GET", "/get-full-attachment-details/404/4")

      val result = controller.getFullAttachmentDetails(404L, 4)(fakeRequest)

      status(result) mustBe OK
      val json = contentAsJson(result)

      (json \ "attachmentNumber").as[Int] mustBe 4
      (json \ "fileName").asOpt[String] mustBe Some("test.pdf")
      (json \ "fileType").asOpt[String] mustBe Some("pdf")
      (json \ "fileDescription").asOpt[String] mustBe Some("pdf file attached")
      (json \ "fileSize").asOpt[Int] mustBe Some(596)
      (json \ "updateSequenceNumber").as[Int] mustBe 10

      val decoded = java.util.Base64.getDecoder.decode((json \ "fileContent").as[String])
      new String(decoded.take(5), "US-ASCII") mustBe "%PDF-"
      decoded.length mustBe 596
    }

    "simulate 5xx and return 500 for applicationId ending with 500" in {
      val fakeRequest = FakeRequest("GET", "/get-full-attachment-details/500/4")

      val result = controller.getFullAttachmentDetails(500L, 4)(fakeRequest)

      status(result) mustBe INTERNAL_SERVER_ERROR
    }

    "simulate 5xx and return 500 when attachmentNumber is 500" in {
      val fakeRequest = FakeRequest("GET", "/get-full-attachment-details/404/500")

      val result = controller.getFullAttachmentDetails(404L, 500)(fakeRequest)

      status(result) mustBe INTERNAL_SERVER_ERROR
    }
  }

  "EuVatCandeDataController.deleteAttachment" should {

    def requestWith(json: JsObject) =
      FakeRequest("DELETE", "/rds-cande-proxy/delete-attachment")
        .withJsonBody(json)
        .withHeaders("Content-Type" -> "application/json")

    val validJson = Json.obj(
      "applicationId"        -> 123456L,
      "attachmentNumber"     -> 4,
      "updateSequenceNumber" -> 7
    )

    "return updateSequenceNumber + 1 for a valid delete request" in {
      val result = controller.deleteAttachment()(requestWith(validJson))

      status(result) mustBe OK
      (contentAsJson(result) \ "updateSequenceNumber").as[Int] mustBe 8
    }

    "return 500 when backend failure is simulated with itemNumber 500" in {
      val result = controller.deleteAttachment()(requestWith(validJson + ("attachmentNumber" -> JsNumber(500))))

      status(result) mustBe INTERNAL_SERVER_ERROR
    }

    "return 400 when a mandatory field is missing" in {
      val result = controller.deleteAttachment()(requestWith(validJson - "attachmentNumber"))

      status(result) mustBe BAD_REQUEST
    }

    "return 400 when no JSON body provided" in {
      val fakeRequest = FakeRequest("DELETE", "/rds-cande-proxy/delete-attachment")
        .withHeaders("Content-Type" -> "application/json")

      val result = controller.deleteAttachment()(fakeRequest)

      status(result) mustBe BAD_REQUEST
    }
  }

  "EuVatCandeDataController.addAttachment" should {

    val fileContent: Array[Byte] =
      "receipt contents".getBytes(java.nio.charset.StandardCharsets.UTF_8)

    val attachmentRequest = AddAttachmentRequest(
      applicationId        = 123456L,
      fileName             = "receipt.pdf",
      fileType             = "pdf",
      fileDescription      = Some("Purchase receipt"),
      fileSize             = fileContent.length,
      fileContent          = fileContent,
      updateSequenceNumber = 10
    )

    def jsonRequest(body: JsValue): Request[JsValue] =
      FakeRequest(POST, "/add-attachment")
        .withBody(body)

    "return 200 with the attachment number and incremented update sequence number" in {
      val result = controller.addAttachment(
        jsonRequest(Json.toJson(attachmentRequest))
      )

      status(result) shouldBe OK

      contentAsJson(result).as[AddAttachmentResponse] shouldBe
        AddAttachmentResponse(
          attachmentNumber     = 1,
          updateSequenceNumber = 11
        )
    }

    "increment the supplied update sequence number by one" in {
      val request =
        attachmentRequest.copy(updateSequenceNumber = 25)

      val result = controller.addAttachment(
        jsonRequest(Json.toJson(request))
      )

      status(result) shouldBe OK

      contentAsJson(result)
        .as[AddAttachmentResponse]
        .updateSequenceNumber shouldBe 26
    }

    "return attachment number 1" in {
      val result = controller.addAttachment(
        jsonRequest(Json.toJson(attachmentRequest))
      )

      status(result) shouldBe OK

      contentAsJson(result)
        .as[AddAttachmentResponse]
        .attachmentNumber shouldBe 1
    }

    "return 400 when the request body is invalid" in {
      val result = controller.addAttachment(
        jsonRequest(
          Json.obj(
            "invalid" -> "request"
          )
        )
      )

      status(result)          shouldBe BAD_REQUEST
      contentAsString(result) shouldBe "Invalid or missing request body"
    }

    "return 400 when a mandatory field is missing" in {
      val json =
        Json
          .toJson(attachmentRequest)
          .as[JsObject] - "applicationId"

      val result = controller.addAttachment(
        jsonRequest(json)
      )

      status(result)          shouldBe BAD_REQUEST
      contentAsString(result) shouldBe "Invalid or missing request body"
    }

    "return 400 when applicationId is invalid" in {
      val request =
        attachmentRequest.copy(applicationId = 0L)

      val result = controller.addAttachment(
        jsonRequest(Json.toJson(request))
      )

      status(result)          shouldBe BAD_REQUEST
      contentAsString(result) shouldBe "Invalid applicationId: 0"
    }

    "return 500 when a database connectivity failure is simulated" in {
      val request =
        attachmentRequest.copy(applicationId = 123500L)

      val result = controller.addAttachment(
        jsonRequest(Json.toJson(request))
      )

      status(result) shouldBe INTERNAL_SERVER_ERROR

      contentAsString(result) shouldBe
        "Simulated database connectivity failure"
    }
  }

  "EuVatCandeDataController.getApplicationForSubmission" should {
    "return the application, importations, purchases and attachments" in {
      val fakeRequest = FakeRequest("GET", "/get-application-for-submission/133")

      val result = controller.getApplicationForSubmission(133)(fakeRequest)

      status(result) mustBe OK
      val json = contentAsJson(result)

      val applicationDetails = (json \ "applicationDetails").as[JsArray]
      applicationDetails.value must have size 1
      (applicationDetails(0) \ "applicationId").as[Long] mustBe 133L
      (applicationDetails(0) \ "applicationNumber").as[String] mustBe "GB123456789012345"
      (applicationDetails(0) \ "periodStartDate").as[String] mustBe "2011-06-01T00:00:00"
      (applicationDetails(0) \ "encryptionStatus").as[String] mustBe "M"
      (applicationDetails(0) \ "updateSeqNumber").as[Int] mustBe 30
      (applicationDetails(0) \ "applicationStatus").as[String] mustBe "D"
      (applicationDetails(0) \ "submissionStatus").as[String] mustBe "S"

      val importationDetails = (json \ "importationDetails").as[JsArray]
      importationDetails.value must have size 1
      (importationDetails(0) \ "itemNumber").as[Int] mustBe 1
      (importationDetails(0) \ "hasSadReferenceNumber").as[String] mustBe "true"
      (importationDetails(0) \ "taxableAmount").as[BigDecimal] mustBe BigDecimal("1000.00")

      val purchaseDetails = (json \ "purchaseDetails").as[JsArray]
      purchaseDetails.value.map(p => (p \ "itemNumber").as[Int]) mustBe Seq(2, 3)
      (purchaseDetails(0) \ "supplierVatNumber").as[String] mustBe "LV1234567890"

      val attachmentDetails = (json \ "attachmentDetails").as[JsArray]
      attachmentDetails.value must have size 1
      (attachmentDetails(0) \ "attachmentNumber").as[Int] mustBe 1
      (attachmentDetails(0) \ "fileName").as[String] mustBe "test.pdf"
      (attachmentDetails(0) \ "fileContent").asOpt[String] mustBe defined

      json.as[GetApplicationForSubmissionResponse].applicationDetails.head.applicationId mustBe 133L
    }

    "return empty importation, purchase and attachment lists for applicationId 666" in {
      val result = controller.getApplicationForSubmission(666)(FakeRequest("GET", "/get-application-for-submission/666"))

      status(result) mustBe OK
      val response = contentAsJson(result).as[GetApplicationForSubmissionResponse]
      response.applicationDetails                               must have size 1
      response.applicationDetails.head.representativeId     shouldBe Some("REP123456")
      response.applicationDetails.head.bankAccountOwnerType shouldBe Some("representative")
      response.importationDetails mustBe empty
      response.purchaseDetails mustBe empty
      response.attachmentDetails mustBe empty
    }

    "return submission fixtures whose applicant VRN matches the authenticated VRN and whose data selects each documented scenario" in {
      val expected = Seq(
        (810L, "999900001", "LV", Some("MSG123456")),
        (811L, "999900107", "ZZ", Some("MSG123456")),
        (812L, "999900108", "LV", None)
      )

      expected.foreach { case (applicationId, applicantVrn, refundingCountry, messageId) =>
        val result = controller.getApplicationForSubmission(applicationId)(
          FakeRequest("GET", s"/get-application-for-submission/$applicationId")
        )
        val application = contentAsJson(result).as[GetApplicationForSubmissionResponse].applicationDetails.head

        application.applicantVatRegNumber       shouldBe Some(applicantVrn)
        application.refundingCountryCode        shouldBe Some(refundingCountry)
        application.messageId                   shouldBe messageId
        application.correlationId.map(_.length) shouldBe Some(44)
        application.representativeId            shouldBe None
        application.bankAccountOwnerType        shouldBe Some("applicant")
      }
    }

    "return 400 when the application ID ends with 400" in {
      val result = controller.getApplicationForSubmission(1400)(FakeRequest("GET", "/get-application-for-submission/1400"))

      status(result) mustBe BAD_REQUEST
    }

    "return 500 when the application ID ends with 500" in {
      val result = controller.getApplicationForSubmission(1500)(FakeRequest("GET", "/get-application-for-submission/1500"))

      status(result) mustBe INTERNAL_SERVER_ERROR
    }
  }

  "EuVatCandeDataController.getApplicationCounts" should {
    def request(applicationId: Long) =
      FakeRequest("GET", s"/get-application-counts/$applicationId")

    "return counts matching the application's purchase, import and attachment fixtures" in {
      val result = controller.getApplicationCounts(402)(request(402))

      status(result) mustBe OK
      contentAsJson(result) mustBe Json.obj(
        "purchaseCount"   -> 4,
        "importCount"     -> 2,
        "attachmentCount" -> 12
      )
    }

    "return zero purchases and imports when the application ID is 777" in {
      val result = controller.getApplicationCounts(777)(request(777))

      status(result) mustBe OK
      contentAsJson(result) mustBe Json.obj(
        "purchaseCount"   -> 0,
        "importCount"     -> 0,
        "attachmentCount" -> 0
      )
    }

    "return 400 when the application ID is empty" in {
      val result = controller.getApplicationCounts(0)(request(0))
      status(result) mustBe BAD_REQUEST
    }

    "return 500 when the application ID ends with 500" in {
      val result = controller.getApplicationCounts(1500)(request(1500))
      status(result) mustBe INTERNAL_SERVER_ERROR
    }
  }

  "EuVatCandeDataController.getSubmissionDateTime" should {
    "return the submission date-time for the application" in {
      val fakeRequest = FakeRequest("GET", "/get-submission-datetime/133")

      val result = controller.getSubmissionDateTime(133)(fakeRequest)

      status(result) mustBe OK
      contentAsJson(result) mustBe Json.obj("submissionDate" -> "2026-04-22T00:00:00")
      (contentAsJson(result) \ "submissionDate").as[LocalDateTime] mustBe LocalDateTime.of(2026, 4, 22, 0, 0)
    }
  }

  "EuVatCandeDataController.getApplicationHeader" should {
    def request(applicationId: Long) =
      FakeRequest("GET", s"/get-application-header/$applicationId")

    "return a draft header with no submission status by default" in {
      val result = controller.getApplicationHeader(133)(request(133))

      status(result) mustBe OK
      val headers = contentAsJson(result).as[GetApplicationHeaderResponse].applicationHeader
      headers.size mustBe 1
      headers.head.applicationId mustBe 133L
      headers.head.applicationStatus mustBe Some("D")
      headers.head.submissionStatus mustBe None
      (contentAsJson(result) \ "applicationHeader")(0).as[JsObject].keys must not contain "submissionStatus"
    }

    "return a submitted header when the application ID is 222" in {
      val result = controller.getApplicationHeader(222)(request(222))

      status(result) mustBe OK
      contentAsJson(result).as[GetApplicationHeaderResponse].applicationHeader.head.submissionStatus mustBe Some("S")
    }

    "return an empty list when the application ID is 333" in {
      val result = controller.getApplicationHeader(333)(request(333))

      status(result) mustBe OK
      contentAsJson(result) mustBe Json.obj("applicationHeader" -> Json.arr())
    }

    "return 400 when the application ID is empty" in {
      val result = controller.getApplicationHeader(0)(request(0))
      status(result) mustBe BAD_REQUEST
    }

    "return 500 when the application ID ends with 500" in {
      val result = controller.getApplicationHeader(1500)(request(1500))
      status(result) mustBe INTERNAL_SERVER_ERROR
    }
  }

  "EuVatCandeDataController.getApplicationForSubmission" should {
    def details(applicationId: Long): SubmissionApplicationDetails = {
      val result = controller.getApplicationForSubmission(applicationId)(FakeRequest("GET", s"/get-application-for-submission/$applicationId"))
      status(result) mustBe OK
      contentAsJson(result).as[GetApplicationForSubmissionResponse].applicationDetails.head
    }

    "return the happy-path final-validation submission for application 810" in {
      val happyPath = details(810)
      happyPath.applicantVatRegNumber mustBe Some("999900001")
      happyPath.periodStartDate mustBe Some(LocalDateTime.of(2021, 1, 1, 0, 0))
      happyPath.periodEndDate mustBe Some(LocalDateTime.of(2021, 3, 30, 0, 0))
    }

    "return 2021 dates and a Single Market VRN for application 2021" in {
      val app = details(2021)
      app.periodStartDate mustBe Some(LocalDateTime.of(2021, 1, 1, 0, 0))
      app.periodEndDate mustBe Some(LocalDateTime.of(2021, 3, 30, 23, 59, 59))
      app.applicantVatRegNumber mustBe Some("GB100000101")
    }

    "return a helpdesk VRN for application 2022" in {
      details(2022).applicantVatRegNumber mustBe Some("GB100000102")
    }

    "return 2020 dates for application 2020" in {
      val app = details(2020)
      app.periodStartDate mustBe Some(LocalDateTime.of(2020, 1, 1, 0, 0))
      app.periodEndDate mustBe Some(LocalDateTime.of(2020, 12, 31, 23, 59, 59))
    }

    "keep the existing 2011 dates for other applications" in {
      details(133).periodStartDate mustBe Some(LocalDateTime.of(2011, 6, 1, 0, 0))
    }
  }

  "EuVatCandeDataController.updateSubmissionSuccess" should {
    val fakeRequest = FakeRequest(PUT, "/update-success-response")

    "return BadRequest for missing request body" in {
      val result = controller.updateSubmissionSuccess()(fakeRequest)

      status(result) mustBe BAD_REQUEST
    }

    "return InternalServerError for applicationId ending with 402" in {
      val request = UpdateSubmissionSuccessRequest(
        applicationId        = 10000402,
        applicationStatus    = "S",
        submitterType        = "na",
        submitterId          = "na",
        updateSequenceNumber = 1
      )
      val requestJson = Json.toJson(request)
      val result = controller.updateSubmissionSuccess()(fakeRequest.withJsonBody(requestJson))

      status(result) mustBe INTERNAL_SERVER_ERROR
    }

    "return Ok and increment the updateSequenceNumber for any other applicationId" in {
      val request = UpdateSubmissionSuccessRequest(
        applicationId        = 10000666,
        applicationStatus    = "S",
        submitterType        = "na",
        submitterId          = "na",
        updateSequenceNumber = 1
      )
      val requestJson = Json.toJson(request)
      val result = controller.updateSubmissionSuccess()(fakeRequest.withJsonBody(requestJson))

      status(result) mustBe OK

      val json: JsValue = contentAsJson(result)
      (json \ "updateSequenceNumber").as[Int] mustBe 2
    }
  }

  "EuVatCandeDataController.getApplicationHeader" should {
    def request(applicationId: Long) =
      FakeRequest("GET", s"/get-application-header/$applicationId")

    "return a draft header with no submission status by default" in {
      val result = controller.getApplicationHeader(133)(request(133))

      val expectedHeader = ApplicationHeader(
        applicationId        = 133L,
        applicationNumber    = Some("1"),
        refundingCountryCode = Some("BG"),
        periodStartDate      = Some(LocalDateTime.of(2020, 1, 1, 0, 0)),
        periodEndDate        = Some(LocalDateTime.of(2020, 12, 31, 23, 59, 59)),
        applicationStatus    = Some("D"),
        submissionStatus     = None,
        applicationVersion   = Some(LocalDateTime.of(2026, 12, 1, 10, 0)),
        updateSequenceNumber = Some(16)
      )

      status(result) mustBe OK
      val headers = contentAsJson(result).as[GetApplicationHeaderResponse].applicationHeader
      headers mustBe expectedHeader
      headers.applicationId mustBe 133L
      headers.applicationStatus mustBe Some("D")
      headers.submissionStatus mustBe None
    }

    "return a submitted header when the application ID is 222" in {
      val result = controller.getApplicationHeader(222)(request(222))

      status(result) mustBe OK
      contentAsJson(result).as[GetApplicationHeaderResponse].applicationHeader.submissionStatus mustBe Some("S")
    }

    "return 400 when the application ID is empty" in {
      val result = controller.getApplicationHeader(0)(request(0))
      status(result) mustBe BAD_REQUEST
    }

    "return 500 when the application ID ends with 500" in {
      val result = controller.getApplicationHeader(1500)(request(1500))
      status(result) mustBe INTERNAL_SERVER_ERROR
    }
  }

  "EuVatCandeDataController.getApplicationForSubmission" should {
    def details(applicationId: Long): SubmissionApplicationDetails = {
      val result = controller.getApplicationForSubmission(applicationId)(FakeRequest("GET", s"/get-application-for-submission/$applicationId"))
      status(result) mustBe OK
      contentAsJson(result).as[GetApplicationForSubmissionResponse].applicationDetails.head
    }

    "return the happy-path final-validation submission for application 810" in {
      val happyPath = details(810)
      happyPath.applicantVatRegNumber mustBe Some("999900001")
      happyPath.periodStartDate mustBe Some(LocalDateTime.of(2021, 1, 1, 0, 0))
      happyPath.periodEndDate mustBe Some(LocalDateTime.of(2021, 3, 30, 0, 0))
    }

    "return 2021 dates and a Single Market VRN for application 2021" in {
      val app = details(2021)
      app.periodStartDate mustBe Some(LocalDateTime.of(2021, 1, 1, 0, 0))
      app.periodEndDate mustBe Some(LocalDateTime.of(2021, 3, 30, 23, 59, 59))
      app.applicantVatRegNumber mustBe Some("GB100000101")
    }

    "return a helpdesk VRN for application 2022" in {
      details(2022).applicantVatRegNumber mustBe Some("GB100000102")
    }

    "return 2020 dates for application 2020" in {
      val app = details(2020)
      app.periodStartDate mustBe Some(LocalDateTime.of(2020, 1, 1, 0, 0))
      app.periodEndDate mustBe Some(LocalDateTime.of(2020, 12, 31, 23, 59, 59))
    }

    "keep the existing 2011 dates for other applications" in {
      details(133).periodStartDate mustBe Some(LocalDateTime.of(2011, 6, 1, 0, 0))
    }
  }

}
