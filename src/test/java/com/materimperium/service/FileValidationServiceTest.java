package com.materimperium.service;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class FileValidationServiceTest {

    private final FileValidationService service = new FileValidationService();

    @Test
    void deveValidarArquivoComCabecalho017() {
        String content = "|0000|017|algum conteúdo\n|0001|0|\n|0100|dados|";
        MockMultipartFile file = new MockMultipartFile("file", "test.txt",
                "text/plain", content.getBytes(StandardCharsets.UTF_8));

        assertNull(service.validate(file));
    }

    @Test
    void deveValidarArquivoComCabecalho006() {
        String content = "|0000|006|algum conteúdo\n|0001|0|\n|0100|dados|";
        MockMultipartFile file = new MockMultipartFile("file", "test.txt",
                "text/plain", content.getBytes(StandardCharsets.UTF_8));

        assertNull(service.validate(file));
    }

    @Test
    void deveRejeitarCabecalhoInvalido() {
        String content = "|0000|999|algum conteúdo\n|0001|0|\n";
        MockMultipartFile file = new MockMultipartFile("file", "test.txt",
                "text/plain", content.getBytes(StandardCharsets.UTF_8));

        String error = service.validate(file);
        assertNotNull(error);
        assertTrue(error.contains("Cabeçalho inválido"));
    }

    @Test
    void deveRejeitarSegundaLinhaInvalida() {
        String content = "|0000|017|algum conteúdo\n|0001|1|\n";
        MockMultipartFile file = new MockMultipartFile("file", "test.txt",
                "text/plain", content.getBytes(StandardCharsets.UTF_8));

        String error = service.validate(file);
        assertNotNull(error);
        assertTrue(error.contains("Segunda linha inválida"));
    }

    @Test
    void deveRejeitarArquivoVazio() {
        MockMultipartFile file = new MockMultipartFile("file", "test.txt",
                "text/plain", new byte[0]);

        String error = service.validate(file);
        assertNotNull(error);
    }

    @Test
    void deveRejeitarArquivoNulo() {
        String error = service.validate(null);
        assertNotNull(error);
        assertTrue(error.contains("vazio"));
    }

    @Test
    void deveRejeitarArquivoSemSegundaLinha() {
        String content = "|0000|017|algum conteúdo";
        MockMultipartFile file = new MockMultipartFile("file", "test.txt",
                "text/plain", content.getBytes(StandardCharsets.UTF_8));

        String error = service.validate(file);
        assertNotNull(error);
        assertTrue(error.contains("segunda linha"));
    }
}
