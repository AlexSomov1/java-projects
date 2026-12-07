package com.agregator.concurrent;

import com.agregator.api.ApiSource;
import com.agregator.storage.DataStorage;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class PollingManagerTest {

    @Mock
    private ApiSource apiSource;
    @Mock
    private DataStorage storage;

    private PollingManager manager;
    private final ObjectMapper mapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        manager = new PollingManager(2, 1, storage);
    }

    @Test
    void startPolling_shouldNotThrowException() {
        assertDoesNotThrow(() -> {
            manager.startPolling(
                    List.of(apiSource),
                    Map.of(),
                    Path.of("test.json"),
                    false
            );
            Thread.sleep(500);
            manager.stop();
        });
    }

    @Test
    void stop_shouldCompleteGracefully() {
        manager.startPolling(
                List.of(apiSource),
                Map.of(),
                Path.of("test.json"),
                false
        );

        assertDoesNotThrow(() -> manager.stop());
        assertFalse(manager.isRunning());
    }

    @Test
    void isRunning_shouldReflectState() throws Exception {
        assertFalse(manager.isRunning());

        manager.startPolling(List.of(apiSource), Map.of(), Path.of("test.json"), false);
        Thread.sleep(100);
        assertTrue(manager.isRunning());

        manager.stop();
        Thread.sleep(100);
        assertFalse(manager.isRunning());
    }

    @Test
    void constructor_shouldCreateWithValidParams() {
        PollingManager pm = new PollingManager(3, 5, storage);
        assertNotNull(pm);
        assertFalse(pm.isRunning());
    }
}