package com.site.url.services;

import com.site.url.dto.UrlRequisicaoDTO;
import com.site.url.dto.UrlRespostaDTO;
import com.site.url.mapper.UrlMapper;
import com.site.url.model.Url;
import com.site.url.repository.UrlRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UrlServiceTest {

    @Mock
    private UrlRepository urlRepository;

    private UrlService urlService;

    @BeforeEach
    void setup() {
        urlService = new UrlService(urlRepository, new UrlMapper(), "https://short.example", 10);
    }

    @Test
    void urlCurtaMontagem_DeveCriarCodigoAleatorioEUnico() {
        UrlRequisicaoDTO requisicao = new UrlRequisicaoDTO("https://meusite.com/page");
        when(urlRepository.findByUrlLonga(requisicao.urlLonga())).thenReturn(Optional.empty());
        when(urlRepository.findByUrlCurta(anyString())).thenReturn(Optional.empty());
        when(urlRepository.saveAndFlush(any(Url.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UrlRespostaDTO resposta = urlService.urlCurtaMontagem(requisicao);

        assertNotNull(resposta.urlCurta());
        assertTrue(resposta.urlCurta().matches("[A-Za-z0-9]{10}"));
        verify(urlRepository).saveAndFlush(any(Url.class));
    }

    @Test
    void urlCurtaMontagem_DeveReutilizarCodigoQuandoUrlJaExiste() {
        UrlRequisicaoDTO requisicao = new UrlRequisicaoDTO("https://meusite.com/page");
        Url existente = urlValida("codigo1234", requisicao.urlLonga(), LocalDateTime.now().plusDays(5));
        when(urlRepository.findByUrlLonga(requisicao.urlLonga())).thenReturn(Optional.of(existente));

        UrlRespostaDTO resposta = urlService.urlCurtaMontagem(requisicao);

        assertEquals("codigo1234", resposta.urlCurta());
        verify(urlRepository, never()).saveAndFlush(any());
    }

    @Test
    void urlCurtaMontagem_DeveRenovarExpiracaoDeUrlExistenteExpirada() {
        UrlRequisicaoDTO requisicao = new UrlRequisicaoDTO("https://meusite.com/page");
        Url existente = urlValida("codigo1234", requisicao.urlLonga(), LocalDateTime.now().minusDays(1));
        when(urlRepository.findByUrlLonga(requisicao.urlLonga())).thenReturn(Optional.of(existente));

        UrlRespostaDTO resposta = urlService.urlCurtaMontagem(requisicao);

        assertEquals("codigo1234", resposta.urlCurta());
        assertTrue(existente.getDataExpiracao().isAfter(LocalDateTime.now()));
        verify(urlRepository).save(existente);
    }

    @Test
    void urlCurtaMontagem_DeveTentarOutroCodigoQuandoDetectaColisao() {
        UrlRequisicaoDTO requisicao = new UrlRequisicaoDTO("https://meusite.com/page");
        Url colisao = urlValida("ocupado1234", "https://outro.com", LocalDateTime.now().plusDays(5));
        when(urlRepository.findByUrlLonga(requisicao.urlLonga())).thenReturn(Optional.empty());
        when(urlRepository.findByUrlCurta(anyString())).thenReturn(Optional.of(colisao), Optional.empty());
        when(urlRepository.saveAndFlush(any(Url.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UrlRespostaDTO resposta = urlService.urlCurtaMontagem(requisicao);

        assertTrue(resposta.urlCurta().matches("[A-Za-z0-9]{10}"));
        verify(urlRepository, times(2)).findByUrlCurta(anyString());
        verify(urlRepository).saveAndFlush(any(Url.class));
    }

    @Test
    void urlCurtaMontagem_DeveTratarColisaoConcorrenteDoBanco() {
        UrlRequisicaoDTO requisicao = new UrlRequisicaoDTO("https://meusite.com/page");
        Url colisao = urlValida("ocupado1234", "https://outro.com", LocalDateTime.now().plusDays(5));
        when(urlRepository.findByUrlLonga(requisicao.urlLonga())).thenReturn(Optional.empty());
        when(urlRepository.findByUrlCurta(anyString())).thenReturn(Optional.empty(), Optional.of(colisao), Optional.empty());
        when(urlRepository.saveAndFlush(any(Url.class)))
                .thenThrow(new DataIntegrityViolationException("unique"))
                .thenAnswer(invocation -> invocation.getArgument(0));

        UrlRespostaDTO resposta = urlService.urlCurtaMontagem(requisicao);

        assertTrue(resposta.urlCurta().matches("[A-Za-z0-9]{10}"));
        verify(urlRepository, times(2)).saveAndFlush(any(Url.class));
    }

    @Test
    void urlCurtaMontagem_DeveAplicarPrazoDeExpiracaoConfigurado() {
        UrlService serviceComTresDias = new UrlService(urlRepository, new UrlMapper(), "https://short.example", 3);
        UrlRequisicaoDTO requisicao = new UrlRequisicaoDTO("https://meusite.com/prazo");
        when(urlRepository.findByUrlLonga(requisicao.urlLonga())).thenReturn(Optional.empty());
        when(urlRepository.findByUrlCurta(anyString())).thenReturn(Optional.empty());
        when(urlRepository.saveAndFlush(any(Url.class))).thenAnswer(invocation -> invocation.getArgument(0));

        serviceComTresDias.urlCurtaMontagem(requisicao);

        ArgumentCaptor<Url> captor = ArgumentCaptor.forClass(Url.class);
        verify(urlRepository).saveAndFlush(captor.capture());
        LocalDateTime expiracao = captor.getValue().getDataExpiracao();
        assertTrue(expiracao.isAfter(LocalDateTime.now().plusDays(2).minusMinutes(1)));
        assertTrue(expiracao.isBefore(LocalDateTime.now().plusDays(3).plusMinutes(1)));
    }

    @Test
    void montarUrlPublica_DeveUsarOrigemConfigurada() {
        assertEquals("https://short.example/abc1234567", urlService.montarUrlPublica("abc1234567"));
    }

    @Test
    void getUrlOriginal_DeveRetornarFoundQuandoUrlExisteENaoExpirou() {
        String curta = "abc1234567";
        Url url = urlValida(curta, "https://meusite.com/page", LocalDateTime.now().plusDays(5));
        when(urlRepository.findByUrlCurta(curta)).thenReturn(Optional.of(url));

        ResponseEntity<Void> response = urlService.getUrlOriginal(curta);

        assertEquals(HttpStatus.FOUND, response.getStatusCode());
        assertEquals(URI.create(url.getUrlLonga()), response.getHeaders().getLocation());
    }

    @Test
    void getUrlOriginal_DeveRetornarNotFoundQuandoUrlNaoExiste() {
        when(urlRepository.findByUrlCurta("naoencontrada")).thenReturn(Optional.empty());

        ResponseEntity<Void> response = urlService.getUrlOriginal("naoencontrada");

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    @Test
    void getUrlOriginal_DeveRemoverUrlExpiradaERetornarNotFound() {
        Url url = urlValida("expirada123", "https://expirada.com", LocalDateTime.now().minusDays(1));
        when(urlRepository.findByUrlCurta("expirada123")).thenReturn(Optional.of(url));

        ResponseEntity<Void> response = urlService.getUrlOriginal("expirada123");

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        verify(urlRepository).delete(url);
    }

    @Test
    void construtor_DeveRejeitarOrigemPublicaInvalida() {
        assertThrows(IllegalArgumentException.class,
                () -> new UrlService(urlRepository, new UrlMapper(), "ftp://short.example", 10));
    }

    @Test
    void construtor_DeveRejeitarPrazoDeExpiracaoNaoPositivo() {
        assertThrows(IllegalArgumentException.class,
                () -> new UrlService(urlRepository, new UrlMapper(), "https://short.example", 0));
    }

    private Url urlValida(String codigo, String original, LocalDateTime expiracao) {
        Url url = new Url();
        url.setUrlCurta(codigo);
        url.setUrlLonga(original);
        url.setDataExpiracao(expiracao);
        return url;
    }
}
