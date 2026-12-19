package com.example.eventwaitlist;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.function.Supplier;

import org.springframework.stereotype.Component;

@Component
public class NamedLockExecutor {

    private static final int TIMEOUT_SECONDS = 10;

    private final DataSource dataSource;

    public NamedLockExecutor(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public <T> T execute(String lockName, Supplier<T> action) {
        try (Connection connection = dataSource.getConnection()) {
            acquire(connection, lockName);
            try {
                return action.get();
            } finally {
                release(connection, lockName);
            }
        } catch (java.sql.SQLException e) {
            throw new IllegalStateException("네임드 락 처리 중 오류가 발생했습니다.", e);
        }
    }

    private void acquire(Connection connection, String lockName) throws java.sql.SQLException {
        try (PreparedStatement ps = connection.prepareStatement("SELECT GET_LOCK(?, ?)")) {
            ps.setString(1, lockName);
            ps.setInt(2, TIMEOUT_SECONDS);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next() || rs.getInt(1) != 1) {
                    throw new IllegalStateException("락 획득에 실패했습니다: " + lockName);
                }
            }
        }
    }

    private void release(Connection connection, String lockName) throws java.sql.SQLException {
        try (PreparedStatement ps = connection.prepareStatement("SELECT RELEASE_LOCK(?)")) {
            ps.setString(1, lockName);
            ps.executeQuery();
        }
    }
}