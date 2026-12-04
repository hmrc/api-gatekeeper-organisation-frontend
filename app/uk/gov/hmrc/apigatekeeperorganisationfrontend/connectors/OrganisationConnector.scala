/*
 * Copyright 2025 HM Revenue & Customs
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

package uk.gov.hmrc.apigatekeeperorganisationfrontend.connectors

import scala.concurrent.{ExecutionContext, Future}

import com.google.inject.{Inject, Singleton}

import play.api.libs.json.{JsValue, Json, OFormat, Writes}
import play.api.libs.ws.writeableOf_JsValue
import uk.gov.hmrc.http.*
import uk.gov.hmrc.http.HttpReads.Implicits.*
import uk.gov.hmrc.http.client.HttpClientV2

import uk.gov.hmrc.apiplatform.modules.common.domain.models.{OrganisationId, UserId}
import uk.gov.hmrc.apiplatform.modules.organisations.domain.models.{Organisation, OrganisationName}
import uk.gov.hmrc.apiplatform.modules.organisations.submissions.domain.models.*
import uk.gov.hmrc.apiplatform.modules.organisations.submissions.domain.models.Submission.given
import uk.gov.hmrc.apigatekeeperorganisationfrontend.models.CompaniesHouseCompanyProfile

@Singleton
class OrganisationConnector @Inject() (http: HttpClientV2, config: OrganisationConnector.Config)(using ExecutionContext) {

  import OrganisationConnector.*

  def searchSubmissionReviews(params: Seq[(String, String)])(using HeaderCarrier): Future[List[SubmissionReview]] = {
    http.get(url"${config.serviceBaseUrl}/submission-reviews?$params")
      .execute[List[SubmissionReview]]
  }

  def fetchSubmissionReview(submissionId: SubmissionId)(using HeaderCarrier): Future[Option[SubmissionReview]] = {
    http.get(url"${config.serviceBaseUrl}/submission-review/$submissionId")
      .execute[Option[SubmissionReview]]
  }

  def fetchSubmission(id: SubmissionId)(using HeaderCarrier): Future[Option[ExtendedSubmission]] = {
    http.get(url"${config.serviceBaseUrl}/submission/${id.value}")
      .execute[Option[ExtendedSubmission]]
  }

  def fetchByCompanyNumber(companyNumber: String)(using HeaderCarrier): Future[Option[CompaniesHouseCompanyProfile]] = {
    http.get(url"${config.serviceBaseUrl}/company/${companyNumber}")
      .execute[Option[CompaniesHouseCompanyProfile]]
  }

  def fetchOrganisation(id: OrganisationId)(implicit hc: HeaderCarrier): Future[Option[Organisation]] = {
    http.get(url"${config.serviceBaseUrl}/organisation/${id.value}")
      .execute[Option[Organisation]]
  }

  def approveSubmission(submissionId: SubmissionId, approvedBy: String, comment: Option[String])(using HeaderCarrier): Future[Either[String, Submission]] = {
    import cats.implicits.*
    val failed = (_: UpstreamErrorResponse) => s"Failed to approve submission $submissionId"

    http.post(url"${config.serviceBaseUrl}/submission/$submissionId/approve")
      .withBody(Json.toJson(ApproveSubmissionRequest(approvedBy, comment)))
      .execute[Either[UpstreamErrorResponse, Submission]]
      .map(_.leftMap(failed))
  }

  def declineSubmission(submissionId: SubmissionId, declinedBy: String, comment: String)(using HeaderCarrier): Future[Either[String, Submission]] = {
    import cats.implicits.*
    val failed = (_: UpstreamErrorResponse) => s"Failed to decline submission $submissionId"

    http.post(url"${config.serviceBaseUrl}/submission/$submissionId/decline")
      .withBody(Json.toJson(DeclineSubmissionRequest(declinedBy, comment)))
      .execute[Either[UpstreamErrorResponse, Submission]]
      .map(_.leftMap(failed))
  }

  def updateSubmissionReview(submissionId: SubmissionId, updatedBy: String, comment: String)(using HeaderCarrier): Future[Either[String, SubmissionReview]] = {
    import cats.implicits.*
    val failed = (_: UpstreamErrorResponse) => s"Failed to update submission review $submissionId"

    http.put(url"${config.serviceBaseUrl}/submission-review/$submissionId")
      .withBody(Json.toJson(UpdateSubmissionRequest(updatedBy, comment)))
      .execute[Either[UpstreamErrorResponse, SubmissionReview]]
      .map(_.leftMap(failed))
  }

  def searchOrganisations(params: Seq[(String, String)])(using HeaderCarrier): Future[List[Organisation]] = {
    http.post(url"${config.serviceBaseUrl}/organisations?$params")
      .withBody(Json.toJson(SearchOrganisationRequest(params)))
      .execute[List[Organisation]]
  }

  def fetchAllOrganisationAllowLists()(using HeaderCarrier): Future[List[OrganisationAllowList]] = {
    http.get(url"${config.serviceBaseUrl}/allow-lists")
      .execute[List[OrganisationAllowList]]
  }

  def fetchOrganisationAllowList(userId: UserId)(using HeaderCarrier): Future[Option[OrganisationAllowList]] = {
    http.get(url"${config.serviceBaseUrl}/allow-list/$userId")
      .execute[Option[OrganisationAllowList]]
  }

  def createOrganisationAllowList(userId: UserId, requestedBy: String, organisationName: OrganisationName)(using HeaderCarrier): Future[Either[String, OrganisationAllowList]] = {
    import cats.implicits.*
    val failed = (_: UpstreamErrorResponse) => "Failed to create organisation allow list - check user doesn't already exist in allow list"
    http.post(url"${config.serviceBaseUrl}/allow-list/$userId")
      .withBody(Json.toJson(AddOrganisationAllowListRequest(requestedBy, organisationName)))
      .execute[Either[UpstreamErrorResponse, OrganisationAllowList]]
      .map(_.leftMap(failed))
  }

  def deleteOrganisationAllowList(userId: UserId)(using HeaderCarrier): Future[Either[String, Boolean]] = {
    import cats.implicits.*
    val failed = (_: UpstreamErrorResponse) => "Failed to delete organisation allow list - check user exists in allow list"
    http.delete(url"${config.serviceBaseUrl}/allow-list/$userId")
      .execute[Either[UpstreamErrorResponse, Boolean]]
      .map(_.leftMap(failed))
  }

  def matchBySa(request: SaMatchingRequest)(using HeaderCarrier): Future[JsValue] = {
    http.post(url"${config.serviceBaseUrl}/matching/sa")
      .withBody(Json.toJson(request))
      .execute[JsValue]
  }

  def matchIndividual(request: IndividualMatchingRequest)(using HeaderCarrier): Future[JsValue] = {
    http.post(url"${config.serviceBaseUrl}/matching/individual")
      .withBody(Json.toJson(request))
      .execute[JsValue]
  }

  def deleteOrganisation(organisationId: OrganisationId)(using HeaderCarrier): Future[Either[String, Boolean]] = {
    import cats.implicits.*
    val failed = (_: UpstreamErrorResponse) => "Failed to delete organisation"
    http.delete(url"${config.serviceBaseUrl}/organisation/$organisationId")
      .execute[Either[UpstreamErrorResponse, Boolean]]
      .map(_.leftMap(failed))
  }
}

object OrganisationConnector {
  case class Config(serviceBaseUrl: String)

  case class ApproveSubmissionRequest(approvedBy: String, comment: Option[String])
  given Writes[ApproveSubmissionRequest] = Json.writes[ApproveSubmissionRequest]

  case class DeclineSubmissionRequest(declinedBy: String, comment: String)
  given Writes[DeclineSubmissionRequest] = Json.writes[DeclineSubmissionRequest]

  case class UpdateSubmissionRequest(updatedBy: String, comment: String)
  given Writes[UpdateSubmissionRequest] = Json.writes[UpdateSubmissionRequest]

  case class SearchOrganisationRequest(params: Seq[(String, String)])
  given Writes[SearchOrganisationRequest] = Json.writes[SearchOrganisationRequest]

  case class AddOrganisationAllowListRequest(requestedBy: String, organisationName: OrganisationName)
  given Writes[AddOrganisationAllowListRequest] = Json.writes[AddOrganisationAllowListRequest]

  case class SaMatchingRequest(identifier: SaIdentifier, registryMarker: String)
  given Writes[SaMatchingRequest] = Json.writes[SaMatchingRequest]

  case class SaIdentifier(`type`: String, value: String)
  given Writes[SaIdentifier] = Json.writes[SaIdentifier]

  case class IndividualMatchingRequest(identifier: SaIdentifier, registryMarker: String, excludeDeceased: Boolean)
  given Writes[IndividualMatchingRequest] = Json.writes[IndividualMatchingRequest]
}
