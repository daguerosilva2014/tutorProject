package com.academia.dto.response;

import java.time.Instant;
import java.util.UUID;

public record StudentHistoryItem(String type, Instant occurredAt, UUID entityId, String title, String detail) {
}
