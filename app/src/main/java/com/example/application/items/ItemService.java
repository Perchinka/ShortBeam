package com.example.application.items;

import com.example.domain.item.Item;
import com.example.domain.item.ItemRepository;
import com.example.infrastructure.db.UnitOfWork;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class ItemService {
    private final ItemRepository repository;
    private final UnitOfWork.Factory uowFactory;

    public ItemService(ItemRepository repository, UnitOfWork.Factory uowFactory) {
        this.repository = repository;
        this.uowFactory = uowFactory;
    }

    public Item create(String name, String description) {
        UUID id = UUID.randomUUID();
        Item item = new Item(id, name, description, Instant.now());
        return uowFactory.withTransaction(uow -> {
            repository.insert(uow.getConnection(), item);
            return item;
        });
    }

    public Optional<Item> get(UUID id) {
        return uowFactory.withTransaction(uow -> repository.findById(uow.getConnection(), id));
    }

    public List<Item> list() {
        return uowFactory.withTransaction(uow -> repository.findAll(uow.getConnection()));
    }

    public Optional<Item> update(UUID id, String name, String description) {
        return uowFactory.withTransaction(uow -> {
            Optional<Item> existing = repository.findById(uow.getConnection(), id);
            existing.ifPresent(it -> repository.update(uow.getConnection(), new Item(it.getId(), name, description, it.getCreatedAt())));
            return existing.map(it -> new Item(it.getId(), name, description, it.getCreatedAt()));
        });
    }

    public boolean delete(UUID id) {
        return uowFactory.withTransaction(uow -> {
            Optional<Item> existing = repository.findById(uow.getConnection(), id);
            existing.ifPresent(it -> repository.delete(uow.getConnection(), id));
            return existing.isPresent();
        });
    }
}


