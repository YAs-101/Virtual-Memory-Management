public class PageTableEntry {
    private int frameNumber;       // 物理页框号，-1表示不在内存
    private boolean referenceBit;  // R位（引用位）
    private boolean modifyBit;     // M位（修改位）
    private boolean valid;         // 有效位

    public PageTableEntry() {
        this.frameNumber = -1;
        this.referenceBit = false;
        this.modifyBit = false;
        this.valid = false;
    }

    public int getFrameNumber() {
        return frameNumber;
    }

    public void setFrameNumber(int frameNumber) {
        this.frameNumber = frameNumber;
    }

    public boolean isReferenceBit() {
        return referenceBit;
    }

    public void setReferenceBit(boolean referenceBit) {
        this.referenceBit = referenceBit;
    }

    public boolean isModifyBit() {
        return modifyBit;
    }

    public void setModifyBit(boolean modifyBit) {
        this.modifyBit = modifyBit;
    }

    public boolean isValid() {
        return valid;
    }

    public void setValid(boolean valid) {
        this.valid = valid;
    }
}
