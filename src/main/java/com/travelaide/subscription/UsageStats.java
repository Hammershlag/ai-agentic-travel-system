package com.travelaide.subscription;

import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class UsageStats {
  private long conversationsToday;
  private long conversationsTotal;
  private Long dailyLimit;
  private Long totalLimit;
  private LocalDateTime expiresAt;
}
