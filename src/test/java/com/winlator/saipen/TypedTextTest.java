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

    @Test
    public void aWordGrowsLetterByLetter() {
        assertEquals(0, TypedText.backspaces("", "h"));
        assertEquals("h", TypedText.added("", "h"));
        assertEquals(0, TypedText.backspaces("hel", "hell"));
        assertEquals("l", TypedText.added("hel", "hell"));
    }

    @Test
    public void theKeyboardChangesTheWord() {
        /* Backspace while building a word */
        assertEquals(1, TypedText.backspaces("hell", "hel"));
        assertEquals("", TypedText.added("hell", "hel"));
        /* autocorrect */
        assertEquals(2, TypedText.backspaces("teh", "the"));
        assertEquals("he", TypedText.added("teh", "the"));
        /* kana turned into kanji */
        assertEquals(3, TypedText.backspaces("かんじ", "漢字"));
        assertEquals("漢字", TypedText.added("かんじ", "漢字"));
        /* the same word again: nothing to do */
        assertEquals(0, TypedText.backspaces("漢字", "漢字"));
        assertEquals("", TypedText.added("漢字", "漢字"));
        /* the word thrown away */
        assertEquals(3, TypedText.backspaces("abc", ""));
        assertEquals(0, TypedText.backspaces(null, null));
    }

    @Test
    public void anEmojiIsOneBackspace() {
        assertEquals(1, TypedText.backspaces("a🎨", "a"));
        /* two emoji sharing their first half: the whole second one goes */
        assertEquals(1, TypedText.backspaces("🎨", "🌐"));
        assertEquals("🌐", TypedText.added("🎨", "🌐"));
    }

    @Test
    public void englishWordsStayKeys() {
        assertTrue(TypedText.keysWillDo("", "h"));
        assertTrue(TypedText.keysWillDo("teh", "the"));
        assertTrue(TypedText.keysWillDo(null, "word "));
    }

    @Test
    public void japaneseGoesAsOnePieceWithItsBackspaces() {
        /* romaji turning into kana: n, then に */
        assertFalse(TypedText.keysWillDo("n", "に"));
        assertEquals("\bに", TypedText.asTyping("n", "に"));
        /* にほn to にほん: only the n goes */
        assertEquals("\bん", TypedText.asTyping("にほn", "にほん"));
        /* a romaji letter after kana goes as a character too, not a key */
        assertFalse(TypedText.keysWillDo("に", "にh"));
        assertEquals("h", TypedText.asTyping("に", "にh"));
        /* the picked suggestion replaces the kana */
        assertEquals("\b\b\b\b日本語", TypedText.asTyping("にほんご", "日本語"));
        assertEquals("", TypedText.asTyping("日本語", "日本語"));
    }
}
