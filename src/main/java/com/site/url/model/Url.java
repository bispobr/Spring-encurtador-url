package com.site.url.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "url", uniqueConstraints = {
        @UniqueConstraint(name = "uk_url_url_longa", columnNames = "url_longa"),
        @UniqueConstraint(name = "uk_url_url_curta", columnNames = "url_curta")
})
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class Url {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "url_longa", nullable = false, length = 2048)
    private String urlLonga;

    @Column(name = "url_curta", nullable = false, length = 10)
    private String urlCurta;

    @Column(name = "data_expiracao", nullable = false)
    private LocalDateTime dataExpiracao;
}
