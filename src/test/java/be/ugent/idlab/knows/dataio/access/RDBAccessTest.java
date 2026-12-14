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
    public void doublesHaveOneFormPerValue() {
        Assertions.assertEquals("20.0", RDBAccess.lexicalForm("20", XSD + "double"));
        Assertions.assertEquals("20.0", RDBAccess.lexicalForm("2.0E1", XSD + "double"));
        Assertions.assertEquals("1.65", RDBAccess.lexicalForm("1.65", XSD + "double"));
        Assertions.assertEquals("INF", RDBAccess.lexicalForm("Infinity", XSD + "double"));
        Assertions.assertEquals("-INF", RDBAccess.lexicalForm("-Infinity", XSD + "double"));
        Assertions.assertEquals("NaN", RDBAccess.lexicalForm("NaN", XSD + "double"));
    }

    @Test
    public void dateTimesAndBooleansHaveOneFormPerValue() {
        Assertions.assertEquals("2009-10-10T12:12:22", RDBAccess.lexicalForm("2009-10-10 12:12:22", XSD + "dateTime"));
        Assertions.assertEquals("2009-10-10T12:12:22", RDBAccess.lexicalForm("2009-10-10 12:12:22.0", XSD + "dateTime"));
        Assertions.assertEquals("2009-10-10T12:12:22.12", RDBAccess.lexicalForm("2009-10-10 12:12:22.120", XSD + "dateTime"));
        Assertions.assertEquals("2009-10-10T12:12:22.5+10:00", RDBAccess.lexicalForm("2009-10-10 12:12:22.50+10:00", XSD + "dateTime"));
        Assertions.assertEquals("2009-10-10T12:12:22-05:00", RDBAccess.lexicalForm("2009-10-10 12:12:22-05", XSD + "dateTime"));
        Assertions.assertEquals("false", RDBAccess.lexicalForm("f", XSD + "boolean"));
        Assertions.assertEquals("true", RDBAccess.lexicalForm("1", XSD + "boolean"));
    }

    @Test
    public void otherValuesStayAsTheyAre() {
        Assertions.assertEquals("80.250", RDBAccess.lexicalForm("80.250", XSD + "decimal"));
        Assertions.assertEquals("Monica", RDBAccess.lexicalForm("Monica", null));
        Assertions.assertNull(RDBAccess.lexicalForm(null, XSD + "double"));
    }

    @Test
    public void aColumnHasItsDatatypeInEitherCase() {
        CSVRecord record = new CSVRecord(new String[]{"id"}, new String[]{"10"}, Map.of("id", XSD + "integer"), true);
        Assertions.assertEquals(XSD + "integer", record.getDataType("ID"));
        Assertions.assertEquals(XSD + "integer", record.getDataType("\"ID\""));
        Assertions.assertEquals("10", record.get("ID").getValue());
    }

    @Test
    public void aColumnWithTheExactNameWins() {
        CSVRecord record = new CSVRecord(new String[]{"ID", "id"}, new String[]{"10", "ten"},
                Map.of("ID", XSD + "integer", "id", XSD + "string"), true);
        Assertions.assertEquals(XSD + "string", record.getDataType("id"));
        Assertions.assertEquals("ten", record.get("id").getValue());
    }
}
