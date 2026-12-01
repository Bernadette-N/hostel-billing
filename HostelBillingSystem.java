import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// 1. Interface for Polymorphism
interface Payable {
    void processPayment(double amount);
    double getBalanceDue();
}

// 2. Abstract Base Class: Encapsulation, Abstraction & Data Integrity
abstract class Room implements Payable {
    private final String roomNumber;
    private double baseMonthlyRate;
    private double balanceDue;
    private boolean occupied;
    private String occupantName;

    public Room(String roomNumber, double baseMonthlyRate) {
        if (roomNumber == null || roomNumber.isBlank()) {
            throw new IllegalArgumentException("Room number cannot be empty.");
        }
        if (baseMonthlyRate <= 0) {
            throw new IllegalArgumentException("Base monthly rate must be greater than zero.");
        }
        this.roomNumber = roomNumber.trim();
        this.baseMonthlyRate = baseMonthlyRate;
        this.balanceDue = 0.0;
        this.occupied = false;
        this.occupantName = null;
    }

    public String getRoomNumber() {
        return roomNumber;
    }

    public double getBaseMonthlyRate() {
        return baseMonthlyRate;
    }

    protected void setBaseMonthlyRate(double baseMonthlyRate) {
        if (baseMonthlyRate <= 0) {
            throw new IllegalArgumentException("Base monthly rate must be positive.");
        }
        this.baseMonthlyRate = baseMonthlyRate;
    }

    @Override
    public double getBalanceDue() {
        return balanceDue;
    }

    protected void addCharge(double amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Charge amount must be positive.");
        }
        this.balanceDue += amount;
    }

    public boolean isOccupied() {
        return occupied;
    }

    public String getOccupantName() {
        return occupantName;
    }

    // Controlled state transition: assign student only if vacant
    public void assignStudent(String studentName) {
        if (studentName == null || studentName.isBlank()) {
            throw new IllegalArgumentException("Student name cannot be empty.");
        }
        if (this.occupied) {
            throw new IllegalStateException("Room " + roomNumber + " is already occupied by " + occupantName + ".");
        }
        this.occupantName = studentName.trim();
        this.occupied = true;
        addCharge(calculateMonthlyCharge());
    }

    // Controlled state transition: prevent vacating while balance is unpaid
    public void vacateRoom() {
        if (!this.occupied) {
            throw new IllegalStateException("Room " + roomNumber + " is already vacant.");
        }
        if (this.balanceDue > 0.0) {
            throw new IllegalStateException(
                "Cannot vacate room " + roomNumber + ". Outstanding balance: " + balanceDue
            );
        }
        this.occupied = false;
        this.occupantName = null;
    }

    // Prevents negative payments and overpayment
    @Override
    public void processPayment(double amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Payment amount must be greater than zero.");
        }
        if (this.balanceDue == 0.0) {
            throw new IllegalStateException("Room " + roomNumber + " has no outstanding balance to pay.");
        }
        if (amount > this.balanceDue) {
            throw new IllegalArgumentException(
                "Overpayment rejected. Amount (" + amount + ") exceeds balance due (" + balanceDue + ")."
            );
        }
        this.balanceDue -= amount;
    }

    public abstract double calculateMonthlyCharge();
    public abstract String getRoomType();

    public String getSummary() {
        String status = occupied ? ("Occupied by " + occupantName) : "Vacant";
        return String.format("[%s] Room %s | %s | Monthly Charge: %.2f | Balance Due: %.2f",
                getRoomType(), roomNumber, status, calculateMonthlyCharge(), balanceDue);
    }
}

// 3. Subclass 1: Inheritance & Specialization
class StandardRoom extends Room {
    private static final double LOCKER_FEE = 15000.0;
    private final boolean hasLocker;

    public StandardRoom(String roomNumber, double baseMonthlyRate, boolean hasLocker) {
        super(roomNumber, baseMonthlyRate);
        this.hasLocker = hasLocker;
    }

    @Override
    public double calculateMonthlyCharge() {
        return getBaseMonthlyRate() + (hasLocker ? LOCKER_FEE : 0.0);
    }

    @Override
    public String getRoomType() {
        return "Standard";
    }
}

// 4. Subclass 2: Inheritance & Specialization
class EnsuiteRoom extends Room {
    private final double utilityFee;

    public EnsuiteRoom(String roomNumber, double baseMonthlyRate, double utilityFee) {
        super(roomNumber, baseMonthlyRate);
        if (utilityFee < 0) {
            throw new IllegalArgumentException("Utility fee cannot be negative.");
        }
        this.utilityFee = utilityFee;
    }

    @Override
    public double calculateMonthlyCharge() {
        return getBaseMonthlyRate() + utilityFee;
    }

    @Override
    public String getRoomType() {
        return "Ensuite";
    }
}

// 5. Coordinator Class: Aggregation & Polymorphism
class HostelManager {
    private final String hostelName;
    private final List<Room> rooms;

    public HostelManager(String hostelName) {
        if (hostelName == null || hostelName.isBlank()) {
            throw new IllegalArgumentException("Hostel name cannot be empty.");
        }
        this.hostelName = hostelName.trim();
        this.rooms = new ArrayList<>();
    }

    public void addRoom(Room room) {
        if (room == null) {
            throw new IllegalArgumentException("Room cannot be null.");
        }
        rooms.add(room);
    }

    public List<Room> getRooms() {
        return Collections.unmodifiableList(rooms);
    }

    public void printRoomReport() {
        System.out.println("=== " + hostelName + " Room Status & Billing ===");
        for (Room room : rooms) {
            System.out.println(room.getSummary());
        }
    }

    public double getTotalOutstandingBalance() {
        double total = 0.0;
        for (Payable item : rooms) {
            total += item.getBalanceDue();
        }
        return total;
    }
}

// 6. Entry Point: Testing & Data Integrity Demonstration
public class HostelBillingSystem {
    public static void main(String[] args) {
        HostelManager manager = new HostelManager("Mukono Heights Hostel");

        Room r101 = new StandardRoom("R101", 250000.0, true);
        Room r201 = new EnsuiteRoom("R201", 350000.0, 50000.0);

        manager.addRoom(r101);
        manager.addRoom(r201);

        // Assign students (polymorphic calculateMonthlyCharge() runs per room type)
        r101.assignStudent("Sarah Namukasa");
        r201.assignStudent("David Kato");
        manager.printRoomReport();

        // Partial payment
        r101.processPayment(100000.0);
        System.out.println("\nR101 balance after partial payment: " + r101.getBalanceDue());

        // Attempt illegal state transition: vacating while balance > 0
        try {
            r101.vacateRoom();
        } catch (IllegalStateException ex) {
            System.out.println("Blocked illegal vacate: " + ex.getMessage());
        }

        // Attempt overpayment
        try {
            r101.processPayment(200000.0);
        } catch (IllegalArgumentException ex) {
            System.out.println("Blocked overpayment: " + ex.getMessage());
        }

        // Clear remaining balance and vacate cleanly
        r101.processPayment(r101.getBalanceDue());
        r101.vacateRoom();
        System.out.println("R101 vacated cleanly. Occupied? " + r101.isOccupied());

        System.out.println("\nTotal Hostel Outstanding Balance: " + manager.getTotalOutstandingBalance());
    }
}