package com.site.url.controller;

import com.site.url.dto.UrlRequisicaoDTO;
import com.site.url.dto.UrlRespostaDTO;
import com.site.url.mapper.UrlMapper;
import com.site.url.services.UrlService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
public class UrlController {

    private final UrlService urlService;
    private final UrlMapper mapper;

    public UrlController(UrlService urlService, UrlMapper mapper) {
        this.urlService = urlService;
        this.mapper = mapper;
    }

    @PostMapping("/shorten-url")
    @Operation(description = "Endpoint responsável por receber URL para ser encurtada")
    @ApiResponse(responseCode = "200", description = "Encurtamento bem sucedido")
    @ApiResponse(responseCode = "400", description = "Erro de requisição")
    @ApiResponse(responseCode = "500", description = "Erro interno")
    public ResponseEntity<UrlRespostaDTO> urlcurta(@RequestBody @Valid UrlRequisicaoDTO request) {
        log.info("Solicitação para encurtar URL recebida");
        String codigoCurto = urlService.urlCurtaMontagem(request).urlCurta();
        return ResponseEntity.ok(mapper.paraResposta(urlService.montarUrlPublica(codigoCurto)));
    }

    @GetMapping("/{urlcurta}")
    @Operation(description = "Endpoint responsável por redirecionar para a URL original")
    @ApiResponse(responseCode = "302", description = "URL encontrada e válida")
    @ApiResponse(responseCode = "404", description = "URL não encontrada ou expirada")
    public ResponseEntity<Void> getUrlEncurtada(@PathVariable String urlcurta) {
        log.info("Solicitação para retornar URL original recebida");
        return urlService.getUrlOriginal(urlcurta);
    }
}
