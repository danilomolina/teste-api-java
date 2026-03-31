package com.materimperium.service;

import com.materimperium.model.FileUpload;
import com.materimperium.model.RecordSummary;
import com.materimperium.repository.FileUploadRepository;
import com.materimperium.repository.RecordSummaryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Processamento assíncrono do arquivo.
 *
 * O arquivo é salvo em disco temporário para economizar memória,
 * processado linha a linha (streaming) para suportar arquivos de até 1GB,
 * e depois removido.
 */
@Service
public class FileProcessingService {

    private static final Logger log = LoggerFactory.getLogger(FileProcessingService.class);

    private static final int BATCH_SIZE = 5000;

    private final FileUploadRepository fileUploadRepository;
    private final RecordSummaryRepository recordSummaryRepository;

    @Value("${app.upload.temp-dir:#{systemProperties['java.io.tmpdir'] + '/materimperium'}}")
    private String tempDir;

    public FileProcessingService(FileUploadRepository fileUploadRepository,
                                  RecordSummaryRepository recordSummaryRepository) {
        this.fileUploadRepository = fileUploadRepository;
        this.recordSummaryRepository = recordSummaryRepository;
    }

    public Path saveToTemp(MultipartFile file, String fileId) throws IOException {
        Path dir = Path.of(tempDir);
        Files.createDirectories(dir);
        Path tempFile = dir.resolve(fileId + ".tmp");
        try (InputStream is = file.getInputStream()) {
            Files.copy(is, tempFile, StandardCopyOption.REPLACE_EXISTING);
        }
        return tempFile;
    }

    @Async("fileProcessingExecutor")
    public void processAsync(String fileId, Path tempFilePath) {
        log.info("Iniciando processamento do arquivo: {}", fileId);

        try {
            long totalLines = countLines(tempFilePath);

            FileUpload upload = fileUploadRepository.findById(fileId).orElseThrow();
            upload.setTotalLines(totalLines);
            fileUploadRepository.save(upload);

            Map<String, Long> recordCounts = new HashMap<>();
            long processedLines = 0;

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(new FileInputStream(tempFilePath.toFile()), StandardCharsets.UTF_8))) {

                String line;
                while ((line = reader.readLine()) != null) {
                    processLine(line, recordCounts);
                    processedLines++;

                    if (processedLines % BATCH_SIZE == 0) {
                        updateProgress(fileId, processedLines);
                    }
                }
            }

            updateProgress(fileId, processedLines);
            saveSummaries(fileId, recordCounts);
            FileUpload finalUpload = fileUploadRepository.findById(fileId).orElseThrow();
            finalUpload.setStatus(FileUpload.Status.FINALIZADO_COM_SUCESSO);
            finalUpload.setProcessedLines(processedLines);
            fileUploadRepository.save(finalUpload);

            log.info("Processamento finalizado com sucesso: {} ({} linhas)", fileId, processedLines);

        } catch (Exception e) {
            log.error("Erro no processamento do arquivo: {}", fileId, e);

            fileUploadRepository.findById(fileId).ifPresent(upload -> {
                upload.setStatus(FileUpload.Status.FINALIZADO_COM_ERROS);
                upload.setErrorMessage(e.getMessage());
                fileUploadRepository.save(upload);
            });

        } finally {
            try {
                Files.deleteIfExists(tempFilePath);
                log.debug("Arquivo temporário removido: {}", tempFilePath);
            } catch (IOException e) {
                log.warn("Falha ao remover arquivo temporário: {}", tempFilePath, e);
            }
        }
    }

    private void processLine(String line, Map<String, Long> recordCounts) {
        if (line == null || line.isBlank()) {
            return;
        }

        String trimmed = line.trim();

        if (trimmed.startsWith("|")) {
            trimmed = trimmed.substring(1);
        }

        int pipeIndex = trimmed.indexOf('|');
        String recordCode;
        if (pipeIndex > 0) {
            recordCode = trimmed.substring(0, pipeIndex).trim();
        } else {
            recordCode = trimmed.trim();
        }

        if (!recordCode.isEmpty()) {
            recordCounts.merge(recordCode, 1L, Long::sum);
        }
    }

    private long countLines(Path filePath) throws IOException {
        long count = 0;
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(filePath.toFile()), StandardCharsets.UTF_8))) {
            while (reader.readLine() != null) {
                count++;
            }
        }
        return count;
    }

    private void updateProgress(String fileId, long processedLines) {
        fileUploadRepository.findById(fileId).ifPresent(upload -> {
            upload.setProcessedLines(processedLines);
            fileUploadRepository.save(upload);
        });
    }

    private void saveSummaries(String fileId, Map<String, Long> recordCounts) {
        List<RecordSummary> summaries = new ArrayList<>();
        for (Map.Entry<String, Long> entry : recordCounts.entrySet()) {
            summaries.add(new RecordSummary(fileId, entry.getKey(), entry.getValue()));
        }
        recordSummaryRepository.saveAll(summaries);
    }
}
