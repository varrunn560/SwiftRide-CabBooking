package app;

import java.sql.SQLException;               // <‑‑ NEW import
import java.util.Scanner;
import model.User;
import service.AdminService;
import service.Auth;
import service.CabService;
import service.ComplaintService;

public class Main {
    private static final Auth auth = new Auth();
    private static final AdminService adminService = new AdminService();
    private static final CabService cabService = new CabService();
    private static final ComplaintService complaintService = new ComplaintService();

    public static void main(String[] args) {

        // ────── Initialise the default admin (handle any DB errors) ──────
        try {
            new dao.UserDAO().bootstrapAdmin();
        } catch (SQLException e) {
            System.err.println("[START‑UP] Unable to bootstrap admin user:");
        }

        Scanner sc = new Scanner(System.in);
        boolean running = true;

        while (running) {
            System.out.println("\n===== MAIN MENU =====");
            System.out.println("1. Signup");
            System.out.println("2. Login");
            System.out.println("3. Exit");
            System.out.print("Choice: ");

            int choice = sc.nextInt();
            sc.nextLine();

            switch (choice) {
                case 1:
                    auth.signup(sc);
                    break;
                case 2:
                    User user = auth.login(sc);
                    if (user != null) {
                        openDashboard(user, sc);
                    }
                    break;
                case 3:
                    running = false;
                    System.out.println("Goodbye!");
                    break;
                default:
                    System.out.println("Invalid choice.");
            }
        }

        sc.close();   // close the scanner before exiting
    }

    private static void openDashboard(User user, Scanner sc) {
        if ("ADMIN".equals(user.getRole())) {
            adminMenu(user, sc);
        } else if ("SUPPORT".equals(user.getRole())) {
            supportMenu(user, sc);
        } else if ("DRIVER".equals(user.getRole())) {
            driverMenu(user, sc);
        } else {
            userMenu(user, sc);
        }
    }

    private static void userMenu(User user, Scanner sc) {
        boolean running = true;

        while (running) {
            System.out.println("\n===== USER DASHBOARD =====");
            System.out.println("1. Book Ride");
            System.out.println("2. My Bookings");
            System.out.println("3. File Complaint");
            System.out.println("4. View My Complaints");
            System.out.println("5. Logout");
            System.out.print("Choice: ");

            int choice = sc.nextInt();
            sc.nextLine();

            switch (choice) {
                case 1:
                    cabService.bookCab(user, sc);
                    break;
                case 2:
                    cabService.myBookings(user);
                    break;
                case 3:
                    complaintService.fileComplaint(user, sc);
                    break;
                case 4:
                    complaintService.viewComplaints(user);
                    break;
                case 5:
                    running = false;
                    break;
                default:
                    System.out.println("Invalid choice.");
            }
        }
    }

    private static void driverMenu(User driver, Scanner sc) {
        boolean running = true;

        while (running) {
            System.out.println("\n===== DRIVER DASHBOARD =====");
            System.out.println("1. View Pending Bookings");
            System.out.println("2. Accept Booking");
            System.out.println("3. Reject Booking");
            System.out.println("4. Complete Booking");
            System.out.println("5. Logout");
            System.out.print("Choice: ");

            int choice = sc.nextInt();
            sc.nextLine();

            switch (choice) {
                case 1:
                    cabService.viewPendingBookings();
                    break;
                case 2:
                    cabService.acceptBooking(driver, sc);
                    break;
                case 3:
                    cabService.rejectBooking(driver, sc);
                    break;
                case 4:
                    cabService.completeBooking(driver, sc);
                    break;
                case 5:
                    running = false;
                    break;
                default:
                    System.out.println("Invalid choice.");
            }
        }
    }

    private static void adminMenu(User user, Scanner sc) {
        boolean running = true;

        while (running) {
            System.out.println("\n===== ADMIN DASHBOARD =====");
            System.out.println("1. View Users");
            System.out.println("2. Change User Role");
            System.out.println("3. Delete User");
            System.out.println("4. Update Fare Rates");
            System.out.println("5. Logout");
            System.out.print("Choice: ");

            int choice = sc.nextInt();
            sc.nextLine();

            switch (choice) {
                case 1:
                    adminService.viewUsers();
                    break;
                case 2:
                    adminService.changeUserRole(sc);
                    break;
                case 3:
                    adminService.deleteUser(sc);
                    break;
                case 4:
                    adminService.updateFareRates(sc);
                    break;
                case 5:
                    running = false;
                    break;
                default:
                    System.out.println("Invalid choice.");
            }
        }
    }

    private static void supportMenu(User user, Scanner sc) {
        boolean running = true;

        while (running) {
            System.out.println("\n===== SUPPORT DASHBOARD =====");
            System.out.println("1. View All Bookings (Coordination)");
            System.out.println("2. View All Complaints");
            System.out.println("3. Close Complaint");
            System.out.println("4. Logout");
            System.out.print("Choice: ");

            int choice = sc.nextInt();
            sc.nextLine();

            switch (choice) {
                case 1:
                    cabService.viewAllBookings();
                    break;
                case 2:
                    complaintService.viewComplaints(user);
                    break;
                case 3:
                    complaintService.closeComplaint(sc);
                    break;
                case 4:
                    running = false;
                    break;
                default:
                    System.out.println("Invalid choice.");
            }
        }
    }
}