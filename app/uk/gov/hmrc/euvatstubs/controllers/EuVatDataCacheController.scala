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
import uk.gov.hmrc.euvatstubs.models.responses.TradersKnownFacts
import uk.gov.hmrc.play.bootstrap.backend.controller.BackendController

import java.time.LocalDateTime
import javax.inject.{Inject, Singleton}

@Singleton
class EuVatDataCacheController @Inject() (cc: ControllerComponents) extends BackendController(cc) with Logging:

  private def knownFactsResponse(vrn: String,
                                 tradeClass: String,
                                 regDate: Option[LocalDateTime] = None,
                                 deRegDate: Option[LocalDateTime] = None,
                                 traderName: String = "TestData",
                                 singleMarketIndicator: Option[Int] = None,
                                 missingTraderIndicator: String = "N"
                                ): TradersKnownFacts = TradersKnownFacts(
    vatRegNumber           = vrn.toUpperCase.stripPrefix("GB").toIntOption.getOrElse(0),
    traderName             = traderName,
    addressLine1           = "Line 1",
    addressLine2           = "Line 2",
    addressLine3           = "Line 3",
    addressLine4           = "Line 4",
    addressLine5           = "Line 5",
    postCode               = "NE3 9TG",
    tradeClass             = tradeClass,
    dateOfRegistration     = regDate,
    dateOfDeregistration   = deRegDate,
    singleMarketIndicator  = singleMarketIndicator,
    missingTraderIndicator = missingTraderIndicator
  )

  def getTraderByVrn(vrn: String): Action[AnyContent] = Action { implicit request =>
    logger.info(s"Stub: returning known facts for VRN: $vrn")

    val response = if (vrn.endsWith("101")) {
      knownFactsResponse(vrn, "7020", singleMarketIndicator = Some(1))
    } else if (vrn.endsWith("102")) {
      knownFactsResponse(vrn, "7020", traderName = "helpdeskvrn01", singleMarketIndicator = Some(1))
    } else if (vrn.endsWith("103")) {
      knownFactsResponse(vrn, "7020", singleMarketIndicator = Some(1), missingTraderIndicator = "Y") // F7.4(f) missing trader
    } else if (vrn.endsWith("111")) {
      knownFactsResponse(vrn, "1111")
    } else if (vrn.endsWith("999")) {
      knownFactsResponse(vrn, "9999", Some(LocalDateTime.of(2025, 5, 1, 0, 0, 0, 0)))
    } else if (vrn.endsWith("888")) {
      knownFactsResponse(vrn, "8888", deRegDate = Some(LocalDateTime.of(2025, 8, 31, 23, 59, 59, 999999999)))
    } else if (vrn.endsWith("222")) {
      knownFactsResponse(vrn, "2222", Some(LocalDateTime.of(2024, 1, 1, 0, 0, 0, 0)), Some(LocalDateTime.of(2024, 12, 31, 23, 59, 59, 999999999)))
    } else if (vrn.endsWith("002")) {
      knownFactsResponse(vrn, "0002", Some(LocalDateTime.of(2024, 1, 1, 0, 0, 0, 0)), Some(LocalDateTime.of(2099, 12, 31, 23, 59, 59, 999999999)))
    } else if (vrn.endsWith("004")) {
      knownFactsResponse(vrn, "4444", Some(LocalDateTime.of(2026, 5, 1, 0, 0, 0, 0)), Some(LocalDateTime.of(2026, 7, 31, 23, 59, 59, 999999999)))
    } else if (vrn.endsWith("777")) {
      knownFactsResponse(vrn, "7777", Some(LocalDateTime.of(2020, 1, 1, 0, 0, 0, 0)), Some(LocalDateTime.of(2099, 12, 31, 23, 59, 59, 999999999)))
    } else {
      knownFactsResponse(vrn, "7020", Some(LocalDateTime.of(2025, 1, 1, 0, 0, 0, 0)))
    }

    Ok(Json.toJson(response))
  }
