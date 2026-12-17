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
import org.scalatestplus.play.PlaySpec
import play.api.Application
import play.api.inject.guice.GuiceApplicationBuilder
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import play.api.test.CSRFTokenHelper.*

class AgentClientListControllerSpec extends PlaySpec {

  implicit val system: ActorSystem = ActorSystem("test")
  implicit val mat: Materializer = Materializer(system)

  private val application: Application =
    GuiceApplicationBuilder()
      .disable(classOf[uk.gov.hmrc.mongo.play.PlayMongoModule])
      .build()

  private val controller = application.injector.instanceOf[AgentClientListController]

  "AgentClientListController.getAllClients" should {
    "return the default first page" in {
      val result = controller.getAllClients(0, 10)(FakeRequest("GET", "/agent/client-list").withCSRFToken)

      status(result) mustBe OK
      val json = contentAsJson(result)
      (json \ "totalCount").as[Int] mustBe 21
      (json \ "clients").as[List[play.api.libs.json.JsValue]].size mustBe 10
    }

    "return the requested page" in {
      val result = controller.getAllClients(10, 10)(FakeRequest("GET", "/agent/client-list?start=10&count=10").withCSRFToken)

      status(result) mustBe OK
      val json = contentAsJson(result)
      (json \ "totalCount").as[Int] mustBe 21
      (json \ "clients").as[List[play.api.libs.json.JsValue]].size mustBe 10
    }

    "return an empty page beyond the final client" in {
      val result = controller.getAllClients(21, 10)(FakeRequest("GET", "/agent/client-list?start=21&count=10").withCSRFToken)

      status(result) mustBe OK
      val json = contentAsJson(result)
      (json \ "totalCount").as[Int] mustBe 21
      (json \ "clients").as[List[play.api.libs.json.JsValue]] mustBe empty
    }

    "reject invalid pagination" in {
      status(controller.getAllClients(-1, 10)(FakeRequest("GET", "/agent/client-list").withCSRFToken)) mustBe BAD_REQUEST
      status(controller.getAllClients(0, 0)(FakeRequest("GET", "/agent/client-list").withCSRFToken)) mustBe BAD_REQUEST
    }
  }
}
