import java.util.*;

public class AddressGenerator {
    private Scanner scanner;

    public AddressGenerator() {
        scanner = new Scanner(System.in);
    }

    /**
     * 交互式生成地址序列
     */
    public int[] generate() {
        System.out.println("请选择地址生成方式：");
        System.out.println("  1 — 手工输入逻辑地址序列（空格分隔）");
        System.out.println("  2 — 随机生成逻辑地址序列");
        System.out.print("> ");

        int choice;
        try {
            choice = Integer.parseInt(scanner.nextLine().trim());
        } catch (NumberFormatException e) {
            System.out.println("输入无效，使用默认方式（手工输入）。");
            choice = 1;
        }

        if (choice == 2) {
            return generateRandom();
        } else {
            return generateManual();
        }
    }

    private int[] generateManual() {
        System.out.print("请输入逻辑地址序列（空格分隔，如 2048 500 9000 300）：\n> ");
        String line = scanner.nextLine().trim();
        String[] parts = line.split("\\s+");
        int[] addresses = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            try {
                addresses[i] = Integer.parseInt(parts[i]);
            } catch (NumberFormatException e) {
                System.out.println("警告：忽略无效输入 \"" + parts[i] + "\"");
                // 缩小数组
                int[] temp = new int[addresses.length - 1];
                System.arraycopy(addresses, 0, temp, 0, i);
                System.arraycopy(addresses, i + 1, addresses, i, addresses.length - i - 1);
                addresses = temp;
                i--;
            }
        }
        return addresses;
    }

    private int[] generateRandom() {
        System.out.print("请输入要生成的地址数量 N：\n> ");
        int count;
        try {
            count = Integer.parseInt(scanner.nextLine().trim());
            if (count <= 0) {
                System.out.println("数量必须为正数，使用默认值 50。");
                count = 50;
            }
        } catch (NumberFormatException e) {
            System.out.println("输入无效，使用默认值 50。");
            count = 50;
        }

        Random rand = new Random();
        int[] addresses = new int[count];
        System.out.print("生成的地址序列：");
        for (int i = 0; i < count; i++) {
            addresses[i] = rand.nextInt(65536);  // [0, 65535]
            if (i > 0) {
                System.out.print(" ");
            }
            System.out.print(addresses[i]);
        }
        System.out.println();
        return addresses;
    }
}
