package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class Pose3dViewTest {
    @Test
    public void pageAddressesMapToTheAssetFolder() {
        assertEquals("index.html", Pose3dView.assetPath(Pose3dView.HOST));
        assertEquals("index.html", Pose3dView.assetPath(Pose3dView.HOST + "index.html?x=1#y"));
        assertEquals("three/build/three.module.min.js", Pose3dView.assetPath(Pose3dView.HOST + "three/build/three.module.min.js"));
        assertEquals("woman.glb", Pose3dView.assetPath(Pose3dView.HOST + "woman.glb"));
    }

    @Test
    public void nothingOutsideTheFolderNorOnline() {
        assertNull(Pose3dView.assetPath("https://cdn.jsdelivr.net/npm/three/build/three.module.js"));
        assertNull(Pose3dView.assetPath(Pose3dView.HOST + "../saipen/LICENSE"));
        assertNull(Pose3dView.assetPath(Pose3dView.HOST + "three/../../x"));
        assertNull(Pose3dView.assetPath(Pose3dView.HOST + "/etc/passwd"));
        assertNull(Pose3dView.assetPath(null));
    }

    @Test
    public void modulesGetAScriptType() {
        assertEquals("text/javascript", Pose3dView.mimeOf("three/addons/loaders/GLTFLoader.js"));
        assertEquals("text/html", Pose3dView.mimeOf("index.html"));
        assertEquals("model/gltf-binary", Pose3dView.mimeOf("man.glb"));
    }

    @Test
    public void thePageSpeaksPensLanguage() {
        assertEquals("ja", Pose3dView.pageLanguage("ja", "en"));
        assertEquals("ru", Pose3dView.pageLanguage("", "ru"));
        assertEquals("zh", Pose3dView.pageLanguage("zh-CN", "en"));
        assertEquals("zh", Pose3dView.pageLanguage("", "zh-CN"));
        assertEquals("en", Pose3dView.pageLanguage("", "en"));
        assertEquals("en", Pose3dView.pageLanguage(null, "en"));
    }

    @Test
    public void ownModelsAreOnlyGlbFilesInTheirFolder() {
        assertEquals("My dragon.glb", Pose3dView.ownName("own/My%20dragon.glb"));
        assertEquals("a+b.GLB", Pose3dView.ownName("own/a+b.GLB"));
        assertEquals("ドラゴン.glb", Pose3dView.ownName("own/%E3%83%89%E3%83%A9%E3%82%B4%E3%83%B3.glb"));
        assertNull(Pose3dView.ownName("own/notes.txt"));
        assertNull(Pose3dView.ownName("own/x.gltf"));
        assertNull(Pose3dView.ownName("own/sub%2Fx.glb"));
        assertNull(Pose3dView.ownName("own/%2E%2E%2Fsecret.glb"));
        assertNull(Pose3dView.ownName("own/.hidden.glb"));
        assertNull(Pose3dView.ownName("man.glb"));
        assertNull(Pose3dView.ownName(null));
    }

    @Test
    public void theListIsSortedJson() {
        assertEquals("[]", Pose3dView.listJson(null));
        assertEquals("[\"apple.glb\",\"Box.glb\",\"q\\\"uote.glb\"]",
            Pose3dView.listJson(new String[] {"q\"uote.glb", "readme.txt", "Box.glb", "apple.glb", ".x.glb"}));
    }
}
