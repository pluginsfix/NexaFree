package nexa.solution.database;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.SQLException;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DatabaseManagerTest {

    @TempDir
    Path tempDir;

    private DatabaseManager database;

    @BeforeEach
    void setUp() throws SQLException {
        database = new DatabaseManager(tempDir.resolve("test.db").toFile());
        database.init();
    }

    @AfterEach
    void tearDown() {
        database.close();
    }

    @Test
    void markClaimedAndReloadPersistsAndPreventsDuplicates() {
        UUID uuid = UUID.randomUUID();
        database.loadPlayer(uuid).join();

        assertFalse(database.isClaimed(uuid, "reward_1"));
        assertTrue(database.markClaimed(uuid, "reward_1").join());
        assertFalse(database.markClaimed(uuid, "reward_1").join());
        assertTrue(database.isClaimed(uuid, "reward_1"));
        assertEquals(1, database.getClaimedCount(uuid));

        database.unloadPlayer(uuid);
        assertFalse(database.isClaimed(uuid, "reward_1"));

        Set<String> loaded = database.loadPlayer(uuid).join();
        assertTrue(loaded.contains("reward_1"));
        assertTrue(database.isClaimed(uuid, "reward_1"));
    }

    @Test
    void resetOneAndResetAllRemoveClaimedRecords() {
        UUID uuid = UUID.randomUUID();
        database.loadPlayer(uuid).join();
        database.markClaimed(uuid, "reward_1").join();
        database.markClaimed(uuid, "reward_2").join();
        assertEquals(2, database.getClaimedCount(uuid));

        database.resetOne(uuid, "reward_1").join();
        assertFalse(database.isClaimed(uuid, "reward_1"));
        assertTrue(database.isClaimed(uuid, "reward_2"));

        database.resetAll(uuid).join();
        assertEquals(0, database.getClaimedCount(uuid));

        Set<String> reloaded = database.loadPlayer(uuid).join();
        assertTrue(reloaded.isEmpty());
    }
}
