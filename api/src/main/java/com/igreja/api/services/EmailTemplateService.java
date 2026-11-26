
package com.igreja.api.services;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

@Service
public class EmailTemplateService {

    private static final String TEMPLATE_PATH = "email/";

    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern(
                    "dd 'de' MMMM 'de' yyyy 'às' HH:mm",
                    Locale.forLanguageTag("pt-PT")
            );

    private final TemplateEngine templateEngine;

    public EmailTemplateService(TemplateEngine templateEngine) {
        this.templateEngine = templateEngine;
    }

    /**
     * Notificação de actualização da galeria.
     */
    public String galeria(
            String nome,
            String actividade,
            String urlGaleria
    ) {
        Context context = new Context();
        context.setVariable("nome", nome);
        context.setVariable("actividade", actividade);
        context.setVariable("urlGaleria", urlGaleria);

        return render("galeria", context);
    }

    /**
     * Notificação de actividade próxima do limite de inscrições.
     */
    public String limiteInscritos(
            String nome,
            String actividade,
            long inscritos,
            long limite,
            String urlActividade
    ) {
        Context context = new Context();
        context.setVariable("nome", nome);
        context.setVariable("actividade", actividade);
        context.setVariable("inscritos", inscritos);
        context.setVariable("limite", limite);
        context.setVariable("urlActividade", urlActividade);

        return render("limite-inscritos", context);
    }

    /**
     * Lembrete de actividade.
     */
    public String lembrete(
            String nome,
            String actividade,
            LocalDateTime data,
            String urlActividade
    ) {
        Context context = new Context();
        context.setVariable("nome", nome);
        context.setVariable("actividade", actividade);
        context.setVariable(
                "data",
                data != null ? data.format(DATE_FORMATTER) : ""
        );
        context.setVariable("urlActividade", urlActividade);

        return render("lembrete", context);
    }

    /**
     * Notificação de visualizações de artigo ou conteúdo.
     */
    public String vistos(
            String nome,
            String titulo,
            long total,
            String urlConteudo
    ) {
        Context context = new Context();
        context.setVariable("nome", nome);
        context.setVariable("titulo", titulo);
        context.setVariable("total", total);
        context.setVariable("urlConteudo", urlConteudo);

        return render("vistos", context);
    }

    /**
     * Processa o template Thymeleaf e devolve o HTML.
     */
    private String render(String template, Context context) {
        return templateEngine.process(
                TEMPLATE_PATH + template,
                context
        );
    }
}
