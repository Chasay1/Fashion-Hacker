package com.fashionhacker;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class ClosetRepository {
    private final Path closetFile;
    private final ObjectMapper mapper;

    public ClosetRepository(Path closetFile, ObjectMapper mapper) {
        this.closetFile = closetFile;
        this.mapper = mapper;
    }

    public List<ClothingItem> load() throws IOException {
        if (!Files.exists(closetFile)) {
            return new ArrayList<>();
        }
        return mapper.readValue(closetFile.toFile(), new TypeReference<List<ClothingItem>>() {});
    }

    public void save(List<ClothingItem> items) throws IOException {
        Files.createDirectories(closetFile.toAbsolutePath().getParent());
        mapper.writerWithDefaultPrettyPrinter().writeValue(closetFile.toFile(), items);
    }
}
