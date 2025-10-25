package main;

import config.dbConnect;
import java.util.Scanner;
import java.util.List;
import java.util.Map;

public class StaffDashboard {
    private final Scanner sc;
    private final dbConnect con;
    private final int userId;

    public StaffDashboard(Scanner sc, dbConnect con, int userId) {
        this.sc = sc;
        this.con = con;
        this.userId = userId;
    }

    public void start() {
        int choice;
        
        staffLoop: do {
            System.out.println("\n==================================");
            System.out.println(">>> STAFF DASHBOARD <<<");
            System.out.println("User ID: " + userId);
            System.out.println("==================================");
            System.out.println("1. Add New Item to Inventory");
            System.out.println("2. View All Inventory Items");
            System.out.println("3. Logout (Return to Main Menu)");
            System.out.print("Enter choice: ");

            if (!sc.hasNextInt()) {
                System.out.println("❌ Invalid input. Please enter a number (1-3).");
                sc.nextLine(); 
                continue;
            }
            choice = sc.nextInt();
            sc.nextLine(); 

            switch (choice) {
                case 1:
                    addNewItem();
                    break;
                case 2:
                    viewAllItems();
                    break;
                case 3:
                    System.out.println("👋 Logging out Staff user ID " + userId + ". Returning to Main Menu.");
                    break staffLoop; 
                default:
                    System.out.println("❌ Invalid choice. Please select 1, 2, or 3.");
            }
        } while (true);
    }
    
// ----------------------------------------------------------------------
    
    private void addNewItem() {
        System.out.println("\n--- ADD NEW ITEM ---");
        String name, description;
        int quantity;
        double price;
        
        // Input validation... (similar to previous version)

        // 1. Get Item Name
        do {
            System.out.print("Enter Item Name: ");
            name = sc.nextLine().trim();
            if (name.isEmpty()) {
                System.out.println("❌ Item name cannot be empty.");
            }
        } while (name.isEmpty());

        // 2. Get Item Description
        System.out.print("Enter Item Description (Optional): ");
        description = sc.nextLine().trim();
        
        // 3. Get Quantity 
        while (true) {
            System.out.print("Enter Quantity (integer): ");
            if (sc.hasNextInt()) {
                quantity = sc.nextInt();
                sc.nextLine(); 
                if (quantity >= 0) {
                    break;
                } else {
                    System.out.println("❌ Quantity must be zero or positive.");
                }
            } else {
                System.out.println("❌ Invalid input. Quantity must be a whole number.");
                sc.nextLine(); 
            }
        }
        
        // 4. Get Price 
        while (true) {
            System.out.print("Enter Unit Price (decimal): ");
            if (sc.hasNextDouble()) {
                price = sc.nextDouble();
                sc.nextLine(); 
                if (price >= 0) {
                    break;
                } else {
                    System.out.println("❌ Price must be zero or positive.");
                }
            } else {
                System.out.println("❌ Invalid input. Price must be a number.");
                sc.nextLine(); 
            }
        }
        
        // Database Insertion (using con.addRecord() which is void)
        String sql = "INSERT INTO table_inventory (item_name, item_desc, quantity, unit_price, added_by_user) VALUES (?, ?, ?, ?, ?)";
        
        // FIX: Gitangtang ang 'boolean success =' kay void ang method
        con.addRecord(sql, name, description, quantity, price, userId);
        
        // I-assume na lang nato nga successful, tungod kay ang error handling naa sa dbConnect.java
        System.out.println("✅ Item '" + name + "' added (or attempted to add) to inventory.");
    }

// ----------------------------------------------------------------------

    private void viewAllItems() {
        System.out.println("\n--- ALL INVENTORY ITEMS ---");
        
        String sql = "SELECT item_id, item_name, quantity, unit_price FROM table_inventory ORDER BY item_name";
        List<Map<String, Object>> items = con.fetchRecords(sql);
        
        // Use your dbConnect.viewRecords method if needed, but since it's hard to use dynamically,
        // we'll stick to fetching and printing here.

        if (items.isEmpty()) {
            System.out.println("⚠️ The inventory is currently empty.");
        } else {
            System.out.printf("%-5s | %-30s | %-10s | %s\n", "ID", "ITEM NAME", "QTY", "PRICE");
            System.out.println("------------------------------------------------------------------");
            
            for (Map<String, Object> item : items) {
                // Since data types are Object, we handle casting here
                int id = ((Number) item.get("item_id")).intValue();
                String name = item.get("item_name").toString();
                int qty = ((Number) item.get("quantity")).intValue();
                double price = ((Number) item.get("unit_price")).doubleValue();
                
                System.out.printf("%-5d | %-30s | %-10d | %.2f\n", id, name, qty, price);
            }
            System.out.println("------------------------------------------------------------------");
        }
    }
}