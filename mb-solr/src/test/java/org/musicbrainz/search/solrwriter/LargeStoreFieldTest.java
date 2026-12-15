package org.musicbrainz.search.solrwriter;

import org.apache.solr.SolrTestCaseJ4;
import org.apache.solr.request.SolrQueryRequest;
import org.apache.solr.update.CommitUpdateCommand;
import org.junit.After;
import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.file.Paths;

/**
 * The _store field holds the whole MMD XML document of an entity, which can
 * be hundreds of kilobytes for a release with many tracks.
 * Single string docValues values are limited to 32766 bytes by Lucene, so
 * this field must keep working without docValues, whatever the default of
 * the schema version is.
 */
public class LargeStoreFieldTest extends SolrTestCaseJ4 {
	private static final int STORE_LENGTH = 100_000;

	@BeforeClass
	public static void beforeClass() throws Exception {
		System.setProperty("solr.directoryFactory", "solr.NRTCachingDirectoryFactory");
		initCore("solrconfig.xml", "schema.xml", Paths.get("../mbsssss").toAbsolutePath(), "release");
	}

	@After
	public void clean() {
		clearIndex();
	}

	@Test
	public void indexesAndReturnsStoreLargerThanDocValuesLimit() throws Exception {
		String store = "x".repeat(STORE_LENGTH);
		// Same required fields as the document of AbstractMBWriterReleaseTest
		assertU(adoc("mbid", MBWriterTestInterface.uuid, "artist", "Someone",
				"artistname", "Someone", "release", "Large", "_store", store));
		// The default update chain ignores commits from clients.
		try (SolrQueryRequest commitRequest = req()) {
			h.getCore().getUpdateHandler().commit(new CommitUpdateCommand(commitRequest, false));
		}
		assertQ(req("qt", "/advanced", "q", "release:large", "fl", "_store"),
				"//result[@numFound='1']",
				"string-length(//result/doc/str[@name='_store'])=" + STORE_LENGTH);
	}
}
