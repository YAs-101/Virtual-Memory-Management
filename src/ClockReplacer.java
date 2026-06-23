public class ClockReplacer {
    private PhysicalMemory memory;
    private PageTable pageTable;
    private int clockPointer;  // 时钟指针（0~9 循环）
    private int lastEvictedPage;  // 最近一次被淘汰的页号

    public ClockReplacer(PhysicalMemory memory, PageTable pageTable) {
        this.memory = memory;
        this.pageTable = pageTable;
        this.clockPointer = 0;
    }

    /**
     * 改进型时钟置换算法（Enhanced Clock），4 轮扫描：
     * SCAN 1: R=0, M=0 → 选中，不修改位
     * SCAN 2: R=0, M=1 → 选中，同时清零遇到的 R 位
     * SCAN 3: R=0, M=0 → 选中（SCAN 2 清零后产生的新 R=0 页面）
     * SCAN 4: R=0, M=1 → 选中，同时清零 R（兜底，必然找到）
     */
    public int selectVictim() {
        // SCAN 1: 找 R=0, M=0，不修改任何位
        for (int i = 0; i < Config.FRAME_COUNT; i++) {
            int page = memory.getPageInFrame(clockPointer);
            if (page != -1) {
                PageTableEntry entry = pageTable.getEntry(page);
                if (!entry.isReferenceBit() && !entry.isModifyBit()) {
                    return clockPointer;
                }
            }
            clockPointer = (clockPointer + 1) % Config.FRAME_COUNT;
        }

        // SCAN 2: 找 R=0, M=1，清零所有遇到的 R 位
        for (int i = 0; i < Config.FRAME_COUNT; i++) {
            int page = memory.getPageInFrame(clockPointer);
            if (page != -1) {
                PageTableEntry entry = pageTable.getEntry(page);
                if (!entry.isReferenceBit() && entry.isModifyBit()) {
                    return clockPointer;
                }
                entry.setReferenceBit(false);
            }
            clockPointer = (clockPointer + 1) % Config.FRAME_COUNT;
        }

        // SCAN 3: 找 R=0, M=0（利用 SCAN 2 清零后的 R 位）
        for (int i = 0; i < Config.FRAME_COUNT; i++) {
            int page = memory.getPageInFrame(clockPointer);
            if (page != -1) {
                PageTableEntry entry = pageTable.getEntry(page);
                if (!entry.isReferenceBit() && !entry.isModifyBit()) {
                    return clockPointer;
                }
            }
            clockPointer = (clockPointer + 1) % Config.FRAME_COUNT;
        }

        // SCAN 4: 找 R=0, M=1，同时清零 R（兜底扫描）
        for (int i = 0; i < Config.FRAME_COUNT; i++) {
            int page = memory.getPageInFrame(clockPointer);
            if (page != -1) {
                PageTableEntry entry = pageTable.getEntry(page);
                if (!entry.isReferenceBit() && entry.isModifyBit()) {
                    return clockPointer;
                }
                entry.setReferenceBit(false);
            }
            clockPointer = (clockPointer + 1) % Config.FRAME_COUNT;
        }

        // 理论上 4 轮扫描必然能找到，这里仅做防御
        throw new RuntimeException("改进型时钟算法未能找到牺牲页框");
    }

    /**
     * 置换页面：选择牺牲页 → 移出旧页 → 装入新页 → 指针前移
     */
    public int replacePage(int newPageNumber) {
        int victimFrame = selectVictim();
        int oldPage = memory.getPageInFrame(victimFrame);
        lastEvictedPage = oldPage;                              // 记录被淘汰的页号
        pageTable.remove(oldPage);                              // 从页表移除旧页
        memory.setFrame(victimFrame, newPageNumber);            // 写入新页
        pageTable.load(newPageNumber, victimFrame);             // 更新页表
        clockPointer = (victimFrame + 1) % Config.FRAME_COUNT;  // 指针前移
        return victimFrame;
    }

    /**
     * 返回最近一次被淘汰的页号
     */
    public int getLastEvictedPage() {
        return lastEvictedPage;
    }
}
