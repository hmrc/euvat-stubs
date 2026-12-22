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
import play.api.inject.bind
import play.api.inject.guice.GuiceApplicationBuilder
import play.api.libs.json.Json
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import play.api.test.CSRFTokenHelper.*
import uk.gov.hmrc.auth.core.{AuthConnector, MissingBearerToken}
import uk.gov.hmrc.auth.core.authorise.Predicate
import uk.gov.hmrc.auth.core.retrieve.Retrieval
import uk.gov.hmrc.euvatstubs.models.responses.AgentClientList
import uk.gov.hmrc.http.{HeaderCarrier, UnauthorizedException}

import scala.concurrent.{ExecutionContext, Future}

class AgentClientListControllerSpec extends PlaySpec {

  implicit val system: ActorSystem = ActorSystem("test")
  implicit val mat: Materializer = Materializer(system)

  private val credentialsByToken = Map(
    "Bearer token-empty" -> "cred001",
    "Bearer token-fewer" -> "cred002",
    "Bearer token-exact" -> "cred003",
    "Bearer token-many"  -> "cred004",
    "Bearer token-other" -> "unknown"
  )

  private val authConnector = new AuthConnector {
    private def authResponse(credentialId: Option[String]) = Json.obj(
      "affinityGroup" -> "Agent",
      "allEnrolments" -> Json.arr(
        Json.obj(
          "key"         -> "HMCE-VAT-AGNT",
          "state"       -> "Activated",
          "identifiers" -> Json.arr(Json.obj("key" -> "AgentRefNo", "value" -> "agent-123"))
        )
      ),
      "optionalCredentials" -> credentialId.map(id => Json.obj("providerId" -> id, "providerType" -> "GovernmentGateway"))
    )

    override def authorise[A](predicate: Predicate, retrieval: Retrieval[A])(implicit
      hc: HeaderCarrier,
      ec: ExecutionContext
    ): Future[A] =
      if (hc.authorization.exists(_.value == "Bearer token-no-credentials")) {
        Future.fromTry(retrieval.reads.reads(authResponse(None)).asEither.left.map(errors => new IllegalArgumentException(errors.toString)).toTry)
      } else
        hc.authorization.flatMap(auth => credentialsByToken.get(auth.value)) match {
          case Some(credentialId) =>
            Future.fromTry(
              retrieval.reads
                .reads(authResponse(Some(credentialId)))
                .asEither
                .left
                .map(errors => new IllegalArgumentException(errors.toString))
                .toTry
            )
          case None => Future.failed(MissingBearerToken())
        }
  }

  private val application: Application =
    GuiceApplicationBuilder()
      .disable(classOf[uk.gov.hmrc.mongo.play.PlayMongoModule])
      .overrides(bind[AuthConnector].toInstance(authConnector))
      .build()

  private def request(path: String, token: String = "token-other") =
    FakeRequest("GET", s"/euvat-stubs$path").withHeaders("Authorization" -> s"Bearer $token", "X-Session-ID" -> "session-test").withCSRFToken

  "AgentClientListController.getAllClients" should {
    "return the default first page" in {
      val result = route(application, request("/agent/client-list")).get

      status(result) mustBe OK
      val response = contentAsJson(result).as[AgentClientList]
      response.totalCount mustBe 100
      response.clients.size mustBe 10
    }

    "return the correct totals and first page for each credential" in {
      for (
        (token, total, pageSize) <- Seq(
                                      ("token-empty", 0, 0),
                                      ("token-fewer", 5, 5),
                                      ("token-exact", 10, 10),
                                      ("token-many", 30, 10),
                                      ("token-other", 100, 10)
                                    )
      ) {
        val result = route(application, request("/agent/client-list", token)).get
        status(result) mustBe OK
        val response = contentAsJson(result).as[AgentClientList]
        withClue(token) {
          response.totalCount mustBe total
          response.clients.size mustBe pageSize
        }
      }
    }

    "paginate the same clients without duplicates and report the full total" in {
      def page(start: Int, count: Int): AgentClientList = {
        val result = route(
          application,
          request(s"/agent/client-list?start=$start&count=$count", "token-many")
        ).get
        status(result) mustBe OK
        contentAsJson(result).as[AgentClientList]
      }

      val first = page(0, 10)
      val second = page(10, 10)
      val third = page(20, 10)
      val pastEnd = page(30, 10)
      Seq(first, second, third, pastEnd).map(_.totalCount) mustBe Seq(30, 30, 30, 30)
      Seq(first, second, third, pastEnd).map(_.clients.size) mustBe Seq(10, 10, 10, 0)
      (first.clients ++ second.clients ++ third.clients).map(_.vatRegistrationNumber).distinct.size mustBe 30
      page(25, 10).clients mustBe third.clients.drop(5)
      page(1, Int.MaxValue).clients.size mustBe 29
    }

    "respect a count other than the default" in {
      val result = route(application, request("/agent/client-list?start=1&count=2", "token-fewer")).get
      status(result) mustBe OK
      val response = contentAsJson(result).as[AgentClientList]
      response.totalCount mustBe 5
      response.clients.size mustBe 2
    }

    "reject invalid pagination" in {
      status(route(application, request("/agent/client-list?start=-1")).get) mustBe BAD_REQUEST
      status(route(application, request("/agent/client-list?count=0")).get) mustBe BAD_REQUEST
    }

    "reject missing and invalid tokens" in {
      status(
        route(application, FakeRequest("GET", "/euvat-stubs/agent/client-list").withHeaders("X-Session-ID" -> "session-test").withCSRFToken).get
      ) mustBe UNAUTHORIZED
      status(route(application, request("/agent/client-list", "invalid")).get) mustBe UNAUTHORIZED
      intercept[UnauthorizedException] {
        status(route(application, request("/agent/client-list", "token-no-credentials")).get)
      }
    }

    "bind the real auth connector" in {
      val realApplication = GuiceApplicationBuilder()
        .disable(classOf[uk.gov.hmrc.mongo.play.PlayMongoModule])
        .build()
      try {
        realApplication.injector.instanceOf[AgentClientListController] mustBe a[AgentClientListController]
      } finally {
        await(realApplication.stop())
      }
    }
  }
}
