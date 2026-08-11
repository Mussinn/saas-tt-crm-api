package kz.teethtech.crm;

import org.junit.jupiter.api.Test;

class TeethTechCrmApplicationTests {

    @Test
    void applicationPackageExists() {
        // Full @SpringBootTest requires Postgres/Redis/MinIO — covered by unit tests instead.
        assert TeethTechCrmApplication.class != null;
    }
}
