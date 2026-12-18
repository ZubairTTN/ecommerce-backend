package com.zubair.ecommerce.handler;

import tools.jackson.databind.json.JsonMapper;
import com.zubair.ecommerce.dto.ApiResponseDTO;
import com.zubair.ecommerce.service.MessageService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.LocaleResolver;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Component
@RequiredArgsConstructor
public class SecurityErrorWriter {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final MessageService messageService;
    private final LocaleResolver localeResolver;

    public void write(
            HttpServletRequest request,
            HttpServletResponse response,
            String messageKey,
            int status
    ) throws IOException {
        String message = messageService.getForLocale(
                localeResolver.resolveLocale(request),
                messageKey
        );

        response.setStatus(status);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        JSON.writeValue(response.getWriter(), new ApiResponseDTO(message, status));
    }
}
