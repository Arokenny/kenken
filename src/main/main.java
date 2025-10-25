package Main;

import config.dbConnect; 
import java.util.Scanner;
import java.util.regex.Pattern;
import java.util.List;
import java.util.Map;
import main.AdminDashboard; 
import main.StaffDashboard; 
// Removed security imports since hashing is removed

public class main {

    // Basic regex for email validation
    private static final Pattern EMAIL_PATTERN = 
        Pattern.compile("^[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,6}$", Pattern.CASE_INSENSITIVE);

    /* * Hashing function has been removed to allow storing Plain Text passwords 
     * as requested.
     */

    public static void main(String[] args) {
        // Initialize DB Connection and Scanner
        dbConnect con = new dbConnect();
        int choice;
        char cont = 'Y';
        Scanner sc = new Scanner(System.in);
        
        mainLoop: do {
            System.out.println("\n===== INVENTORY MANAGEMENT SYSTEM =====");
            System.out.println("Welcome to the Inventory System!");
            System.out.println("1. Login | 2. Register (Staff Only) | 3. Exit");
            System.out.print("Enter choice: ");

            // --- Menu Choice Input Validation ---
            if (!sc.hasNextInt()) {
                System.out.println("❌ Invalid input. Please enter a number (1, 2, or 3).");
                sc.nextLine(); 
                continue; 
            }
            choice = sc.nextInt();
            sc.nextLine(); 

            switch (choice) {
                case 1: // LOGIN
                    String em, pas;
                    
                    // 1. Validate Email input for LOGIN
                    do {
                        System.out.print("Enter email: ");
                        em = sc.nextLine().trim();
                        if (em.isEmpty()) {
                            System.out.println("❌ Email cannot be empty.");
                        } else if (!EMAIL_PATTERN.matcher(em).matches()) {
                            System.out.println("❌ Invalid email format.");
                        } else {
                            break;
                        }
                    } while (true);
                    
                    // 2. Validate Password input for LOGIN
                    do {
                        System.out.print("Enter Password: ");
                        pas = sc.nextLine().trim();
                        if (pas.isEmpty()) {
                            System.out.println("❌ Password cannot be empty.");
                        } else {
                            break;
                        }
                    } while (true);

                    // --- PLAIN TEXT LOGIN LOGIC ---
                    String qry = "SELECT user_id, user_type, user_status, user_pass FROM table_user WHERE user_email = ?";
                    List<Map<String, Object>> result = con.fetchRecords(qry, em);
                    
                    if (result.isEmpty()) {
                        System.out.println("❌ INVALID CREDENTIALS (Email not found)");
                    } else {
                        Map<String, Object> user = result.get(0);
                        // Stored password is now assumed to be Plain Text
                        String storedPassword = user.get("user_pass").toString(); 

                        // Plain Text comparison
                        if (pas.equals(storedPassword)) {
                            // Password is correct!
                            String stat = user.get("user_status").toString();
                            String type = user.get("user_type").toString();
                            int userId = ((Number) user.get("user_id")).intValue();

                            // Check for Pending or Inactive status
                            if (stat.equals("Pending")) { 
                                System.out.println("⚠️ Account is Pending for approval. Please contact the Admin.");
                            } else if (stat.equals("Inactive")) {
                                System.out.println("⚠️ Account is Inactive. Please contact the Admin.");
                            } else {
                                System.out.println("✅ LOGIN SUCCESS! Welcome, " + type + "!");
                                
                                // DELEGATION TO DASHBOARD CLASSES
                                if (type.equals("Admin")) {
                                    new AdminDashboard(sc, con).start();
                                } else if (type.equals("Staff")) {
                                    new StaffDashboard(sc, con, userId).start();
                                } else {
                                    System.out.println("❌ Unknown user type. Contact support.");
                                }
                            }
                        } else {
                            // Password verification failed
                            System.out.println("❌ INVALID CREDENTIALS (Incorrect password)");
                        }
                    }
                    break;

                case 2: // REGISTRATION
                    System.out.println("\n--- STAFF REGISTRATION ---");
                    
                    String name, contact, email, pass;
                    
                    // 1. Validate Name
                    do {
                        System.out.print("Enter user name: ");
                        name = sc.nextLine().trim();
                        if (name.isEmpty()) {
                            System.out.println("❌ User name cannot be empty.");
                        }
                    } while (name.isEmpty());

                    // 2. Validate Contact
                    do {
                        System.out.print("Enter user contact: ");
                        contact = sc.nextLine().trim();
                        if (contact.isEmpty()) {
                            System.out.println("❌ Contact number cannot be empty.");
                        } else if (!contact.matches("\\d+")) { 
                            System.out.println("❌ Contact number must contain only digits.");
                        } else {
                            break;
                        }
                    } while (true);
                    
                    // 3. Validate Email (Format & Uniqueness)
                    do {
                        System.out.print("Enter user email: ");
                        email = sc.nextLine().trim();
                        
                        if (email.isEmpty() || !EMAIL_PATTERN.matcher(email).matches()) {
                            System.out.println("❌ Invalid email format or empty.");
                            continue;
                        }
                        
                        String checkQry = "SELECT * FROM table_user WHERE user_email = ?";
                        if (!con.fetchRecords(checkQry, email).isEmpty()) {
                            System.out.println("❌ Email already exists. Enter another email.");
                        } else {
                            break; 
                        }
                    } while (true);
                    
                    String userType = "Staff";
                    String userStatus = "Pending"; 
                    
                    // 5. Validate Password (ONLY check for empty)
                    do {
                        System.out.print("Enter Password: "); 
                        pass = sc.nextLine().trim();
                        
                        if (pass.isEmpty()) {
                            System.out.println("❌ Password cannot be empty.");
                        } 
                        else {
                            break;
                        }
                    } while (true);
                    
                    // Storing the raw/plain text password
                    String plainTextPasswordToStore = pass; 
                    
                    // Insert record into table_user
                    String regSql = "INSERT INTO table_user (user_name, user_contact, user_email, user_type, user_status, user_pass) VALUES (?, ?, ?, ?, ?, ?)";
                    con.addRecord(regSql, name, contact, email, userType, userStatus, plainTextPasswordToStore); 
                    
                    System.out.println("✅ Staff registration successful! (Status: " + userStatus + " - Await admin approval)");
                    // Removed the security warning
                    break;

                case 3:
                    System.out.println("👋 Thank you for using the Inventory System. Program ended.");
                    sc.close();
                    System.exit(0);
                    break;

                default:
                    System.out.println("❌ Invalid choice.");
            }
            
            // --- Continue Prompt ---
            System.out.print("Do you want to continue? (Y/N): ");
            String contInput = sc.nextLine();
            cont = contInput.isEmpty() ? 'N' : contInput.toUpperCase().charAt(0);

        } while (cont == 'Y');
        
        // Final cleanup
        sc.close();
        System.out.println("👋 Program ended.");
    }
}