package com.bookmyshow.mongo;

import com.bookmyshow.dto.MovieDetails;
import com.mongodb.MongoCommandException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Projections;
import com.mongodb.client.model.UpdateOneModel;
import com.mongodb.client.model.UpdateOptions;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

import static com.mongodb.client.model.Filters.eq;
import static com.mongodb.client.model.Filters.or;
import static com.mongodb.client.model.Filters.regex;

/**
 * The movie_details collection: one document per movie, with the movie's MySQL id as _id.
 * After repeated failures the circuit breaker skips MongoDB for a while, so pages stay fast.
 */
@Component
public class MovieDetailsStore {

    private static final Logger log = LoggerFactory.getLogger(MovieDetailsStore.class);
    private static final String SEARCH_INDEX = "movie_search";
    private static final List<String> SEARCHED = List.of("title", "cast", "directors");
    private static final int MAX_RESULTS = 20;
    private static final UpdateOptions UPSERT = new UpdateOptions().upsert(true);

    private final Mongo mongo;

    public MovieDetailsStore(Mongo mongo) {
        this.mongo = mongo;
    }

    @CircuitBreaker(name = "mongodb", fallbackMethod = "notFound")
    public Optional<MovieDetails> find(Long movieId) {
        return Optional.ofNullable(movies().find(eq("_id", movieId)).first())
                .map(d -> new MovieDetails(names(d, "directors"), names(d, "cast"), names(d, "music")));
    }

    /** Saves the details of a new movie and returns them, or nothing when they could not be saved. */
    @CircuitBreaker(name = "mongodb", fallbackMethod = "notSaved")
    public Optional<MovieDetails> save(Long movieId, String title, MovieDetails details) {
        movies().updateOne(eq("_id", movieId), new Document("$set", toDocument(title, details)), UPSERT);
        return Optional.of(details);
    }

    /** Adds the movies that have no document yet and leaves the others as they are. False when it failed. */
    @CircuitBreaker(name = "mongodb", fallbackMethod = "notAdded")
    public boolean addMissing(Map<Long, String> titles, Map<String, MovieDetails> detailsByTitle) {
        if (titles.isEmpty()) return true;
        MovieDetails unknown = new MovieDetails(null, null, null);
        int added = movies().bulkWrite(titles.entrySet().stream()
                .map(movie -> new UpdateOneModel<Document>(eq("_id", movie.getKey()), new Document("$setOnInsert",
                        toDocument(movie.getValue(), detailsByTitle.getOrDefault(movie.getValue(), unknown))), UPSERT))
                .toList()).getUpserts().size();
        log.info("MongoDB: {} movies, {} of them new", titles.size(), added);
        createSearchIndex();
        return true;
    }

    /** Ids of movies whose title, cast or directors match, best first. Atlas also forgives small spelling mistakes. */
    @CircuitBreaker(name = "mongodb", fallbackMethod = "nothingFound")
    public List<Long> search(String text) {
        List<Long> found = new ArrayList<>();
        int wrongLetters = text.length() < 8 ? 1 : 2; // two in a short word would match almost anything
        try {
            movies().aggregate(List.of(
                    new Document("$search", new Document("index", SEARCH_INDEX)
                            .append("text", new Document("query", text)
                                    .append("path", SEARCHED)
                                    .append("matchCriteria", "all")
                                    .append("fuzzy", new Document("maxEdits", wrongLetters).append("prefixLength", 1)))),
                    new Document("$limit", MAX_RESULTS),
                    new Document("$project", new Document("_id", 1))
            )).forEach(d -> found.add(d.getLong("_id")));
        } catch (MongoCommandException e) {
            log.debug("MongoDB: no Atlas Search here: {}", e.getMessage());
        }
        // Also reached while Atlas is still building the index. Exact spelling only.
        if (found.isEmpty()) {
            Pattern exact = Pattern.compile(Pattern.quote(text), Pattern.CASE_INSENSITIVE);
            List<Bson> anyField = SEARCHED.stream().map(field -> regex(field, exact)).toList();
            movies().find(or(anyField)).projection(Projections.include("_id")).limit(MAX_RESULTS)
                    .forEach(d -> found.add(d.getLong("_id")));
        }
        return found;
    }

    /** Only MongoDB Atlas has this kind of index. It builds the index in the background. */
    private void createSearchIndex() {
        try {
            if (movies().listSearchIndexes().name(SEARCH_INDEX).first() != null) return;
            Document fields = new Document();
            SEARCHED.forEach(field -> fields.append(field, new Document("type", "string")));
            movies().createSearchIndex(SEARCH_INDEX,
                    new Document("mappings", new Document("dynamic", false).append("fields", fields)));
            log.info("MongoDB: search index requested");
        } catch (MongoCommandException e) {
            log.warn("MongoDB: no typo-tolerant search, it needs MongoDB Atlas: {}", e.getMessage());
        }
    }

    private MongoCollection<Document> movies() {
        return mongo.collection("movie_details");
    }

    private static Document toDocument(String title, MovieDetails details) {
        return new Document("title", title).append("directors", details.directors())
                .append("cast", details.cast()).append("music", details.music());
    }

    private static List<String> names(Document document, String field) {
        return document.getList(field, String.class);
    }

    // ── Used when MongoDB is off or fails ──

    private Optional<MovieDetails> notFound(Long movieId, Throwable cause) {
        mongo.failed("reading movie details", cause);
        return Optional.empty();
    }

    private Optional<MovieDetails> notSaved(Long movieId, String title, MovieDetails details, Throwable cause) {
        mongo.failed("saving movie details", cause);
        return Optional.empty();
    }

    private boolean notAdded(Map<Long, String> titles, Map<String, MovieDetails> detailsByTitle, Throwable cause) {
        mongo.failed("adding movie details", cause);
        return false;
    }

    private List<Long> nothingFound(String text, Throwable cause) {
        mongo.failed("searching movies", cause);
        return List.of();
    }
}
