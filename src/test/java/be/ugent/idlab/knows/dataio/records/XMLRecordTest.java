package be.ugent.idlab.knows.dataio.records;

import be.ugent.idlab.knows.dataio.access.LocalFileAccess;
import be.ugent.idlab.knows.dataio.iterators.XMLSourceIterator;
import be.ugent.idlab.knows.dataio.exceptions.InvalidReferenceException;
import be.ugent.idlab.knows.dataio.record.NaturalValue;
import be.ugent.idlab.knows.dataio.record.Record;
import be.ugent.idlab.knows.dataio.record.RecordValue;
import be.ugent.idlab.knows.dataio.utils.NAMESPACES;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;


public class XMLRecordTest {

    @Test
    public void testExistingIterationPathNormalValue() throws Exception {
        try (XMLSourceIterator it = new XMLSourceIterator(new LocalFileAccess("empty.xml", "src/test/resources/xml"), "/students/student" )) {
            Record result = it.next();
            RecordValue value = result.get("Name");
            assertTrue(value.isOk());
            assertEquals(List.of("Venus"), value.getValue());
        }
    }

    @Test
    public void testExistingIterationPathEmptyValue() throws Exception {
        try (XMLSourceIterator it = new XMLSourceIterator(new LocalFileAccess("empty.xml", "src/test/resources/xml"), "/students/student" )) {
            Record result = it.next();
            RecordValue value = result.get("Hobby");
            assertTrue(value.isEmpty());
        }
    }


    @Test
    public void testUnExistingIterationPath() throws Exception {
        try (XMLSourceIterator it = new XMLSourceIterator(new LocalFileAccess("empty.xml", "src/test/resources/xml"), "/unexisting" )) {
            it.next();
        } catch (NoSuchElementException e) {
            // This should fail
            return;
        }
        fail("NoSuchElementException expected");
    }

    @Test
    public void testNonExistingReference() throws Exception{
        try (XMLSourceIterator it = new XMLSourceIterator(new LocalFileAccess("empty.xml", "src/test/resources/xml"), "/students/student" )) {
            Record result = it.next();
            RecordValue value = result.get("Unexisting");
            assertTrue(value.isNotFound());
        }
    }

    @Test
    public void testGetValues() throws Exception {
        try (XMLSourceIterator it = new XMLSourceIterator(new LocalFileAccess("empty.xml", "src/test/resources/xml"), "/students/student" )) {
            Record result = it.next();
            assertEquals(List.of(new NaturalValue("Venus", NAMESPACES.STRING)), result.getValues("Name"));
            assertEquals(List.of(), result.getValues("Hobby"));
            assertEquals(List.of(), result.getValues("Unknown"));
            assertThrows(InvalidReferenceException.class, () -> result.getValues("Name["));
        }
    }

    @Test
    public void testIterate() throws Exception {
        try (XMLSourceIterator it = new XMLSourceIterator(new LocalFileAccess("empty.xml", "src/test/resources/xml"), "/students" )) {
            Record students = it.next();
            List<Record.Result> student = students.iterate("student");
            assertEquals(1, student.size());
            assertEquals(List.of(new NaturalValue("Venus", NAMESPACES.STRING)), student.get(0).node().getValues("Name"));
            assertEquals(List.of(), students.iterate("teacher"));
            assertThrows(InvalidReferenceException.class, () -> students.iterate("student["));
        }
    }
}
