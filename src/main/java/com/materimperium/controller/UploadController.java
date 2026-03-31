package com.materimperium.controller;

import com.materimperium.model.FileUpload;
import com.materimperium.repository.FileUploadRepository;
import com.materimperium.service.FileProcessingService;
import com.materimperium.service.FileValidationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * POST /upload
 * Apenas usuários com perfil ENVIO podem acessar.
 *
 * Realiza validação de cabeçalho e, se válido, inicia processamento em background.
 */
@RestController
public class UploadController {

    private static final Logger log = LoggerFactory.getLogger(UploadController.class);

    private final FileValidationService validationService;
    private final FileProcessingService processingService;
    private final FileUploadRepository fileUploadRepository;

    public UploadController(FileValidationService validationService,
                            FileProcessingService processingService,
                            FileUploadRepository fileUploadRepository) {
        this.validationService = validationService;
        this.processingService = processingService;
        this.fileUploadRepository = fileUploadRepository;
    }

    @PostMapping("/upload")
    public ResponseEntity<?> upload(@RequestParam("file") MultipartFile file) {
        log.info("Recebendo upload: {}", file.getOriginalFilename());

        String validationError = validationService.validate(file);
        if (validationError != null) {
            Map<String, String> error = new LinkedHashMap<>();
            error.put("error", "VALIDACAO_FALHOU");
            error.put("message", validationError);
            return ResponseEntity.badRequest().body(error);
        }

        FileUpload upload = new FileUpload(file.getOriginalFilename());
        fileUploadRepository.save(upload);

        try {
            Path tempFile = processingService.saveToTemp(file, upload.getId());
            processingService.processAsync(upload.getId(), tempFile);

        } catch (Exception e) {
            log.error("Erro ao iniciar processamento", e);
            upload.setStatus(FileUpload.Status.FINALIZADO_COM_ERROS);
            upload.setErrorMessage("Erro ao salvar arquivo: " + e.getMessage());
            fileUploadRepository.save(upload);

            Map<String, String> error = new LinkedHashMap<>();
            error.put("error", "ERRO_INTERNO");
            error.put("message", "Erro ao iniciar processamento do arquivo.");
            return ResponseEntity.internalServerError().body(error);
        }

        Map<String, String> response = new LinkedHashMap<>();
        response.put("id", upload.getId());
        response.put("status", upload.getStatus().name());
        response.put("message", "Arquivo recebido com sucesso. Use o ID para acompanhar o progresso.");

        return ResponseEntity.accepted().body(response);
    }
}
