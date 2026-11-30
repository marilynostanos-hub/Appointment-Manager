import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.NoSuchElementException;
import java.util.Scanner;

/**
 * Appointment Management System (for clinics)
 * A console-based CRUD program: Create, Read, Update and Delete appointments.
 */
public class AppointmentManagementSystem {

    // ---------- Admin account and storage ----------
    private static final String ADMIN_USERNAME = "admin";
    private static final String ADMIN_PASSWORD = "admin123";
    private static final Path DATA_FILE = Paths.get("appointments.txt");
    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm");

    private static final Scanner input = new Scanner(System.in);
    private static final ArrayList<Appointment> appointments = new ArrayList<>();
    private static int nextId = 1;

    // ---------- Appointment record ----------
    private static class Appointment {
        String id;
        String patientName;
        String contactNumber;
        String purpose;
        String date;
        String time;
        String status;

        Appointment(String id, String patientName, String contactNumber,
                    String purpose, String date, String time, String status) {
            this.id = id;
            this.patientName = patientName;
            this.contactNumber = contactNumber;
            this.purpose = purpose;
            this.date = date;
            this.time = time;
            this.status = status;
        }

        String toLine() {
            return String.join("|", id, patientName, contactNumber,
                    purpose, date, time, status);
        }

        static Appointment fromLine(String line) {
            String[] p = line.split("\\|", -1);
            return new Appointment(p[0], p[1], p[2], p[3], p[4], p[5], p[6]);
        }
    }

    // ---------- Main ----------
    public static void main(String[] args) {
        loadAppointments();
        try {
            login();
            runMenu();
        } catch (NoSuchElementException e) {
            System.out.println();
            System.out.println("Input closed. Exiting the system.");
        }
    }

    // ---------- Login ----------
    private static void login() {
        System.out.println("==========================================");
        System.out.println("   APPOINTMENT MANAGEMENT SYSTEM - LOGIN");
        System.out.println("==========================================");
        boolean isLoggedIn = false;
        while (!isLoggedIn) {
            String username = ask("Username: ");
            String password = ask("Password: ");
            System.out.println("Checking login information...");
            if (username.equals(ADMIN_USERNAME) && password.equals(ADMIN_PASSWORD)) {
                isLoggedIn = true;
                System.out.println("Login successful.");
            } else {
                System.out.println("Invalid username or password.");
                System.out.println();
            }
        }
    }

    // ---------- Main menu ----------
    private static void runMenu() {
        boolean running = true;
        while (running) {
            System.out.println();
            System.out.println("==========================================");
            System.out.println("                MAIN MENU");
            System.out.println("==========================================");
            System.out.println("[1] Add Appointment");
            System.out.println("[2] View Appointments");
            System.out.println("[3] Update Appointment");
            System.out.println("[4] Delete Appointment");
            System.out.println("[5] Exit");
            String choice = ask("Enter your choice: ");

            switch (choice) {
                case "1":
                    addAppointment();
                    break;
                case "2":
                    viewAppointments();
                    break;
                case "3":
                    updateAppointment();
                    break;
                case "4":
                    deleteAppointment();
                    break;
                case "5":
                    System.out.println(
                            "Thank you for using the Appointment Management System.");
                    running = false;
                    break;
                default:
                    System.out.println(
                            "Invalid choice. Please enter a number from 1 to 5.");
            }
        }
    }

    // ---------- Create ----------
    private static void addAppointment() {
        System.out.println();
        System.out.println("---------------- ADD APPOINTMENT ----------------");
        boolean isSaved = false;
        while (!isSaved) {
            String patientName = ask("Patient name    : ");
            String contactNumber = ask("Contact number  : ");
            String purpose = ask("Purpose         : ");
            String date = ask("Date (YYYY-MM-DD): ");
            String time = ask("Time (HH:MM, 24-hour): ");

            String error = validate(patientName, contactNumber, purpose, date, time);
            if (error != null) {
                System.out.println(error);
                System.out.println();
            } else if (isSlotTaken(date, time, null)) {
                System.out.println("Time slot is already booked.");
                System.out.println();
            } else {
                String id = String.format("APT-%03d", nextId++);
                appointments.add(new Appointment(id, clean(patientName),
                        clean(contactNumber), clean(purpose), date, time, "Scheduled"));
                saveAppointments();
                System.out.println("Appointment added successfully. Appointment ID: " + id);
                isSaved = true;
            }
        }
    }

    // ---------- Read ----------
    private static void viewAppointments() {
        System.out.println();
        System.out.println("---------------- VIEW APPOINTMENTS ----------------");
        if (appointments.isEmpty()) {
            System.out.println("No appointments found.");
            return;
        }
        String row = "%-8s %-18s %-13s %-18s %-11s %-6s %-10s%n";
        System.out.printf(row, "ID", "Patient Name", "Contact", "Purpose",
                "Date", "Time", "Status");
        System.out.println("-".repeat(92));
        for (Appointment a : appointments) {
            System.out.printf(row, a.id, a.patientName, a.contactNumber,
                    a.purpose, a.date, a.time, a.status);
        }
        System.out.println("Total appointments: " + appointments.size());
    }

