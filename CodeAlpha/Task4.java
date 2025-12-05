import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;
import java.util.UUID;

public class Task4 {
    public static void main(String[] args) {
        App.run();
    }
}

class App {
    private static final Scanner SC = new Scanner(System.in);
    private static final DateTimeFormatter DF = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    static void run() {
        Storage storage = new Storage();
        Hotel hotel = storage.loadOrInit();

        boolean running = true;
        while (running) {
            printMenu();
            int choice = readInt("Choose an option: ");
            switch (choice) {
                case 1 -> listRooms(hotel);
                case 2 -> searchAvailability(hotel);
                case 3 -> makeReservation(hotel, storage);
                case 4 -> cancelReservation(hotel, storage);
                case 5 -> viewReservation(hotel);
                case 6 -> listReservations(hotel);
                case 0 -> {
                    storage.save(hotel);
                    System.out.println("Goodbye!");
                    running = false;
                }
                default -> System.out.println("Invalid option.");
            }
            System.out.println();
        }
    }

    private static void printMenu() {
        System.out.println("==== Hotel Reservation System ====");
        System.out.println("1. List rooms");
        System.out.println("2. Search availability");
        System.out.println("3. Book a room");
        System.out.println("4. Cancel a reservation");
        System.out.println("5. View reservation details");
        System.out.println("6. List all reservations");
        System.out.println("0. Exit");
    }

    private static void listRooms(Hotel hotel) {
        System.out.println("-- Rooms --");
        hotel.getRooms().stream()
                .sorted(Comparator.comparing(Room::id))
                .forEach(r -> System.out.printf("%s | %s | rate=%.2f\n", r.id(), r.category(), r.ratePerNight()));
    }

    private static void searchAvailability(Hotel hotel) {
        LocalDate in = readDate("Check-in (yyyy-MM-dd): ");
        LocalDate out = readDate("Check-out (yyyy-MM-dd): ");
        if (!out.isAfter(in)) {
            System.out.println("Check-out must be after check-in.");
            return;
        }
        Category cat = readCategory();
        List<Room> free = hotel.searchAvailable(cat, in, out);
        if (free.isEmpty()) {
            System.out.println("No rooms available for the selected range.");
        } else {
            System.out.println("Available rooms:");
            for (Room r : free) {
                System.out.printf("- %s | %s | rate=%.2f\n", r.id(), r.category(), r.ratePerNight());
            }
        }
    }

    private static void makeReservation(Hotel hotel, Storage storage) {
        LocalDate in = readDate("Check-in (yyyy-MM-dd): ");
        LocalDate out = readDate("Check-out (yyyy-MM-dd): ");
        if (!out.isAfter(in)) {
            System.out.println("Check-out must be after check-in.");
            return;
        }
        Category cat = readCategory();
        List<Room> free = hotel.searchAvailable(cat, in, out);
        if (free.isEmpty()) {
            System.out.println("No rooms available.");
            return;
        }
        System.out.println("Select a room by number:");
        for (int i = 0; i < free.size(); i++) {
            Room r = free.get(i);
            System.out.printf("%d. %s | %s | rate=%.2f\n", i + 1, r.id(), r.category(), r.ratePerNight());
        }
        int idx = readBoundedInt("Choice: ", 1, free.size()) - 1;
        Room room = free.get(idx);

        System.out.print("Guest name: ");
        String guest = SC.nextLine().trim();
        if (guest.isEmpty()) {
            System.out.println("Guest name required.");
            return;
        }

        long nights = out.toEpochDay() - in.toEpochDay();
        double amount = nights * room.ratePerNight();
        System.out.printf("Total amount (%.0f nights x %.2f): %.2f\n", (double) nights, room.ratePerNight(), amount);
        boolean paid = PaymentGateway.charge(amount);
        if (!paid) {
            System.out.println("Payment failed or canceled.");
            return;
        }

        Reservation res = hotel.book(room.id(), guest, in, out, amount);
        storage.save(hotel);
        System.out.println("Booked! Reservation ID: " + res.id());
    }

