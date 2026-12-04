package ru.miet.osmsensors.model;

import org.junit.jupiter.api.Test;

class StandaloneChecksTest {
    @Test void geography() { GeoCheck.main(new String[0]); }
    @Test void planarViewport() { MapCheck.main(new String[0]); }
    @Test void modelAndFileIntegrity() throws Exception { ModelIntegrityCheck.main(new String[0]); }
    @Test void concurrentWrites() throws Exception { ConcurrencyCheck.main(new String[0]); }
}
