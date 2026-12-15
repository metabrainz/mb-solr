package org.musicbrainz.search.solrwriter;

import org.apache.solr.SolrTestCaseJ4;
import org.apache.solr.request.SolrQueryRequest;
import org.apache.solr.update.CommitUpdateCommand;
import org.junit.After;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.file.Paths;

/**
 * Checks the documented behavior of the url_ancestor and url_descendent
 * search fields of the url core, see
 * https://musicbrainz.org/doc/MusicBrainz_API/Search#URL
 * <ul>
 * <li>url_ancestor: the URL itself, but also any ancestor path;</li>
 * <li>url_descendent: the URL itself, but also any descendent path.</li>
 * </ul>
 * Neither field may match siblings nor URLs that merely share a string prefix
 * with a path segment.
 */
public class UrlPathFieldsTest extends SolrTestCaseJ4 {
	private static final String SOME = "https://example.org/some";
	private static final String STUFF = "https://example.org/some/stuff";
	private static final String HERE = "https://example.org/some/stuff/here";
	private static final String OTHER = "https://example.org/some/other";
	private static final String SOMEWHERE = "https://example.org/somewhere";

	private static final String SOME_MBID = "00000000-0000-4000-8000-000000000001";
	private static final String STUFF_MBID = "00000000-0000-4000-8000-000000000002";
	private static final String HERE_MBID = "00000000-0000-4000-8000-000000000003";
	private static final String OTHER_MBID = "00000000-0000-4000-8000-000000000004";
	private static final String SOMEWHERE_MBID = "00000000-0000-4000-8000-000000000005";

	@BeforeClass
	public static void beforeClass() throws Exception {
		System.setProperty("solr.directoryFactory", "solr.NRTCachingDirectoryFactory");
		initCore("solrconfig.xml", "schema.xml", Paths.get("../mbsssss").toAbsolutePath(), "url");
	}

	@Before
	public void indexUrls() throws Exception {
		assertU(adoc("mbid", SOME_MBID, "url", SOME));
		assertU(adoc("mbid", STUFF_MBID, "url", STUFF));
		assertU(adoc("mbid", HERE_MBID, "url", HERE));
		assertU(adoc("mbid", OTHER_MBID, "url", OTHER));
		assertU(adoc("mbid", SOMEWHERE_MBID, "url", SOMEWHERE));
		commitBypassingUpdateChain();
	}

	/**
	 * The default update chain ignores commits from clients, so commit
	 * through the update handler directly instead of waiting for the
	 * automatic soft commit.
	 */
	private static void commitBypassingUpdateChain() throws Exception {
		try (SolrQueryRequest commitRequest = req()) {
			h.getCore().getUpdateHandler().commit(new CommitUpdateCommand(commitRequest, false));
		}
	}

	@After
	public void clean() {
		clearIndex();
	}

	/**
	 * Searches the way API clients do: Lucene syntax through the advanced
	 * request handler, with the URL as a quoted phrase.
	 */
	private void assertMatches(String field, String url, String... expectedMbids) {
		String[] tests = new String[expectedMbids.length + 1];
		tests[0] = "//result[@numFound='" + expectedMbids.length + "']";
		for (int i = 0; i < expectedMbids.length; i++) {
			tests[i + 1] = "//result/doc/str[@name='mbid'][.='" + expectedMbids[i] + "']";
		}
		assertQ(req("qt", "/advanced", "q", field + ":\"" + url + "\"", "fl", "mbid"), tests);
	}

	@Test
	public void ancestorMatchesSelfAndAncestors() {
		assertMatches("url_ancestor", STUFF, SOME_MBID, STUFF_MBID);
		assertMatches("url_ancestor", HERE, SOME_MBID, STUFF_MBID, HERE_MBID);
	}

	@Test
	public void ancestorOfTopLevelPathMatchesItselfOnly() {
		assertMatches("url_ancestor", SOME, SOME_MBID);
	}

	@Test
	public void descendentMatchesSelfAndDescendents() {
		assertMatches("url_descendent", STUFF, STUFF_MBID, HERE_MBID);
		assertMatches("url_descendent", SOME, SOME_MBID, STUFF_MBID, HERE_MBID, OTHER_MBID);
	}

	@Test
	public void descendentOfLeafPathMatchesItselfOnly() {
		assertMatches("url_descendent", HERE, HERE_MBID);
	}
}
