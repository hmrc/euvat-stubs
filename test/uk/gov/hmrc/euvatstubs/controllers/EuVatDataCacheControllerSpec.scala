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

import org.scalatest.concurrent.ScalaFutures
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import play.api.libs.json.*
import play.api.mvc.{AnyContent, BodyParser, Request, Result}
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import uk.gov.hmrc.euvatstubs.actions.AuthAction
import uk.gov.hmrc.euvatstubs.models.requests.AuthenticatedRequest
import uk.gov.hmrc.http.SessionId

import scala.concurrent.{ExecutionContext, Future}

class EuVatDataCacheControllerSpec extends AnyWordSpec with Matchers with ScalaFutures {

  implicit val ec: ExecutionContext = ExecutionContext.global

  private val cc = stubControllerComponents()

  private def fakeAuthAction(
    identifierValue: String = "123456"
  ): AuthAction =
    new AuthAction {

      override def parser: BodyParser[AnyContent] =
        cc.parsers.defaultBodyParser

      override protected def executionContext: ExecutionContext =
        ec

      override def invokeBlock[A](
        request: Request[A],
        block: AuthenticatedRequest[A] => Future[Result]
      ): Future[Result] = {

        val authenticatedRequest = AuthenticatedRequest(
          request,
          credId          = "cred-123",
          sessionId       = SessionId("session-123"),
          identifierName  = "AgentRefNo",
          identifierValue = identifierValue
        )

        block(authenticatedRequest)
      }
    }

  private def controller(
    identifierValue: String = "123456"
  ): EuVatDataCacheController =
    new EuVatDataCacheController(
      fakeAuthAction(identifierValue),
      cc
    )

  private def callClientListStatus(
    identifierValue: String = "123456",
    credentialId: String = "cred-123",
    serviceName: String = "EUVAT",
    gracePeriod: Int = 14400
  ): Future[Result] =
    controller(identifierValue)
      .getClientListDownloadStatus(
        credentialId,
        serviceName,
        gracePeriod
      )(
        FakeRequest(GET, "/client-list-status")
      )

  "EuVatDataCacheController.getTraderByVrn" should {

    val expectedJson = Json.obj(
      "vatRegNumber"           -> 123111,
      "traderName"             -> "TestData",
      "addressLine1"           -> "Line 1",
      "addressLine2"           -> "Line 2",
      "addressLine3"           -> "Line 3",
      "addressLine4"           -> "Line 4",
      "addressLine5"           -> "Line 5",
      "postCode"               -> "NE3 9TG",
      "tradeClass"             -> "1111",
      "missingTraderIndicator" -> "N"
    )

    "return tradeClass 1111 when VRN ends with 111" in {
      val vrn = "123111"

      val fakeRequest = FakeRequest(GET, s"/traders/get-known-facts/$vrn")

      val result = controller().getTraderByVrn(vrn)(fakeRequest)

      status(result) shouldBe OK

      val json = contentAsJson(result)

      json                             shouldBe expectedJson
      (json \ "tradeClass").as[String] shouldBe "1111"
    }

    "return the numeric VRN and Single Market indicator for the happy-path submission VRN" in {
      val result = controller().getTraderByVrn("999900001")(FakeRequest("GET", "/traders/get-known-facts/999900001"))

      status(result)                                            shouldBe OK
      (contentAsJson(result) \ "vatRegNumber").as[Int]          shouldBe 999900001
      (contentAsJson(result) \ "singleMarketIndicator").as[Int] shouldBe 1
    }

    "return tradeClass 9999 when VRN ends with 999" in {
      val vrn = "123999"

      val fakeRequest = FakeRequest(GET, s"/traders/get-known-facts/$vrn")

      val result = controller().getTraderByVrn(vrn)(fakeRequest)

      status(result) shouldBe OK

      val json = contentAsJson(result)

      (json \ "tradeClass").as[String] shouldBe "9999"
    }

    "return tradeClass 8888 when VRN ends with 888" in {
      val vrn = "123888"

      val fakeRequest =
        FakeRequest(GET, s"/traders/get-known-facts/$vrn")

      val result = controller().getTraderByVrn(vrn)(fakeRequest)

      status(result) shouldBe OK

      val json = contentAsJson(result)

      (json \ "tradeClass").as[String] shouldBe "8888"
    }

    "return tradeClass 7020 for all other VRNs" in {
      val vrn = "123456"

      val fakeRequest =
        FakeRequest(GET, s"/traders/get-known-facts/$vrn")

      val result = controller().getTraderByVrn(vrn)(fakeRequest)

      status(result) shouldBe OK

      val json = contentAsJson(result)

      (json \ "tradeClass").as[String] shouldBe "7020"
    }

    "return singleMarketIndicator 1 when VRN ends with 101" in {
      val vrn = "100000101"
      val result = controller().getTraderByVrn(vrn)(FakeRequest("GET", s"/traders/get-known-facts/$vrn"))

      status(result)                                            shouldBe OK
      (contentAsJson(result) \ "singleMarketIndicator").as[Int] shouldBe 1
      (contentAsJson(result) \ "traderName").as[String]         shouldBe "TestData"
    }

    "return a helpdesk trader name when VRN ends with 102" in {
      val vrn = "100000102"
      val result = controller().getTraderByVrn(vrn)(FakeRequest("GET", s"/traders/get-known-facts/$vrn"))

      status(result)                                            shouldBe OK
      (contentAsJson(result) \ "traderName").as[String]         shouldBe "helpdeskvrn01"
      (contentAsJson(result) \ "singleMarketIndicator").as[Int] shouldBe 1
    }

    "not return singleMarketIndicator for other VRNs" in {
      val vrn = "123456789"
      val result = controller().getTraderByVrn(vrn)(FakeRequest("GET", s"/traders/get-known-facts/$vrn"))

      status(result)                                             shouldBe OK
      (contentAsJson(result) \ "singleMarketIndicator").toOption shouldBe None
    }
  }

