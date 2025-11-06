package com.example.api;

import com.example.application.items.ItemService;
import com.example.domain.item.Item;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.javalin.Javalin;
import io.javalin.http.HttpStatus;
import io.javalin.openapi.*;

import java.util.Optional;
import java.util.UUID;

public final class ItemRoutes {
    private final ItemService service;
    private final ObjectMapper mapper;

    public ItemRoutes(ItemService service, ObjectMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    public void register(Javalin app) {
        app.post("/api/items", this::createItem);
        app.get("/api/items/{id}", this::getItem);
        app.get("/api/items", this::listItems);
        app.put("/api/items/{id}", this::updateItem);
        app.delete("/api/items/{id}", this::deleteItem);
    }

    @OpenApi(
        path = "/api/items",
        methods = {HttpMethod.POST},
        requestBody = @OpenApiRequestBody(content = {@OpenApiContent(from = CreateItemRequest.class)}),
        responses = {
            @OpenApiResponse(status = "201", content = {@OpenApiContent(from = ItemResponse.class)}),
            @OpenApiResponse(status = "400")
        }
    )
    public void createItem(io.javalin.http.Context ctx) throws Exception {
        CreateItemRequest req = mapper.readValue(ctx.body(), CreateItemRequest.class);
        if (req == null || req.name == null || req.name.isBlank()) {
            ctx.status(HttpStatus.BAD_REQUEST);
            return;
        }
        Item created = service.create(req.name, req.description);
        ctx.json(ItemResponse.from(created)).status(HttpStatus.CREATED);
    }

    @OpenApi(
        path = "/api/items/{id}",
        methods = {HttpMethod.GET},
        pathParams = {@OpenApiParam(name = "id", type = String.class, required = true)},
        responses = {
            @OpenApiResponse(status = "200", content = {@OpenApiContent(from = ItemResponse.class)}),
            @OpenApiResponse(status = "404")
        }
    )
    public void getItem(io.javalin.http.Context ctx) {
        UUID id = UUID.fromString(ctx.pathParam("id"));
        Optional<Item> item = service.get(id);
        if (item.isPresent()) ctx.json(ItemResponse.from(item.get()));
        else ctx.status(HttpStatus.NOT_FOUND);
    }

    @OpenApi(
        path = "/api/items",
        methods = {HttpMethod.GET},
        responses = {
            @OpenApiResponse(status = "200", content = {@OpenApiContent(from = ItemResponse[].class)})
        }
    )
    public void listItems(io.javalin.http.Context ctx) {
        ctx.json(service.list().stream().map(ItemResponse::from).toList());
    }

    @OpenApi(
        path = "/api/items/{id}",
        methods = {HttpMethod.PUT},
        pathParams = {@OpenApiParam(name = "id", type = String.class, required = true)},
        requestBody = @OpenApiRequestBody(content = {@OpenApiContent(from = UpdateItemRequest.class)}),
        responses = {
            @OpenApiResponse(status = "200", content = {@OpenApiContent(from = ItemResponse.class)}),
            @OpenApiResponse(status = "404")
        }
    )
    public void updateItem(io.javalin.http.Context ctx) throws Exception {
        UUID id = UUID.fromString(ctx.pathParam("id"));
        UpdateItemRequest req = mapper.readValue(ctx.body(), UpdateItemRequest.class);
        Optional<Item> updated = service.update(id, req.name, req.description);
        if (updated.isPresent()) ctx.json(ItemResponse.from(updated.get()));
        else ctx.status(HttpStatus.NOT_FOUND);
    }

    @OpenApi(
        path = "/api/items/{id}",
        methods = {HttpMethod.DELETE},
        pathParams = {@OpenApiParam(name = "id", type = String.class, required = true)},
        responses = {
            @OpenApiResponse(status = "204"),
            @OpenApiResponse(status = "404")
        }
    )
    public void deleteItem(io.javalin.http.Context ctx) {
        UUID id = UUID.fromString(ctx.pathParam("id"));
        boolean ok = service.delete(id);
        if (ok) ctx.status(HttpStatus.NO_CONTENT);
        else ctx.status(HttpStatus.NOT_FOUND);
    }

    public static final class ItemResponse {
        public String id;
        public String name;
        public String description;
        public String createdAt;

        public static ItemResponse from(Item i) {
            ItemResponse r = new ItemResponse();
            r.id = i.getId().toString();
            r.name = i.getName();
            r.description = i.getDescription();
            r.createdAt = i.getCreatedAt().toString();
            return r;
        }
    }

    public static final class CreateItemRequest {
        public String name;
        public String description;
    }

    public static final class UpdateItemRequest {
        public String name;
        public String description;
    }
}


