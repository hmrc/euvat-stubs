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

import play.api.libs.json.Json
import play.api.mvc.{Action, AnyContent, ControllerComponents}
import uk.gov.hmrc.euvatstubs.models.responses.{AgentClient, AgentClientList}
import uk.gov.hmrc.play.bootstrap.backend.controller.BackendController

import javax.inject.{Inject, Singleton}

@Singleton
class AgentClientListController @Inject() (cc: ControllerComponents) extends BackendController(cc):

  private val clients: List[AgentClient] = List.tabulate(21) { index =>
    val number = index + 1
    if (number == 1) {
      AgentClient(Some("Example Ltd"), "012345678", Some("reference"))
    } else {
      AgentClient(
        clientName            = Some(s"${('A'.toInt + index).toChar} Company Ltd"),
        vatRegistrationNumber = f"${100000000 + number}%09d",
        clientReference       = if (number % 3 == 0) None else Some(s"ref-$number")
      )
    }
  }

  def getAllClients(start: Int, count: Int): Action[AnyContent] = Action { _ =>
    if (start < 0 || count <= 0) {
      BadRequest(Json.obj("error" -> "start must be non-negative and count must be positive"))
    } else {
      val page = clients.slice(start, start + count)
      Ok(Json.toJson(AgentClientList(page, clients.size)))
    }
  }
