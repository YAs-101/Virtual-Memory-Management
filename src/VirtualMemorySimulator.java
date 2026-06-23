public class VirtualMemorySimulator {

    public static void main(String[] args) {
        printBanner();

        // 创建核心组件
        PhysicalMemory physicalMemory = new PhysicalMemory();
        PageTable pageTable = new PageTable();
        ClockReplacer replacer = new ClockReplacer(physicalMemory, pageTable);

        // 生成地址序列
        AddressGenerator generator = new AddressGenerator();
        int[] addresses = generator.generate();

        // 统计
        int totalAccesses = 0;
        int pageFaults = 0;
        int hits = 0;

        // 处理每个逻辑地址
        for (int i = 0; i < addresses.length; i++) {
            int logicalAddress = addresses[i];
            totalAccesses++;

            // 地址合法性检查
            if (logicalAddress < 0) {
                System.out.printf("[#%02d] 逻辑地址=%d → 无效地址（负数），跳过\n", i + 1, logicalAddress);
                System.out.println("---");
                totalAccesses--;  // 不计入总访问
                continue;
            }

            // 提取页号和偏移量
            int pageNumber = logicalAddress / Config.PAGE_SIZE;
            int offset = logicalAddress % Config.PAGE_SIZE;

            if (pageTable.isInMemory(pageNumber)) {
                // === 命中 ===
                hits++;
                int frameNumber = pageTable.getFrameNumber(pageNumber);
                int physicalAddress = physicalMemory.calculatePhysicalAddress(frameNumber, offset);
                pageTable.onAccess(pageNumber);  // 设置 R=1

                OutputFormatter.printAccess(
                        i + 1, logicalAddress, pageNumber, offset,
                        true, physicalAddress, false, false,
                        null, null, pageTable.getResidentPages()
                );
            } else {
                // === 缺页 ===
                pageFaults++;

                if (physicalMemory.hasFreeFrame()) {
                    // 有空闲页框
                    int freeFrame = physicalMemory.allocateEmptyFrame();
                    physicalMemory.setFrame(freeFrame, pageNumber);
                    pageTable.load(pageNumber, freeFrame);
                    pageTable.onAccess(pageNumber);  // 设置 R=1

                    OutputFormatter.printAccess(
                            i + 1, logicalAddress, pageNumber, offset,
                            false, -1, true, true,
                            freeFrame, null, pageTable.getResidentPages()
                    );
                } else {
                    // 无空闲页框，触发置换
                    int victimFrame = replacer.replacePage(pageNumber);
                    int evictedPage = replacer.getLastEvictedPage();
                    pageTable.onAccess(pageNumber);  // 设置 R=1

                    OutputFormatter.printAccess(
                            i + 1, logicalAddress, pageNumber, offset,
                            false, -1, true, false,
                            victimFrame, evictedPage, pageTable.getResidentPages()
                    );
                }
            }
        }

        // 最终统计输出
        System.out.println();
        OutputFormatter.printStatistics(totalAccesses, pageFaults, hits);
        System.out.println("模拟结束");
    }

    private static void printBanner() {
        System.out.println("========================================");
        System.out.println("       虚拟存储器管理系统");
        System.out.println("   请求分页存储管理 & 改进型时钟置换");
        System.out.println("========================================");
        System.out.println();
    }
}
