package be.ugent.idlab.knows.dataio.records;

import be.ugent.idlab.knows.dataio.access.LocalFileAccess;
import be.ugent.idlab.knows.dataio.access.VirtualAccess;
import be.ugent.idlab.knows.dataio.exceptions.InvalidReferenceException;
import be.ugent.idlab.knows.dataio.iterators.JSONSourceIterator;
import be.ugent.idlab.knows.dataio.iterators.SourceIterator;
import be.ugent.idlab.knows.dataio.record.NaturalValue;
import be.ugent.idlab.knows.dataio.record.Record;
import be.ugent.idlab.knows.dataio.record.RecordValue;
import be.ugent.idlab.knows.dataio.utils.NAMESPACES;
import com.jayway.jsonpath.Configuration;
import com.jayway.jsonpath.Option;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;

public class JSONRecordTest {

    @Test
    public void testTwoDotsIterator() throws Exception{
        List<Object> results;
        try (SourceIterator it = new JSONSourceIterator(new LocalFileAccess("artworks.json", "src/test/resources/json/jsonPathTwoDotsTest", NAMESPACES.XSD + "string"), "$")) {
            results = new ArrayList<>();
            it.forEachRemaining(r -> results.addAll((List<?>)r.get("..children[*].id").getValue()));
        }
        assertEquals(List.of(29L,91L,31L,2815L,177L,95L,97L,273L,544L,2653L,451L,799L), results);
    }

   @Test
    public void testExistingIterationPathNormalValue() throws Exception {
        try (SourceIterator it = new JSONSourceIterator(new LocalFileAccess("null_value.json", "src/test/resources/json", NAMESPACES.XSD + "string"), "$")) {
            Record result = it.next();
            RecordValue value = result.get("$");
            assertTrue(value.isOk());
            assertInstanceOf(LinkedHashMap.class, value.getValue());
        }
    }

    @Test
    public void testExistingIterationPathNullValue() throws Exception {
        try (SourceIterator it = new JSONSourceIterator(new LocalFileAccess("null_value.json", "src/test/resources/json", NAMESPACES.XSD + "string"), "$.null")) {
            Record result = it.next();
            RecordValue value = result.get("@");
            assertTrue(value.isEmpty());
        }
    }

    @Test
    public void testUnExistingIterationPath() throws Exception {
        // A null value
        try (SourceIterator it = new JSONSourceIterator(new LocalFileAccess("null_value.json", "src/test/resources/json", NAMESPACES.XSD + "string"), "$.unexisting")) {
            it.next();
        } catch (NoSuchElementException e) {
            // This should fail
            return;
        }
        fail("NoSuchElementException expected");
    }

    @Test
    public void testExistingReferenceNormalValue() throws Exception{
        try (SourceIterator it = new JSONSourceIterator(new LocalFileAccess("null_value.json", "src/test/resources/json", NAMESPACES.XSD + "string"), "$.array[*]")) {
            Record result = it.next();
            RecordValue value = result.get("two");
            assertTrue(value.isOk());
            assertEquals(2, ((Long)value.getValue()).longValue());
        }
    }

    @Test
    public void testExistingReferenceNullValue() throws Exception{
        try (SourceIterator it = new JSONSourceIterator(new LocalFileAccess("null_value.json", "src/test/resources/json", NAMESPACES.XSD + "string"), "$.array[*]")) {
            Record result = it.next();
            RecordValue value = result.get("null");
            assertTrue(value.isEmpty());
        }
    }

    @Test
    public void testNonExistingReference() throws Exception{
        try (SourceIterator it = new JSONSourceIterator(new LocalFileAccess("null_value.json", "src/test/resources/json", NAMESPACES.XSD + "string"), "$.array[*]")) {
            Record result = it.next();
            RecordValue value = result.get("joske");
            assertTrue(value.isNotFound());
        }
    }

    private static final String DOCUMENT = """
            {"people": [
              {"name": "Venus", "Country Code": "BE", "age": 21, "height": 1.75, "student": true,
               "steps": 1e3, "weight": 6.5e1, "dust": 1e-3, "light": 1e21, "far": 1e2147483648,
               "nick": null, "pets": ["cat", null, "dog"], "address": {"city": "Ghent"}},
              {"name": "Mars", "age": 30, "pets": []}
            ]}""";

    private static Record firstPerson() throws Exception {
        try (SourceIterator it = new JSONSourceIterator(new VirtualAccess(DOCUMENT.getBytes(StandardCharsets.UTF_8)), "$.people[*]")) {
            return it.next();
        }
    }

    private static NaturalValue xsd(String lexicalForm, String datatype) {
        return new NaturalValue(lexicalForm, NAMESPACES.XSD + datatype);
    }

    @Test
    public void testGetValuesDefinitePath() throws Exception {
        Record person = firstPerson();
        assertEquals(List.of(xsd("Venus", "string")), person.getValues("name"));
        assertEquals(List.of(xsd("Venus", "string")), person.getValues("$.name"));
        assertEquals(List.of(xsd("21", "integer")), person.getValues("age"));
        assertEquals(List.of(xsd("1.75", "double")), person.getValues("height"));
        assertEquals(List.of(xsd("1000", "integer")), person.getValues("steps"));
        // an exponent beyond BigDecimal's range stays a double
        assertEquals(NAMESPACES.XSD + "double", person.getValues("far").getFirst().datatype());
        assertEquals(List.of(xsd("65.0", "double")), person.getValues("weight"));
        assertEquals(List.of(xsd("0.001", "double")), person.getValues("dust"));
        assertEquals(List.of(xsd("1.0E21", "double")), person.getValues("light"));
        assertEquals(List.of(xsd("true", "boolean")), person.getValues("student"));
        assertEquals(List.of(xsd("Ghent", "string")), person.getValues("address.city"));
    }

