public class PhysicalMemory {
    private int[] frames;  // 存放页号，-1表示空闲

    public PhysicalMemory() {
        frames = new int[Config.FRAME_COUNT];
        for (int i = 0; i < Config.FRAME_COUNT; i++) {
            frames[i] = -1;
        }
    }

    /**
     * 分配一个空闲页框，返回页框号；无空闲返回-1
     */
    public int allocateEmptyFrame() {
        for (int i = 0; i < Config.FRAME_COUNT; i++) {
            if (frames[i] == -1) {
                return i;
            }
        }
        return -1;
    }

    public void setFrame(int frameNumber, int pageNumber) {
        frames[frameNumber] = pageNumber;
    }

    public int getPageInFrame(int frameNumber) {
        return frames[frameNumber];
    }

    public boolean hasFreeFrame() {
        for (int i = 0; i < Config.FRAME_COUNT; i++) {
            if (frames[i] == -1) {
                return true;
            }
        }
        return false;
    }

    public int getUsedFrameCount() {
        int count = 0;
        for (int i = 0; i < Config.FRAME_COUNT; i++) {
            if (frames[i] != -1) {
                count++;
            }
        }
        return count;
    }

    /**
     * 物理地址 = frameNumber * PAGE_SIZE + offset
     */
    public int calculatePhysicalAddress(int frameNumber, int offset) {
        return frameNumber * Config.PAGE_SIZE + offset;
    }
}
