package app.still;

import java.util.UUID;

public record Prompt(String text, UUID image) {
    public Prompt {
        text = text.strip();
        if (text.isEmpty()) throw new IllegalArgumentException("Write a prompt first.");
    }
}
