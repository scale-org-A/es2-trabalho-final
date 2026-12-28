package com.es2.tool_registry.service;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;

@Service
public class CalculatorService {

    /*
     * A expressão deve possuir (operações aceitas):
     *
     * número + número
     * número - número
     * número * número
     * número / número
     *
     * Também são aceitos números negativos e decimais.
     */
    private static final Pattern EXPRESSION_PATTERN = Pattern.compile(
            "^\\s*(-?\\d+(?:\\.\\d+)?)\\s*([+\\-*/])\\s*(-?\\d+(?:\\.\\d+)?)\\s*$"
    );

    public String calculate(String expression) {

        if (expression == null || expression.isBlank()) {
            throw new IllegalArgumentException(
                    "A expressão matemática deve ser informada."
            );
        }

        Matcher matcher = EXPRESSION_PATTERN.matcher(expression);

        if (!matcher.matches()) {
            throw new IllegalArgumentException(
                    "Expressão inválida. Use formatos como: "
                            + "2 + 2, 10 - 3, 5 * 4 ou 20 / 5."
            );
        }

        BigDecimal firstNumber =
                new BigDecimal(matcher.group(1));

        String operator =
                matcher.group(2);

        BigDecimal secondNumber =
                new BigDecimal(matcher.group(3));

        BigDecimal result = switch (operator) {

            case "+" ->
                    firstNumber.add(secondNumber);

            case "-" ->
                    firstNumber.subtract(secondNumber);

            case "*" ->
                    firstNumber.multiply(secondNumber);

            case "/" -> {
                if (secondNumber.compareTo(BigDecimal.ZERO) == 0) {
                    throw new IllegalArgumentException(
                            "Divisão por zero não é permitida."
                    );
                }

                yield firstNumber.divide(
                        secondNumber,
                        MathContext.DECIMAL64
                );
            }

            default ->
                    throw new IllegalArgumentException(
                            "Operação matemática não suportada."
                    );
        };

        return result
                .stripTrailingZeros()
                .toPlainString();
    }
}