    @Test
    public void testGetValuesIndefinitePath() throws Exception {
        Record person = firstPerson();
        assertEquals(List.of(xsd("cat", "string"), xsd("dog", "string")), person.getValues("pets[*]"));
        assertEquals(List.of(), person.getValues("unknown[*]"));
    }

    @Test
    public void testGetValuesArrayAndObjectResult() throws Exception {
        Record person = firstPerson();
        List<NaturalValue> pets = person.getValues("pets");
        assertEquals(List.of(NaturalValue.noLexicalForm()), pets);
        assertFalse(pets.get(0).hasLexicalForm());
        assertEquals(List.of(NaturalValue.noLexicalForm()), person.getValues("address"));
    }

    @Test
    public void testIterate() throws Exception {
        Record person = firstPerson();
        List<Record.Result> pets = person.iterate("pets[*]");
        assertEquals(List.of(xsd("cat", "string"), xsd("dog", "string")),
                pets.stream().map(Record.Result::value).toList());
        assertEquals(List.of(xsd("dog", "string")), pets.get(1).node().getValues("@"));
        List<Record.Result> address = person.iterate("address");
        assertEquals(NaturalValue.noLexicalForm(), address.get(0).value());
        assertEquals(List.of(xsd("Ghent", "string")), address.get(0).node().getValues("city"));
        assertEquals(List.of(), person.iterate("nick"));
        assertThrows(InvalidReferenceException.class, () -> person.iterate("$.pets[?(@"));
    }

    @Test
    public void testGetValuesNullAndMissing() throws Exception {
        Record person = firstPerson();
        assertEquals(List.of(), person.getValues("nick"));
        assertEquals(List.of(), person.getValues("joske"));
    }

    @Test
    public void testGetValuesInvalidPath() throws Exception {
        Record person = firstPerson();
        InvalidReferenceException e = assertThrows(InvalidReferenceException.class, () -> person.getValues("$.pets[?(@"));
        assertTrue(e.getMessage().contains("$.pets[?(@"));
    }

    @Test
    public void testGetValuesSpace() throws Exception {
        Record person = firstPerson();
        assertEquals(List.of(xsd("BE", "string")), person.getValues("Country Code"));
        assertEquals(List.of(xsd("BE", "string")), person.getValues("$['Country Code']"));
    }

    @Test
    public void testGetBracketedRootReferenceWithSpace() throws Exception {
        RecordValue value = firstPerson().get("$['Country Code']");
        assertTrue(value.isOk());
        assertEquals("BE", value.getValue());
    }

    @Test
    public void testGetValuesIgnoresGlobalDefaults() throws Exception {
        Record person = firstPerson();
        try {
            Configuration.setDefaults(new Configuration.Defaults() {
                private final Configuration configuration = Configuration.builder().options(Option.ALWAYS_RETURN_LIST).build();

                @Override
                public com.jayway.jsonpath.spi.json.JsonProvider jsonProvider() {
                    return configuration.jsonProvider();
                }

                @Override
                public java.util.Set<Option> options() {
                    return configuration.getOptions();
                }

                @Override
                public com.jayway.jsonpath.spi.mapper.MappingProvider mappingProvider() {
                    return configuration.mappingProvider();
                }
            });
            assertEquals(List.of(xsd("Venus", "string")), person.getValues("name"));
            assertEquals(List.of(NaturalValue.noLexicalForm()), person.getValues("pets"));
        } finally {
            Configuration.setDefaults(null);
        }
    }

    @Test
    public void testUTF16File() throws Exception {
        try (SourceIterator it = new JSONSourceIterator(new LocalFileAccess("utf16.json", "src/test/resources/json", NAMESPACES.XSD + "string", StandardCharsets.UTF_16), "$")) {
            assertEquals(List.of(xsd("Zoë €", "string")), it.next().getValues("name"));
        }
    }

    @Test
    public void testUTF16Message() throws Exception {
        byte[] message = "{\"name\": \"Zoë\"}".getBytes(StandardCharsets.UTF_16LE);
        try (SourceIterator it = new JSONSourceIterator(VirtualAccess.of(message, StandardCharsets.UTF_16LE), "$")) {
            assertEquals(List.of(xsd("Zoë", "string")), it.next().getValues("name"));
        }
    }

    @Test
    public void testGetValuesFunctions() throws Exception {
        try (SourceIterator it = new JSONSourceIterator(new VirtualAccess(DOCUMENT.getBytes(StandardCharsets.UTF_8)), "$.people[*]")) {
            Record venus = it.next();
            assertEquals(List.of(xsd("3", "integer")), venus.getValues("$.pets.length()"));
            assertEquals(1, venus.getValues("$..pets.length()").size());
            Record mars = it.next();
            assertThrows(InvalidReferenceException.class, () -> mars.getValues("$.pets.min()"));
        }
    }
}
