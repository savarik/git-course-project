package edu.chronicle;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class ListCommandTest {
    @TempDir Path directory;

    @Test void printsLastEntriesInFileOrderWithoutReadingArchive() throws Exception {
        Path journal = directory.resolve("journal.txt");
        List<String> entries = List.of("first", "second", "third");
        Files.write(journal, entries, StandardCharsets.UTF_8);
        Files.writeString(directory.resolve("journal.txt.1"), "archived");
        byte[] before = Files.readAllBytes(journal);

        assertEquals(List.of("second", "third"), runList(journal, "list", "--limit", "2"));
        assertEquals(entries, runList(journal, "list"));
        assertArrayEquals(before, Files.readAllBytes(journal));
    }

    @Test void printsAllEntriesWhenLimitExceedsSize() throws Exception {
        Path journal = directory.resolve("journal.txt");
        List<String> entries = List.of("first", "second");
        Files.write(journal, entries, StandardCharsets.UTF_8);

        assertEquals(entries, runList(journal, "list", "--limit", "5"));
    }

    @Test void printsNothingForEmptyOrMissingJournal() throws Exception {
        Path journal = directory.resolve("journal.txt");
        assertTrue(runList(journal, "list", "--limit", "2").isEmpty());
        assertFalse(Files.exists(journal));

        Files.createFile(journal);
        assertTrue(runList(journal, "list", "--limit", "2").isEmpty());
    }

    @Test void rejectsMissingOrInvalidLimit() {
        Path journal = directory.resolve("journal.txt");
        assertThrows(IllegalArgumentException.class, () -> runList(journal, "list", "--limit"));
        for (String invalid : List.of("0", "-1", "abc")) {
            IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                    () -> runList(journal, "list", "--limit", invalid));
            assertTrue(error.getMessage().contains("positive integer"));
        }
        assertFalse(Files.exists(journal));
    }

    private List<String> runList(Path journal, String... args) throws Exception {
        String oldFile = System.getProperty("chronicle.file");
        PrintStream oldOut = System.out;
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (PrintStream captured = new PrintStream(output, true, StandardCharsets.UTF_8)) {
            System.setProperty("chronicle.file", journal.toString());
            System.setOut(captured);
            ChronicleCli.run(args);
        } finally {
            System.setOut(oldOut);
            if (oldFile == null) {
                System.clearProperty("chronicle.file");
            } else {
                System.setProperty("chronicle.file", oldFile);
            }
        }
        return output.toString(StandardCharsets.UTF_8).lines().collect(Collectors.toList());
    }
}
