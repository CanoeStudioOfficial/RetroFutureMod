package com.canoestudio.retrofuturecore.presentation.versions.client;

import com.canoestudio.retrofuturecore.presentation.client.DebugText;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.util.List;
import java.util.Locale;

@SideOnly(Side.CLIENT)
public final class Look119Client {

    public static volatile int debugEdits;

    private static final AllocationRate RATE = new AllocationRate();

    private Look119Client() {
    }

    static void init() {
        DebugText.add("1.19", "allocation rate", Look119Client::debugText);
    }

    static void debugText(DebugText.Lines lines) {
        int mem = DebugText.Lines.find(lines.right, "Mem: ");
        if (mem < 0 || DebugText.Lines.find(lines.right, "Allocation rate: ") >= 0) {
            return;
        }
        Runtime rt = Runtime.getRuntime();
        long used = rt.totalMemory() - rt.freeMemory();
        lines.right.add(mem + 1, line(RATE.bytesPerSecond(used, System.currentTimeMillis())));
        debugEdits++;
    }

    public static String line(long bytesPerSecond) {
        return String.format(Locale.ROOT, "Allocation rate: %03dMB /s", bytesPerSecond / 1024L / 1024L);
    }

    public static final class AllocationRate {
        private static final List<GarbageCollectorMXBean> GC = ManagementFactory.getGarbageCollectorMXBeans();
        private long lastTime;
        private long lastHeap = -1L;
        private long lastGcCount = -1L;
        private long lastRate;

        long bytesPerSecond(long heap, long now) {
            return bytesPerSecond(heap, now, gcCount());
        }

        public long bytesPerSecond(long heap, long now, long gcCount) {
            if (now - this.lastTime < 500L) {
                return this.lastRate;
            }
            if (this.lastTime != 0L && gcCount == this.lastGcCount) {
                double perSecond = 1000.0 / (double) (now - this.lastTime);
                this.lastRate = Math.round((double) (heap - this.lastHeap) * perSecond);
            }
            this.lastTime = now;
            this.lastHeap = heap;
            this.lastGcCount = gcCount;
            return this.lastRate;
        }

        private static long gcCount() {
            long n = 0L;
            for (GarbageCollectorMXBean bean : GC) {
                n += bean.getCollectionCount();
            }
            return n;
        }
    }
}
