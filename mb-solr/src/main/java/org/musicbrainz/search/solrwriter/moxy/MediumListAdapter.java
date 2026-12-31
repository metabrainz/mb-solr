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

import jakarta.xml.bind.annotation.XmlElement;
import org.musicbrainz.mmd2.Medium;
import org.musicbrainz.mmd2.MediumList;

import java.math.BigInteger;
import java.util.List;

/**
 * Extends `MediumList` with a descriptive `medium-count` property for JSON
 * output while preserving `count` for backward compatibility (SEARCH-726).
 */
public class MediumListAdapter extends NotUnmarshallableXmlAdapter<MediumListAdapter.AdaptedMediumList, MediumList> {

    public static class AdaptedMediumList extends MediumList {
        @XmlElement(name = "medium-count")
        protected BigInteger mediumCount;
    }

    @Override
    public AdaptedMediumList marshal(MediumList mediumList) throws Exception {
        if (mediumList == null) {
            return null;
        }

        AdaptedMediumList adaptedMediumList = new AdaptedMediumList();
        adaptedMediumList.setCount(mediumList.getCount());
        adaptedMediumList.setOffset(mediumList.getOffset());
        adaptedMediumList.setTrackCount(mediumList.getTrackCount());

        List<Medium> media = mediumList.getMedium();
        if (!media.isEmpty()) {
            adaptedMediumList.getMedium().addAll(media);
        }

        adaptedMediumList.mediumCount = mediumList.getCount();
        return adaptedMediumList;
    }
}
