import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Scanner;

public class Task1 {

    private static final Scanner SC = new Scanner(System.in);
    private static final List<Student> STUDENTS = new ArrayList<>();

    public static void main(String[] args) {
        boolean running = true;
        while (running) {
            printMenu();
            int choice = readInt("Choose an option: ");
            switch (choice) {
                case 1 -> addStudent();
                case 2 -> addGradeToStudent();
                case 3 -> updateStudentName();
                case 4 -> removeStudent();
                case 5 -> showStudentReport();
                case 6 -> showSummaryReport();
                case 7 -> listStudents();
                case 0 -> {
                    System.out.println("Exiting. Goodbye!");
                    running = false;
                }
                default -> System.out.println("Invalid option. Try again.");
            }
            System.out.println();
        }
    }

    private static void printMenu() {
        System.out.println("==== Student Grade Tracker ====");
        System.out.println("1. Add student");
        System.out.println("2. Add grade to a student");
        System.out.println("3. Update student name");
        System.out.println("4. Remove student");
        System.out.println("5. Show report for a student");
        System.out.println("6. Show summary report (all students)");
        System.out.println("7. List students");
        System.out.println("0. Exit");
    }

    private static void addStudent() {
        System.out.print("Enter student name: ");
        String name = readLine();
        if (name.isBlank()) {
            System.out.println("Name cannot be blank.");
            return;
        }
        Student s = new Student(name.trim());
        STUDENTS.add(s);
        System.out.println("Added student: " + s.getName());
    }

    private static void addGradeToStudent() {
        if (STUDENTS.isEmpty()) {
            System.out.println("No students available. Add a student first.");
            return;
        }
        Student s = pickStudentByIndex();
        if (s == null) return;
        int grade = readBoundedInt("Enter grade (0-100): ", 0, 100);
        s.addGrade(grade);
        System.out.println("Added grade " + grade + " to " + s.getName());
    }

    private static void updateStudentName() {
        if (STUDENTS.isEmpty()) {
            System.out.println("No students to update.");
            return;
        }
        Student s = pickStudentByIndex();
        if (s == null) return;
        System.out.print("Enter new name: ");
        String name = readLine();
        if (name.isBlank()) {
            System.out.println("Name cannot be blank.");
            return;
        }
        s.setName(name.trim());
        System.out.println("Updated student name.");
    }

    private static void removeStudent() {
        if (STUDENTS.isEmpty()) {
            System.out.println("No students to remove.");
            return;
        }
        Student s = pickStudentByIndex();
        if (s == null) return;
        STUDENTS.remove(s);
        System.out.println("Removed student.");
    }

    private static void showStudentReport() {
        if (STUDENTS.isEmpty()) {
            System.out.println("No students available.");
            return;
        }
        Student s = pickStudentByIndex();
        if (s == null) return;
        System.out.println("-- Report for: " + s.getName() + " --");
        if (s.getGrades().isEmpty()) {
            System.out.println("No grades yet.");
            return;
        }
        System.out.println("Grades: " + s.getGrades());
        System.out.printf("Average: %.2f\n", s.average());
        System.out.println("Highest: " + s.highest());
        System.out.println("Lowest: " + s.lowest());
    }

    private static void showSummaryReport() {
        System.out.println("==== Summary Report ====");
        System.out.println("Total students: " + STUDENTS.size());
        int totalGrades = STUDENTS.stream().mapToInt(s -> s.getGrades().size()).sum();
        System.out.println("Total grades: " + totalGrades);

        if (totalGrades == 0) {
            System.out.println("No grades entered yet.");
            return;
        }

        List<Integer> allGrades = new ArrayList<>();
        for (Student s : STUDENTS) allGrades.addAll(s.getGrades());
        double overallAvg = allGrades.stream().mapToInt(i -> i).average().orElse(0);
        int overallHigh = allGrades.stream().mapToInt(i -> i).max().orElse(0);
        int overallLow = allGrades.stream().mapToInt(i -> i).min().orElse(0);

        System.out.printf("Overall average: %.2f\n", overallAvg);
        System.out.println("Overall highest: " + overallHigh);
        System.out.println("Overall lowest: " + overallLow);

        if (!STUDENTS.isEmpty()) {
            List<Student> copy = new ArrayList<>(STUDENTS);
            copy.sort(Comparator.comparingDouble(Student::average).reversed());
            System.out.println("\nStudents (by avg desc):");
            for (Student s : copy) {
                String avgStr = s.getGrades().isEmpty() ? "N/A" : String.format("%.2f", s.average());
                System.out.println("- " + s.getName() + " | grades=" + s.getGrades().size() + " | avg=" + avgStr);
            }
        }
    }

    private static void listStudents() {
        if (STUDENTS.isEmpty()) {
            System.out.println("No students added yet.");
            return;
        }
        for (int i = 0; i < STUDENTS.size(); i++) {
            Student s = STUDENTS.get(i);
            String avgStr = s.getGrades().isEmpty() ? "N/A" : String.format("%.2f", s.average());
            System.out.println((i + 1) + ". " + s.getName() + " (grades=" + s.getGrades().size() + ", avg=" + avgStr + ")");
        }
    }

    private static Student pickStudentByIndex() {
        listStudents();
        int idx = readBoundedInt("Select student number: ", 1, STUDENTS.size()) - 1;
        return STUDENTS.get(idx);
    }

    private static int readInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                String line = SC.nextLine();
                return Integer.parseInt(line.trim());
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid integer.");
            }
        }
    }

    private static int readBoundedInt(String prompt, int min, int max) {
        while (true) {
            int val = readInt(prompt);
            if (val < min || val > max) {
                System.out.println("Enter a value between " + min + " and " + max + ".");
                continue;
            }
            return val;
        }
    }

    private static String readLine() {
        return SC.nextLine();
    }

    private static class Student {
        private String name;
        private final List<Integer> grades = new ArrayList<>();

        Student(String name) {
            this.name = name;
        }

        String getName() { return name; }
        void setName(String name) { this.name = name; }
        List<Integer> getGrades() { return grades; }

        void addGrade(int grade) { grades.add(grade); }

        double average() {
            if (grades.isEmpty()) return 0.0;
            long sum = 0;
            for (int g : grades) sum += g;
            return sum / (double) grades.size();
        }

        int highest() { return grades.isEmpty() ? 0 : Collections.max(grades); }
        int lowest() { return grades.isEmpty() ? 0 : Collections.min(grades); }
    }
}