  "EuVatDataCacheController.getClientListDownloadStatus" should {

    "return status -1 when an update should be initiated" in {
      val result = callClientListStatus(credentialId = "InDown")

      status(result)        shouldBe OK
      contentAsJson(result) shouldBe Json.obj("status" -> "-1")
    }

    "return status 0 when an update is in progress" in {
      val result = callClientListStatus(credentialId = "InProg")

      status(result)        shouldBe OK
      contentAsJson(result) shouldBe Json.obj("status" -> "0")
    }

    "return status 1 when the last update succeeded" in {
      val result = callClientListStatus(credentialId = "123456")

      status(result)        shouldBe OK
      contentAsJson(result) shouldBe Json.obj("status" -> "1")
    }

    "return status 2 when the last update failed" in {
      val result = callClientListStatus(credentialId = "Failed")

      status(result)        shouldBe OK
      contentAsJson(result) shouldBe Json.obj("status" -> "2")
    }

    "return 400 when credentialId is empty" in {
      val result = callClientListStatus(credentialId = "")

      status(result)        shouldBe BAD_REQUEST
      contentAsJson(result) shouldBe Json.obj("error" -> "credentialId and serviceName must be provided")
    }

    "return 400 when serviceName is empty" in {
      val result = callClientListStatus(serviceName = "")

      status(result)        shouldBe BAD_REQUEST
      contentAsJson(result) shouldBe Json.obj("error" -> "credentialId and serviceName must be provided")
    }

    "return 400 when credentialId contains only whitespace" in {
      val result = callClientListStatus(credentialId = "   ")

      status(result)        shouldBe BAD_REQUEST
      contentAsJson(result) shouldBe Json.obj("error" -> "credentialId and serviceName must be provided")
    }

    "return 400 when serviceName contains only whitespace" in {
      val result = callClientListStatus(serviceName = "   ")

      status(result)        shouldBe BAD_REQUEST
      contentAsJson(result) shouldBe Json.obj("error" -> "credentialId and serviceName must be provided")
    }

    "return 400 when credentialId is 400" in {
      val result = callClientListStatus(credentialId = "400")

      status(result)        shouldBe BAD_REQUEST
      contentAsJson(result) shouldBe Json.obj("error" -> "credentialId and serviceName must be provided")
    }

    "return 500 when credentialId is 500" in {
      val result = callClientListStatus(credentialId = "500")

      status(result)        shouldBe INTERNAL_SERVER_ERROR
      contentAsJson(result) shouldBe Json.obj("error" -> "Could not map client list download status")
    }

    "return the default status when a custom grace period is provided" in {
      val result = callClientListStatus(credentialId = "123456", gracePeriod = 3600)

      status(result)        shouldBe OK
      contentAsJson(result) shouldBe Json.obj("status" -> "1")
    }

    "return the default status when no special credentialId matches" in {
      val result = callClientListStatus(credentialId = "UNKNOWN")

      status(result)        shouldBe OK
      contentAsJson(result) shouldBe Json.obj("status" -> "1")
    }
  }

  "EuVatDataCacheController.hasClient" should {

    def callHasClient(credentialId: String = "cred-123", vrn: String): Future[Result] =
      controller().hasClient(credentialId, vrn)(FakeRequest(GET, s"/agents/has-client?credentialId=$credentialId&vrn=$vrn"))

    "return exists true for a VRN in the agent's client list" in {
      val result = callHasClient(vrn = "123456789")

      status(result)        shouldBe OK
      contentAsJson(result) shouldBe Json.obj("exists" -> true)
    }

    "return exists false when the VRN ends with 404" in {
      val result = callHasClient(vrn = "123456404")

      status(result)        shouldBe OK
      contentAsJson(result) shouldBe Json.obj("exists" -> false)
    }

    "return 500 when the VRN ends with 500" in {
      val result = callHasClient(vrn = "123456500")

      status(result)        shouldBe INTERNAL_SERVER_ERROR
      contentAsJson(result) shouldBe Json.obj("error" -> "Failed to check client authorisation")
    }

    "return 400 when credentialId is blank" in {
      val result = callHasClient(credentialId = " ", vrn = "123456789")

      status(result) shouldBe BAD_REQUEST
    }

    "return 400 when vrn is blank" in {
      val result = callHasClient(vrn = "")

      status(result) shouldBe BAD_REQUEST
    }
  }

}
