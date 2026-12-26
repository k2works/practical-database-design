package com.example.pms.infrastructure.in.seed;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.Resource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import javax.sql.DataSource;

/**
 * デモ用のデータを、起動した直後の状態に戻すサービス.
 * demo プロファイルで、app.demo-reset.enabled=true を指定したときだけ使える.
 * 全データを消すため、メモリ上の H2 以外につながっているときは起動を失敗させる.
 */
@Service
@Profile("demo")
@ConditionalOnProperty(name = "app.demo-reset.enabled", havingValue = "true")
public final class DemoResetService {

    private static final Logger LOG = LoggerFactory.getLogger(DemoResetService.class);
    private static final String IN_MEMORY_URL_PREFIX = "jdbc:h2:mem:";

    private final Lock lock = new ReentrantLock();
    private final DataSource dataSource;
    private final SeedDataService seedDataService;
    private final Resource schema;
    private final Resource data;

    public DemoResetService(
            DataSource dataSource,
            SeedDataService seedDataService,
            @Value("${spring.datasource.url}") String url,
            @Value("${spring.sql.init.schema-locations}") Resource schema,
            @Value("${spring.sql.init.data-locations}") Resource data) {
        if (!url.startsWith(IN_MEMORY_URL_PREFIX)) {
            throw new IllegalStateException("app.demo-reset.enabled は、メモリ上の H2 でだけ使えます");
        }
        this.dataSource = dataSource;
        this.seedDataService = seedDataService;
        this.schema = schema;
        this.data = data;
    }

    /**
     * すべての表を作り直し、起動のときと同じ手順でデータを入れる.
     * 途中で失敗したときは、もう一度呼べば最初からやり直せる.
     */
    public void reset() {
        lock.lock();
        try {
            new JdbcTemplate(dataSource).execute("DROP ALL OBJECTS");
            new ResourceDatabasePopulator(false, false, StandardCharsets.UTF_8.name(), schema, data)
                .execute(dataSource);
            seedDataService.seedAll();
            LOG.info("デモ用データを開始の状態に戻しました");
        } finally {
            lock.unlock();
        }
    }
}
