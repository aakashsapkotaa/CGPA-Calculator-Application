import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.List;
import java.util.regex.Pattern;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.Period;

public class CGPACalculatorApp {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {}
            DataManager.initialize();
            new MainMenuFrame();
        });
    }
}

// Data Manager - CSV operations
class DataManager {
    private static final String DATA_DIR = "data";
    private static final String USERS_FILE = DATA_DIR + "/users.csv";
    private static final String STUDENTS_FILE = DATA_DIR + "/students.csv";
    private static final String COURSES_FILE = DATA_DIR + "/courses.csv";
    
    public static void initialize() {
        try {
            File dir = new File(DATA_DIR);
            if (!dir.exists()) dir.mkdirs();
            
            File usersFile = new File(USERS_FILE);
            if (!usersFile.exists()) {
                try (PrintWriter pw = new PrintWriter(new FileWriter(usersFile))) {
                    pw.println("srn,name,password_hash,role");
                    pw.println("root,Administrator," + hashPassword("root123") + ",ADMIN");
                }
            }
            
            File studentsFile = new File(STUDENTS_FILE);
            if (!studentsFile.exists()) {
                try (PrintWriter pw = new PrintWriter(new FileWriter(studentsFile))) {
                    pw.println("srn,name,dob,branch");
                }
            }
            
            File coursesFile = new File(COURSES_FILE);
            if (!coursesFile.exists()) {
                try (PrintWriter pw = new PrintWriter(new FileWriter(coursesFile))) {
                    pw.println("srn,course_code,course_name,credits,grade,semester");
                }
            }
        } catch (IOException e) {
            JOptionPane.showMessageDialog(null, "Error initializing: " + e.getMessage());
        }
    }
    
