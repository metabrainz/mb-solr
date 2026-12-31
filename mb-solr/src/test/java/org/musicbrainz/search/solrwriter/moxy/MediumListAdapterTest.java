/* Copyright (c) 2027 MetaBrainz Foundation
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions
 * are met:
 * 1. Redistributions of source code must retain the above copyright
 *    notice, this list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright
 *    notice, this list of conditions and the following disclaimer in the
 *    documentation and/or other materials provided with the distribution.
 * 3. Neither the name of the MusicBrainz project nor the names of the
 *    contributors may be used to endorse or promote products derived from
 *    this software without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS
 * "AS IS" AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT
 * LIMITED TO, THE IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR
 * A PARTICULAR PURPOSE ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT
 * OWNER OR CONTRIBUTORS BE LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL,
 * SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED
 * TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR
 * PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF
 * LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING
 * NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */

package org.musicbrainz.search.solrwriter.moxy;

import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.Marshaller;
import org.eclipse.persistence.jaxb.JAXBContextFactory;
import org.eclipse.persistence.jaxb.JAXBContextProperties;
import org.junit.BeforeClass;
import org.junit.Test;
import org.musicbrainz.mmd2.Medium;
import org.musicbrainz.mmd2.MediumList;
import org.musicbrainz.mmd2.Metadata;
import org.musicbrainz.mmd2.Release;
import org.musicbrainz.mmd2.ReleaseList;

import java.io.StringWriter;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.math.BigInteger;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import static net.javacrumbs.jsonunit.JsonMatchers.jsonEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThat;

public class MediumListAdapterTest {

    private static JAXBContext jsonContext;

    @BeforeClass
    public static void createContext() throws Exception {
        jsonContext = JAXBContextFactory.createContext(
                new Class[] { Metadata.class },
                java.util.Map.of(
                        JAXBContextProperties.OXM_METADATA_SOURCE, "oxml.xml",
                        JAXBContextProperties.MEDIA_TYPE, "application/json",
                        JAXBContextProperties.JSON_INCLUDE_ROOT, false,
                        JAXBContextProperties.JSON_VALUE_WRAPPER, "name"
                )
        );
    }

    private String marshalRelease(Release release) throws Exception {
        ReleaseList releaseList = new ReleaseList();
        releaseList.setCount(BigInteger.ONE);
        releaseList.setOffset(BigInteger.ZERO);
        releaseList.getRelease().add(release);

        Metadata metadata = new Metadata();
        metadata.setReleaseList(releaseList);

        Marshaller marshaller = jsonContext.createMarshaller();
        StringWriter writer = new StringWriter();
        marshaller.marshal(metadata, writer);
        return writer.toString();
    }

    private Release newRelease(MediumList mediumList) {
        Release release = new Release();
        release.setId("871f12ec-6259-4e93-b440-9108559c38b1");
        release.setMediumList(mediumList);
        return release;
    }

    private Medium newMedium(int position) {
        Medium medium = new Medium();
        medium.setPosition(BigInteger.valueOf(position));
        return medium;
    }

    @Test
    public void testMarshalsMediumCountAndLegacyCount() throws Exception {
        MediumList mediumList = new MediumList();
        mediumList.setCount(BigInteger.valueOf(2));
        mediumList.setTrackCount(BigInteger.valueOf(20));
        mediumList.getMedium().add(newMedium(1));
        mediumList.getMedium().add(newMedium(2));

        String actual = marshalRelease(newRelease(mediumList));
        String expected = "{"
                + "\"count\": 1,"
                + "\"offset\": 0,"
                + "\"releases\": [{"
                + "\"id\": \"871f12ec-6259-4e93-b440-9108559c38b1\","
                + "\"count\": 2,"
                + "\"medium-count\": 2,"
                + "\"track-count\": 20,"
                + "\"media\": [{\"position\": 1}, {\"position\": 2}]"
                + "}]}";

        assertThat(actual, jsonEquals(expected));
    }

    @Test
    public void testOmitsCountsWhenCountIsNull() throws Exception {
        MediumList mediumList = new MediumList();
        mediumList.setTrackCount(BigInteger.valueOf(10));
        mediumList.getMedium().add(newMedium(1));

        String actual = marshalRelease(newRelease(mediumList));
        String expected = "{"
                + "\"count\": 1,"
                + "\"offset\": 0,"
                + "\"releases\": [{"
                + "\"id\": \"871f12ec-6259-4e93-b440-9108559c38b1\","
                + "\"track-count\": 10,"
                + "\"media\": [{\"position\": 1}]"
                + "}]}";

        assertThat(actual, jsonEquals(expected));
    }

    @Test
    public void testZeroCountDoesNotEmitEmptyMediaArray() throws Exception {
        MediumList mediumList = new MediumList();
        mediumList.setCount(BigInteger.ZERO);

        String actual = marshalRelease(newRelease(mediumList));
        String expected = "{"
                + "\"count\": 1,"
                + "\"offset\": 0,"
                + "\"releases\": [{"
                + "\"id\": \"871f12ec-6259-4e93-b440-9108559c38b1\","
                + "\"count\": 0,"
                + "\"medium-count\": 0"
                + "}]}";

        assertThat(actual, jsonEquals(expected));
    }

    @Test
    public void testNullMediumListEmitsNoMediumProperties() throws Exception {
        MediumListAdapter adapter = new MediumListAdapter();
        assertNull(adapter.marshal(null));

        String actual = marshalRelease(newRelease(null));
        String expected = "{"
                + "\"count\": 1,"
                + "\"offset\": 0,"
                + "\"releases\": [{"
                + "\"id\": \"871f12ec-6259-4e93-b440-9108559c38b1\""
                + "}]}";

        assertThat(actual, jsonEquals(expected));
    }

    @Test
    public void testCopiesAllDeclaredMediumListFields() throws Exception {
        Set<String> declaredFields = Arrays.stream(MediumList.class.getDeclaredFields())
                .filter(field -> !Modifier.isStatic(field.getModifiers()) && !field.isSynthetic())
                .map(Field::getName)
                .collect(Collectors.toSet());
        assertEquals(Set.of("trackCount", "medium", "count", "offset"), declaredFields);

        Medium first = newMedium(1);
        Medium second = newMedium(2);
        MediumList source = new MediumList();
        source.setCount(BigInteger.valueOf(2));
        source.setOffset(BigInteger.ONE);
        source.setTrackCount(BigInteger.valueOf(20));
        source.getMedium().add(first);
        source.getMedium().add(second);

        MediumListAdapter adapter = new MediumListAdapter();
        MediumListAdapter.AdaptedMediumList adapted = adapter.marshal(source);

        assertEquals(source.getCount(), adapted.getCount());
        assertEquals(source.getOffset(), adapted.getOffset());
        assertEquals(source.getTrackCount(), adapted.getTrackCount());
        assertEquals(source.getMedium(), adapted.getMedium());
        assertEquals(source.getCount(), adapted.mediumCount);
    }
}
