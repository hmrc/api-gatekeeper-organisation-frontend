/*
 * Copyright 2024 HM Revenue & Customs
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

package uk.gov.hmrc.apigatekeeperorganisationfrontend.mocks.connectors

import scala.concurrent.Future

import org.mockito.{ArgumentMatchersSugar, MockitoSugar}

import uk.gov.hmrc.apiplatform.modules.applications.core.domain.models.ApplicationWithCollaborators
import uk.gov.hmrc.apiplatform.modules.common.domain.models.OrganisationId
import uk.gov.hmrc.apigatekeeperorganisationfrontend.connectors.ThirdPartyOrchestratorConnector
import uk.gov.hmrc.apigatekeeperorganisationfrontend.models.ApplicationsByAnswer

trait TpoConnectorMockModule extends MockitoSugar with ArgumentMatchersSugar {

  object TpoConnectorMock {
    val aMock = mock[ThirdPartyOrchestratorConnector]

    object FetchApplicationsByAnswer {
      def willReturn(results: List[ApplicationsByAnswer]) = when(aMock.fetchApplicationsByAnswer(*)(using *)).thenReturn(Future.successful(results))
    }

    object FindApplicationsForOrganisation {
      def willReturn(result: ApplicationWithCollaborators) = when(aMock.findApplicationsForOrganisation(*[OrganisationId])(using *)).thenReturn(Future.successful(List(result)))
      def willReturnNone()                                 = when(aMock.findApplicationsForOrganisation(*[OrganisationId])(using *)).thenReturn(Future.successful(List.empty))
    }
  }
}
