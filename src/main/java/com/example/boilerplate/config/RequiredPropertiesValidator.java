package com.example.boilerplate.config;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.TreeSet;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.EnumerablePropertySource;
import org.springframework.core.env.PropertySource;

/**
 * Fails startup when a required placeholder has no value. Without this check Spring Boot would bind
 * the literal text {@code ${VAR}} as the property value.
 */
@Configuration(proxyBeanMethods = false)
public class RequiredPropertiesValidator {

    @Bean
    static BeanFactoryPostProcessor requiredPropertiesCheck(ConfigurableEnvironment environment) {
        return beanFactory -> {
            Set<String> names = new LinkedHashSet<>();
            for (PropertySource<?> source : environment.getPropertySources()) {
                if (source instanceof EnumerablePropertySource<?> enumerable
                        && source.getName().startsWith("Config resource")) {
                    names.addAll(Arrays.asList(enumerable.getPropertyNames()));
                }
            }
            Set<String> missing = new TreeSet<>();
            for (String name : names) {
                try {
                    environment.getProperty(name);
                } catch (IllegalArgumentException e) {
                    missing.add(name + " (" + e.getMessage() + ")");
                }
            }
            if (!missing.isEmpty()) {
                throw new IllegalStateException("Missing required configuration: " + String.join("; ", missing));
            }
        };
    }
}
