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
}
