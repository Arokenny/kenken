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
            System.out.println(">>> INVENTORY MANAGEMENT (USER ID: " + userId + ") <<<");
            System.out.println("==================================");
            System.out.println("1. Add New Item to Inventory");
            System.out.println("2. View All Inventory Items");
            System.out.println("3. Update Existing Item"); 
            System.out.println("4. Delete Item");         
            System.out.println("5. Logout (Return to Main Menu)"); 
            System.out.print("Enter choice: ");

            if (!sc.hasNextInt()) {
                System.out.println("❌ Invalid input. Please enter a number (1-5).");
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
                    updateItem(); 
                    break;
                case 4: 
                    deleteItem();
                    break;
                case 5: 
                    System.out.println("👋 Logging out user ID " + userId + ". Returning to Main Menu.");
                    break staffLoop; 
                default:
                    System.out.println("❌ Invalid choice. Please select 1, 2, 3, 4, or 5.");
            }
        } while (true);
    }
    
// ----------------------------------------------------------------------
// -------------------- UTILITY METHOD ----------------------------------
// ----------------------------------------------------------------------

    // Utility to safely convert DB object to integer
    private int getNumericValue(Object obj) {
        if (obj == null) {
            return 0;
        }
        if (obj instanceof Number) {
            return ((Number) obj).intValue();
        }
        try {
            String str = String.valueOf(obj).trim();
            if (str.isEmpty()) return 0;
            if (str.contains(".")) {
                 return (int) Double.parseDouble(str);
            }
            return Integer.parseInt(str);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

// ----------------------------------------------------------------------
// -------------------- ADD NEW ITEM (With Logging) ---------------------
// ----------------------------------------------------------------------
    
    private void addNewItem() {
        System.out.println("\n--- ADD NEW ITEM ---");
        String name, description;
        int quantity;
        double price;
        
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
        
        // Database Insertion
        String sql = "INSERT INTO table_inventory (item_name, item_desc, quantity, unit_price, added_by_user) VALUES (?, ?, ?, ?, ?)";
        con.addRecord(sql, name, description, quantity, price, userId);
        
        System.out.println("✅ Item '" + name + "' added to inventory.");

        // ********** LOGGING ITEM ADDITION **********
        try {
            String logSql = "INSERT INTO table_logs (user_id, action_type, description) VALUES (?, ?, ?)";
            String logDescription = "Added item: " + name + ", QTY: " + quantity + ", Price: " + String.format("%.2f", price);
            
            con.addRecord(logSql, this.userId, "ITEM_ADD", logDescription); 
            
        } catch (Exception e) {
            System.err.println("❌ ERROR logging item addition: " + e.getMessage());
        }
        // *******************************************
    }

// ----------------------------------------------------------------------
// -------------------- VIEW ALL ITEMS ----------------------------------
// ----------------------------------------------------------------------
    
    private void viewAllItems() {
        System.out.println("\n--- ALL INVENTORY ITEMS ---");
        
        String sql = "SELECT item_id, item_name, quantity, unit_price FROM table_inventory ORDER BY item_name";
        List<Map<String, Object>> items = con.fetchRecords(sql);
        
        if (items.isEmpty()) {
            System.out.println("⚠️ The inventory is currently empty.");
        } else {
            System.out.printf("%-5s | %-30s | %-10s | %s\n", "ID", "ITEM NAME", "QTY", "PRICE");
            System.out.println("------------------------------------------------------------------");
            
            for (Map<String, Object> item : items) {
                int id = getNumericValue(item.get("item_id"));
                String name = item.get("item_name").toString();
                int qty = getNumericValue(item.get("quantity")); 
                
                double price;
                try {
                    price = Double.parseDouble(String.valueOf(item.get("unit_price"))); 
                } catch (NumberFormatException e) {
                     price = 0.00;
                }
                
                System.out.printf("%-5d | %-30s | %-10d | %.2f\n", id, name, qty, price);
            }
            System.out.println("------------------------------------------------------------------");
        }
    }

// ----------------------------------------------------------------------
// -------------------- NEW: UPDATE ITEM (With Logging) -----------------
// ----------------------------------------------------------------------

    private void updateItem() {
        System.out.println("\n--- UPDATE EXISTING ITEM ---");
        
        viewAllItems(); 
        
        int targetId;
        while (true) {
            System.out.print("Enter Item ID to Update (or 0 to cancel): ");
            if (sc.hasNextInt()) {
                targetId = sc.nextInt();
                sc.nextLine();
                if (targetId == 0) {
                    System.out.println("Action cancelled.");
                    return;
                }
                break;
            } else {
                System.out.println("❌ Invalid input. Please enter a valid ID number.");
                sc.nextLine();
            }
        }

        String fetchSql = "SELECT item_name, quantity, unit_price, item_desc FROM table_inventory WHERE item_id = ?";
        List<Map<String, Object>> result = con.fetchRecords(fetchSql, targetId);

        if (result.isEmpty()) {
            System.out.println("❌ Item ID " + targetId + " not found in inventory.");
            return;
        }
        
        Map<String, Object> item = result.get(0);
        String oldName = item.get("item_name").toString();
        int oldQty = getNumericValue(item.get("quantity")); 
        
        System.out.println("\nEditing Item: " + oldName + " (ID: " + targetId + ")");
        System.out.println("----------------------------------------");
        
        // 1. New Name
        System.out.print("Enter NEW Name (Current: " + oldName + " / Leave empty to keep): ");
        String newName = sc.nextLine().trim();
        if (newName.isEmpty()) newName = oldName;

        // 2. New Description
        String oldDesc = item.get("item_desc") != null ? item.get("item_desc").toString() : "";
        System.out.print("Enter NEW Description (Current: " + oldDesc + " / Leave empty to keep): ");
        String newDesc = sc.nextLine().trim();
        if (newDesc.isEmpty()) newDesc = oldDesc;
        
        // 3. New Quantity
        int newQty = oldQty;
        System.out.print("Enter NEW Quantity (Current: " + oldQty + " / Leave empty to keep): ");
        String qtyInput = sc.nextLine().trim();
        if (!qtyInput.isEmpty()) {
            try {
                newQty = Integer.parseInt(qtyInput);
                if (newQty < 0) {
                     System.out.println("❌ Quantity cannot be negative. Keeping old quantity.");
                     newQty = oldQty;
                }
            } catch (NumberFormatException e) {
                System.out.println("❌ Invalid quantity input. Keeping old quantity.");
                newQty = oldQty;
            }
        }
        
        // 4. New Price
        double oldPrice;
        try {
            oldPrice = Double.parseDouble(String.valueOf(item.get("unit_price")));
        } catch (NumberFormatException e) {
            oldPrice = 0.00; 
        }
        double newPrice = oldPrice;

        System.out.print("Enter NEW Unit Price (Current: " + String.format("%.2f", oldPrice) + " / Leave empty to keep): ");
        String priceInput = sc.nextLine().trim();
        if (!priceInput.isEmpty()) {
            try {
                newPrice = Double.parseDouble(priceInput);
                if (newPrice < 0) {
                     System.out.println("❌ Price cannot be negative. Keeping old price.");
                     newPrice = oldPrice;
                }
            } catch (NumberFormatException e) {
                System.out.println("❌ Invalid price input. Keeping old price.");
                newPrice = oldPrice;
            }
        }

        // Perform Update
        String updateSql = "UPDATE table_inventory SET item_name = ?, item_desc = ?, quantity = ?, unit_price = ? WHERE item_id = ?";
        con.updateRecord(updateSql, newName, newDesc, newQty, newPrice, targetId);
        
        System.out.println("✅ Item " + targetId + " (" + newName + ") successfully updated!");
        
        // ********** LOGGING ITEM UPDATE **********
        try {
            String logSql = "INSERT INTO table_logs (user_id, action_type, description) VALUES (?, ?, ?)";
            String logDescription = "Updated item ID " + targetId + ": " + newName + " (QTY changed from " + oldQty + " to " + newQty + ").";
            con.addRecord(logSql, this.userId, "ITEM_UPDATE", logDescription); 
        } catch (Exception e) {
            System.err.println("❌ ERROR logging item update: " + e.getMessage());
        }
        // *****************************************
    }

// ----------------------------------------------------------------------
// -------------------- NEW: DELETE ITEM (With Logging) -----------------
// ----------------------------------------------------------------------

    private void deleteItem() {
        System.out.println("\n--- DELETE ITEM ---");
        
        viewAllItems();
        
        int targetId;
        while (true) {
            System.out.print("Enter Item ID to DELETE (or 0 to cancel): ");
            if (sc.hasNextInt()) {
                targetId = sc.nextInt();
                sc.nextLine();
                if (targetId == 0) {
                    System.out.println("Action cancelled.");
                    return;
                }
                break;
            } else {
                System.out.println("❌ Invalid input. Please enter a valid ID number.");
                sc.nextLine();
            }
        }
        
        // Fetch item name for confirmation and logging
        String nameSql = "SELECT item_name FROM table_inventory WHERE item_id = ?";
        List<Map<String, Object>> nameResult = con.fetchRecords(nameSql, targetId);
        
        if (nameResult.isEmpty()) {
            System.out.println("❌ Item ID " + targetId + " not found.");
            return;
        }
        
        String itemName = nameResult.get(0).get("item_name").toString();

        // Confirmation
        System.out.print("⚠️ Are you sure you want to DELETE '" + itemName + "' (ID: " + targetId + ")? (Y/N): ");
        String confirm = sc.nextLine().trim().toUpperCase();
        
        if (!confirm.equals("Y")) {
            System.out.println("Action cancelled.");
            return;
        }
        
        // Perform Delete
        String deleteSql = "DELETE FROM table_inventory WHERE item_id = ?";
        con.updateRecord(deleteSql, targetId);
        
        System.out.println("✅ Item '" + itemName + "' (ID: " + targetId + ") successfully DELETED.");

        // ********** LOGGING ITEM DELETION **********
        try {
            String logSql = "INSERT INTO table_logs (user_id, action_type, description) VALUES (?, ?, ?)";
            String logDescription = "Deleted item ID " + targetId + ": " + itemName;
            con.addRecord(logSql, this.userId, "ITEM_DELETE", logDescription); 
        } catch (Exception e) {
            System.err.println("❌ ERROR logging item deletion: " + e.getMessage());
        }
        // *******************************************
    }
}