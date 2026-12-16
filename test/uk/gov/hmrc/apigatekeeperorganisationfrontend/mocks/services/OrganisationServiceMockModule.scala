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

package uk.gov.hmrc.apigatekeeperorganisationfrontend.mocks.services

import scala.concurrent.Future

import org.mockito.{ArgumentMatchersSugar, MockitoSugar}

import uk.gov.hmrc.apiplatform.modules.common.domain.models.OrganisationId
import uk.gov.hmrc.apiplatform.modules.organisations.domain.models.{Organisation, OrganisationName}
import uk.gov.hmrc.apigatekeeperorganisationfrontend.models.OrganisationWithAllMembersDetailsAndApplications
import uk.gov.hmrc.apigatekeeperorganisationfrontend.services.OrganisationService
import uk.gov.hmrc.apigatekeeperorganisationfrontend.services.OrganisationService.OrganisationDeleted

trait OrganisationServiceMockModule extends MockitoSugar with ArgumentMatchersSugar {

  object OrganisationServiceMock {
    val aMock = mock[OrganisationService]

    object SearchOrganisations {
      def succeed(organisations: List[Organisation]) = when(aMock.searchOrganisations(*)(using *)).thenReturn(Future.successful(organisations))

      def verifyCalled(params: Seq[(String, String)]) = verify(aMock).searchOrganisations(eqTo(params))(using *)
    }

    object Fetch {
      def succeed(id: OrganisationId, org: Organisation) = when(aMock.fetch(eqTo(id))(*)).thenReturn(Future.successful(Some(org)))
      def fails()                                        = when(aMock.fetch(*[OrganisationId])(*)).thenReturn(Future.successful(None))
    }

    object FetchWithAllMembersDetails {
      def succeed(org: OrganisationWithAllMembersDetailsAndApplications) = when(aMock.fetchWithAllDetails(*[OrganisationId])(*)).thenReturn(Future.successful(Right(org)))
      def fails()                                                        = when(aMock.fetchWithAllDetails(*[OrganisationId])(*)).thenReturn(Future.successful(Left("Organisation not found")))
    }

    object DeleteOrganisation {

      def succeed(id: OrganisationId) =
        when(aMock.deleteOrganisation(eqTo(id))(*)).thenReturn(Future.successful(Right(OrganisationDeleted(OrganisationName("Org name"), true))))
      def notFound()                  = when(aMock.deleteOrganisation(*[OrganisationId])(*)).thenReturn(Future.successful(Right(OrganisationDeleted(OrganisationName("Org name"), false))))
      def fails()                     = when(aMock.deleteOrganisation(*[OrganisationId])(*)).thenReturn(Future.successful(Left("Organisation not found")))
    }
  }
}
