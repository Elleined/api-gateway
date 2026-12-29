package com.elleined.api_gateway;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpMethod;
import org.springframework.web.servlet.config.annotation.CorsRegistration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CORSConfigTest {

    @Mock
    private CorsRegistry corsRegistry;

    @Mock
    private CorsRegistration corsRegistration;

    @Test
    void addCorsMappings_multipleOrigins_registersExpectedPolicy() {
        // Arrange
        List<String> origins = List.of("http://localhost:3000", "http://localhost:5173");
        List<String> methods = List.of(
                HttpMethod.GET.name(),
                HttpMethod.POST.name(),
                HttpMethod.PUT.name(),
                HttpMethod.PATCH.name(),
                HttpMethod.DELETE.name(),
                HttpMethod.OPTIONS.name()
        );
        CORSConfig config = new CORSConfig(origins, methods);
        stubFluentRegistration();

        ArgumentCaptor<String[]> originsCaptor = ArgumentCaptor.forClass(String[].class);
        ArgumentCaptor<String[]> methodsCaptor = ArgumentCaptor.forClass(String[].class);

        // Act
        config.addCorsMappings(corsRegistry);

        // Assert
        verify(corsRegistry).addMapping("/**");
        verify(corsRegistration).allowedOrigins(originsCaptor.capture());
        verify(corsRegistration).allowedMethods(methodsCaptor.capture());
        verify(corsRegistration).allowedHeaders("*");
        verify(corsRegistration).allowCredentials(true);
        verify(corsRegistration).maxAge(3600L);

        assertThat(originsCaptor.getValue()).containsExactly("http://localhost:3000", "http://localhost:5173");
        assertThat(methodsCaptor.getValue()).containsExactly(
                HttpMethod.GET.name(),
                HttpMethod.POST.name(),
                HttpMethod.PUT.name(),
                HttpMethod.PATCH.name(),
                HttpMethod.DELETE.name(),
                HttpMethod.OPTIONS.name()
        );
    }

    @Test
    void addCorsMappings_whitespaceAndBlankOrigins_trimsAndFiltersEmpty() {
        // Arrange
        List<String> origins = List.of("  http://localhost:3000 ", "", "   ", "http://localhost:5173\t");
        List<String> methods = List.of(" GET ", "", "   ", "POST\t");
        CORSConfig config = new CORSConfig(origins, methods);
        stubFluentRegistration();

        ArgumentCaptor<String[]> originsCaptor = ArgumentCaptor.forClass(String[].class);
        ArgumentCaptor<String[]> methodsCaptor = ArgumentCaptor.forClass(String[].class);

        // Act
        config.addCorsMappings(corsRegistry);

        // Assert
        verify(corsRegistry).addMapping("/**");
        verify(corsRegistration).allowedOrigins(originsCaptor.capture());
        verify(corsRegistration).allowedMethods(methodsCaptor.capture());
        assertThat(originsCaptor.getValue()).containsExactly("http://localhost:3000", "http://localhost:5173");
        assertThat(methodsCaptor.getValue()).containsExactly("GET", "POST");
    }

    @Test
    void addCorsMappings_emptyOrigins_registersMappingWithoutError() {
        // Arrange
        List<String> origins = List.of();
        List<String> methods = List.of();
        CORSConfig config = new CORSConfig(origins, methods);
        stubFluentRegistration();

        ArgumentCaptor<String[]> originsCaptor = ArgumentCaptor.forClass(String[].class);
        ArgumentCaptor<String[]> methodsCaptor = ArgumentCaptor.forClass(String[].class);

        // Act
        config.addCorsMappings(corsRegistry);

        // Assert
        verify(corsRegistry).addMapping("/**");
        verify(corsRegistration).allowedOrigins(originsCaptor.capture());
        verify(corsRegistration).allowedMethods(methodsCaptor.capture());
        assertThat(originsCaptor.getValue()).isEmpty();
        assertThat(methodsCaptor.getValue()).isEmpty();
    }

    private void stubFluentRegistration() {
        when(corsRegistry.addMapping(anyString())).thenReturn(corsRegistration);
        when(corsRegistration.allowedOrigins(any(String[].class))).thenReturn(corsRegistration);
        when(corsRegistration.allowedMethods(any(String[].class))).thenReturn(corsRegistration);
        when(corsRegistration.allowedHeaders(any(String[].class))).thenReturn(corsRegistration);
        when(corsRegistration.allowCredentials(anyBoolean())).thenReturn(corsRegistration);
        when(corsRegistration.maxAge(anyLong())).thenReturn(corsRegistration);
    }
}
