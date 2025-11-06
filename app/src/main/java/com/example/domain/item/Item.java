package com.example.domain.item;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public final class Item {
    private final UUID id;
    private final String name;
    private final String description;
    private final Instant createdAt;

    public Item(UUID id, String name, String description, Instant createdAt) {
        this.id = Objects.requireNonNull(id);
        this.name = Objects.requireNonNull(name);
        this.description = description;
        this.createdAt = Objects.requireNonNull(createdAt);
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public Instant getCreatedAt() { return createdAt; }

    public Item withName(String newName) {
        return new Item(this.id, newName, this.description, this.createdAt);
    }

    public Item withDescription(String newDescription) {
        return new Item(this.id, this.name, newDescription, this.createdAt);
    }
}


