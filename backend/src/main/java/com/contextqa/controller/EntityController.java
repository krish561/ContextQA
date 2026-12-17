package com.contextqa.controller;

import com.contextqa.service.EntityIndex;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/documents/{id}/entities")
@RequiredArgsConstructor
public class EntityController {
    private final EntityIndex index;

    @GetMapping
    public List<EntityIndex.Summary> list(@PathVariable UUID id) {
        return index.list(id);
    }

    @PostMapping
    public EntityIndex.Stats rebuild(@PathVariable UUID id) {
        return index.rebuild(id);
    }
}
