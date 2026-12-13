package com.zubair.ecommerce.service;

import lombok.RequiredArgsConstructor;
import java.util.Locale;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class MessageService {

    private final MessageSource messageSource;

    public String get(String key, Object... arguments) {
        return messageSource.getMessage(
                key,
                arguments,
                LocaleContextHolder.getLocale()
        );
    }
    public String getForLocale(
            Locale locale,
            String key,
            Object... arguments
    ) {
        return messageSource.getMessage(key, arguments, locale);
    }
}