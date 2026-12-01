package com.igreja.api.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;

import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.web.server.ResponseStatusException;

import com.igreja.api.controllers.ArtigoController;
import com.igreja.api.dto.comentario.ComentarioResult;
import com.igreja.api.enums.ArtigoType;
import com.igreja.api.exceptions.GlobalExceptionHandler;
import com.igreja.api.models.ArtigoModel;
import com.igreja.api.projection.ArtigoDetailProjection;
import com.igreja.api.services.AdminAuditLogService;
import com.igreja.api.services.ArtigoService;

@WebMvcTest(ArtigoController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({GlobalExceptionHandler.class, AuthenticationPrincipalTestConfiguration.class})
@ContextConfiguration(classes = {ArtigoController.class, GlobalExceptionHandler.class})
class ArtigoControllerTest {

    @Autowired
    private org.springframework.test.web.servlet.MockMvc mockMvc;

    @MockitoBean
    private ArtigoService artigoService;

    @MockitoBean
    private AdminAuditLogService adminAuditLogService;

    @Test
    void shouldCreateArticle() throws Exception {
        ArtigoModel artigo = new ArtigoModel();
        artigo.setId(1);
        artigo.setTitulo("Estudo de João");
        artigo.setDescricao("Conteúdo");
        artigo.setEscritor("Pastor Leo");
        artigo.setPdf("https://cdn/artigo.pdf");
        artigo.setImg("https://cdn/capa.jpg");
        artigo.setTipo(ArtigoType.BIBLE_STUDY);
        artigo.setNPagina(12);
        artigo.setDataPublicacao(LocalDateTime.now());

        MockMultipartFile pdf = new MockMultipartFile(
                "pdf",
                "estudo.pdf",
                MediaType.APPLICATION_PDF_VALUE,
                "fake-pdf".getBytes());

        when(artigoService.save(any())).thenReturn(artigo);
        ArtigoDetailProjection detail = mock(ArtigoDetailProjection.class);
        when(detail.getId()).thenReturn(1);
        when(detail.getTitulo()).thenReturn("Estudo de João");
        when(artigoService.adminDetail(1)).thenReturn(detail);

        mockMvc.perform(multipart("/admin/artigo")
                        .file(pdf)
                        .param("descricao", "Conteúdo")
                        .param("titulo", "Estudo de João")
                        .param("escritor", "Pastor Leo")
                        .param("tipo", ArtigoType.BIBLE_STUDY.name())
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.titulo").value("Estudo de João"));
    }

    @Test
    void shouldListArticles() throws Exception {
        ArtigoModel artigo = new ArtigoModel();
        artigo.setId(1);
        artigo.setTitulo("Estudo");

        when(artigoService.AllData(10, 0)).thenReturn(List.of());

        mockMvc.perform(get("/user/artigo"))
                .andExpect(status().isOk());
    }

    @Test
    void shouldListArticleComments() throws Exception {
        when(artigoService.ComentariosAll(1)).thenReturn(List.of(
                new ComentarioResult(1, "https://cdn/avatar.jpg", "João", "Muito bom", true,LocalDate.now(),0)));

        mockMvc.perform(get("/user/artigo/1/comentarioAll"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].descricao").value("Muito bom"));
    }

    @Test
    void shouldReturnFriendlyErrorWhenArticleAlreadyExists() throws Exception {
        MockMultipartFile pdf = new MockMultipartFile(
                "pdf",
                "estudo.pdf",
                MediaType.APPLICATION_PDF_VALUE,
                "fake-pdf".getBytes());

        when(artigoService.save(any()))
                .thenThrow(new ResponseStatusException(org.springframework.http.HttpStatus.CONFLICT, "Artigo já existe."));

        mockMvc.perform(multipart("/admin/artigo")
                        .file(pdf)
                        .param("descricao", "Conteúdo")
                        .param("titulo", "Estudo de João")
                        .param("escritor", "Pastor Leo")
                        .param("tipo", ArtigoType.BIBLE_STUDY.name())
                        .with(csrf()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Artigo já existe."));
    }

    @Test
    void shouldReturnValidationErrorWhenTitleMissing() throws Exception {
        MockMultipartFile pdf = new MockMultipartFile(
                "pdf",
                "estudo.pdf",
                MediaType.APPLICATION_PDF_VALUE,
                "fake-pdf".getBytes());

        mockMvc.perform(multipart("/admin/artigo")
                        .file(pdf)
                        .param("descricao", "Conteúdo")
                        .param("escritor", "Pastor Leo")
                        .param("tipo", ArtigoType.BIBLE_STUDY.name())
                        .with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Dados inválidos"));
    }

    @Test
    void shouldEnhancePreviewFromUpload() throws Exception {
        MockMultipartFile pdf = new MockMultipartFile(
                "pdf",
                "estudo.pdf",
                MediaType.APPLICATION_PDF_VALUE,
                "fake-pdf".getBytes());

        when(artigoService.enhancePreviewWithGemini(anyString(), anyString(), any(), anyInt(), any()))
                .thenReturn(new ArtigoService.ArtigoEnhancePreview("# Título", "<h1>Título</h1>"));

        mockMvc.perform(multipart("/admin/artigo/enhance/preview")
                        .file(pdf)
                        .param("titulo", "Estudo de João")
                        .param("descricao", "Conteúdo")
                        .param("pages", "3")
                        .param("instruction", "Organize em tópicos")
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.markdown").value("# Título"))
                .andExpect(jsonPath("$.html").value("<h1>Título</h1>"));
    }

    @Test
    void shouldEnhancePreviewWithInstructionParam() throws Exception {
        when(artigoService.enhancePreviewWithGemini(1, 3, "Organize em tópicos"))
                .thenReturn(new ArtigoService.ArtigoEnhancePreview("# Título", "<h1>Título</h1>"));

        mockMvc.perform(get("/admin/artigo/1/enhance/preview")
                        .param("pages", "3")
                        .param("instruction", "Organize em tópicos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.markdown").value("# Título"))
                .andExpect(jsonPath("$.html").value("<h1>Título</h1>"));
    }
}
