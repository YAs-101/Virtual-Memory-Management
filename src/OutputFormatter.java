import java.util.List;

public class OutputFormatter {

    /**
     * 输出单次访问结果
     */
    public static void printAccess(int index, int logicalAddress, int pageNumber,
                                   int offset, boolean hit, int physicalAddress,
                                   boolean pageFault, boolean usedFreeFrame,
                                   Integer freeFrameOrVictim, Integer evictedPage,
                                   List<Integer> residentPages) {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("[#%02d] 逻辑地址=%d → 页号=%d, 偏移=%d | ",
                index, logicalAddress, pageNumber, offset));

        if (hit) {
            sb.append(String.format("命中! 物理地址=%d | ", physicalAddress));
        } else if (pageFault) {
            if (usedFreeFrame) {
                sb.append(String.format("缺页! → 装入空闲页框[%d] | ", freeFrameOrVictim));
            } else {
                sb.append(String.format("缺页! → 置换页框[%d](淘汰页%d) | ",
                        freeFrameOrVictim, evictedPage));
            }
        }

        sb.append("驻留: " + formatResidentPages(residentPages));
        System.out.println(sb.toString());
        System.out.println("---");
    }

    /**
     * 输出最终统计
     */
    public static void printStatistics(int totalAccesses, int pageFaults, int hits) {
        double faultRate = totalAccesses > 0 ? (double) pageFaults / totalAccesses * 100 : 0;

        System.out.println("========================================");
        System.out.println("           虚拟存储器管理 — 统计结果");
        System.out.println("========================================");
        System.out.println("置换算法:   改进型时钟 (Enhanced Clock)");
        System.out.println("页  大  小: 1 KB");
        System.out.println("内存容量:   10 KB");
        System.out.println("页  框  数: " + Config.FRAME_COUNT);
        System.out.println("----------------------------------------");
        System.out.println("总访问次数:   " + totalAccesses);
        System.out.println("缺页次数:     " + pageFaults);
        System.out.println("命中次数:     " + hits);
        System.out.printf("缺  页  率:   %.2f%%\n", faultRate);
        System.out.println("========================================");
    }

    private static String formatResidentPages(List<Integer> residentPages) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < residentPages.size(); i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(residentPages.get(i));
        }
        sb.append("]");
        return sb.toString();
    }
}
