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
import org.scalatestplus.play.*
import play.api.test.*
import play.api.test.Helpers.*

class ClientExchangeProxyControllerSpec extends PlaySpec {

  implicit val system: ActorSystem = ActorSystem("test")
  implicit val mat: Materializer = Materializer(system)

  private val controller = new ClientExchangeProxyController(stubControllerComponents())

  "ClientExchangeProxyController.getClientList" should {
    "return process wait times as XML" in {
      val result = controller.getClientList("EUVAT", "credential-123", "agent-456")(
        FakeRequest("GET", "/EUVAT/credential-123/agent-456/clientlist")
      )

      status(result) mustBe OK
      contentType(result) mustBe Some("application/xml")
      contentAsString(result) must include("""browserInterval="8000"""")
      contentAsString(result) must include("<BusinessServiceInterval>1000</BusinessServiceInterval>")
      contentAsString(result) must include("<BusinessServiceInterval>2000</BusinessServiceInterval>")
    }
    "omit business service intervals for agent 12345" in {
      val result = controller.getClientList("EUVAT", "credential-123", "12345")(
        FakeRequest("GET", "/EUVAT/credential-123/12345/clientlist")
      )

      status(result) mustBe OK
      contentType(result) mustBe Some("application/xml")
      contentAsString(result) must include("""browserInterval="8000"""")
      contentAsString(result) must not include "BusinessServiceInterval"
    }
  }
}
