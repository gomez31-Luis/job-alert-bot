package com.portfolio.jobalert.service;

import com.portfolio.jobalert.domain.JobOffer;
import com.portfolio.jobalert.dto.remotive.RemotiveJobDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests unitarios para JobMapper.
 *
 * CONCEPTOS CLAVE:
 * - Test UNITARIO puro: No arranca Spring (@SpringBootTest) ni BD (@DataJpaTest).
 *   Solo instanciamos la clase a testear con "new JobMapper()". Ultra-rápido.
 *
 * - @BeforeEach: Se ejecuta ANTES de cada método @Test.
 *   Lo usamos para inicializar objetos compartidos entre tests.
 *
 * - Patrón AAA (Arrange / Act / Assert):
 *   ARRANGE: preparar los datos de entrada.
 *   ACT:     ejecutar el método que queremos probar.
 *   ASSERT:  verificar que el resultado es el esperado.
 *
 * - Por qué testeamos el Mapper:
 *   Si la API de Remotive cambia un campo, el mapper fallará. Los tests nos avisarán
 *   exactamente dónde está el problema antes de que falle en producción.
 */
class JobMapperTest {

    // La clase bajo test: sin Spring, sin mocks, instancia directa
    private JobMapper jobMapper;

    @BeforeEach
    void setUp() {
        jobMapper = new JobMapper();
    }

    // ─────────────── Método helper para crear DTOs de Remotive ───────────────

    private RemotiveJobDto buildDto(int id, String title, String description, List<String> tags, String date) {
        return new RemotiveJobDto(
                id,
                "https://remotive.com/job/" + id,
                title,
                "Empresa Test S.L.",
                "https://logo.example.com/logo.png",
                "Software Development",
                tags,
                "full_time",
                date,
                "Worldwide",
                "$50,000 - $70,000",
                description
        );
    }

    // ─────────────────────────── Tests ───────────────────────────────────────

    @Test
    @DisplayName("Debe mapear correctamente todos los campos básicos del DTO al dominio")
    void fromRemotive_mapsAllFieldsCorrectly() {
        // ARRANGE
        RemotiveJobDto dto = buildDto(99999, "Junior Java Developer",
                "<p>Descripción de la oferta</p>", List.of("java", "spring"), "2024-11-20T10:00:00");

        // ACT
        JobOffer offer = jobMapper.fromRemotive(dto);

        // ASSERT
        assertThat(offer.getExternalId()).isEqualTo("99999");
        assertThat(offer.getSource()).isEqualTo("remotive");
        assertThat(offer.getTitle()).isEqualTo("Junior Java Developer");
        assertThat(offer.getCompany()).isEqualTo("Empresa Test S.L.");
        assertThat(offer.getUrl()).isEqualTo("https://remotive.com/job/99999");
        assertThat(offer.getSalaryRange()).isEqualTo("$50,000 - $70,000");
        assertThat(offer.isNotified()).isFalse();
    }

    @Test
    @DisplayName("Debe limpiar las etiquetas HTML de la descripción")
    void fromRemotive_stripsHtmlFromDescription() {
        // ARRANGE
        RemotiveJobDto dto = buildDto(1, "Dev",
                "<p>Buscamos <b>Java Developer</b> con experiencia en <ul><li>Spring</li></ul></p>",
                List.of(), "2024-11-20T10:00:00");

        // ACT
        JobOffer offer = jobMapper.fromRemotive(dto);

        // ASSERT: La descripción no debe contener ningún tag HTML
        assertThat(offer.getDescription()).doesNotContain("<p>", "<b>", "<ul>", "<li>");
        assertThat(offer.getDescription()).contains("Buscamos");
        assertThat(offer.getDescription()).contains("Java Developer");
        assertThat(offer.getDescription()).contains("Spring");
    }

    @Test
    @DisplayName("Debe convertir la lista de tags a String separado por comas")
    void fromRemotive_joinsTags() {
        // ARRANGE
        RemotiveJobDto dto = buildDto(2, "Dev", null,
                List.of("java", "spring-boot", "aws"), "2024-11-20T10:00:00");

        // ACT
        JobOffer offer = jobMapper.fromRemotive(dto);

        // ASSERT
        assertThat(offer.getTags()).isEqualTo("java, spring-boot, aws");
    }

    @Test
    @DisplayName("Debe parsear correctamente la fecha en formato ISO")
    void fromRemotive_parsesPublicationDate() {
        // ARRANGE
        RemotiveJobDto dto = buildDto(3, "Dev", null, List.of(), "2024-11-20T14:30:00");

        // ACT
        JobOffer offer = jobMapper.fromRemotive(dto);

        // ASSERT
        assertThat(offer.getPublishedAt()).isEqualTo(LocalDateTime.of(2024, 11, 20, 14, 30, 0));
    }

    @Test
    @DisplayName("Debe retornar null en publishedAt si la fecha viene nula o vacía (parseo defensivo)")
    void fromRemotive_returnsNullDateWhenDateIsBlank() {
        // ARRANGE - fecha nula
        RemotiveJobDto dto = buildDto(4, "Dev", null, List.of(), null);

        // ACT
        JobOffer offer = jobMapper.fromRemotive(dto);

        // ASSERT: No debe lanzar excepción, debe retornar null en el campo
        assertThat(offer.getPublishedAt()).isNull();
    }

    @Test
    @DisplayName("Debe retornar null en publishedAt si la fecha tiene formato inesperado")
    void fromRemotive_returnsNullDateWhenFormatIsInvalid() {
        // ARRANGE - formato inválido
        RemotiveJobDto dto = buildDto(5, "Dev", null, List.of(), "20-11-2024 14:30");

        // ACT
        JobOffer offer = jobMapper.fromRemotive(dto);

        // ASSERT: Parseo defensivo, no explota
        assertThat(offer.getPublishedAt()).isNull();
    }

    @Test
    @DisplayName("Debe retornar null en tags si la lista viene vacía")
    void fromRemotive_returnsNullTagsWhenEmpty() {
        // ARRANGE
        RemotiveJobDto dto = buildDto(6, "Dev", null, List.of(), "2024-11-20T10:00:00");

        // ACT
        JobOffer offer = jobMapper.fromRemotive(dto);

        // ASSERT
        assertThat(offer.getTags()).isNull();
    }

    @Test
    @DisplayName("Debe manejar una descripción nula sin lanzar excepción")
    void fromRemotive_handlesNullDescription() {
        // ARRANGE
        RemotiveJobDto dto = buildDto(7, "Dev", null, List.of(), "2024-11-20T10:00:00");

        // ACT & ASSERT: No debe lanzar NullPointerException
        assertThat(jobMapper.fromRemotive(dto).getDescription()).isNull();
    }
}