    public static String hashPassword(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(password.getBytes());
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) {
                String h = Integer.toHexString(0xff & b);
                if (h.length() == 1) hex.append('0');
                hex.append(h);
            }
            return hex.toString();
        } catch (Exception e) {
            return null;
        }
    }
    
    public static User authenticateUser(String username, String password) {
        try (BufferedReader br = new BufferedReader(new FileReader(USERS_FILE))) {
            String line;
            br.readLine();
            String passwordHash = hashPassword(password);
            while ((line = br.readLine()) != null) {
                String[] parts = line.split(",");
                if (parts.length >= 4 && parts[0].trim().equals(username) && 
                    parts[2].trim().equals(passwordHash)) {
                    return new User(parts[0].trim(), parts[1].trim(), parts[3].trim());
                }
            }
        } catch (IOException e) {}
        return null;
    }
    
    public static boolean registerStudent(String srn, String name, String password, String dob, String branch) {
        if (userExists(srn)) return false;
        try {
            try (PrintWriter pw = new PrintWriter(new FileWriter(USERS_FILE, true))) {
                pw.println(srn + "," + name + "," + hashPassword(password) + ",STUDENT");
            }
            try (PrintWriter pw = new PrintWriter(new FileWriter(STUDENTS_FILE, true))) {
                pw.println(srn + "," + name + "," + dob + "," + branch);
            }
            return true;
        } catch (IOException e) {
            return false;
        }
    }
    
    public static boolean userExists(String srn) {
        try (BufferedReader br = new BufferedReader(new FileReader(USERS_FILE))) {
            String line;
            br.readLine();
            while ((line = br.readLine()) != null) {
                String[] parts = line.split(",");
                if (parts.length > 0 && parts[0].trim().equals(srn)) return true;
            }
        } catch (IOException e) {}
        return false;
    }
    
    public static CGPAStudent getStudentDetails(String srn) {
        try (BufferedReader br = new BufferedReader(new FileReader(STUDENTS_FILE))) {
            String line;
            br.readLine();
            while ((line = br.readLine()) != null) {
                String[] parts = line.split(",");
                if (parts.length >= 3 && parts[0].trim().equals(srn)) {
                    String branch = parts.length >= 4 ? parts[3].trim() : "CSE";
                    return new CGPAStudent(parts[0].trim(), parts[1].trim(), parts[2].trim(), branch);
                }
            }
        } catch (IOException e) {}
        return null;
    }
    
    public static List<Course> getStudentCourses(String srn) {
        List<Course> courses = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new FileReader(COURSES_FILE))) {
            String line;
            br.readLine();
            while ((line = br.readLine()) != null) {
                String[] parts = line.split(",");
                if (parts.length >= 5 && parts[0].trim().equals(srn)) {
                    int semester = parts.length >= 6 ? Integer.parseInt(parts[5].trim()) : 1;
                    courses.add(new Course(parts[0].trim(), parts[1].trim(), parts[2].trim(),
                        Integer.parseInt(parts[3].trim()), parts[4].trim(), semester));
                }
            }
        } catch (IOException e) {}
        return courses;
    }
    
    public static boolean addCourse(Course course) {
        try (PrintWriter pw = new PrintWriter(new FileWriter(COURSES_FILE, true))) {
            pw.println(course.srn + "," + course.courseCode + "," + course.courseName + "," + 
                      course.credits + "," + course.grade + "," + course.semester);
            return true;
        } catch (IOException e) {
            return false;
        }
    }
    
    public static boolean updateCourse(String srn, String oldCode, Course newCourse) {
        List<String> lines = new ArrayList<>();
        boolean updated = false;
        try (BufferedReader br = new BufferedReader(new FileReader(COURSES_FILE))) {
            String line;
            lines.add(br.readLine());
            while ((line = br.readLine()) != null) {
                String[] parts = line.split(",");
                if (parts.length >= 5 && parts[0].trim().equals(srn) && parts[1].trim().equals(oldCode)) {
                    lines.add(newCourse.srn + "," + newCourse.courseCode + "," + newCourse.courseName + 
                             "," + newCourse.credits + "," + newCourse.grade + "," + newCourse.semester);
                    updated = true;
                } else {
                    lines.add(line);
                }
            }
        } catch (IOException e) {
            return false;
        }
        if (updated) {
            try (PrintWriter pw = new PrintWriter(new FileWriter(COURSES_FILE))) {
                for (String line : lines) pw.println(line);
                return true;
            } catch (IOException e) {}
        }
        return false;
    }
    
    public static boolean deleteCourse(String srn, String courseCode) {
        List<String> lines = new ArrayList<>();
        boolean deleted = false;
        try (BufferedReader br = new BufferedReader(new FileReader(COURSES_FILE))) {
            String line;
            lines.add(br.readLine());
            while ((line = br.readLine()) != null) {
                String[] parts = line.split(",");
                if (parts.length >= 5 && parts[0].trim().equals(srn) && parts[1].trim().equals(courseCode)) {
                    deleted = true;
                    continue;
                }
                lines.add(line);
            }
        } catch (IOException e) {
            return false;
        }
        if (deleted) {
            try (PrintWriter pw = new PrintWriter(new FileWriter(COURSES_FILE))) {
                for (String line : lines) pw.println(line);
                return true;
            } catch (IOException e) {}
        }
        return false;
    }
}

// Data Models
class User {
    String srn, name, role;
    public User(String srn, String name, String role) {
        this.srn = srn; this.name = name; this.role = role;
    }
    public boolean isAdmin() { return "ADMIN".equals(role); }
    public boolean isStudent() { return "STUDENT".equals(role); }
}

class CGPAStudent {
    String srn, name, dob, branch;
    public CGPAStudent(String srn, String name, String dob, String branch) {
        this.srn = srn; this.name = name; this.dob = dob; this.branch = branch;
    }
}

class Course {
    String srn, courseCode, courseName, grade;
    int credits, semester;
    public Course(String srn, String courseCode, String courseName, int credits, String grade, int semester) {
        this.srn = srn; this.courseCode = courseCode; this.courseName = courseName;
        this.credits = credits; this.grade = grade; this.semester = semester;
    }
    public int getGradePoints() {
        switch (grade.toUpperCase()) {
            case "O": return 10;
            case "A+": return 9;
            case "A": return 8;
            case "B+": return 7;
            case "B": return 6;
            case "C": return 5;
            case "P": return 4;
            case "F": return 0;
            default: return 0;
        }
    }
}

