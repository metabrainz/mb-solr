package org.musicbrainz.search.solrwriter.json;

import org.apache.solr.request.SolrQueryRequest;
import org.apache.solr.update.CommitUpdateCommand;
import org.junit.Test;
import org.musicbrainz.search.solrwriter.AbstractMBWriterReleaseGroupTest;
import org.musicbrainz.search.solrwriter.MBJSONWriterTestInterface;

public class MBJSONWriterReleaseGroupTest extends AbstractMBWriterReleaseGroupTest implements MBJSONWriterTestInterface {
	static {
		corename = "release-group";
	}

	@Test
	public void testUntypedReleaseGroupOmitsLegacyTypeFields() throws Exception {
		String untypedMbid = "00000000-0000-4000-8000-000000000001";
		String store = "<release-group xmlns=\"http://musicbrainz.org/ns/mmd-2.0#\" "
				+ "id=\"" + untypedMbid + "\">"
				+ "<title>Untyped</title>"
				+ "</release-group>";
		assertU(adoc("mbid", untypedMbid, "releasegroup", "Untyped", "_store", store));
		try (SolrQueryRequest commitRequest = req()) {
			h.getCore().getUpdateHandler().commit(new CommitUpdateCommand(commitRequest, false));
		}
		String expected = """
				{
				    "created": "${json-unit.matches:validXMLGregorianCalendar}",
				    "count": 1,
				    "offset": 0,
				    "release-groups": [
				        {
				            "id": "00000000-0000-4000-8000-000000000001",
				            "score": 100,
				            "title": "Untyped"
				        }
				    ]
				}""";
		String response = h.query(req("qt", "/advanced", "q", "*:*", "wt", getWritername()));
		compare(expected, response);
	}
}
