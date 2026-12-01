package be.ugent.idlab.knows.dataio.export;

import be.ugent.idlab.knows.dataio.access.Access;
import be.ugent.idlab.knows.dataio.access.LocalFileAccess;
import be.ugent.idlab.knows.dataio.compression.Compression;
import org.apache.jena.graph.NodeFactory;
import org.apache.jena.riot.Lang;
import org.apache.jena.riot.RDFParser;
import org.apache.jena.sparql.core.DatasetGraph;
import org.apache.jena.sparql.core.DatasetGraphFactory;
import org.apache.jena.sparql.core.Quad;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.OutputStream;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipInputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ExportTest {

    @Nested
    class CompressionTest {

        private final String file = "/tmp/foo";
        private final String contents = "foo,bar,baz";


        @AfterEach
        public void cleanup() {
            File f = new File("/tmp/foo");
            f.delete();
        }

        @Test
        public void testNone() throws Exception {
            FileExport export = new FileExport(file);
            OutputStream out = export.getOutputStream();
            out.write(contents.getBytes());
            out.close();

            Access access = new LocalFileAccess(file, "", "txt", Charset.defaultCharset());
            String actual = new String(access.getInputStream().readAllBytes());

            assertEquals(contents, actual);
        }

        @Test
        public void testGzip() throws Exception {
            FileExport export = new FileExport(file, Compression.GZip);
            OutputStream out = export.getOutputStream();
            out.write(contents.getBytes());
            out.close();

            Access access = new LocalFileAccess(file, "", "gzip", Charset.defaultCharset(), Compression.GZip);
            String actual = new String(access.getInputStream().readAllBytes());

            assertEquals(contents, actual);
        }

        @Test
        public void testZip() throws Exception {
            FileExport export = new FileExport(file, Compression.Zip, "output.txt");
            OutputStream out = export.getOutputStream();
            out.write(contents.getBytes());
            out.close();

            Access access = new LocalFileAccess(file, "", "zip", Charset.defaultCharset(), Compression.Zip);
            String actual = new String(access.getInputStream().readAllBytes());

            assertEquals(contents, actual);
        }

        @Test
        public void anArchiveEntryIsNamedAfterTheFile(@TempDir Path dir) throws Exception {
            Path zip = dir.resolve("dump.nq.zip");
            try (OutputStream out = new FileExport(zip.toString(), Compression.Zip).getOutputStream()) {
                out.write(contents.getBytes());
            }
            try (ZipInputStream entries = new ZipInputStream(Files.newInputStream(zip))) {
                assertEquals("dump.nq", entries.getNextEntry().getName());
            }
        }

        // longer than the 100 bytes of a plain tar header
        @Test
        public void aTarEntryMayHaveALongName(@TempDir Path dir) throws Exception {
            Path tar = dir.resolve("d".repeat(120) + ".nq.tar.gz");
            try (OutputStream out = new FileExport(tar.toString(), Compression.TarGZ).getOutputStream()) {
                out.write(contents.getBytes());
            }
            Access access = new LocalFileAccess(tar.toString(), "", "tar.gz", Charset.defaultCharset(), Compression.TarGZ);
            assertEquals(contents, new String(access.getInputStream().readAllBytes()));
        }

        @Test
        public void aTarIsWrittenOnceThoughClosedTwice(@TempDir Path dir) throws Exception {
            Path tar = dir.resolve("dump.nq.tar.gz");
            OutputStream out = new FileExport(tar.toString(), Compression.TarGZ).getOutputStream();
            out.write(contents.getBytes());
            out.close();
            out.close();
            Access access = new LocalFileAccess(tar.toString(), "", "tar.gz", Charset.defaultCharset(), Compression.TarGZ);
            assertEquals(contents, new String(access.getInputStream().readAllBytes()));
        }

        @Test
        public void testXZ() throws Exception {
            FileExport export = new FileExport(file, Compression.XZ);
            OutputStream out = export.getOutputStream();
            out.write(contents.getBytes());
            out.close();

            Access access = new LocalFileAccess(file, "", "xz", Charset.defaultCharset(), Compression.XZ);
            String actual = new String(access.getInputStream().readAllBytes());

            assertEquals(contents, actual);
        }

        @Test
        public void testTar() throws Exception {
            FileExport export = new FileExport(file, Compression.Tar, "output.txt");
            OutputStream out = export.getOutputStream();
            out.write(contents.getBytes());
            out.close();

            Access access = new LocalFileAccess(file, "", "tar", Charset.defaultCharset(), Compression.Tar);
            String actual = new String(access.getInputStream().readAllBytes());

            assertEquals(contents, actual);
        }

        @Test
        public void testTarGZ() throws Exception {
            FileExport export = new FileExport(file, Compression.TarGZ, "output.txt");
            OutputStream out = export.getOutputStream();
            out.write(contents.getBytes());
            out.close();

            Access access = new LocalFileAccess(file, "", "tar.gz", Charset.defaultCharset(), Compression.TarGZ);
            String actual = new String(access.getInputStream().readAllBytes());
            assertEquals(contents, actual);
        }

        @Test
        public void testTarXZ() throws Exception {
            FileExport export = new FileExport(file, Compression.TarXZ, "output.txt");
            OutputStream out = export.getOutputStream();
            out.write(contents.getBytes());
            out.close();

            Access access = new LocalFileAccess(file, "", "tar.xz", Charset.defaultCharset(), Compression.TarXZ);
            String actual = new String(access.getInputStream().readAllBytes());
            assertEquals(contents, actual);
        }
    }

    @Nested
    class RDFExportTest {

        private final Quad triple = Quad.create(Quad.defaultGraphIRI, NodeFactory.createURI("http://example.com/s"),
                NodeFactory.createURI("http://example.com/p"), NodeFactory.createLiteralString("é"));
        private final Quad quad = Quad.create(NodeFactory.createURI("http://example.com/g"), triple.asTriple());

        private DatasetGraph write(Lang serialization, Charset encoding, Compression compression, Path file,
                                   Quad... quads) throws Exception {
            try (RDFExport export = new RDFExport(new FileExport(file.toString(), compression), serialization, encoding)) {
                for (Quad q : quads) {
                    export.write(q);
                }
            }
            LocalFileAccess access = new LocalFileAccess(file.toString(), "", "", encoding, compression);
            DatasetGraph read = DatasetGraphFactory.create();
            RDFParser.source(access.getInputStream()).lang(serialization).parse(read);
            return read;
        }

        @Test
        public void nquadsAreWrittenInTheEncoding(@TempDir Path dir) throws Exception {
            DatasetGraph read = write(Lang.NQUADS, StandardCharsets.UTF_16, Compression.None,
                    dir.resolve("out.nq"), triple, quad);
            assertTrue(read.contains(triple));
            assertTrue(read.contains(quad));
        }

        @Test
        public void turtleIsWrittenOnClose(@TempDir Path dir) throws Exception {
            DatasetGraph read = write(Lang.TURTLE, StandardCharsets.UTF_8, Compression.GZip,
                    dir.resolve("out.ttl.gz"), triple);
            assertTrue(read.getDefaultGraph().contains(triple.asTriple()));
        }

        // a character the encoding can't represent would otherwise become '?', another value
        @Test
        public void aCharacterOutsideTheEncodingFailsTheWrite(@TempDir Path dir) {
            Throwable error = assertThrows(Exception.class, () -> write(Lang.NTRIPLES, StandardCharsets.US_ASCII,
                    Compression.None, dir.resolve("out.nt"), triple));
            while (!(error instanceof CharacterCodingException) && error.getCause() != null) {
                error = error.getCause();
            }
            assertTrue(error instanceof CharacterCodingException, error.toString());
        }

        @Test
        public void aSerializationThatJenaDoesNotWriteIsRefusedAtOnce(@TempDir Path dir) {
            assertThrows(IllegalArgumentException.class, () -> new RDFExport(
                    new FileExport(dir.resolve("out.csv").toString()), Lang.CSV, StandardCharsets.UTF_8));
        }

        @Test
        public void anExportClosesOnce(@TempDir Path dir) throws Exception {
            RDFExport export = new RDFExport(new FileExport(dir.resolve("out.ttl").toString()), Lang.TURTLE,
                    StandardCharsets.UTF_8);
            export.write(triple);
            export.close();
            export.close();
        }

        @Test
        public void aSerializationWithoutGraphsRefusesANamedGraph(@TempDir Path dir) throws Exception {
            try (RDFExport export = new RDFExport(new FileExport(dir.resolve("out.nt").toString()), Lang.NTRIPLES,
                    StandardCharsets.UTF_8)) {
                assertThrows(IllegalArgumentException.class, () -> export.write(quad));
            }
        }
    }
}