    // ---------- Update ----------
    private static void updateAppointment() {
        System.out.println();
        System.out.println("---------------- UPDATE APPOINTMENT ----------------");
        Appointment a = findAppointment(ask("Enter Appointment ID: "));
        if (a == null) {
            System.out.println("Appointment not found.");
            return;
        }
        System.out.println("Current details:");
        showDetails(a);

        boolean isUpdated = false;
        while (!isUpdated) {
            System.out.println("Enter the new details:");
            String patientName = ask("Patient name    : ");
            String contactNumber = ask("Contact number  : ");
            String purpose = ask("Purpose         : ");
            String date = ask("Date (YYYY-MM-DD): ");
            String time = ask("Time (HH:MM, 24-hour): ");

            String error = validate(patientName, contactNumber, purpose, date, time);
            if (error != null) {
                System.out.println(error);
                System.out.println();
            } else if (isSlotTaken(date, time, a.id)) {
                System.out.println("Time slot is already booked.");
                System.out.println();
            } else {
                a.patientName = clean(patientName);
                a.contactNumber = clean(contactNumber);
                a.purpose = clean(purpose);
                a.date = date;
                a.time = time;
                saveAppointments();
                System.out.println("Appointment updated successfully.");
                isUpdated = true;
            }
        }
    }

    // ---------- Delete ----------
    private static void deleteAppointment() {
        System.out.println();
        System.out.println("---------------- DELETE APPOINTMENT ----------------");
        Appointment a = findAppointment(ask("Enter Appointment ID: "));
        if (a == null) {
            System.out.println("Appointment not found.");
            return;
        }
        showDetails(a);

        String confirmation = "";
        while (!confirmation.equalsIgnoreCase("Y") && !confirmation.equalsIgnoreCase("N")) {
            confirmation = ask("Are you sure you want to delete this appointment? (Y/N): ");
        }
        if (confirmation.equalsIgnoreCase("Y")) {
            appointments.remove(a);
            saveAppointments();
            System.out.println("Appointment deleted successfully.");
        } else {
            System.out.println("Deletion cancelled.");
        }
    }

    // ---------- Helper methods ----------
    private static String ask(String prompt) {
        System.out.print(prompt);
        return input.nextLine().trim();
    }

    /** Returns an error message, or null if every field is valid. */
    private static String validate(String patientName, String contactNumber,
                                   String purpose, String date, String time) {
        if (patientName.isEmpty() || contactNumber.isEmpty() || purpose.isEmpty()
                || date.isEmpty() || time.isEmpty()) {
            return "All fields are required.";
        }
        try {
            LocalDate.parse(date);
        } catch (DateTimeParseException e) {
            return "Invalid date. Please use the format YYYY-MM-DD.";
        }
        try {
            LocalTime.parse(time, TIME_FORMAT);
        } catch (DateTimeParseException e) {
            return "Invalid time. Please use the 24-hour format HH:MM.";
        }
        return null;
    }

    /** A slot is taken when another appointment has the same date and time. */
    private static boolean isSlotTaken(String date, String time, String excludeId) {
        for (Appointment a : appointments) {
            boolean sameSlot = a.date.equals(date) && a.time.equals(time);
            boolean sameRecord = excludeId != null && a.id.equals(excludeId);
            if (sameSlot && !sameRecord) {
                return true;
            }
        }
        return false;
    }

    /** Accepts "APT-001" or just "1". */
    private static Appointment findAppointment(String idText) {
        String id = idText.toUpperCase();
        if (id.matches("\\d+")) {
            id = String.format("APT-%03d", Integer.parseInt(id));
        }
        for (Appointment a : appointments) {
            if (a.id.equals(id)) {
                return a;
            }
        }
        return null;
    }

    private static void showDetails(Appointment a) {
        System.out.println("  Appointment ID : " + a.id);
        System.out.println("  Patient name   : " + a.patientName);
        System.out.println("  Contact number : " + a.contactNumber);
        System.out.println("  Purpose        : " + a.purpose);
        System.out.println("  Date           : " + a.date);
        System.out.println("  Time           : " + a.time);
        System.out.println("  Status         : " + a.status);
    }

    /** The "|" character separates the fields in the data file, so it is replaced. */
    private static String clean(String text) {
        return text.replace("|", "/");
    }

    // ---------- File storage ----------
    private static void loadAppointments() {
        if (!Files.exists(DATA_FILE)) {
            return;
        }
        try {
            for (String line : Files.readAllLines(DATA_FILE, StandardCharsets.UTF_8)) {
                if (line.isBlank()) {
                    continue;
                }
                Appointment a = Appointment.fromLine(line);
                appointments.add(a);
                int number = Integer.parseInt(a.id.substring(4));
                nextId = Math.max(nextId, number + 1);
            }
        } catch (IOException | RuntimeException e) {
            System.out.println("Warning: could not read the saved appointments.");
        }
    }

    private static void saveAppointments() {
        ArrayList<String> lines = new ArrayList<>();
        for (Appointment a : appointments) {
            lines.add(a.toLine());
        }
        try {
            Files.write(DATA_FILE, lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.out.println("Warning: could not save the appointments to file.");
        }
    }
}