// Validators
class Validator {
    private static final Pattern SRN_PATTERN = Pattern.compile("^[A-Za-z0-9]{13}$");
    private static final Pattern NAME_PATTERN = Pattern.compile("^[A-Za-z ]{2,50}$");
    private static final Pattern DOB_PATTERN = Pattern.compile("^\\d{2}/\\d{2}/\\d{4}$");
    private static final DateTimeFormatter DOB_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final String[] VALID_BRANCHES = {"CSE", "AIML", "DS"};
    
    public static boolean isValidSRN(String srn) {
        return srn != null && SRN_PATTERN.matcher(srn).matches();
    }
    public static boolean isValidName(String name) {
        return name != null && NAME_PATTERN.matcher(name).matches();
    }
    
    public static String validateDOB(String dob) {
        if (dob == null || dob.trim().isEmpty()) {
            return "Date of Birth is required!";
        }
        
        // Check format DD/MM/YYYY
        if (!DOB_PATTERN.matcher(dob).matches()) {
            return "Invalid date format! Use DD/MM/YYYY (e.g., 15/08/2005)";
        }
        
        LocalDate birthDate;
        try {
            birthDate = LocalDate.parse(dob, DOB_FORMATTER);
        } catch (DateTimeParseException e) {
            return "Invalid date! Please enter a valid date in DD/MM/YYYY format.";
        }
        
        LocalDate today = LocalDate.now();
        
        // Reject future dates
        if (birthDate.isAfter(today)) {
            return "Date of Birth cannot be in the future!";
        }
        
        // Calculate age
        Period age = Period.between(birthDate, today);
        int years = age.getYears();
        
        // Check age range 17-21
        if (years < 17) {
            return "You must be at least 17 years old to register!";
        }
        if (years > 21) {
            return "You must be 21 years old or younger to register!";
        }
        
        return null; // Valid DOB
    }
    
    public static boolean isValidBranch(String branch) {
        if (branch == null || branch.trim().isEmpty()) return false;
        for (String validBranch : VALID_BRANCHES) {
            if (validBranch.equalsIgnoreCase(branch.trim())) return true;
        }
        return false;
    }
    
    public static String[] getValidBranches() {
        return VALID_BRANCHES;
    }
    
    public static boolean isValidCredits(int credits) {
        return credits >= 1 && credits <= 10;
    }
}

// Grade Calculator
class GradeCalculator {
    public static double calculateCGPA(List<Course> courses) {
        if (courses.isEmpty()) return 0.0;
        int totalCredits = 0;
        double totalPoints = 0.0;
        for (Course course : courses) {
            totalCredits += course.credits;
            totalPoints += course.credits * course.getGradePoints();
        }
        return totalCredits == 0 ? 0.0 : Math.min(totalPoints / totalCredits, 10.0);
    }
}

// Main Menu Frame
class MainMenuFrame extends JFrame {
    public MainMenuFrame() {
        setTitle("Sapthagiri NPS University CSE CGPA Calculator");
        setSize(500, 400);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        
        JLabel titleLabel = new JLabel("Sapthagiri NPS University CSE CGPA Calculator", SwingConstants.CENTER);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 24));
        mainPanel.add(titleLabel, BorderLayout.NORTH);
        
        JPanel buttonPanel = new JPanel(new GridLayout(3, 1, 10, 10));
        buttonPanel.setBorder(BorderFactory.createEmptyBorder(30, 50, 30, 50));
        
        JButton studentLoginBtn = new JButton("Student Login");
        JButton studentSignupBtn = new JButton("Student Signup");
        JButton exitBtn = new JButton("Exit");
        
        Font buttonFont = new Font("Arial", Font.PLAIN, 16);
        studentLoginBtn.setFont(buttonFont);
        studentSignupBtn.setFont(buttonFont);
        exitBtn.setFont(buttonFont);
        
        studentLoginBtn.addActionListener(e -> { new StudentLoginFrame(); dispose(); });
        studentSignupBtn.addActionListener(e -> { new StudentSignupFrame(); dispose(); });
        exitBtn.addActionListener(e -> System.exit(0));
        
        buttonPanel.add(studentLoginBtn);
        buttonPanel.add(studentSignupBtn);
        buttonPanel.add(exitBtn);
        
        mainPanel.add(buttonPanel, BorderLayout.CENTER);
        add(mainPanel);
        setVisible(true);
    }
}

