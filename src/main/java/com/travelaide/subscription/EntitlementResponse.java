package com.travelaide.subscription;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class EntitlementResponse {
  private boolean allowed;
  private String planName;
  private UsageStats usage;
  private String denialReason;
}
