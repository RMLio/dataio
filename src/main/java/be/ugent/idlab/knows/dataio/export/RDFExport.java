package be.ugent.idlab.knows.dataio.export;

import org.apache.jena.riot.Lang;
import org.apache.jena.riot.RDFLanguages;
import org.apache.jena.riot.RDFWriter;
import org.apache.jena.riot.RDFWriterBuilder;
import org.apache.jena.riot.RDFWriterRegistry;
import org.apache.jena.riot.system.StreamRDF;
import org.apache.jena.riot.system.StreamRDFLib;
import org.apache.jena.sparql.core.DatasetGraph;
import org.apache.jena.sparql.core.DatasetGraphFactory;
import org.apache.jena.sparql.core.Quad;

import java.io.BufferedWriter;
import java.io.Flushable;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;

/**
 * Writes RDF quads to an {@link Export}, in a serialization and a character encoding.
 * N-Triples and N-Quads are written as the quads come;
 * every other serialization collects the quads and writes them on {@link #close()}.
 * A serialization without graphs refuses a quad in a named graph,
 * since writing its triple would drop the graph,
 * and a character that the encoding can't represent fails the write rather than becoming another one.
 */
public final class RDFExport implements AutoCloseable, Flushable {

    private final Lang serialization;
    private final Writer out;
    private final StreamRDF lines;
    private final DatasetGraph collected;
    private boolean closed;

    /**
     * Opens the export.
     *
     * @param export        where the serialization is written
     * @param serialization the RDF serialization, such as {@link Lang#NQUADS} or {@link Lang#TURTLE}
     * @param encoding      the character encoding of the serialization
     * @throws IllegalArgumentException for a serialization that Jena can't write
     */
    public RDFExport(Export export, Lang serialization, Charset encoding) throws Exception {
        if (!RDFWriterRegistry.contains(serialization)) {
            throw new IllegalArgumentException("Jena can't write " + serialization.getLabel());
        }
        this.serialization = serialization;
        this.out = new BufferedWriter(new OutputStreamWriter(export.getOutputStream(), encoding.newEncoder()
                .onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT)));
        if (streams(serialization)) {
            this.lines = StreamRDFLib.writer(out);
            this.lines.start();
            this.collected = null;
        } else {
            this.lines = null;
            this.collected = DatasetGraphFactory.create();
        }
    }

    /** Whether a serialization is written as the quads come: N-Triples and N-Quads. */
    public static boolean streams(Lang serialization) {
        return serialization.equals(Lang.NTRIPLES) || serialization.equals(Lang.NQUADS);
    }

    /** Writes the quads so far to the export, for a serialization written as the quads come. */
    @Override
    public void flush() throws IOException {
        out.flush();
    }

    /**
     * Writes a quad; a quad in the default graph is a triple.
     *
     * @throws IllegalArgumentException for a quad in a named graph when the serialization has no graphs
     */
    public void write(Quad quad) {
        boolean defaultGraph = quad.isDefaultGraph();
        if (!defaultGraph && !RDFLanguages.isQuads(serialization)) {
            throw new IllegalArgumentException("a quad in the named graph " + quad.getGraph()
                    + " for " + serialization.getLabel() + ", which has no graphs");
        }
        if (lines == null) {
            collected.add(quad);
        } else if (defaultGraph) {
            lines.triple(quad.asTriple());
        } else {
            lines.quad(quad);
        }
    }

    /** Writes the collected quads, if any, and closes the export, once. */
    @Override
    public void close() throws IOException {
        if (closed) {
            return;
        }
        closed = true;
        try (out) {
            if (lines != null) {
                lines.finish();
                return;
            }
            // Jena writes UTF-8 bytes, which are written again in the export's encoding
            ByteArrayOutputStream utf8 = new ByteArrayOutputStream();
            RDFWriterBuilder writer = RDFLanguages.isQuads(serialization)
                    ? RDFWriter.source(collected)
                    : RDFWriter.source(collected.getDefaultGraph());
            writer.lang(serialization).output(utf8);
            out.write(utf8.toString(StandardCharsets.UTF_8));
        }
    }
}
