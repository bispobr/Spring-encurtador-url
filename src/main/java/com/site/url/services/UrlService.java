package com.site.url.services;

import com.site.url.dto.UrlRequisicaoDTO;
import com.site.url.dto.UrlRespostaDTO;
import com.site.url.mapper.UrlMapper;
import com.site.url.model.Url;
import com.site.url.repository.UrlRepository;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Optional;

@Slf4j
@Service
public class UrlService {

    private static final String ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
    private static final int CODE_LENGTH = 10;
    private static final int MAX_GENERATION_ATTEMPTS = 10;

    private final UrlRepository urlRepository;
    private final UrlMapper mapper;
    private final String publicBaseUrl;
    private final long expirationDays;
    private final SecureRandom secureRandom = new SecureRandom();

    public UrlService(
            UrlRepository urlRepository,
            UrlMapper mapper,
            @Value("${app.public-base-url}") String publicBaseUrl,
            @Value("${app.url-expiration-days:10}") long expirationDays) {
        this.urlRepository = urlRepository;
        this.mapper = mapper;
        this.publicBaseUrl = normalizeAndValidatePublicBaseUrl(publicBaseUrl);
        if (expirationDays <= 0) {
            throw new IllegalArgumentException("O prazo de expiração deve ser maior que zero.");
        }
        this.expirationDays = expirationDays;
    }

    public UrlRespostaDTO urlCurtaMontagem(UrlRequisicaoDTO requisicao) {
        String urlLonga = requisicao.urlLonga();
        Optional<Url> existente = urlRepository.findByUrlLonga(urlLonga);

        if (existente.isPresent()) {
            Url url = existente.get();
            if (!url.getDataExpiracao().isAfter(LocalDateTime.now())) {
                url.setDataExpiracao(LocalDateTime.now().plusDays(expirationDays));
                urlRepository.save(url);
            }
            log.info("URL original já cadastrada; código curto reutilizado");
            return mapper.paraResposta(url);
        }

        for (int tentativa = 1; tentativa <= MAX_GENERATION_ATTEMPTS; tentativa++) {
            Url url = mapper.paraUrl(requisicao);
            String codigoCurto = gerarCodigoCurto();

            if (urlRepository.findByUrlCurta(codigoCurto).isPresent()) {
                continue;
            }

            url.setUrlCurta(codigoCurto);
            url.setDataExpiracao(LocalDateTime.now().plusDays(expirationDays));

            try {
                Url salva = urlRepository.saveAndFlush(url);
                log.info("URL encurtada salva na base de dados");
                return mapper.paraResposta(salva);
            } catch (DataIntegrityViolationException ex) {
                Optional<Url> mesmaUrl = urlRepository.findByUrlLonga(urlLonga);
                if (mesmaUrl.isPresent()) {
                    return mapper.paraResposta(mesmaUrl.get());
                }

                if (urlRepository.findByUrlCurta(codigoCurto).isPresent()) {
                    log.debug("Colisão de código curto detectada; nova tentativa");
                    continue;
                }
                throw ex;
            }
        }

        throw new IllegalStateException("Não foi possível gerar um código curto exclusivo após várias tentativas.");
    }

    public String montarUrlPublica(String codigoCurto) {
        return publicBaseUrl + "/" + codigoCurto;
    }

    private String gerarCodigoCurto() {
        StringBuilder codigo = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            codigo.append(ALPHABET.charAt(secureRandom.nextInt(ALPHABET.length())));
        }
        return codigo.toString();
    }

    private static String normalizeAndValidatePublicBaseUrl(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("A URL pública da aplicação deve ser configurada.");
        }

        URI uri;
        try {
            uri = URI.create(value.trim());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("A URL pública configurada é inválida.", ex);
        }

        String scheme = uri.getScheme();
        if (!uri.isAbsolute()
                || uri.getHost() == null
                || !("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))
                || uri.getQuery() != null
                || uri.getFragment() != null) {
            throw new IllegalArgumentException("A URL pública deve ser absoluta, usar HTTP/HTTPS e não conter query ou fragmento.");
        }

        return uri.toString().replaceAll("/+$", "");
    }

    public ResponseEntity<Void> getUrlOriginal(String urlcurta) {
        Optional<Url> urlOptional = urlRepository.findByUrlCurta(urlcurta);
        if (urlOptional.isPresent()) {
            Url url = urlOptional.get();
            if (url.getDataExpiracao().isAfter(LocalDateTime.now())) {
                log.info("URL original retornada");
                HttpHeaders headers = new HttpHeaders();
                headers.setLocation(URI.create(url.getUrlLonga()));
                return ResponseEntity.status(HttpStatus.FOUND).headers(headers).build();
            }

            log.info("URL expirada removida");
            urlRepository.delete(url);
        }

        return ResponseEntity.notFound().build();
    }
}
