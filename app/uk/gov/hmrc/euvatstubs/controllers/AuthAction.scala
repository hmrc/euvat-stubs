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

import play.api.mvc.{ActionBuilder, AnyContent, BodyParsers, Request, Result, Results, WrappedRequest}
import uk.gov.hmrc.auth.core.{AuthConnector, AuthorisationException, AuthorisedFunctions, NoActiveSession}
import uk.gov.hmrc.auth.core.retrieve.v2.Retrievals
import uk.gov.hmrc.http.HeaderCarrier
import uk.gov.hmrc.play.http.HeaderCarrierConverter

import javax.inject.{Inject, Singleton}
import scala.concurrent.{ExecutionContext, Future}

class AgentRequest[A](val credId: Option[String], request: Request[A]) extends WrappedRequest[A](request)

@Singleton
class AuthAction @Inject() (
  val authConnector: AuthConnector,
  val parser: BodyParsers.Default
)(implicit val executionContext: ExecutionContext)
    extends ActionBuilder[AgentRequest, AnyContent]
    with AuthorisedFunctions {

  override def invokeBlock[A](request: Request[A], block: AgentRequest[A] => Future[Result]): Future[Result] = {
    implicit val hc: HeaderCarrier = HeaderCarrierConverter.fromRequest(request)
    authorised()
      .retrieve(Retrievals.credentials) { credentials =>
        block(new AgentRequest(credentials.map(_.providerId), request))
      }
      .recover {
        case _: NoActiveSession        => Results.Unauthorized
        case _: AuthorisationException => Results.Forbidden
      }
  }
}
