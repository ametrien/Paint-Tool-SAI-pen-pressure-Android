package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class MemoryUseTest {
    @Test
    public void readsTheNumberOfAField() {
        String status = "Name:\tsai2.exe\nVmPeak:\t 2000000 kB\nVmRSS:\t  839680 kB\nThreads:\t40\n";
        assertEquals(839680, MemoryUse.field(status, "VmRSS:"));
        assertEquals(-1, MemoryUse.field(status, "VmSwap:"));
        assertEquals(-1, MemoryUse.field(null, "VmRSS:"));
        String meminfo = "MemTotal:        3590128 kB\nMemFree:          159440 kB\nMemAvailable:    1316468 kB\n";
        assertEquals(1316468, MemoryUse.field(meminfo, "MemAvailable:"));
    }

    @Test
    public void theMeterLine() {
        assertEquals("RAM: SAI2 820 MB · 1.3 GB free", CpuMeter.memoryLabel(820, 1285));
        assertEquals("RAM: SAI2 1.5 GB", CpuMeter.memoryLabel(1536, -1));
        assertEquals("RAM: SAI2 ? · 900 MB free", CpuMeter.memoryLabel(-1, 900));
        assertNull(CpuMeter.memoryLabel(-1, -1));
    }
}
