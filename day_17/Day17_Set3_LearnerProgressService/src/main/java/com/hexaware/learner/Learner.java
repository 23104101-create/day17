package com.hexaware.learner;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record Learner(int learnerId, String learnerName, String email,
                      String courseName, BigDecimal progressPercent,
                      LocalDateTime updatedAt) { }
