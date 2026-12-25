package com.site.url.controller;

import com.site.url.dto.UrlRespostaDTO;
import com.site.url.exception.ControleDeExcecao;
import com.site.url.mapper.UrlMapper;
import com.site.url.services.UrlService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UrlController.class)
@Import(ControleDeExcecao.class)
class UrlControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UrlService urlService;

    @MockBean
    private UrlMapper mapper;

    @Test
    void urlcurta_DeveRetornar200ComOrigemPublicaConfigurada() throws Exception {
        when(urlService.urlCurtaMontagem(any())).thenReturn(new UrlRespostaDTO("abc1234567"));
        when(urlService.montarUrlPublica("abc1234567")).thenReturn("https://short.example/abc1234567");
        when(mapper.paraResposta("https://short.example/abc1234567"))
                .thenReturn(new UrlRespostaDTO("https://short.example/abc1234567"));

        mockMvc.perform(post("/shorten-url")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"urlLonga":"https://meusite.com"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.urlCurta").value("https://short.example/abc1234567"));
    }

    @Test
    void urlcurta_DeveRetornar400QuandoUrlForInvalida() throws Exception {
        mockMvc.perform(post("/shorten-url")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"urlLonga":"nao-e-uma-url"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.urlLonga").exists());

        verify(urlService, never()).urlCurtaMontagem(any());
    }

    @Test
    void urlcurta_DeveRetornar400QuandoUrlExceder2048Caracteres() throws Exception {
        String urlLonga = "https://example.com/" + "a".repeat(2048);
        String body = "{\"urlLonga\":\"" + urlLonga + "\"}";

        mockMvc.perform(post("/shorten-url")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.urlLonga").exists());
    }

    @Test
    void getUrlEncurtada_DeveRetornar302ComLocation() throws Exception {
        when(urlService.getUrlOriginal("abc1234567"))
                .thenReturn(org.springframework.http.ResponseEntity.status(302)
                        .header("Location", "https://meusite.com").build());

        mockMvc.perform(get("/abc1234567"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "https://meusite.com"));
    }

    @Test
    void getUrlEncurtada_DeveRetornar404QuandoNaoEncontrada() throws Exception {
        when(urlService.getUrlOriginal("naoexiste"))
                .thenReturn(org.springframework.http.ResponseEntity.notFound().build());

        mockMvc.perform(get("/naoexiste"))
                .andExpect(status().isNotFound());
    }

    @Test
    void urlcurta_DeveRetornarErroGenericoSemExporDetalhesInternos() throws Exception {
        when(urlService.urlCurtaMontagem(any())).thenThrow(new IllegalStateException("segredo-interno"));

        mockMvc.perform(post("/shorten-url")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"urlLonga":"https://meusite.com"}
                                """))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error").value("Erro interno do servidor"))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("segredo-interno"))));
    }
}
