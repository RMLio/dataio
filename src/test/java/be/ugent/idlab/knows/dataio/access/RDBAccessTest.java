package be.ugent.idlab.knows.dataio.access;

import be.ugent.idlab.knows.dataio.record.CSVRecord;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.Map;

/**
 * The lexical forms and datatypes of database values, without a database.
 */
public class RDBAccessTest {
    private static final String XSD = "http://www.w3.org/2001/XMLSchema#";

    @Test
    public void doublesAreCanonical() {
        Assertions.assertEquals("2.0E1", RDBAccess.canonical("20", XSD + "double"));
        Assertions.assertEquals("2.0E1", RDBAccess.canonical("20.0", XSD + "double"));
        Assertions.assertEquals("1.005E1", RDBAccess.canonical("10.05", XSD + "double"));
        Assertions.assertEquals("-1.65E-3", RDBAccess.canonical("-0.00165", XSD + "double"));
        Assertions.assertEquals("0.0E0", RDBAccess.canonical("0", XSD + "double"));
        Assertions.assertEquals("INF", RDBAccess.canonical("Infinity", XSD + "double"));
    }

    @Test
    public void dateTimesAndBooleansAreCanonical() {
        Assertions.assertEquals("2009-10-10T12:12:22", RDBAccess.canonical("2009-10-10 12:12:22", XSD + "dateTime"));
        Assertions.assertEquals("2009-10-10T12:12:22", RDBAccess.canonical("2009-10-10 12:12:22.0", XSD + "dateTime"));
        Assertions.assertEquals("2009-10-10T12:12:22.12", RDBAccess.canonical("2009-10-10 12:12:22.120", XSD + "dateTime"));
        Assertions.assertEquals("false", RDBAccess.canonical("f", XSD + "boolean"));
        Assertions.assertEquals("true", RDBAccess.canonical("1", XSD + "boolean"));
    }

    @Test
    public void otherValuesStayAsTheyAre() {
        Assertions.assertEquals("80.250", RDBAccess.canonical("80.250", XSD + "decimal"));
        Assertions.assertEquals("Monica", RDBAccess.canonical("Monica", null));
        Assertions.assertNull(RDBAccess.canonical(null, XSD + "double"));
    }

    @Test
    public void aColumnHasItsDatatypeInEitherCase() {
        CSVRecord record = new CSVRecord(new String[]{"id"}, new String[]{"10"}, Map.of("id", XSD + "integer"));
        Assertions.assertEquals(XSD + "integer", record.getDataType("ID"));
        Assertions.assertEquals(XSD + "integer", record.getDataType("\"ID\""));
    }
}
