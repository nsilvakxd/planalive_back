package com.example.planalive_spring.config;

import org.springframework.boot.web.embedded.tomcat.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * O navegador só executa módulos JavaScript (.mjs) servidos com tipo JavaScript.
 * Necessário para o pdf.js local da prévia A4 (web/vendor/pdfjs).
 * Acrescenta apenas a extensão .mjs; os demais tipos do Tomcat permanecem iguais.
 */
@Configuration
public class ConfiguracaoMime {

    @Bean
    WebServerFactoryCustomizer<TomcatServletWebServerFactory> mimeModulosJavaScript() {
        return factory -> factory.addContextCustomizers(
                context -> context.addMimeMapping("mjs", "text/javascript"));
    }
}
