package com.app.ticketly.payment.security;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

// Reads token.converter.resource-id and token.converter.principal-attribute
@Configuration
@ConfigurationProperties(prefix = "token.converter")
@Getter
@Setter
public class TokenConverterProperties {

    // the Keycloak client whose roles we read: ticketly-client
    private String resourceId;

    // the JWT claim used as the user name: preferred_username
    private String principalAttribute;
}