    private static void cancelReservation(Hotel hotel, Storage storage) {
        System.out.print("Enter reservation ID: ");
        String id = SC.nextLine().trim();
        Optional<Reservation> res = hotel.findReservation(id);
        if (res.isEmpty()) {
            System.out.println("Reservation not found.");
            return;
        }
        boolean ok = hotel.cancel(id);
        if (ok) {
            storage.save(hotel);
            System.out.println("Reservation canceled.");
        } else {
            System.out.println("Cannot cancel (already canceled or started).");
        }
    }

    private static void viewReservation(Hotel hotel) {
        System.out.print("Enter reservation ID: ");
        String id = SC.nextLine().trim();
        Optional<Reservation> r = hotel.findReservation(id);
        if (r.isEmpty()) {
            System.out.println("Reservation not found.");
            return;
        }
        Reservation x = r.get();
        System.out.printf("ID=%s | room=%s | guest=%s | %s -> %s | total=%.2f | status=%s\n",
                x.id(), x.roomId(), x.guestName(), x.checkIn(), x.checkOut(), x.totalAmount(), x.status());
    }

    private static void listReservations(Hotel hotel) {
        System.out.println("-- Reservations --");
        if (hotel.getReservations().isEmpty()) {
            System.out.println("None.");
            return;
        }
        hotel.getReservations().stream()
                .sorted(Comparator.comparing(Reservation::checkIn))
                .forEach(x -> System.out.printf("%s | room=%s | %s | %s->%s | %.2f | %s\n",
                        x.id(), x.roomId(), x.guestName(), x.checkIn(), x.checkOut(), x.totalAmount(), x.status()));
    }

    private static int readInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = SC.nextLine();
            try { return Integer.parseInt(line.trim()); }
            catch (NumberFormatException e) { System.out.println("Enter a valid integer."); }
        }
    }

    private static int readBoundedInt(String prompt, int min, int max) {
        while (true) {
            int v = readInt(prompt);
            if (v < min || v > max) { System.out.println("Enter between " + min + " and " + max + "."); continue; }
            return v;
        }
    }

    private static LocalDate readDate(String prompt) {
        while (true) {
            System.out.print(prompt);
            String s = SC.nextLine().trim();
            try { return LocalDate.parse(s, DF); }
            catch (Exception e) { System.out.println("Use format yyyy-MM-dd."); }
        }
    }

    private static Category readCategory() {
        System.out.println("Select category: 1.Standard  2.Deluxe  3.Suite");
        int c = readBoundedInt("Choice: ", 1, 3);
        return switch (c) {
            case 1 -> Category.Standard;
            case 2 -> Category.Deluxe;
            default -> Category.Suite;
        };
    }
}

enum Category { Standard, Deluxe, Suite }

record Room(String id, Category category, double ratePerNight) {}

enum ResStatus { CONFIRMED, CANCELED }

record Reservation(String id, String roomId, String guestName, LocalDate checkIn, LocalDate checkOut,
                   double totalAmount, ResStatus status) {}

class Hotel {
    private final List<Room> rooms = new ArrayList<>();
    private final List<Reservation> reservations = new ArrayList<>();

    List<Room> getRooms() { return rooms; }
    List<Reservation> getReservations() { return reservations; }

    void addRoom(Room r) { rooms.add(r); }

    List<Room> searchAvailable(Category cat, LocalDate in, LocalDate out) {
        List<Room> filtered = new ArrayList<>();
        for (Room r : rooms) {
            if (r.category() != cat) continue;
            if (isRoomFree(r.id(), in, out)) filtered.add(r);
        }
        return filtered;
    }

    private boolean isOverlap(LocalDate aStart, LocalDate aEnd, LocalDate bStart, LocalDate bEnd) {
        return !aEnd.isEqual(bStart) && !bEnd.isEqual(aStart) && aStart.isBefore(bEnd) && bStart.isBefore(aEnd);
    }

    private boolean isRoomFree(String roomId, LocalDate in, LocalDate out) {
        for (Reservation res : reservations) {
            if (res.roomId().equals(roomId) && res.status() == ResStatus.CONFIRMED) {
                if (isOverlap(in, out, res.checkIn(), res.checkOut())) return false;
            }
        }
        return true;
    }