// Student Login Frame
class StudentLoginFrame extends JFrame {
    private JTextField srnField;
    private JPasswordField passwordField;
    
    public StudentLoginFrame() {
        setTitle("Student Login");
        setSize(400, 300);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);
        
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        
        JLabel titleLabel = new JLabel("Student Login", SwingConstants.CENTER);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 20));
        mainPanel.add(titleLabel, BorderLayout.NORTH);
        
        JPanel formPanel = new JPanel(new GridLayout(2, 2, 10, 10));
        formPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        
        formPanel.add(new JLabel("SRN (13 chars):"));
        srnField = new JTextField();
        formPanel.add(srnField);
        
        formPanel.add(new JLabel("Password:"));
        passwordField = new JPasswordField();
        formPanel.add(passwordField);
        
        mainPanel.add(formPanel, BorderLayout.CENTER);
        
        JPanel buttonPanel = new JPanel(new FlowLayout());
        JButton loginBtn = new JButton("Login");
        JButton backBtn = new JButton("Back");
        
        loginBtn.addActionListener(e -> handleLogin());
        backBtn.addActionListener(e -> { new MainMenuFrame(); dispose(); });
        
        buttonPanel.add(loginBtn);
        buttonPanel.add(backBtn);
        
        mainPanel.add(buttonPanel, BorderLayout.SOUTH);
        add(mainPanel);
        setVisible(true);
    }
    
    private void handleLogin() {
        String srn = srnField.getText().trim();
        String password = new String(passwordField.getPassword());
        
        if (!Validator.isValidSRN(srn)) {
            JOptionPane.showMessageDialog(this, 
                "Invalid SRN! Must be exactly 13 alphanumeric characters.",
                "Validation Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        User user = DataManager.authenticateUser(srn, password);
        if (user != null && user.isStudent()) {
            new StudentDashboardFrame(user);
            dispose();
        } else {
            JOptionPane.showMessageDialog(this, 
                "Invalid credentials or not a student account!",
                "Login Failed", JOptionPane.ERROR_MESSAGE);
        }
    }
}

// Student Signup Frame
class StudentSignupFrame extends JFrame {
    private JTextField srnField, nameField, dobField;
    private JPasswordField passwordField, confirmPasswordField;
    private JComboBox<String> branchCombo;
    
    public StudentSignupFrame() {
        setTitle("Student Signup");
        setSize(450, 450);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);
        
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        
        JLabel titleLabel = new JLabel("Student Signup", SwingConstants.CENTER);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 20));
        mainPanel.add(titleLabel, BorderLayout.NORTH);
        
        JPanel formPanel = new JPanel(new GridLayout(6, 2, 10, 10));
        formPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        
        formPanel.add(new JLabel("SRN (13 chars):"));
        srnField = new JTextField();
        formPanel.add(srnField);
        
        formPanel.add(new JLabel("Name:"));
        nameField = new JTextField();
        formPanel.add(nameField);
        
        formPanel.add(new JLabel("Branch:"));
        String[] branches = {"CSE", "AIML", "DS"};
        branchCombo = new JComboBox<>(branches);
        formPanel.add(branchCombo);
        
        formPanel.add(new JLabel("DOB (DD/MM/YYYY):"));
        dobField = new JTextField();
        formPanel.add(dobField);
        
        formPanel.add(new JLabel("Password:"));
        passwordField = new JPasswordField();
        formPanel.add(passwordField);
        
        formPanel.add(new JLabel("Confirm Password:"));
        confirmPasswordField = new JPasswordField();
        formPanel.add(confirmPasswordField);
        
        mainPanel.add(formPanel, BorderLayout.CENTER);
        
        JPanel buttonPanel = new JPanel(new FlowLayout());
        JButton signupBtn = new JButton("Signup");
        JButton backBtn = new JButton("Back");
        
        signupBtn.addActionListener(e -> handleSignup());
        backBtn.addActionListener(e -> { new MainMenuFrame(); dispose(); });
        
        buttonPanel.add(signupBtn);
        buttonPanel.add(backBtn);
        
        mainPanel.add(buttonPanel, BorderLayout.SOUTH);
        add(mainPanel);
        setVisible(true);
    }
    
    private void handleSignup() {
        String srn = srnField.getText().trim();
        String name = nameField.getText().trim();
        String branch = (String) branchCombo.getSelectedItem();
        String dob = dobField.getText().trim();
        String password = new String(passwordField.getPassword());
        String confirmPassword = new String(confirmPasswordField.getPassword());
        
        if (!Validator.isValidSRN(srn)) {
            JOptionPane.showMessageDialog(this, 
                "Invalid SRN! Must be exactly 13 alphanumeric characters.\nExample: 24SUUBCACS001",
                "Validation Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        if (!Validator.isValidName(name)) {
            JOptionPane.showMessageDialog(this, 
                "Invalid name! Must be 2-50 characters, letters and spaces only.",
                "Validation Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        // Validate Branch
        if (!Validator.isValidBranch(branch)) {
            JOptionPane.showMessageDialog(this, 
                "Branch not available. Choose CSE / AIML / DS only.",
                "Validation Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        // Validate DOB with age restrictions
        String dobError = Validator.validateDOB(dob);
        if (dobError != null) {
            JOptionPane.showMessageDialog(this, 
                dobError,
                "Validation Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        if (password.length() < 6) {
            JOptionPane.showMessageDialog(this, 
                "Password must be at least 6 characters long!",
                "Validation Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        if (!password.equals(confirmPassword)) {
            JOptionPane.showMessageDialog(this, 
                "Passwords do not match!",
                "Validation Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        if (DataManager.registerStudent(srn, name, password, dob, branch)) {
            JOptionPane.showMessageDialog(this, 
                "Registration successful! You can now login.",
                "Success", JOptionPane.INFORMATION_MESSAGE);
            new MainMenuFrame();
            dispose();
        } else {
            JOptionPane.showMessageDialog(this, 
                "Registration failed! SRN already exists.",
                "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}

// Student Dashboard Frame
class StudentDashboardFrame extends JFrame {
    private User user;
    private CGPAStudent student;
    private JTable courseTable;
    private DefaultTableModel tableModel;
    private JTextField searchField;
    private TableRowSorter<DefaultTableModel> sorter;
    private JLabel cgpaLabel;
    
    public StudentDashboardFrame(User user) {
        this.user = user;
        this.student = DataManager.getStudentDetails(user.srn);
        
        setTitle("Student Dashboard - " + user.name);
        setSize(1000, 700);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        mainPanel.add(createHeaderPanel(), BorderLayout.NORTH);
        mainPanel.add(createTablePanel(), BorderLayout.CENTER);
        mainPanel.add(createButtonPanel(), BorderLayout.SOUTH);
        
        add(mainPanel);
        loadCourses();
        updateCGPA();
        setVisible(true);
    }
    
    private JPanel createHeaderPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        JPanel infoPanel = new JPanel(new GridLayout(4, 1));
        infoPanel.add(new JLabel("SRN: " + student.srn));
        infoPanel.add(new JLabel("Name: " + student.name));
        infoPanel.add(new JLabel("Branch: " + student.branch));
        infoPanel.add(new JLabel("DOB: " + student.dob));
        
        panel.add(infoPanel, BorderLayout.WEST);
        
        cgpaLabel = new JLabel("CGPA: 0.00", SwingConstants.RIGHT);
        cgpaLabel.setFont(new Font("Arial", Font.BOLD, 18));
        panel.add(cgpaLabel, BorderLayout.EAST);
        
        return panel;
    }
    
    private JPanel createTablePanel() {
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        
        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        searchPanel.add(new JLabel("Search:"));
        searchField = new JTextField(20);
        searchField.addKeyListener(new KeyAdapter() {
            public void keyReleased(KeyEvent e) { filterTable(); }
        });
        searchPanel.add(searchField);
        panel.add(searchPanel, BorderLayout.NORTH);
        
        String[] columns = {"Semester", "Course Code", "Course Name", "Credits", "Grade", "Grade Points"};
        tableModel = new DefaultTableModel(columns, 0) {
            public boolean isCellEditable(int row, int column) { return false; }
        };
        courseTable = new JTable(tableModel);
        sorter = new TableRowSorter<>(tableModel);
        courseTable.setRowSorter(sorter);
        
        JScrollPane scrollPane = new JScrollPane(courseTable);
        panel.add(scrollPane, BorderLayout.CENTER);
        
        return panel;
    }
    
    private JPanel createButtonPanel() {
        JPanel panel = new JPanel(new GridLayout(2, 4, 5, 5));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        JButton addBtn = new JButton("Add Course");
        JButton updateBtn = new JButton("Update Course");
        JButton deleteBtn = new JButton("Delete Course");
        JButton sgpaBtn = new JButton("Compute SGPA");
        JButton cgpaBtn = new JButton("Compute CGPA");
        JButton exportBtn = new JButton("Export CSV");
        JButton logoutBtn = new JButton("Logout");
        
        addBtn.addActionListener(e -> addCourse());
        updateBtn.addActionListener(e -> updateCourse());
        deleteBtn.addActionListener(e -> deleteCourse());
        sgpaBtn.addActionListener(e -> computeSGPA());
        cgpaBtn.addActionListener(e -> computeCGPA());
        exportBtn.addActionListener(e -> exportTranscript());
        logoutBtn.addActionListener(e -> { new MainMenuFrame(); dispose(); });
        
        panel.add(addBtn);
        panel.add(updateBtn);
        panel.add(deleteBtn);
        panel.add(sgpaBtn);
        panel.add(cgpaBtn);
        panel.add(exportBtn);
        panel.add(logoutBtn);
        
        return panel;
    }
    
    private void loadCourses() {
        tableModel.setRowCount(0);
        List<Course> courses = DataManager.getStudentCourses(user.srn);
        for (Course course : courses) {
            tableModel.addRow(new Object[]{
                course.semester, course.courseCode, course.courseName, course.credits,
                course.grade, course.getGradePoints()
            });
        }
    }
    
    private void updateCGPA() {
        List<Course> courses = DataManager.getStudentCourses(user.srn);
        double cgpa = GradeCalculator.calculateCGPA(courses);
        cgpaLabel.setText(String.format("CGPA: %.2f", cgpa));
    }
    
    private void filterTable() {
        String text = searchField.getText();
        if (text.trim().length() == 0) {
            sorter.setRowFilter(null);
        } else {
            sorter.setRowFilter(RowFilter.regexFilter("(?i)" + text));
        }
    }
    
    private void addCourse() {
        JSpinner semesterSpinner = new JSpinner(new SpinnerNumberModel(1, 1, 8, 1));
        JTextField codeField = new JTextField();
        JTextField nameField = new JTextField();
        JSpinner creditsSpinner = new JSpinner(new SpinnerNumberModel(3, 1, 10, 1));
        String[] grades = {"O", "A+", "A", "B+", "B", "C", "P", "F"};
        JComboBox<String> gradeCombo = new JComboBox<>(grades);
        
        JPanel panel = new JPanel(new GridLayout(5, 2, 5, 5));
        panel.add(new JLabel("Semester (1-8):"));
        panel.add(semesterSpinner);
        panel.add(new JLabel("Course Code (max 10):"));
        panel.add(codeField);
        panel.add(new JLabel("Course Name:"));
        panel.add(nameField);
        panel.add(new JLabel("Credits (1-10):"));
        panel.add(creditsSpinner);
        panel.add(new JLabel("Grade:"));
        panel.add(gradeCombo);
        
        int result = JOptionPane.showConfirmDialog(this, panel, "Add Course",
            JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        
        if (result == JOptionPane.OK_OPTION) {
            int semester = (Integer) semesterSpinner.getValue();
            String code = codeField.getText().trim();
            String name = nameField.getText().trim();
            int credits = (Integer) creditsSpinner.getValue();
            String grade = (String) gradeCombo.getSelectedItem();
            
            if (code.isEmpty() || name.isEmpty()) {
                JOptionPane.showMessageDialog(this, "All fields are required!");
                return;
            }
            
            if (code.length() > 10) {
                JOptionPane.showMessageDialog(this, "Course code must be ≤ 10 characters!");
                return;
            }
            
            if (name.length() > 50) {
                JOptionPane.showMessageDialog(this, "Course name must be ≤ 50 characters!");
                return;
            }
            
            Course course = new Course(user.srn, code, name, credits, grade, semester);
            if (DataManager.addCourse(course)) {
                loadCourses();
                updateCGPA();
                JOptionPane.showMessageDialog(this, "Course added successfully!");
            } else {
                JOptionPane.showMessageDialog(this, "Failed to add course!");
            }
        }
    }
    
    private void updateCourse() {
        int selectedRow = courseTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select a course to update!");
            return;
        }
        
        int oldSemester = (Integer) courseTable.getValueAt(selectedRow, 0);
        String oldCode = (String) courseTable.getValueAt(selectedRow, 1);
        String oldName = (String) courseTable.getValueAt(selectedRow, 2);
        int oldCredits = (Integer) courseTable.getValueAt(selectedRow, 3);
        String oldGrade = (String) courseTable.getValueAt(selectedRow, 4);
        
        JSpinner semesterSpinner = new JSpinner(new SpinnerNumberModel(oldSemester, 1, 8, 1));
        JTextField codeField = new JTextField(oldCode);
        JTextField nameField = new JTextField(oldName);
        JSpinner creditsSpinner = new JSpinner(new SpinnerNumberModel(oldCredits, 1, 10, 1));
        String[] grades = {"O", "A+", "A", "B+", "B", "C", "P", "F"};
        JComboBox<String> gradeCombo = new JComboBox<>(grades);
        gradeCombo.setSelectedItem(oldGrade);
        
        JPanel panel = new JPanel(new GridLayout(5, 2, 5, 5));
        panel.add(new JLabel("Semester (1-8):"));
        panel.add(semesterSpinner);
        panel.add(new JLabel("Course Code (max 10):"));
        panel.add(codeField);
        panel.add(new JLabel("Course Name:"));
        panel.add(nameField);
        panel.add(new JLabel("Credits (1-10):"));
        panel.add(creditsSpinner);
        panel.add(new JLabel("Grade:"));
        panel.add(gradeCombo);
        
        int result = JOptionPane.showConfirmDialog(this, panel, "Update Course",
            JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        
        if (result == JOptionPane.OK_OPTION) {
            int semester = (Integer) semesterSpinner.getValue();
            String code = codeField.getText().trim();
            String name = nameField.getText().trim();
            int credits = (Integer) creditsSpinner.getValue();
            String grade = (String) gradeCombo.getSelectedItem();
            
            if (code.isEmpty() || name.isEmpty()) {
                JOptionPane.showMessageDialog(this, "All fields are required!");
                return;
            }
            
            if (code.length() > 10) {
                JOptionPane.showMessageDialog(this, "Course code must be ≤ 10 characters!");
                return;
            }
            
            Course course = new Course(user.srn, code, name, credits, grade, semester);
            if (DataManager.updateCourse(user.srn, oldCode, course)) {
                loadCourses();
                updateCGPA();
                JOptionPane.showMessageDialog(this, "Course updated successfully!");
            } else {
                JOptionPane.showMessageDialog(this, "Failed to update course!");
            }
        }
    }
    
    private void deleteCourse() {
        int selectedRow = courseTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select a course to delete!");
            return;
        }
        
        String courseCode = (String) courseTable.getValueAt(selectedRow, 1);
        int confirm = JOptionPane.showConfirmDialog(this,
            "Are you sure you want to delete this course?",
            "Confirm Delete", JOptionPane.YES_NO_OPTION);
        
        if (confirm == JOptionPane.YES_OPTION) {
            if (DataManager.deleteCourse(user.srn, courseCode)) {
                loadCourses();
                updateCGPA();
                JOptionPane.showMessageDialog(this, "Course deleted successfully!");
            } else {
                JOptionPane.showMessageDialog(this, "Failed to delete course!");
            }
        }
    }
    
    private void computeSGPA() {
        int[] selectedRows = courseTable.getSelectedRows();
        if (selectedRows.length == 0) {
            JOptionPane.showMessageDialog(this, 
                "Please select courses for SGPA calculation!\n(Hold Ctrl/Cmd to select multiple)");
            return;
        }
        
        List<Course> selectedCourses = new ArrayList<>();
        for (int row : selectedRows) {
            int semester = (Integer) courseTable.getValueAt(row, 0);
            String code = (String) courseTable.getValueAt(row, 1);
            String name = (String) courseTable.getValueAt(row, 2);
            int credits = (Integer) courseTable.getValueAt(row, 3);
            String grade = (String) courseTable.getValueAt(row, 4);
            selectedCourses.add(new Course(user.srn, code, name, credits, grade, semester));
        }
        
        double sgpa = GradeCalculator.calculateCGPA(selectedCourses);
        JOptionPane.showMessageDialog(this, 
            String.format("SGPA for selected courses: %.2f", sgpa),
            "SGPA Result", JOptionPane.INFORMATION_MESSAGE);
    }
    
    private void computeCGPA() {
        List<Course> courses = DataManager.getStudentCourses(user.srn);
        if (courses.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No courses found!");
            return;
        }
        
        double cgpa = GradeCalculator.calculateCGPA(courses);
        int totalCredits = 0;
        for (Course c : courses) totalCredits += c.credits;
        
        JOptionPane.showMessageDialog(this, 
            String.format("CGPA: %.2f\nTotal Courses: %d\nTotal Credits: %d",
                cgpa, courses.size(), totalCredits),
            "CGPA Result", JOptionPane.INFORMATION_MESSAGE);
    }
    
    private void exportTranscript() {
        List<Course> courses = DataManager.getStudentCourses(user.srn);
        if (courses.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No courses to export!");
            return;
        }
        
        String filename = "transcript_" + user.srn + ".csv";
        try (PrintWriter pw = new PrintWriter(new FileWriter(filename))) {
            pw.println("SRN,Name,DOB");
            pw.println(student.srn + "," + student.name + "," + student.dob);
            pw.println();
            pw.println("Semester,Course Code,Course Name,Credits,Grade,Grade Points");
            for (Course course : courses) {
                pw.println(course.semester + "," + course.courseCode + "," + course.courseName + "," +
                          course.credits + "," + course.grade + "," + course.getGradePoints());
            }
            pw.println();
            double cgpa = GradeCalculator.calculateCGPA(courses);
            pw.println("CGPA," + String.format("%.2f", cgpa));
            
            JOptionPane.showMessageDialog(this, 
                "Transcript exported successfully to: " + filename,
                "Export Success", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, 
                "Failed to export transcript: " + e.getMessage(),
                "Export Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
