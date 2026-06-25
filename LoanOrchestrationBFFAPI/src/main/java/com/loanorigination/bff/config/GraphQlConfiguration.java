package com.loanorigination.bff.config;

import graphql.language.StringValue;
import graphql.schema.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.graphql.execution.RuntimeWiringConfigurer;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * Registers custom GraphQL scalar types.
 *
 * DateTime — serialises LocalDateTime to/from ISO-8601 strings (e.g.
 *            "2026-06-25T03:00:00").  The schema declares {@code scalar DateTime};
 *            this bean provides the Java implementation that graphql-java needs.
 */
@Configuration
public class GraphQlConfiguration {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    @Bean
    public RuntimeWiringConfigurer runtimeWiringConfigurer() {
        GraphQLScalarType dateTimeScalar = GraphQLScalarType.newScalar()
                .name("DateTime")
                .description("ISO-8601 date-time scalar mapped to java.time.LocalDateTime")
                .coercing(new Coercing<LocalDateTime, String>() {

                    @Override
                    public String serialize(Object dataFetcherResult) throws CoercingSerializeException {
                        if (dataFetcherResult instanceof LocalDateTime ldt) {
                            return ldt.format(FORMATTER);
                        }
                        if (dataFetcherResult instanceof String s) {
                            return s; // already serialised upstream
                        }
                        throw new CoercingSerializeException(
                                "Expected LocalDateTime, got: " + dataFetcherResult.getClass().getName());
                    }

                    @Override
                    public LocalDateTime parseValue(Object input) throws CoercingParseValueException {
                        if (input instanceof String s) {
                            try {
                                return LocalDateTime.parse(s, FORMATTER);
                            } catch (DateTimeParseException e) {
                                throw new CoercingParseValueException("Invalid DateTime value: " + s, e);
                            }
                        }
                        throw new CoercingParseValueException("Expected String for DateTime, got: " + input);
                    }

                    @Override
                    public LocalDateTime parseLiteral(Object input) throws CoercingParseLiteralException {
                        if (input instanceof StringValue sv) {
                            try {
                                return LocalDateTime.parse(sv.getValue(), FORMATTER);
                            } catch (DateTimeParseException e) {
                                throw new CoercingParseLiteralException(
                                        "Invalid DateTime literal: " + sv.getValue(), e);
                            }
                        }
                        throw new CoercingParseLiteralException("Expected StringValue for DateTime");
                    }
                })
                .build();

        return wiringBuilder -> wiringBuilder.scalar(dateTimeScalar);
    }
}
