import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;

/**
 * 虚拟存储器管理系统 — 桌面端 GUI
 * 集成输入、运行、访问日志表格、统计面板、饼图/柱状图
 */
public class VirtualMemoryUI extends JFrame {

    // ==================== 数据模型 ====================
    static class AccessRecord {
        int index;
        int logicalAddress;
        int pageNumber;
        int offset;
        boolean hit;
        int physicalAddress;
        boolean pageFault;
        boolean usedFreeFrame;
        Integer frameNumber;       // 空闲页框号 or 置换页框号
        Integer evictedPage;      // 被淘汰页号（置换时）
        List<Integer> residentPages;
    }

    // ==================== 预设测试数据 ====================
    private static final String[] PRESET_NAMES = {
        "自定义输入",
        "测试1: 填满10页框",
        "测试2: 重复访问 (R位保护)",
        "测试3: 全缺页 (20个不同页)",
        "测试4: 混合命中 (50个地址)",
        "测试5: 局部性访问",
    };
    private static final String[] PRESET_DATA = {
        "",
        "0 1024 2048 3072 4096 5120 6144 7168 8192 9216",
        "0 0 0 0 0 1024 2048 3072 4096 5120 6144 7168 8192 9216 10240",
        "0 1024 2048 3072 4096 5120 6144 7168 8192 9216 10240 11264 12288 13312 14336 15360 16384 17408 18432 19456",
        "0 1024 2048 3072 4096 5120 6144 7168 8192 9216 10240 11264 12288 13312 14336 15360 16384 17408 18432 19456 0 0 0 0 0 1024 0 1024 2048 3072 4096 5120 6144 7168 8192 9216 10240 11264 12288 13312 14336 15360 16384 17408 18432 19456 20480 21504 22528 23552",
        "0 0 1024 0 2048 2048 0 3072 1024 4096 0 5120 2048 6144 7168 7168 8192 9216 0 1024 0 10240 2048 11264 3072 12288 4096 0 5120 6144 6144 7168 8192 9216 10240 0 11264 12288 13312 14336 15360 16384 17408 18432 19456",
    };

    // ==================== UI 组件 ====================
    // 输入区
    private JRadioButton manualRadio, randomRadio;
    private JTextField addressInput;
    private JTextField countInput;
    private JButton runButton;
    private JComboBox<String> presetCombo;

    // 表格
    private JTable resultTable;
    private AccessTableModel tableModel;

    // 统计
    private JLabel totalLabel, faultLabel, hitLabel, rateLabel;

    // 图表
    private PieChartPanel pieChart;
    private BarChartPanel barChart;
    private LineChartPanel lineChart;

    // 数据
    private List<AccessRecord> records;
    private int totalAccesses, totalFaults, totalHits;



    // ==================== 构造 ====================
    public VirtualMemoryUI() {
        super("虚拟存储器管理系统 — 请求分页 & 改进型时钟置换");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(0, 0));

        records = new ArrayList<>();

        // 顶部：输入面板
        add(createInputPanel(), BorderLayout.NORTH);

