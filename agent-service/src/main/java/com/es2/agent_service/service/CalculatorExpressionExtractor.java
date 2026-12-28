package com.es2.agent_service.service;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

@Component
public class CalculatorExpressionExtractor {

    private static final Pattern SIMPLE_OPERATION_PATTERN =
            Pattern.compile("(-?\\d+(?:\\.\\d+)?)\\s*([+\\-*/])\\s*(-?\\d+(?:\\.\\d+)?)");

    public Optional<String> extract(String message) {
        Matcher matcher = SIMPLE_OPERATION_PATTERN.matcher(message);
        if (!matcher.find()) {
            return Optional.empty();
        }

        return Optional.of("%s %s %s".formatted(
                matcher.group(1),
                matcher.group(2),
                matcher.group(3)));
    }
}
