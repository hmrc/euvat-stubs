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
import play.api.mvc.{AnyContent, BodyParser, Request, Result}
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import uk.gov.hmrc.euvatstubs.actions.AuthAction
import uk.gov.hmrc.euvatstubs.models.requests.AuthenticatedRequest
import uk.gov.hmrc.http.SessionId

import scala.concurrent.{ExecutionContext, Future}

class AgentClientSearchControllerSpec extends AnyWordSpec with Matchers with ScalaFutures {

  implicit val ec: ExecutionContext = ExecutionContext.global
  private val cc = stubControllerComponents()

  private val authorise = new AuthAction {
    override def parser: BodyParser[AnyContent] = cc.parsers.defaultBodyParser
    override protected def executionContext: ExecutionContext = ec
    override def invokeBlock[A](request: Request[A], block: AuthenticatedRequest[A] => Future[Result]): Future[Result] =
      block(
        AuthenticatedRequest(
          request,
          credId          = "agent-credential",
          sessionId       = SessionId("session-123"),
          identifierName  = "AgentRefNo",
          identifierValue = "agent-reference"
        )
      )
  }

  private val controller = new AgentClientSearchController(authorise, cc)

  "AgentClientSearchController.searchClients" should {
    "return a client for a name search" in {
      val result = controller.searchClients(Some(" Example Ltd "), None, None, 0, 30, 0, "ASC")(FakeRequest())
      status(result)                                                    shouldBe OK
      (contentAsJson(result) \ "clients" \ 0 \ "clientName").as[String] shouldBe "Example Ltd"
    }

    "preserve leading zeroes in VRN searches" in {
      val result = controller.searchClients(None, Some("099900001"), None, 0, 30, 1, "ASC")(FakeRequest())
      status(result)                                                               shouldBe OK
      (contentAsJson(result) \ "clients" \ 0 \ "vatRegistrationNumber").as[String] shouldBe "099900001"
    }

    "search by agent-owned reference" in {
      val result = controller.searchClients(None, None, Some("my-reference"), 10, 20, 2, "DESC")(FakeRequest())
      status(result)                                                         shouldBe OK
      (contentAsJson(result) \ "clients" \ 0 \ "clientReference").as[String] shouldBe "my-reference"
    }

    "reject missing, conflicting, blank, and invalid search criteria" in {
      val invalidSearches = Seq(
        (None, None, None),
        (Some("Example"), Some("123"), None),
        (Some(" "), None, None),
        (None, None, Some(" ")),
        (None, Some("12x"), None),
        (None, Some("1" * 39), None)
      )

      invalidSearches.foreach { case (name, vrn, agentRef) =>
        val result = controller.searchClients(name, vrn, agentRef, 0, 30, 0, "ASC")(FakeRequest())
        status(result) shouldBe BAD_REQUEST
      }
    }

    "reject invalid pagination and sorting" in {
      val invalid = controller.searchClients(Some("Example"), None, None, -1, 30, 0, "ASC")(FakeRequest())
      status(invalid)                               shouldBe BAD_REQUEST
      (contentAsJson(invalid) \ "error").as[String] shouldBe "Invalid pagination or sort parameters"
    }
  }
}