        // 中间：分隔面板（左侧表格 + 右侧图表/统计）
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                createTablePanel(), createRightPanel());
        split.setResizeWeight(0.55);
        split.setDividerSize(6);
        add(split, BorderLayout.CENTER);

        setSize(1200, 780);
        setLocationRelativeTo(null);
        setVisible(true);
    }



    // ==================== 输入面板 ====================
    private JPanel createInputPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 0));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 15, 10, 15));
        panel.setBackground(new Color(240, 244, 248));

        // 左侧：模式选择 + 预设 + 输入
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        left.setOpaque(false);

        manualRadio = new JRadioButton("手工", true);
        randomRadio = new JRadioButton("随机");
        ButtonGroup group = new ButtonGroup();
        group.add(manualRadio);
        group.add(randomRadio);

        // 预设下拉菜单
        presetCombo = new JComboBox<>(PRESET_NAMES);
        presetCombo.setFont(new Font("微软雅黑", Font.PLAIN, 12));
        presetCombo.setToolTipText("选择预设测试场景");
        presetCombo.addActionListener(e -> {
            int idx = presetCombo.getSelectedIndex();
            if (idx > 0) {
                manualRadio.setSelected(true);
                addressInput.setEnabled(true);
                addressInput.setText(PRESET_DATA[idx]);
                countInput.setEnabled(false);
            }
        });

        addressInput = new JTextField(24);
        addressInput.setToolTipText("空格分隔的地址，如 0 1024 2048 3072");
        countInput = new JTextField(5);
        countInput.setText("50");
        countInput.setEnabled(false);

        manualRadio.addActionListener(e -> {
            addressInput.setEnabled(true);
            countInput.setEnabled(false);
        });
        randomRadio.addActionListener(e -> {
            addressInput.setEnabled(false);
            countInput.setEnabled(true);
        });

        left.add(manualRadio);
        left.add(randomRadio);
        left.add(new JLabel("预设:"));
        left.add(presetCombo);
        left.add(new JLabel("地址:"));
        left.add(addressInput);
        left.add(new JLabel("数量:"));
        left.add(countInput);

        // 右侧：运行按钮
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        right.setOpaque(false);

        runButton = new JButton("运  行");
        runButton.setFont(new Font("微软雅黑", Font.BOLD, 14));
        runButton.setForeground(Color.WHITE);
        runButton.setBackground(new Color(33, 150, 243));
        runButton.setFocusPainted(false);
        runButton.setBorder(BorderFactory.createEmptyBorder(7, 28, 7, 28));
        runButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        // Nimbus 兼容：禁用 Nimbus 自绘背景，让 setBackground 生效
        runButton.putClientProperty("Nimbus.Overrides", UIManager.getDefaults());
        runButton.putClientProperty("Nimbus.Overrides.InheritDefaults", true);
        runButton.addActionListener(e -> runSimulation());

        right.add(runButton);

        panel.add(left, BorderLayout.CENTER);
        panel.add(right, BorderLayout.EAST);

        return panel;
    }



    // ==================== 表格面板 ====================
    private JPanel createTablePanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 5));
        panel.setBorder(BorderFactory.createEmptyBorder(8, 10, 10, 5));

        JLabel title = new JLabel("访问日志");
        title.setFont(new Font("微软雅黑", Font.BOLD, 14));

        tableModel = new AccessTableModel();
        resultTable = new JTable(tableModel);
        resultTable.setFont(new Font("微软雅黑", Font.PLAIN, 12));
        resultTable.setRowHeight(24);
        resultTable.getTableHeader().setFont(new Font("微软雅黑", Font.BOLD, 12));
        resultTable.getTableHeader().setReorderingAllowed(false);
        resultTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);

        // 列宽
        setColumnWidths();

        // 滚动条
        JScrollPane scroll = new JScrollPane(resultTable);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(220, 220, 220)));
        scroll.getViewport().setBackground(Color.WHITE);

        panel.add(title, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);

        return panel;
    }

    private void setColumnWidths() {
        int[] widths = {38, 70, 55, 50, 55, 70, 45, 55, 180};
        for (int i = 0; i < widths.length; i++) {
            resultTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
    }



    // ==================== 右侧面板（统计 + 图表） ====================
    private JPanel createRightPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(8, 5, 10, 10));

        // 统计概览
        panel.add(createStatsPanel(), BorderLayout.NORTH);

        // 图表区域（饼图 + 柱状图 + 折线图 三个tab）
        JTabbedPane chartTabs = new JTabbedPane();
        chartTabs.setFont(new Font("微软雅黑", Font.PLAIN, 12));

        pieChart = new PieChartPanel();
        barChart = new BarChartPanel();
        lineChart = new LineChartPanel();

        chartTabs.addTab("饼图 (命中/缺页)", pieChart);
        chartTabs.addTab("柱状图 (对比)", barChart);
        chartTabs.addTab("折线图 (缺页累积)", lineChart);

        panel.add(chartTabs, BorderLayout.CENTER);

        return panel;
    }

    private JPanel createStatsPanel() {
        JPanel panel = new JPanel(new GridLayout(1, 4, 8, 0));
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(200, 200, 200)),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)));
        panel.setBackground(Color.WHITE);

        totalLabel = createStatCard(panel, "总访问次数", "—");
        faultLabel = createStatCard(panel, "缺页次数", "—");
        hitLabel = createStatCard(panel, "命中次数", "—");
        rateLabel = createStatCard(panel, "缺 页 率", "—");

        return panel;
    }

    private JLabel createStatCard(JPanel parent, String title, String value) {
        JPanel card = new JPanel(new BorderLayout(0, 4));
        card.setOpaque(false);

        JLabel titleLbl = new JLabel(title, SwingConstants.CENTER);
        titleLbl.setFont(new Font("微软雅黑", Font.PLAIN, 12));
        titleLbl.setForeground(new Color(120, 120, 120));

        JLabel valueLbl = new JLabel(value, SwingConstants.CENTER);
        valueLbl.setFont(new Font("微软雅黑", Font.BOLD, 22));
        valueLbl.setForeground(new Color(33, 33, 33));

        card.add(titleLbl, BorderLayout.NORTH);
        card.add(valueLbl, BorderLayout.CENTER);

        parent.add(card);
        return valueLbl;
    }



    // ==================== 核心仿真逻辑 ====================
    private synchronized void runSimulation() {
        if (!runButton.isEnabled()) return;

        // 1. 获取地址序列
        final int[] addresses;
        if (manualRadio.isSelected()) {
            String text = addressInput.getText().trim();
            if (text.isEmpty()) {
                JOptionPane.showMessageDialog(this, "请输入逻辑地址序列");
                return;
            }
            String[] parts = text.split("\\s+");
            addresses = new int[parts.length];
            for (int i = 0; i < parts.length; i++) {
                try {
                    addresses[i] = Integer.parseInt(parts[i]);
                } catch (NumberFormatException e) {
                    JOptionPane.showMessageDialog(this, "无效地址: " + parts[i]);
                    return;
                }
            }
        } else {
            int count;
            try {
                count = Integer.parseInt(countInput.getText().trim());
                if (count <= 0) throw new NumberFormatException();
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(this, "请输入有效的正数数量");
                return;
            }
            Random rand = new Random();
            addresses = new int[count];
            for (int i = 0; i < count; i++) {
                addresses[i] = rand.nextInt(65536);
            }
        }

        // 2. 按钮进入加载态
        runButton.setEnabled(false);
        runButton.setText("运行中...");

        // 3. 后台线程执行仿真
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                runSimulationInternal(addresses);
                return null;
            }
            @Override
            protected void done() {
                try {
                    updateUI();
                } catch (Exception ex) {
                    ex.printStackTrace();
                } finally {
                    runButton.setEnabled(true);
                    runButton.setText("运  行");
                }
            }
        }.execute();
    }

    /** 仿真核心逻辑（后台线程运行，不阻塞 UI） */
    private void runSimulationInternal(int[] addresses) {
        records.clear();

        PhysicalMemory physicalMemory = new PhysicalMemory();
        PageTable pageTable = new PageTable();
        ClockReplacer replacer = new ClockReplacer(physicalMemory, pageTable);

        totalAccesses = 0;
        totalFaults = 0;
        totalHits = 0;

        for (int addr : addresses) {
            if (addr < 0) continue;
            totalAccesses++;

            int pageNumber = addr / Config.PAGE_SIZE;
            int offset = addr % Config.PAGE_SIZE;

            AccessRecord rec = new AccessRecord();
            rec.index = totalAccesses;
            rec.logicalAddress = addr;
            rec.pageNumber = pageNumber;
            rec.offset = offset;
            rec.residentPages = new ArrayList<>(pageTable.getResidentPages());

            if (pageTable.isInMemory(pageNumber)) {
                totalHits++;
                rec.hit = true;
                rec.pageFault = false;
                int frameNum = pageTable.getFrameNumber(pageNumber);
                rec.physicalAddress = physicalMemory.calculatePhysicalAddress(frameNum, offset);
                rec.frameNumber = frameNum;
                rec.evictedPage = null;
                pageTable.onAccess(pageNumber);
                rec.residentPages = new ArrayList<>(pageTable.getResidentPages());
            } else {
                totalFaults++;
                rec.hit = false;
                rec.pageFault = true;

                if (physicalMemory.hasFreeFrame()) {
                    int freeFrame = physicalMemory.allocateEmptyFrame();
                    physicalMemory.setFrame(freeFrame, pageNumber);
                    pageTable.load(pageNumber, freeFrame);
                    pageTable.onAccess(pageNumber);
                    rec.usedFreeFrame = true;
                    rec.frameNumber = freeFrame;
                    rec.evictedPage = null;
                } else {
                    int victimFrame = replacer.replacePage(pageNumber);
                    int evictedPage = replacer.getLastEvictedPage();
                    pageTable.onAccess(pageNumber);
                    rec.usedFreeFrame = false;
                    rec.frameNumber = victimFrame;
                    rec.evictedPage = evictedPage;
                }
                rec.residentPages = new ArrayList<>(pageTable.getResidentPages());
                rec.physicalAddress = -1;
            }
            records.add(rec);
        }
    }

    private void updateUI() {
        // 统计
        totalLabel.setText(String.valueOf(totalAccesses));
        faultLabel.setText(String.valueOf(totalFaults));
        hitLabel.setText(String.valueOf(totalHits));
        double rate = totalAccesses > 0 ? (double) totalFaults / totalAccesses * 100 : 0;
        rateLabel.setText(String.format("%.2f%%", rate));

        // 颜色
        faultLabel.setForeground(new Color(220, 60, 60));
        hitLabel.setForeground(new Color(60, 160, 60));
        rateLabel.setForeground(rate > 80 ? new Color(220, 60, 60) : new Color(33, 33, 33));

        // 表格
        tableModel.fireTableDataChanged();

        // 图表
        pieChart.repaint();
        barChart.repaint();
        lineChart.repaint();
    }



    // ==================== 表格模型 ====================
    class AccessTableModel extends AbstractTableModel {
        String[] cols = {"#", "地址", "页号", "偏移", "状态", "物理地址", "帧号", "淘汰页", "驻留页面"};

        @Override
        public int getRowCount() {
            return records.size();
        }

        @Override
        public int getColumnCount() {
            return cols.length;
        }

        @Override
        public String getColumnName(int col) {
            return cols[col];
        }

        @Override
        public Object getValueAt(int row, int col) {
            AccessRecord r = records.get(row);
            switch (col) {
                case 0: return "#" + String.format("%02d", r.index);
                case 1: return r.logicalAddress;
                case 2: return r.pageNumber;
                case 3: return r.offset;
                case 4: return r.hit ? "命中" : "缺页";
                case 5: return r.hit ? String.valueOf(r.physicalAddress) : "—";
                case 6: return r.frameNumber != null ? String.valueOf(r.frameNumber) : "—";
                case 7: return r.evictedPage != null ? String.valueOf(r.evictedPage) : "—";
                case 8: return formatPages(r.residentPages);
                default: return "";
            }
        }

        private String formatPages(List<Integer> pages) {
            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < pages.size(); i++) {
                if (i > 0) sb.append(", ");
                sb.append(pages.get(i));
            }
            sb.append("]");
            return sb.toString();
        }
    }



    // ==================== 饼图面板 ====================
    class PieChartPanel extends JPanel {
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            if (totalAccesses == 0) {
                g2.drawString("请运行仿真以查看图表", 40, getHeight() / 2);
                return;
            }

            int w = getWidth();
            int h = getHeight();
            int size = Math.min(w - 140, h - 60);
            int x = 30;
            int y = (h - size) / 2;

            // 数据
            int faultAngle = (int) Math.round(360.0 * totalFaults / totalAccesses);
            int hitAngle = 360 - faultAngle;

            // 饼图
            g2.setColor(new Color(220, 60, 60));
            g2.fillArc(x, y, size, size, 90, faultAngle);

            g2.setColor(new Color(60, 180, 60));
            g2.fillArc(x, y, size, size, 90 + faultAngle, hitAngle);

            // 边框
            g2.setColor(Color.WHITE);
            g2.drawOval(x, y, size, size);

            // 图例
            int lx = x + size + 20;
            int ly = y + 10;
            g2.setFont(new Font("微软雅黑", Font.PLAIN, 13));

            // 缺页
            g2.setColor(new Color(220, 60, 60));
            g2.fillRect(lx, ly, 16, 16);
            g2.setColor(Color.BLACK);
            g2.drawString(String.format("缺页: %d (%.1f%%)", totalFaults,
                    (double) totalFaults / totalAccesses * 100), lx + 22, ly + 14);

            // 命中
            g2.setColor(new Color(60, 180, 60));
            g2.fillRect(lx, ly + 28, 16, 16);
            g2.setColor(Color.BLACK);
            g2.drawString(String.format("命中: %d (%.1f%%)", totalHits,
                    (double) totalHits / totalAccesses * 100), lx + 22, ly + 42);
        }
    }



    // ==================== 柱状图面板 ====================
    class BarChartPanel extends JPanel {
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            if (totalAccesses == 0) {
                g2.drawString("请运行仿真以查看图表", 40, getHeight() / 2);
                return;
            }

            int w = getWidth();
            int h = getHeight();
            int pad = 50;
            int chartW = w - 2 * pad;
            int chartH = h - 2 * pad - 30;

            // 坐标轴
            g2.setColor(new Color(180, 180, 180));
            g2.drawLine(pad, pad, pad, pad + chartH);             // Y轴
            g2.drawLine(pad, pad + chartH, pad + chartW, pad + chartH); // X轴

            // Y轴刻度（0 到 totalAccesses）
            int yTicks = 5;
            int maxVal = totalAccesses;
            int maxCeil = ((int) Math.ceil(maxVal / 10.0)) * 10;
            if (maxCeil < 10) maxCeil = 10;

            g2.setFont(new Font("微软雅黑", Font.PLAIN, 10));
            g2.setColor(new Color(140, 140, 140));
            for (int i = 0; i <= yTicks; i++) {
                int val = maxCeil * i / yTicks;
                int yPos = pad + chartH - (int) ((double) val / maxCeil * chartH);
                g2.drawString(String.valueOf(val), pad - 30, yPos + 4);
                g2.setStroke(new BasicStroke(0.5f));
                g2.drawLine(pad, yPos, pad + chartW, yPos);
            }

            // 柱状图
            int barW = 50;
            int gap = 60;
            int baseY = pad + chartH;

            // 总访问（灰色）
            int totalH = (int) ((double) totalAccesses / maxCeil * chartH);
            g2.setColor(new Color(180, 180, 200));
            g2.fillRect(pad + gap, baseY - totalH, barW, totalH);
            g2.setColor(new Color(100, 100, 120));
            g2.drawString("总访问", pad + gap + 4, baseY + 14);
            g2.drawString(String.valueOf(totalAccesses), pad + gap + 10, baseY - totalH - 6);

            // 缺页（红色）
            int faultH = (int) ((double) totalFaults / maxCeil * chartH);
            g2.setColor(new Color(220, 60, 60));
            g2.fillRect(pad + gap + barW + 15, baseY - faultH, barW, faultH);
            g2.setColor(new Color(180, 40, 40));
            g2.drawString("缺页", pad + gap + barW + 20, baseY + 14);
            g2.drawString(String.valueOf(totalFaults), pad + gap + barW + 24, baseY - faultH - 6);

            // 命中（绿色）
            int hitH = (int) ((double) totalHits / maxCeil * chartH);
            g2.setColor(new Color(60, 180, 60));
            g2.fillRect(pad + gap + 2 * (barW + 15), baseY - hitH, barW, hitH);
            g2.setColor(new Color(40, 140, 40));
            g2.drawString("命中", pad + gap + 2 * (barW + 15) + 8, baseY + 14);
            g2.drawString(String.valueOf(totalHits), pad + gap + 2 * (barW + 15) + 12, baseY - hitH - 6);
        }
    }



    // ==================== 折线图面板（缺页累积） ====================
    class LineChartPanel extends JPanel {
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            if (records.isEmpty()) {
                g2.drawString("请运行仿真以查看图表", 40, getHeight() / 2);
                return;
            }

            int w = getWidth();
            int h = getHeight();
            int padL = 50, padR = 20, padT = 20, padB = 40;
            int chartW = w - padL - padR;
            int chartH = h - padT - padB;

            // 累积缺页数据
            int n = records.size();
            int[] cumFaults = new int[n];
            int cf = 0;
            int maxFaults = 0;
            for (int i = 0; i < n; i++) {
                if (records.get(i).pageFault) cf++;
                cumFaults[i] = cf;
                if (cf > maxFaults) maxFaults = cf;
            }

            // Y轴最大值（向上取整到10的倍数）
            int yMax = ((int) Math.ceil(maxFaults / 10.0)) * 10;
            if (yMax < 10) yMax = 10;

            // 坐标轴
            g2.setColor(new Color(180, 180, 180));
            g2.drawLine(padL, padT, padL, padT + chartH);
            g2.drawLine(padL, padT + chartH, padL + chartW, padT + chartH);

            // Y轴刻度
            g2.setFont(new Font("微软雅黑", Font.PLAIN, 10));
            g2.setColor(new Color(140, 140, 140));
            int yTicks = 5;
            for (int i = 0; i <= yTicks; i++) {
                int val = yMax * i / yTicks;
                int yPos = padT + chartH - (int) ((double) val / yMax * chartH);
                g2.drawString(String.valueOf(val), padL - 28, yPos + 4);
                g2.setStroke(new BasicStroke(0.5f));
                g2.drawLine(padL, yPos, padL + chartW, yPos);
            }

            // X轴刻度（每隔 n/5 显示一个）
            int xTicks = Math.min(5, n);
            int step = Math.max(1, n / xTicks);
            for (int i = 0; i < n; i += step) {
                int xPos = padL + (int) ((double) i / (n - 1) * chartW);
                g2.drawString("#" + (i + 1), xPos - 8, padT + chartH + 16);
            }

            // 绘制折线
            if (n > 0) {
                g2.setColor(new Color(33, 150, 243));
                g2.setStroke(new BasicStroke(2.5f));

                int[] xPoints = new int[n];
                int[] yPoints = new int[n];
                for (int i = 0; i < n; i++) {
                    xPoints[i] = padL + (int) ((double) i / (n - 1) * chartW);
                    yPoints[i] = padT + chartH - (int) ((double) cumFaults[i] / yMax * chartH);
                }

                g2.drawPolyline(xPoints, yPoints, n);

                // 数据点
                int dotStep = Math.max(1, n / 20);
                g2.setColor(new Color(255, 80, 80));
                for (int i = 0; i < n; i += dotStep) {
                    g2.fillOval(xPoints[i] - 3, yPoints[i] - 3, 6, 6);
                }
                // 最后一个点
                g2.fillOval(xPoints[n - 1] - 4, yPoints[n - 1] - 4, 8, 8);
            }

            // 标题
            g2.setFont(new Font("微软雅黑", Font.PLAIN, 12));
            g2.setColor(new Color(80, 80, 80));
            g2.drawString("访问序号 →", padL + chartW / 2 - 30, padT + chartH + 36);
            g2.drawString("← 累积缺页数", padL - 40, padT + 12);
        }
    }



    // ==================== 供外部调用的API ====================
    /** 设置手工输入地址并运行 */
    public void runWithAddresses(String addresses) {
        manualRadio.setSelected(true);
        addressInput.setText(addresses);
        runSimulation();
    }

    /** 设置随机生成并运行 */
    public void runWithRandomCount(int count) {
        randomRadio.setSelected(true);
        countInput.setText(String.valueOf(count));
        runSimulation();
    }

    // ==================== 入口 ====================
    public static void main(String[] args) {
        // ★ NVIDIA 独显兼容修复：在 Swing 初始化前禁用冲突的硬件加速管线
        System.setProperty("sun.java2d.noddraw", "true");
        System.setProperty("sun.java2d.d3d", "false");
        System.setProperty("sun.java2d.opengl", "false");

        // 设置 Nimbus 外观（跨平台，GPU 兼容性优于系统外观）
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception ignored) {
            try { UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName()); }
            catch (Exception ignored2) {}
        }

        SwingUtilities.invokeLater(VirtualMemoryUI::new);
    }
}
