package be.ugent.idlab.knows.dataio.records;

import be.ugent.idlab.knows.dataio.access.LocalFileAccess;
import be.ugent.idlab.knows.dataio.iterators.CSVSourceIterator;
import be.ugent.idlab.knows.dataio.record.CSVRecord;
import be.ugent.idlab.knows.dataio.record.NaturalValue;
import be.ugent.idlab.knows.dataio.record.Record;
import be.ugent.idlab.knows.dataio.record.RecordValue;
import be.ugent.idlab.knows.dataio.utils.NAMESPACES;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

public class CSVRecordTest {

    @Test
    public void testExistingRecordNormalValue() throws Exception {
        try (CSVSourceIterator it = new CSVSourceIterator(new LocalFileAccess("0001.csv", "src/test/resources/csv"))) {
            Record result = it.next();
            RecordValue value = result.get("name");
            assertTrue(value.isOk());
            assertEquals("Trollekelder", value.getValue());
            assertTrue(result.get("Name").isNotFound());
        }
    }

    @Test
    public void testEmptyFile() throws Exception {
        try (CSVSourceIterator it = new CSVSourceIterator(new LocalFileAccess("empty.csv", "src/test/resources/csv"))) {
            it.next();
        } catch (NoSuchElementException e) {
            // This should fail
            return;
        }
        fail("NoSuchElementException expected");
    }

    @Test
    public void testEmptyStringNull() throws Exception {
        try (CSVSourceIterator it = new CSVSourceIterator(new LocalFileAccess("null_value.csv", "src/test/resources/csv"), Set.of(""))) {
            Record result = it.next();
            RecordValue value = result.get("Age");
            assertTrue(value.isEmpty());
        }
    }

    @Test
    public void testEmptyStringNonNull() throws Exception {
        try (CSVSourceIterator it = new CSVSourceIterator(new LocalFileAccess("null_value.csv", "src/test/resources/csv"))) {
            Record result = it.next();
            RecordValue value = result.get("Age");
            assertTrue(value.isOk());
            assertEquals("", value.getValue());
        }
    }

    @Test
    public void testEmptyCellNull() throws Exception {
        try (CSVSourceIterator it = new CSVSourceIterator(new LocalFileAccess("null_value.csv", "src/test/resources/csv"))) {
            it.next();  // Skip the first row, the second contains an empty cell
            Record result = it.next();
            RecordValue value = result.get("Name");
            assertTrue(value.isEmpty());
        }
    }

    @Test
    public void testGetValues() {
        Record record = new CSVRecord(new String[]{"ID", "Name", "Age"}, new String[]{"10", "Venus", null},
                Map.of("ID", NAMESPACES.INTEGER));
        assertEquals(List.of(new NaturalValue("10", NAMESPACES.INTEGER)), record.getValues("ID"));
        assertEquals(List.of(new NaturalValue("Venus", NAMESPACES.STRING)), record.getValues("Name"));
        assertEquals(List.of(), record.getValues("Age"));
        assertEquals(List.of(), record.getValues("Unknown"));
    }

    @Test
    public void testIterateGivesValuesWithoutNodes() {
        Record record = new CSVRecord(new String[]{"ID"}, new String[]{"10"}, Map.of("ID", NAMESPACES.INTEGER));
        assertEquals(List.of(new Record.Result(new NaturalValue("10", NAMESPACES.INTEGER), null)),
                record.iterate("ID"));
    }
}
