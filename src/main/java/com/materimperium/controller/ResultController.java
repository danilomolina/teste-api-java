package com.materimperium.controller;

import com.materimperium.service.SummaryService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * GET /result/{id}
 * Apenas usuários com perfil CONSULTA podem acessar.
 *
 * Retorna o resultado do processamento com o resumo de registros.
 * Se ainda estiver em processamento, retorna erro 409 (Conflict).
 */
@RestController
public class ResultController {

    private final SummaryService summaryService;

    public ResultController(SummaryService summaryService) {
        this.summaryService = summaryService;
    }

    @GetMapping("/result/{id}")
    public ResponseEntity<?> getResult(@PathVariable String id) {
        try {
            Map<String, Object> result = summaryService.getResult(id);

            if (result == null) {
                return ResponseEntity.notFound().build();
            }

            return ResponseEntity.ok(result);

        } catch (IllegalStateException e) {
            if ("EM_PROCESSAMENTO".equals(e.getMessage())) {
                Map<String, String> error = new LinkedHashMap<>();
                error.put("error", "EM_PROCESSAMENTO");
                error.put("message", "O arquivo ainda está sendo processado. Tente novamente mais tarde.");
                return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
            }
            throw e;
        }
    }
}
