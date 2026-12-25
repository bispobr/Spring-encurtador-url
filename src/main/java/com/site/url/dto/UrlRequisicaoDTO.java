package com.site.url.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

public record UrlRequisicaoDTO(
        @NotBlank(message = "A URL original é obrigatória.")
        @URL(message = "A URL original deve ser válida.")
        @Size(max = 2048, message = "A URL original deve ter no máximo 2048 caracteres.")
        String urlLonga) {
}
