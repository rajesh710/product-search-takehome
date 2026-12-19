package com.example.productsearch.mongo;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PrefixRangeTest {

    @Test
    void incrementsTheLastCharacter() {
        assertThat(PrefixRange.upperBoundExclusive("alpha")).contains("alphb");
        assertThat(PrefixRange.upperBoundExclusive("a+b")).contains("a+c");
    }

    @Test
    void regexMetacharactersAreOrdinaryCharacters() {
        assertThat(PrefixRange.upperBoundExclusive(".*")).contains(".+");
    }

    @Test
    void handlesSupplementaryCodePoints() {
        String grinningFace = "\uD83D\uDE00"; // U+1F600
        String nextFace = "\uD83D\uDE01"; // U+1F601

        assertThat(PrefixRange.upperBoundExclusive("ab" + grinningFace)).contains("ab" + nextFace);
    }

    @Test
    void skipsTheSurrogateGap() {
        assertThat(PrefixRange.upperBoundExclusive("\uD7FF")).contains("\uE000");
    }

    @Test
    void carriesOverTheHighestCodePoint() {
        String highest = new String(Character.toChars(Character.MAX_CODE_POINT));

        assertThat(PrefixRange.upperBoundExclusive("ab" + highest)).contains("ac");
        assertThat(PrefixRange.upperBoundExclusive(highest)).isEmpty();
    }

    @Test
    void emptyPrefixHasNoBound() {
        assertThat(PrefixRange.upperBoundExclusive("")).isEmpty();
    }
}
