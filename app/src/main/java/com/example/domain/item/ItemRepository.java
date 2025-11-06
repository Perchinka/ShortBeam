package com.example.domain.item;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ItemRepository {
    void insert(Connection connection, Item item);
    Optional<Item> findById(Connection connection, UUID id);
    List<Item> findAll(Connection connection);
    void update(Connection connection, Item item);
    void delete(Connection connection, UUID id);
}


