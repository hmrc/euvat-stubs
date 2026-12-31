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

import play.api.Logging
import play.api.libs.json.Json
import play.api.mvc.{Action, AnyContent, ControllerComponents}
import uk.gov.hmrc.euvatstubs.actions.AuthAction
import uk.gov.hmrc.play.bootstrap.backend.controller.BackendController

import javax.inject.{Inject, Singleton}

@Singleton
class AgentClientSearchController @Inject() (authorise: AuthAction, cc: ControllerComponents)
    extends BackendController(cc)
    with Logging:

  private def clientList(clientName: String, vrn: String, reference: String) =
    Json.obj(
      "clients" -> Json.arr(
        Json.obj(
          "clientName"             -> clientName,
          "vatRegistrationNumber" -> vrn,
          "clientReference"        -> reference
        )
      ),
      "totalCount" -> 1
    )

  def searchClients(
    name: Option[String],
    vrn: Option[String],
    agentRef: Option[String],
    start: Int,
    count: Int,
    sort: Int,
    order: String
  ): Action[AnyContent] =
    authorise { implicit request =>
      val criteria = List(name, vrn, agentRef).flatten
      val validSort = sort >= 0 && sort <= 2
      val validOrder = Set("ASC", "DESC").contains(order)

      if (!Set("AgentRefNo", "VATAgentRefNo").contains(request.identifierName))
        Forbidden(Json.obj("error" -> "Agent access required"))
      else if (criteria.size != 1 || criteria.headOption.exists(_.trim.isEmpty))
        BadRequest(Json.obj("error" -> "Provide exactly one non-empty search criterion"))
      else if (start < 0 || count <= 0 || !validSort || !validOrder)
        BadRequest(Json.obj("error" -> "Invalid pagination or sort parameters"))
      else
        (name, vrn, agentRef) match {
          case (Some(value), None, None) if value.trim.nonEmpty =>
            logger.info("Stub: returning EU VAT agent client search results")
            Ok(clientList(value.trim, "012345678", "agent-reference"))
          case (None, Some(value), None) if value.matches("[0-9]{1,38}") =>
            logger.info("Stub: returning EU VAT agent client search results")
            Ok(clientList("Example Ltd", value, "agent-reference"))
          case (None, None, Some(value)) if value.trim.nonEmpty =>
            logger.info("Stub: returning EU VAT agent client search results")
            Ok(clientList("Example Ltd", "012345678", value.trim))
          case _ =>
            BadRequest(Json.obj("error" -> "Provide exactly one non-empty name, numeric vrn, or agentRef"))
        }
    }
