package ch.bbzw.m324.grade_compass.subject;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.annotation.DirtiesContext;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(SubjectPostgresTest.PostgresConfig.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Testcontainers(disabledWithoutDocker = true)
class SubjectPostgresTest {

    @TestConfiguration(proxyBeanMethods = false)
    static class PostgresConfig {
        @Bean
        @ServiceConnection
        PostgreSQLContainer postgres() {
            return new PostgreSQLContainer("postgres:18");
        }
    }

    @Autowired
    private SubjectRepository repository;

    @PersistenceContext
    private EntityManager entityManager;

    @Test
    void save_assignsIdAndPersistsSubject() {
        Subject subject = repository.saveAndFlush(new Subject("Mathe"));
        entityManager.clear();

        assertThat(subject.getId()).isNotNull();
        assertThat(repository.findById(subject.getId())).hasValueSatisfying(
                saved -> assertThat(saved.getName()).isEqualTo("Mathe"));
    }

    @Test
    void save_duplicateNameViolatesUniqueConstraint() {
        repository.saveAndFlush(new Subject("Mathe"));

        Subject duplicate = new Subject("Mathe");
        assertThatThrownBy(() -> repository.saveAndFlush(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
