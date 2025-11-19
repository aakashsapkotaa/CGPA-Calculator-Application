# 🎓 CGPA Calculator Application

A feature-rich Java Swing application for calculating and managing student CGPA with role-based authentication and CSV data storage.

## ✨ Features

### Authentication & Security
- **Secure Login System**: SHA-256 password hashing
- **Role-Based Access**: ADMIN and STUDENT roles
- **Session Management**: Secure user sessions

### Core Functionality
- **CGPA Calculation**: Accurate calculation based on grades and credits
- **Grade Management**: Support for grades O, A+, A, B+, B, C, P, F
- **Multiple Semesters**: Track courses across different semesters
- **Course Management**: Add, edit, and delete courses
- **Student Profiles**: Complete student information with DOB and branch

### Data Management
- **CSV Storage**: Efficient data storage in CSV format
- **Data Export**: Export student records and transcripts
- **Batch Operations**: Import/export multiple records
- **Data Validation**: Comprehensive input validation

## 🛠️ Technologies Used

- **Java 11+**
- **Swing GUI Framework**
- **SHA-256 Encryption**
- **CSV File Handling**
- **Java Time API**
- **Regular Expressions** for validation

## 📋 Prerequisites

- Java Development Kit (JDK) 11 or higher
- Any Java IDE or command line

## 🚀 Installation & Setup

1. **Clone the repository**
   ```bash
   git clone https://github.com/yourusername/CGPA-Calculator.git
   cd CGPA
   ```

2. **Compile the application**
   ```bash
   javac CGPACalculatorApp.java
   ```

3. **Run the application**
   ```bash
   java CGPACalculatorApp
   ```

4. **Default Admin Credentials**
   - Username: `root`
   - Password: `root123`

## 📖 Usage

### For Administrators
1. **Login** with admin credentials
2. **Add Students**: Register new students with SRN, name, password, DOB, and branch
3. **Manage Users**: View all users, reset passwords, delete accounts
4. **View Reports**: Access system-wide statistics and reports

### For Students
1. **Login** with your SRN and password
2. **Add Courses**: Enter course details (code, name, credits, grade, semester)
3. **View CGPA**: Real-time CGPA calculation
4. **Export Transcript**: Download your academic record as CSV

### Grade Point Mapping
| Grade | Points |
|-------|--------|
| O     | 10.0   |
| A+    | 9.0    |
| A     | 8.0    |
| B+    | 7.0    |
| B     | 6.0    |
| C     | 5.0    |
| P     | 4.0    |
| F     | 0.0    |

## 🎯 Project Structure

```
CGPA/
├── CGPACalculatorApp.java   # Main application file
├── data/                    # Data storage directory
│   ├── users.csv           # User authentication data
│   ├── students.csv        # Student information
│   └── courses.csv         # Course and grade data
└── README.md               # Project documentation
```

## 🔒 Security Features

- Password hashing using SHA-256
- Role-based access control
- Input sanitization
- Secure session management
- Data validation at multiple levels

## 🤝 Contributing

We welcome contributions! Please follow these steps:

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/NewFeature`)
3. Commit your changes (`git commit -m 'Add NewFeature'`)
4. Push to the branch (`git push origin feature/NewFeature`)
5. Open a Pull Request

## 📄 License

This project is licensed under the MIT License.

## 👤 Author

Developed with ❤️ by Aakash

## 🐛 Known Issues

- CSV files must not be opened in Excel while the application is running
- Date format must be YYYY-MM-DD

## 🔮 Future Enhancements

- Database integration (MySQL/PostgreSQL)
- PDF report generation
- Email notifications
- Mobile app companion
- REST API for external integration
- Advanced analytics and visualizations
- Multi-language support
