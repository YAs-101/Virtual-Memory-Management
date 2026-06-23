import java.util.*;

public class PageTable {
    private Map<Integer, PageTableEntry> entries;
    private List<Integer> loadOrder;  // 维护装入顺序

    public PageTable() {
        entries = new HashMap<>();
        loadOrder = new ArrayList<>();
    }

    /**
     * 获取页表项，不存在则创建并返回
     */
    public PageTableEntry getEntry(int pageNumber) {
        if (!entries.containsKey(pageNumber)) {
            entries.put(pageNumber, new PageTableEntry());
        }
        return entries.get(pageNumber);
    }

    public boolean isInMemory(int pageNumber) {
        PageTableEntry entry = entries.get(pageNumber);
        return entry != null && entry.isValid();
    }

    /**
     * 装入页框，设置valid=true, frameNumber
     */
    public void load(int pageNumber, int frameNumber) {
        PageTableEntry entry = getEntry(pageNumber);
        entry.setValid(true);
        entry.setFrameNumber(frameNumber);
        loadOrder.remove(Integer.valueOf(pageNumber));
        loadOrder.add(pageNumber);
    }

    /**
     * 访问时设置R=true
     */
    public void onAccess(int pageNumber) {
        PageTableEntry entry = getEntry(pageNumber);
        entry.setReferenceBit(true);
    }

    /**
     * 移出内存，valid=false, frameNumber=-1
     */
    public void remove(int pageNumber) {
        PageTableEntry entry = entries.get(pageNumber);
        if (entry != null) {
            entry.setValid(false);
            entry.setFrameNumber(-1);
        }
        loadOrder.remove(Integer.valueOf(pageNumber));
    }

    /**
     * 返回当前驻留页面列表（按装入顺序）
     */
    public List<Integer> getResidentPages() {
        List<Integer> resident = new ArrayList<>();
        for (int page : loadOrder) {
            PageTableEntry entry = entries.get(page);
            if (entry != null && entry.isValid()) {
                resident.add(page);
            }
        }
        return resident;
    }

    public int getFrameNumber(int pageNumber) {
        PageTableEntry entry = entries.get(pageNumber);
        if (entry != null && entry.isValid()) {
            return entry.getFrameNumber();
        }
        return -1;
    }
}
