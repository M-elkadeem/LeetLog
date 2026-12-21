package com.yourname.leetcodetracker.repository;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.annotations.SerializedName;
import com.yourname.leetcodetracker.model.Problem;
import com.yourname.leetcodetracker.model.Topic;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * You asked for topics to live "in the same JSON file" as the problems,
 * not a second file next to it. One file means one Java object has to own
 * reading and writing it -- otherwise JsonProblemRepository.save() would
 * rewrite the file with only its problems and silently wipe out whatever
 * JsonTopicRepository had just written (or vice versa). JsonDataStore is
 * that one owner: both repositories below are thin wrappers that read/
 * mutate/write THROUGH this shared object, never touching the file
 * directly themselves.
 *
 * On disk the file looks like:
 *   { "topics": [ {"name": "Array"}, ... ], "problems": [ {...}, ... ] }
 *
 * First-run seeding: if the file doesn't exist yet, "topics" starts out as
 * your original twenty (Topic.defaults()) and gets written to disk
 * immediately, so the file -- and the app's topic list -- has something in
 * it from the very first launch, exactly like we discussed.
 */
public class JsonDataStore {

    private static final class Document {
        @SerializedName("topics")
        List<Topic> topics = new ArrayList<>();
        @SerializedName("problems")
        List<Problem> problems = new ArrayList<>();
    }

    private final Path file;
    private final Gson gson;
    private final Document document;

    public JsonDataStore(Path file) {
        this.file = file;
        this.gson = new GsonBuilder()
                .registerTypeAdapter(LocalDate.class, new LocalDateAdapter())
                .setPrettyPrinting()
                .create();
        this.document = load();
    }

    private Document load() {
        if (!Files.exists(file)) {
            Document fresh = new Document();
            fresh.topics = new ArrayList<>(Topic.defaults());
            persistInternal(fresh);
            return fresh;
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            Document doc = gson.fromJson(reader, Document.class);
            if (doc == null) {
                doc = new Document();
            }
            if (doc.topics == null) doc.topics = new ArrayList<>();
            if (doc.problems == null) doc.problems = new ArrayList<>();
            return doc;
        } catch (IOException e) {
            throw new RepositoryException("Failed to load data from " + file, e);
        }
    }

    // Package-private: only JsonProblemRepository and JsonTopicRepository
    // (both in this package) are allowed to reach into the live lists.
    // Nothing outside repository/ should ever see mutable state directly.
    List<Problem> problems() {
        return document.problems;
    }

    List<Topic> topics() {
        return document.topics;
    }

    void persist() {
        persistInternal(document);
    }

    private void persistInternal(Document doc) {
        try {
            if (file.getParent() != null) {
                Files.createDirectories(file.getParent());
            }
            try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                gson.toJson(doc, Document.class, writer);
            }
        } catch (IOException e) {
            throw new RepositoryException("Failed to save data to " + file, e);
        }
    }
}
