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

package uk.gov.hmrc.apigatekeeperorganisationfrontend.services

import scala.concurrent.ExecutionContext.Implicits.global

import uk.gov.hmrc.http.HeaderCarrier

import uk.gov.hmrc.apiplatform.modules.common.domain.models.OrganisationId
import uk.gov.hmrc.apiplatform.modules.common.utils.FixedClock
import uk.gov.hmrc.apiplatform.modules.organisations.domain.models.OrganisationName
import uk.gov.hmrc.apiplatform.modules.tpd.core.dto.GetRegisteredOrUnregisteredUsersResponse
import uk.gov.hmrc.apigatekeeperorganisationfrontend.mocks.connectors.{OrganisationConnectorMockModule, TpdConnectorMockModule, TpoConnectorMockModule}
import uk.gov.hmrc.apigatekeeperorganisationfrontend.services.OrganisationService.OrganisationDeleted
import uk.gov.hmrc.apigatekeeperorganisationfrontend.{AsyncHmrcSpec, OrganisationFixtures}

class OrganisationServiceSpec extends AsyncHmrcSpec with OrganisationConnectorMockModule with TpdConnectorMockModule with TpoConnectorMockModule {

  trait Setup extends FixedClock with OrganisationFixtures {
    given HeaderCarrier = HeaderCarrier()
    val underTest       = new OrganisationService(OrganisationConnectorMock.aMock, TpdConnectorMock.aMock, TpoConnectorMock.aMock)
  }

  "searchOrganisations" should {
    "fetch all organisations" in new Setup {
      OrganisationConnectorMock.SearchOrganisations.willReturn(List(standardOrg))
      val result = await(underTest.searchOrganisations(Seq.empty))
      result shouldBe List(standardOrg)
      OrganisationConnectorMock.SearchOrganisations.verifyCalled(Seq.empty)
    }

    "fetch organisations matching the given criteria" in new Setup {
      OrganisationConnectorMock.SearchOrganisations.willReturn(List(standardOrg))
      val result = await(underTest.searchOrganisations(Seq("organisationName" -> standardOrg.organisationName.value)))
      result shouldBe List(standardOrg)
      OrganisationConnectorMock.SearchOrganisations.verifyCalled(Seq("organisationName" -> standardOrg.organisationName.value))
    }

    "return empty list when no organisations match" in new Setup {
      OrganisationConnectorMock.SearchOrganisations.willReturn(List.empty)
      val result = await(underTest.searchOrganisations(Seq("organisationName" -> standardOrg.organisationName.value)))
      result shouldBe List.empty
    }
  }

  "fetchWithAllDetails" should {
    "fetch org with users" in new Setup {
      OrganisationConnectorMock.FetchOrganisation.willReturn(standardOrg)
      TpdConnectorMock.GetRegisteredOrUnregisteredUsers.willReturn(GetRegisteredOrUnregisteredUsersResponse(orgMembers))
      TpdConnectorMock.FetchDevelopers.willReturn(orgUserDetails)
      TpoConnectorMock.FindApplicationsForOrganisation.willReturn(standardApp)
      val result = await(underTest.fetchWithAllDetails(standardOrg.id))
      result.value shouldBe extendedOrg
    }

    "handles no org" in new Setup {
      OrganisationConnectorMock.FetchOrganisation.fails()
      val result = await(underTest.fetchWithAllDetails(standardOrg.id))
      result shouldBe Left("Organisation not found")
    }
  }

  "deleteOrganisations" should {
    "delete organisation successfully" in new Setup {
      val orgId = OrganisationId.random
      OrganisationConnectorMock.FetchOrganisation.willReturn(standardOrg)
      TpoConnectorMock.FindApplicationsForOrganisation.willReturnNone()
      OrganisationConnectorMock.DeleteOrganisation.willReturn(orgId, true)

      val result = await(underTest.deleteOrganisation(orgId))

      result shouldBe Right(OrganisationDeleted(OrganisationName("Example"), true))
      OrganisationConnectorMock.DeleteOrganisation.verifyCalled(orgId)
    }

    "delete organisation fails when applications are found" in new Setup {
      val orgId = OrganisationId.random
      OrganisationConnectorMock.FetchOrganisation.willReturn(standardOrg)
      TpoConnectorMock.FindApplicationsForOrganisation.willReturn(standardApp)

      val result = await(underTest.deleteOrganisation(orgId))

      result shouldBe Left("There are applications associated with this organisation")
      OrganisationConnectorMock.DeleteOrganisation.verifyNotCalled(orgId)
    }

    "delete organisation fails when org not found" in new Setup {
      val orgId = OrganisationId.random
      OrganisationConnectorMock.FetchOrganisation.fails()

      val result = await(underTest.deleteOrganisation(orgId))

      result shouldBe Left("Organisation not found")
      OrganisationConnectorMock.DeleteOrganisation.verifyNotCalled(orgId)
    }

    "delete organisation fails when delete fails" in new Setup {
      val orgId = OrganisationId.random
      OrganisationConnectorMock.FetchOrganisation.willReturn(standardOrg)
      TpoConnectorMock.FindApplicationsForOrganisation.willReturnNone()
      OrganisationConnectorMock.DeleteOrganisation.fails(orgId)

      val result = await(underTest.deleteOrganisation(orgId))

      result shouldBe Left("Error deleting org")
    }

    "delete organisation returns delete result" in new Setup {
      val orgId = OrganisationId.random
      OrganisationConnectorMock.FetchOrganisation.willReturn(standardOrg)
      TpoConnectorMock.FindApplicationsForOrganisation.willReturnNone()
      OrganisationConnectorMock.DeleteOrganisation.willReturn(orgId, false)

      val result = await(underTest.deleteOrganisation(orgId))

      result shouldBe Right(OrganisationDeleted(OrganisationName("Example"), false))
      OrganisationConnectorMock.DeleteOrganisation.verifyCalled(orgId)
    }
  }
}
