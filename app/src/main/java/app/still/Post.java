package app.still;

import java.time.Instant;
import java.util.UUID;

public record Post(UUID id, Instant postedAt, String prompt, UUID image) {}
