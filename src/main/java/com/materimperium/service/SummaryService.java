package com.materimperium.service;

import com.materimperium.model.FileUpload;
import com.materimperium.model.RecordSummary;
import com.materimperium.repository.FileUploadRepository;
import com.materimperium.repository.RecordSummaryRepository;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class SummaryService {

    private final FileUploadRepository fileUploadRepository;
    private final RecordSummaryRepository recordSummaryRepository;

    public SummaryService(FileUploadRepository fileUploadRepository,
                          RecordSummaryRepository recordSummaryRepository) {
        this.fileUploadRepository = fileUploadRepository;
        this.recordSummaryRepository = recordSummaryRepository;
    }

    public Optional<Map<String, Object>> getProgress(String fileId) {
        return fileUploadRepository.findById(fileId).map(upload -> {
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("id", upload.getId());
            result.put("status", upload.getStatus().name());
            result.put("originalFilename", upload.getOriginalFilename());
            result.put("totalLines", upload.getTotalLines());
            result.put("processedLines", upload.getProcessedLines());
            result.put("createdAt", upload.getCreatedAt());
            result.put("updatedAt", upload.getUpdatedAt());
            return result;
        });
    }

    /**
     * Retorna o resultado do processamento com o resumo de registros.
     *
     * @return mapa com status e resumo, ou null se não encontrado
     * @throws IllegalStateException se ainda estiver em processamento
     */
    public Map<String, Object> getResult(String fileId) {
        Optional<FileUpload> optUpload = fileUploadRepository.findById(fileId);

        if (optUpload.isEmpty()) {
            return null;
        }

        FileUpload upload = optUpload.get();

        if (upload.getStatus() == FileUpload.Status.EM_PROCESSAMENTO) {
            throw new IllegalStateException("EM_PROCESSAMENTO");
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", upload.getId());
        result.put("status", upload.getStatus().name());
        result.put("originalFilename", upload.getOriginalFilename());
        result.put("totalLines", upload.getTotalLines());
        result.put("processedLines", upload.getProcessedLines());
        result.put("createdAt", upload.getCreatedAt());
        result.put("updatedAt", upload.getUpdatedAt());

        if (upload.getErrorMessage() != null) {
            result.put("errorMessage", upload.getErrorMessage());
        }

        List<RecordSummary> summaries = recordSummaryRepository.findByFileUploadId(fileId);
        List<Map<String, Object>> summaryList = summaries.stream().map(s -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("registro", s.getRecordCode());
            item.put("total", s.getTotal());
            return item;
        }).toList();

        result.put("resumo", summaryList);

        return result;
    }
}
