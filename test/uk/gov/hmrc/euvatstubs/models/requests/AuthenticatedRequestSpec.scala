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

package uk.gov.hmrc.euvatstubs.models.requests

import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import uk.gov.hmrc.http.SessionId

class AuthenticatedRequestSpec extends AnyWordSpec with Matchers {

  private val credId = "cred-123"
  private val sessionId = SessionId("session-123")
  private val identifierName = "VATRegNo"
  private val identifierValue = "123456789"

  private val fakeRequest =
    FakeRequest(GET, "/test-endpoint")

  private val authenticatedRequest =
    AuthenticatedRequest(
      fakeRequest,
      credId,
      sessionId,
      identifierName,
      identifierValue
    )

  "AuthenticatedRequest" should {

    "store the credential ID" in {
      authenticatedRequest.credId shouldBe credId
    }

    "store the session ID" in {
      authenticatedRequest.sessionId shouldBe sessionId
    }

    "store the identifier name" in {
      authenticatedRequest.identifierName shouldBe identifierName
    }

    "store the identifier value" in {
      authenticatedRequest.identifierValue shouldBe identifierValue
    }

    "preserve the underlying request method" in {
      authenticatedRequest.method shouldBe GET
    }

    "preserve the underlying request URI" in {
      authenticatedRequest.uri shouldBe "/test-endpoint"
    }

    "preserve the underlying request headers" in {
      val request = FakeRequest(GET, "/test-endpoint")
        .withHeaders("X-Test-Header" -> "test-value")

      val authenticatedRequest = AuthenticatedRequest(
        request,
        credId,
        sessionId,
        identifierName,
        identifierValue
      )

      authenticatedRequest.headers
        .get("X-Test-Header") shouldBe Some("test-value")
    }

    "preserve the underlying request body" in {
      val request = FakeRequest(POST, "/test-endpoint")
        .withBody("test-body")

      val authenticatedRequest = AuthenticatedRequest(
        request,
        credId,
        sessionId,
        identifierName,
        identifierValue
      )

      authenticatedRequest.body shouldBe "test-body"
    }

    "generate the correct sessionData string" in {
      authenticatedRequest.sessionData shouldBe
        s"credId = $credId, sessionId = $sessionId, identifierName = $identifierName, identifierValue = $identifierValue"
    }
  }
}