    Reservation book(String roomId, String guest, LocalDate in, LocalDate out, double amount) {
        if (!isRoomFree(roomId, in, out)) throw new IllegalStateException("Room not available");
        Reservation r = new Reservation(UUID.randomUUID().toString(), roomId, guest, in, out, amount, ResStatus.CONFIRMED);
        reservations.add(r);
        return r;
    }

    boolean cancel(String reservationId) {
        for (int i = 0; i < reservations.size(); i++) {
            Reservation r = reservations.get(i);
            if (r.id().equals(reservationId)) {
                if (r.status() == ResStatus.CANCELED) return false;
                if (!LocalDate.now().isBefore(r.checkOut())) return false;
                reservations.set(i, new Reservation(r.id(), r.roomId(), r.guestName(), r.checkIn(), r.checkOut(), r.totalAmount(), ResStatus.CANCELED));
                return true;
            }
        }
        return false;
    }

    Optional<Reservation> findReservation(String id) {
        return reservations.stream().filter(r -> r.id().equals(id)).findFirst();
    }
}

class PaymentGateway {
    static boolean charge(double amount) {
        System.out.printf("Processing payment of %.2f ... Approved.\n", amount);
        return true;
    }
}

class Storage {
    private final Path dir = Paths.get(System.getProperty("user.dir"), "CodeAlpha");
    private final Path roomsCsv = dir.resolve("rooms.csv");
    private final Path reservationsCsv = dir.resolve("reservations.csv");
    private static final DateTimeFormatter DF = DateTimeFormatter.ISO_DATE;

    Hotel loadOrInit() {
        try { Files.createDirectories(dir); } catch (IOException ignored) {}
        Hotel h = new Hotel();
        if (Files.exists(roomsCsv)) loadRooms(h);
        else initDefaultRooms(h);
        if (Files.exists(reservationsCsv)) loadReservations(h);
        return h;
    }

    void save(Hotel h) {
        saveRooms(h.getRooms());
        saveReservations(h.getReservations());
    }

    private void initDefaultRooms(Hotel h) {
        h.addRoom(new Room("S101", Category.Standard, 2500));
        h.addRoom(new Room("S102", Category.Standard, 2500));
        h.addRoom(new Room("D201", Category.Deluxe, 4000));
        h.addRoom(new Room("D202", Category.Deluxe, 4200));
        h.addRoom(new Room("U301", Category.Suite, 7000));
        saveRooms(h.getRooms());
    }

    private void loadRooms(Hotel h) {
        try {
            List<String> lines = Files.readAllLines(roomsCsv, StandardCharsets.UTF_8);
            for (String line : lines) {
                if (line.isBlank()) continue;
                String[] p = line.split(",");
                h.addRoom(new Room(p[0], Category.valueOf(p[1]), Double.parseDouble(p[2])));
            }
        } catch (IOException ignored) {}
    }

    private void saveRooms(List<Room> rooms) {
        List<String> lines = new ArrayList<>();
        for (Room r : rooms) lines.add(r.id() + "," + r.category() + "," + r.ratePerNight());
        try { Files.write(roomsCsv, lines, StandardCharsets.UTF_8); } catch (IOException ignored) {}
    }

    private void loadReservations(Hotel h) {
        try {
            List<String> lines = Files.readAllLines(reservationsCsv, StandardCharsets.UTF_8);
            for (String line : lines) {
                if (line.isBlank()) continue;
                String[] p = line.split(",");
                Reservation r = new Reservation(
                        p[0], p[1], p[2], LocalDate.parse(p[3], DF), LocalDate.parse(p[4], DF),
                        Double.parseDouble(p[5]), ResStatus.valueOf(p[6])
                );
                h.getReservations().add(r);
            }
        } catch (IOException ignored) {}
    }

    private void saveReservations(List<Reservation> reservations) {
        List<String> lines = new ArrayList<>();
        for (Reservation r : reservations) {
            lines.add(String.join(",",
                    r.id(), r.roomId(), r.guestName(), r.checkIn().toString(), r.checkOut().toString(),
                    String.valueOf(r.totalAmount()), r.status().name()));
        }
        try { Files.write(reservationsCsv, lines, StandardCharsets.UTF_8); } catch (IOException ignored) {}
    }
}
