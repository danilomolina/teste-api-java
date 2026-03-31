package com.materimperium.service;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * Valida o cabeçalho do arquivo antes do processamento.
 *
 * Regras:
 * - Linha 1 deve começar com "|0000|017|" ou "|0000|006|"
 * - Linha 2 deve conter exatamente o valor "|0001|0|"
 */
@Service
public class FileValidationService {

    private static final String HEADER_PATTERN_1 = "|0000|017|";
    private static final String HEADER_PATTERN_2 = "|0000|006|";
    private static final String SECOND_LINE_REQUIRED = "|0001|0|";

    /**
     * Valida o cabeçalho do arquivo.
     *
     * @param file arquivo enviado pelo usuário
     * @return mensagem de erro ou null se válido
     */
    public String validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return "Arquivo não pode ser vazio.";
        }

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {

            String firstLine = reader.readLine();
            if (firstLine == null) {
                return "Arquivo vazio - nenhuma linha encontrada.";
            }

            if (!firstLine.startsWith(HEADER_PATTERN_1) && !firstLine.startsWith(HEADER_PATTERN_2)) {
                return "Cabeçalho inválido. A primeira linha deve começar com '"
                        + HEADER_PATTERN_1 + "' ou '" + HEADER_PATTERN_2 + "'.";
            }

            String secondLine = reader.readLine();
            if (secondLine == null) {
                return "Arquivo inválido - segunda linha não encontrada.";
            }

            if (!secondLine.contains(SECOND_LINE_REQUIRED)) {
                return "Segunda linha inválida. Deve conter exatamente '" + SECOND_LINE_REQUIRED + "'.";
            }

            return null; 

        } catch (IOException e) {
            return "Erro ao ler o arquivo: " + e.getMessage();
        }
    }
}
