package hardwareStore;

import java.util.Scanner;

public class InputValidator {
    private final Scanner scanner;

    public InputValidator(Scanner scanner) {
        this.scanner = scanner;
    }

    public int readInt(String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt);
            try {
                int input = Integer.parseInt(scanner.nextLine().trim());
                if (input >= min && input <= max)
                    return input;
                System.out.printf("  [Input Error] Please enter an integer between %d and %d.\n", min, max);
            } catch (NumberFormatException e) {
                System.out.println("  [Input Error] Invalid integer. Try again.");
            }
        }
    }

    public double readDouble(String prompt, double min) {
        while (true) {
            System.out.print(prompt);
            try {
                double input = Double.parseDouble(scanner.nextLine().trim());
                if (input >= min && input <= 100000000)
                    return input;
                System.out.printf("  [Input Error] Please enter a value >= %.2f.\n", min);
            } catch (NumberFormatException e) {
                System.out.println("  [Input Error] Invalid decimal number. Try again.");
            }
        }
    }

    public double readMoney(String prompt, double minimum) {
        while (true) {
            double value = readDouble(prompt, minimum);
            if (Math.abs(value * 100 - Math.round(value * 100)) < 0.00001)
                return value;
            System.out.println("Enter an amount with at most two decimal places.");
        }
    }

    public double readQuantity(String prompt, Item item, boolean allowZero) {
        while (true) {
            double quantity = readDouble(prompt, allowZero ? 0 : 0.01);
            if (item.validQuantity(quantity))
                return quantity;
            System.out.println(
                    item.allowsFraction() ? "Use at most two decimal places." : "Enter a whole-number quantity.");
        }
    }

    public String readNonEmptyString(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            if (!input.isEmpty() && !input.contains("|"))
                return input;
            System.out.println("  [Input Error] Input cannot be blank or contain |.");
        }
    }

    public Item readExistingItem(String prompt, InventoryManager manager) {
        if (manager.isEmpty()) {
            System.out.println("No products available in inventory.");
            return null;
        }
        while (true) {
            String id = readNonEmptyString(prompt + " (e.g., HW023, 0 to go back): ").toUpperCase();
            if (id.equals("0"))
                return null;
            try {
                InventoryManager.itemNumber(id);
            } catch (IllegalArgumentException e) {
                System.out
                        .println("[Error] Invalid ID format. Use HW followed by at least three digits (e.g., HW023).");
                continue;
            }
            try {
                return manager.readItemById(id);
            } catch (ItemNotFoundException e) {
                System.out.println("[Error] " + e.getMessage() + " Please try again.");
            }
        }
    }

    public String readYN(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim().toUpperCase();
            if (input.equals("Y") || input.equals("N")) {
                return input;
            }
            System.out.println("Invalid input! Please enter 'Y' or 'N'.");
        }
    }
}
