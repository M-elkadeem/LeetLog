package com.yourname.leetcodetracker.repository;

import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Gson's "the gotcha": out of the box, Gson has no idea how to turn a
 * java.time.LocalDate into JSON. Without this class, Gson would either
 * throw at runtime or (worse) reflect into LocalDate's private internal
 * fields and produce ugly, implementation-specific JSON that breaks the
 * moment the JDK changes those internals.
 *
 * A TypeAdapter is Gson's extension point for "I'll tell you exactly how to
 * read/write this type myself." We register one instance of this adapter
 * for LocalDate.class when we build the Gson object in JsonProblemRepository,
 * and from then on every LocalDate field on Problem goes through write()
 * when saving and read() when loading.
 *
 * ISO-8601 ("2026-12-21") is the obvious format to use: it's what
 * LocalDate.toString()/parse() already understand with no formatter
 * argument, it sorts correctly as plain text, and it's human-readable if
 * you ever open the JSON file by hand.
 */
public class LocalDateAdapter extends TypeAdapter<LocalDate> {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;

    @Override
    public void write(JsonWriter out, LocalDate value) throws IOException {
        if (value == null) {
            out.nullValue();
            return;
        }
        out.value(value.format(FORMAT));
    }

    @Override
    public LocalDate read(JsonReader in) throws IOException {
        return LocalDate.parse(in.nextString(), FORMAT);
    }
}
