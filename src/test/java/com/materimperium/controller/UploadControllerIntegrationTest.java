package com.materimperium.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class UploadControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void deveRetornar403SemToken() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "test.txt",
                "text/plain", "conteúdo".getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/upload").file(file))
                .andExpect(status().isForbidden());
    }

    @Test
    void deveRetornar403ComTokenConsulta() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "test.txt",
                "text/plain", "conteúdo".getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/upload")
                        .file(file)
                        .header("Authorization", "Bearer token-consulta-456"))
                .andExpect(status().isForbidden());
    }

    @Test
    void deveRetornar400ParaCabecalhoInvalido() throws Exception {
        String content = "|9999|invalido|\n|0001|0|\n";
        MockMultipartFile file = new MockMultipartFile("file", "test.txt",
                "text/plain", content.getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/upload")
                        .file(file)
                        .header("Authorization", "Bearer token-envio-123"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDACAO_FALHOU"));
    }

    @Test
    void deveRetornar202ParaArquivoValido() throws Exception {
        String content = "|0000|017|teste\n|0001|0|\n|0100|dado1|dado2|\n|0200|dado3|\n";
        MockMultipartFile file = new MockMultipartFile("file", "test.txt",
                "text/plain", content.getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/upload")
                        .file(file)
                        .header("Authorization", "Bearer token-envio-123"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.status").value("EM_PROCESSAMENTO"));
    }

    @Test
    void deveRetornar403ParaResultComTokenEnvio() throws Exception {
        mockMvc.perform(get("/result/qualquer-id")
                        .header("Authorization", "Bearer token-envio-123"))
                .andExpect(status().isForbidden());
    }

    @Test
    void devePermitirProgressoComTokenEnvio() throws Exception {
        mockMvc.perform(get("/progress/id-inexistente")
                        .header("Authorization", "Bearer token-envio-123"))
                .andExpect(status().isNotFound());
    }

    @Test
    void devePermitirProgressoComTokenConsulta() throws Exception {
        mockMvc.perform(get("/progress/id-inexistente")
                        .header("Authorization", "Bearer token-consulta-456"))
                .andExpect(status().isNotFound());
    }

    @Test
    void devePermitirResultComTokenConsulta() throws Exception {
        mockMvc.perform(get("/result/id-inexistente")
                        .header("Authorization", "Bearer token-consulta-456"))
                .andExpect(status().isNotFound());
    }

    @Test
    void tokenAdminDeveAcessarTodosEndpoints() throws Exception {
        String content = "|0000|006|teste\n|0001|0|\n|0100|dado|\n";
        MockMultipartFile file = new MockMultipartFile("file", "admin_test.txt",
                "text/plain", content.getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/upload")
                        .file(file)
                        .header("Authorization", "Bearer token-admin-789"))
                .andExpect(status().isAccepted());

        mockMvc.perform(get("/progress/qualquer-id")
                        .header("Authorization", "Bearer token-admin-789"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/result/qualquer-id")
                        .header("Authorization", "Bearer token-admin-789"))
                .andExpect(status().isNotFound());
    }
}
