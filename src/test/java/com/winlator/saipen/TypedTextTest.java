package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.List;

import org.junit.Test;

public class TypedTextTest {
    @Test
    public void keyboardCharactersStayKeys() {
        assertTrue(TypedText.asKeys("a"));
        assertTrue(TypedText.asKeys("Drawing 2.sai2"));
        assertTrue(TypedText.asKeys("~!@#$%^&*()_+{}|:\"<>?"));
        assertTrue(TypedText.asKeys("\n"));
    }

    @Test
    public void everythingElseIsTypedAsCharacters() {
        assertFalse(TypedText.asKeys("日本語"));
        assertFalse(TypedText.asKeys("あ"));
        assertFalse(TypedText.asKeys("café"));
        assertFalse(TypedText.asKeys("　"));            /* the full-width space */
        assertFalse(TypedText.asKeys("Tokyo東京"));     /* mixed: all of it as characters, in order */
        assertFalse(TypedText.asKeys("🎨"));  /* an emoji */
        assertFalse(TypedText.asKeys("\t"));
    }

    @Test
    public void nothingIsNotKeys() {
        assertFalse(TypedText.asKeys(""));
        assertFalse(TypedText.asKeys(null));
    }

    @Test
    public void shortTextIsOnePiece() {
        assertEquals(Arrays.asList("漢字"), TypedText.pieces("漢字", TypedText.MAX_UNITS));
    }

    @Test
    public void longTextIsSplitAtTheLimit() {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < 300; i++) b.append('あ');
        List<String> p = TypedText.pieces(b.toString(), TypedText.MAX_UNITS);
        assertEquals(3, p.size());
        assertEquals(125, p.get(0).length());
        assertEquals(125, p.get(1).length());
        assertEquals(50, p.get(2).length());
        assertEquals(b.toString(), String.join("", p));
    }

    @Test
    public void surrogatePairIsNeverSplit() {
        /* 3 kanji, then an emoji whose high half would be the 4th unit */
        String s = "日本語🎨絵";
        List<String> p = TypedText.pieces(s, 4);
        assertEquals(Arrays.asList("日本語", "🎨絵"), p);
        assertEquals(s, String.join("", p));
    }

    @Test
    public void nothingToSplit() {
        assertTrue(TypedText.pieces("", 125).isEmpty());
        assertTrue(TypedText.pieces(null, 125).isEmpty());
    }
}
