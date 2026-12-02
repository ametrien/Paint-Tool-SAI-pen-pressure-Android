package com.winlator.saipen;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.Collections;

import org.junit.Test;

public class TimelapseShownNamesTest {
    @Test
    public void plainNamesAreShown() {
        assertEquals("cat, Drawing 2", TimelapseVideo.shownNames(Arrays.asList("cat", "Drawing 2")));
    }

    @Test
    public void aJapaneseNameTheDllWroteAsQuestionMarksIsLeftOut() {
        /* 新規キャンバス1 reaches us as seven '?' and the 1 */
        assertEquals("", TimelapseVideo.shownNames(Collections.singletonList("???????1")));
        assertEquals("cat", TimelapseVideo.shownNames(Arrays.asList("???????1", "cat")));
    }

    @Test
    public void nothingToShow() {
        assertEquals("", TimelapseVideo.shownNames(null));
        assertEquals("", TimelapseVideo.shownNames(Arrays.asList("", null)));
    }
}
