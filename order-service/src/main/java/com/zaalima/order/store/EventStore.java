package com.zaalima.order.store;

import com.zaalima.order.command.OrderCommand;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

// Append-only event store: one JSON line per order command, kept in a file
@Component
public class EventStore {

    private final Path file;
    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    // The file location comes from application.properties (with a default)
    public EventStore(@Value("${order.event-store.path:data/order-events.jsonl}") String path) {
        this.file = Path.of(path);
    }

    // Adds one command at the end of the file; existing lines are never changed
    public synchronized void append(OrderCommand command) {
        try {
            Path parent = file.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            String line = jsonMapper.writeValueAsString(command) + System.lineSeparator();
            Files.writeString(file, line, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not append order event", e);
        }
    }

    // Reads every stored command in the order it was written (used at startup)
    public synchronized List<OrderCommand> readAll() {
        if (!Files.exists(file)) {
            return List.of();
        }
        try {
            List<OrderCommand> commands = new ArrayList<>();
            for (String line : Files.readAllLines(file)) {
                if (!line.isBlank()) {
                    commands.add(jsonMapper.readValue(line, OrderCommand.class));
                }
            }
            return commands;
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read order events", e);
        }
    }
}
