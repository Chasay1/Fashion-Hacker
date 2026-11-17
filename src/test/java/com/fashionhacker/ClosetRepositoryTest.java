package com.fashionhacker;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ClosetRepositoryTest {
    @TempDir
    Path tempDir;

    @Test
    void loadsEmptyListWhenFileIsMissing() throws IOException {
        ClosetRepository repo = new ClosetRepository(tempDir.resolve("closet.json"), new ObjectMapper());
        assertEquals(List.of(), repo.load());
    }

    @Test
    void savesAndLoadsClothingItems() throws IOException {
        ClosetRepository repo = new ClosetRepository(tempDir.resolve("nested/closet.json"), new ObjectMapper());
        List<ClothingItem> items = List.of(
                new ClothingItem("Rain jacket", ClothingCategory.OUTERWEAR, 35, 65, true),
                new ClothingItem("Sneakers", ClothingCategory.FOOTWEAR, 45, 80, false));

        repo.save(items);

        assertEquals(items, repo.load());
    }
}
