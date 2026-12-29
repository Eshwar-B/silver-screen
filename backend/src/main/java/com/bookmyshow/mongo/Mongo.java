package com.bookmyshow.mongo;

import com.mongodb.ConnectionString;
import com.mongodb.MongoClientSettings;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import jakarta.annotation.PreDestroy;
import org.bson.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * The connection to MongoDB, which holds movie details and booking history.
 * Seats and money are never decided here: the app works without MongoDB, only with less to show.
 * It connects on first use, so the app also starts while MongoDB is down.
 */
@Component
public class Mongo {

    private static final Logger log = LoggerFactory.getLogger(Mongo.class);
    private static final String DEFAULT_DATABASE = "bookmyshow";

    private final String uri;
    private MongoClient client;
    private String database;

    public Mongo(@Value("${app.mongodb.uri:}") String uri) {
        this.uri = uri;
    }

    public boolean isSetUp() {
        return !uri.isBlank();
    }

    MongoCollection<Document> collection(String name) {
        return client().getDatabase(database).getCollection(name);
    }

    /** Reports a failed call, but not one that was skipped because MongoDB is off or known to be down. */
    void failed(String what, Throwable cause) {
        if (isSetUp() && !(cause instanceof CallNotPermittedException)) {
            log.warn("MongoDB: {} failed: {}", what, cause.getMessage());
        }
    }

    private synchronized MongoClient client() {
        if (!isSetUp()) throw new IllegalStateException("MONGODB_URI is not set");
        if (client == null) {
            ConnectionString connection = new ConnectionString(uri);
            database = connection.getDatabase() != null ? connection.getDatabase() : DEFAULT_DATABASE;
            // Short waits, because a visitor is waiting too. Values inside the URI win over these.
            client = MongoClients.create(MongoClientSettings.builder()
                    .applyToClusterSettings(c -> c.serverSelectionTimeout(5, TimeUnit.SECONDS))
                    .applyToSocketSettings(s -> s.connectTimeout(5, TimeUnit.SECONDS).readTimeout(5, TimeUnit.SECONDS))
                    .applyToConnectionPoolSettings(p -> p.maxSize(10))
                    .applyConnectionString(connection)
                    .build());
        }
        return client;
    }

    @PreDestroy
    synchronized void close() {
        if (client != null) client.close();
    }
}
