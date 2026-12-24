package com.tekkeyah.pattern.singleton;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import javax.sql.DataSource;
import java.lang.reflect.Modifier;
import java.sql.Connection;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** SINGLETON: one instance, one pool, and Spring uses that same pool. */
@SpringBootTest
class DatabaseConnectionTest {

    @Autowired private DataSource dataSource;

    @Test
    void everyThreadGetsTheSameInstance() {
        Set<DatabaseConnection> seen = ConcurrentHashMap.newKeySet();
        IntStream.range(0, 200).parallel().forEach(i -> seen.add(DatabaseConnection.getInstance()));
        assertEquals(1, seen.size());
    }

    @Test
    void nobodyElseCanCreateOne() {
        var constructors = DatabaseConnection.class.getDeclaredConstructors();
        assertEquals(1, constructors.length);
        assertTrue(Modifier.isPrivate(constructors[0].getModifiers()));
    }

    @Test
    void repositoriesShareTheSingletonPool() {
        assertSame(dataSource, DatabaseConnection.getInstance().open("ignored", "ignored", "ignored", "ignored"));
    }

    @Test
    void givesWorkingConnections() throws Exception {
        try (Connection connection = DatabaseConnection.getInstance().getConnection()) {
            assertTrue(connection.isValid(1));
        }
    }
}
