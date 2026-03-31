package com.materimperium.controller;

import com.materimperium.service.SummaryService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Optional;

/**
 * GET /progress/{id}
 * Usuários com perfil ENVIO e CONSULTA podem acessar.
 *
 * Retorna o progresso do processamento do arquivo.
 */
@RestController
public class ProgressController {

    private final SummaryService summaryService;

    public ProgressController(SummaryService summaryService) {
        this.summaryService = summaryService;
    }

    @GetMapping("/progress/{id}")
    public ResponseEntity<?> getProgress(@PathVariable String id) {
        Optional<Map<String, Object>> progress = summaryService.getProgress(id);

        if (progress.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(progress.get());
    }
}
