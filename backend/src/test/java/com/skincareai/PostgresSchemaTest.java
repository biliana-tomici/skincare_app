package com.skincareai;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.support.TransactionTemplate;

import com.skincareai.analysis.SkinAnalysisRepository;
import com.skincareai.forum.ForumPostRepository;
import com.skincareai.forum.ReportRepository;
import com.skincareai.product.ProductService;
import com.skincareai.skin.SkinConcern;
import com.skincareai.skin.SkinType;
import com.skincareai.user.UserRepository;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;

/**
 * Runs the Flyway migrations and Hibernate schema validation against a real PostgreSQL (embedded binaries), and
 * exercises the queries most likely to behave differently from H2.
 */
@SpringBootTest
@ActiveProfiles("test")
class PostgresSchemaTest {

    private static EmbeddedPostgres postgres;

    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry registry) throws IOException {
        postgres = EmbeddedPostgres.start();
        registry.add("spring.datasource.url", () -> postgres.getJdbcUrl("postgres", "postgres"));
        registry.add("spring.datasource.username", () -> "postgres");
        registry.add("spring.datasource.password", () -> "");
    }

    @AfterAll
    static void stop() throws IOException {
        if (postgres != null) {
            postgres.close();
        }
    }

    @Autowired
    private UserRepository userRepository;
    @Autowired
    private ProductService productService;
    @Autowired
    private ForumPostRepository postRepository;
    @Autowired
    private ReportRepository reportRepository;
    @Autowired
    private SkinAnalysisRepository analysisRepository;
    @Autowired
    private TransactionTemplate tx;

    @Test
    void schemaMigratesAndQueriesRun() {
        assertThat(userRepository.findByEmailIgnoreCase("admin@test.local")).isPresent();
        assertThat(userRepository.search("", PageRequest.of(0, 10)).getTotalElements()).isPositive();
        assertThat(productService.recommendFor(SkinType.OILY, List.of(SkinConcern.ACNE), 6)).isNotEmpty();
        assertThat(productService.search(SkinType.DRY, null, null, "cera", false, PageRequest.of(0, 10))
                .content()).isNotEmpty();
        assertThat(postRepository.searchForViewer("", -1L, PageRequest.of(0, 10))).isEmpty();
        assertThat(analysisRepository.countBySkinType()).isEmpty();
        tx.executeWithoutResult(status -> {
            reportRepository.deleteOrphaned();
            postRepository.recomputeCounters();
        });
    }
}
