package nexa.solution.database;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Collections;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

public final class DatabaseManager {

    private final String jdbcUrl;
    private final ConcurrentHashMap<UUID, Set<String>> cache = new ConcurrentHashMap<>();
    private Connection connection;

    public DatabaseManager(File dbFile) {
        this.jdbcUrl = "jdbc:sqlite:" + dbFile.getAbsolutePath();
    }

    public void init() throws SQLException {
        File parent = new File(jdbcUrl.substring("jdbc:sqlite:".length())).getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        this.connection = DriverManager.getConnection(jdbcUrl);
        try (Statement stmt = connection.createStatement()) {
            stmt.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS nexafree_claimed (" +
                            "uuid TEXT NOT NULL," +
                            "reward_id TEXT NOT NULL," +
                            "claimed_at INTEGER NOT NULL," +
                            "PRIMARY KEY (uuid, reward_id))"
            );
        }
    }

    public void close() {
        cache.clear();
        if (connection != null) {
            try {
                connection.close();
            } catch (SQLException ignored) {
            }
        }
    }

    public CompletableFuture<Set<String>> loadPlayer(UUID uuid) {
        return CompletableFuture.supplyAsync(() -> {
            Set<String> claimed = ConcurrentHashMap.newKeySet();
            String sql = "SELECT reward_id FROM nexafree_claimed WHERE uuid = ?";
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setString(1, uuid.toString());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        claimed.add(rs.getString("reward_id"));
                    }
                }
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
            cache.put(uuid, claimed);
            return claimed;
        });
    }

    public void unloadPlayer(UUID uuid) {
        cache.remove(uuid);
    }

    public boolean isClaimed(UUID uuid, String rewardId) {
        Set<String> set = cache.get(uuid);
        return set != null && set.contains(rewardId);
    }

    public int getClaimedCount(UUID uuid) {
        Set<String> set = cache.get(uuid);
        return set == null ? 0 : set.size();
    }

    public Set<String> getClaimedRewards(UUID uuid) {
        Set<String> set = cache.get(uuid);
        return set == null ? Collections.emptySet() : Collections.unmodifiableSet(set);
    }

    public CompletableFuture<Boolean> markClaimed(UUID uuid, String rewardId) {
        Set<String> set = cache.computeIfAbsent(uuid, k -> ConcurrentHashMap.newKeySet());
        if (!set.add(rewardId)) {
            return CompletableFuture.completedFuture(false);
        }
        return CompletableFuture.supplyAsync(() -> {
            String sql = "INSERT OR IGNORE INTO nexafree_claimed (uuid, reward_id, claimed_at) VALUES (?, ?, ?)";
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setString(1, uuid.toString());
                ps.setString(2, rewardId);
                ps.setLong(3, System.currentTimeMillis());
                ps.executeUpdate();
                return true;
            } catch (SQLException e) {
                set.remove(rewardId);
                throw new RuntimeException(e);
            }
        });
    }

    public CompletableFuture<Void> resetAll(UUID uuid) {
        cache.remove(uuid);
        return CompletableFuture.runAsync(() -> {
            String sql = "DELETE FROM nexafree_claimed WHERE uuid = ?";
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setString(1, uuid.toString());
                ps.executeUpdate();
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        });
    }

    public CompletableFuture<Void> resetOne(UUID uuid, String rewardId) {
        Set<String> set = cache.get(uuid);
        if (set != null) {
            set.remove(rewardId);
        }
        return CompletableFuture.runAsync(() -> {
            String sql = "DELETE FROM nexafree_claimed WHERE uuid = ? AND reward_id = ?";
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setString(1, uuid.toString());
                ps.setString(2, rewardId);
                ps.executeUpdate();
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        });
    }
}
