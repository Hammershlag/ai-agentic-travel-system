package com.travelaide.subscription;

import java.util.Objects;
import lombok.CustomLog;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@CustomLog
@Component
public class SubscriptionClient {

  private final RestTemplate restTemplate;

  @Value("${subscription.base-url}")
  private String subscriptionBaseUrl;

  @Value("${auth.api-key}")
  private String authApiKey;

  public SubscriptionClient(RestTemplate restTemplate) {
    this.restTemplate = restTemplate;
  }

  public EntitlementResponse checkEntitlement(String userId) {
    String url = subscriptionBaseUrl + "/internal/entitlement/" + userId;
    HttpHeaders headers = new HttpHeaders();
    headers.set("X-Service-Key", authApiKey);
    ResponseEntity<EntitlementResponse> response =
        restTemplate.exchange(
            url, HttpMethod.GET, new HttpEntity<>(headers), EntitlementResponse.class);
    return Objects.requireNonNull(response.getBody());
  }

  public void recordUsage(String userId) {
    String url = subscriptionBaseUrl + "/internal/usage/" + userId + "/conversation";
    HttpHeaders headers = new HttpHeaders();
    headers.set("X-Service-Key", authApiKey);
    restTemplate.exchange(url, HttpMethod.POST, new HttpEntity<>(headers), Void.class);
  }
}
