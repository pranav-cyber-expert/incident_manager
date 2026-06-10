package com.pranav.incidentmanager.service;

import com.pranav.incidentmanager.dto.IdentityTeamReferenceDTO;
import com.pranav.incidentmanager.dto.IdentityUserReferenceDTO;
import com.pranav.incidentmanager.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class IdentityReferenceService {

    private static final String INTERNAL_SERVICE_TOKEN_HEADER = "X-Internal-Service-Token";

    private final RestClient restClient;
    private final String identityServiceBaseUrl;
    private final String internalServiceToken;

    public IdentityReferenceService(RestClient restClient,
                                    @Value("${ims.services.identity.base-url}") String identityServiceBaseUrl,
                                    @Value("${ims.security.internal-service-token}") String internalServiceToken) {
        this.restClient = restClient;
        this.identityServiceBaseUrl = identityServiceBaseUrl;
        this.internalServiceToken = internalServiceToken;
    }

    public IdentityTeamReferenceDTO getTeamById(Long id) {
        return restClient.get()
                .uri(identityServiceBaseUrl + "/internal/identity/teams/" + id)
                .header(INTERNAL_SERVICE_TOKEN_HEADER, internalServiceToken)
                .retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, (request, response) -> {
                    throw new ResourceNotFoundException("Assignment group not found in identity-service");
                })
                .body(IdentityTeamReferenceDTO.class);
    }

    public IdentityUserReferenceDTO getUserById(Long id) {
        return restClient.get()
                .uri(identityServiceBaseUrl + "/internal/identity/users/" + id)
                .header(INTERNAL_SERVICE_TOKEN_HEADER, internalServiceToken)
                .retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, (request, response) -> {
                    throw new ResourceNotFoundException("Assignee not found in identity-service");
                })
                .body(IdentityUserReferenceDTO.class);
    }
}
