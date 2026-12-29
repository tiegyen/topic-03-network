# Online Course Registration System
## Setup and Execution Guide

### 1. Project Information

- **Project Name:** Online Course Registration System
- **Java Version:** JDK 26
- **Build Tool:** Apache Maven
- **Database:** MySQL
- **GUI Framework:** JavaFX 26.0.1
- **Network Communication:** TCP and UDP Socket Programming

### 2. Import the Project into Eclipse

1. Open Eclipse IDE.
2. Select **File → Import**.
3. Choose **Maven → Existing Maven Projects**.
4. Click **Browse** and select the project root directory containing `pom.xml`.
5. Select the project and click **Finish**.
6. Wait for Maven to resolve dependencies and build the project.

Make sure JDK 26 is configured in Eclipse:

- Go to **Window → Preferences → Java → Installed JREs**.
- Select or add JDK 26.
- Ensure the project uses JavaSE-26.

### 3. Database Setup

#### Step 1: Start MySQL

Start the MySQL Server and open MySQL Workbench.

#### Step 2: Create Database and Tables

1. Open `SQL_Project.sql`.
2. Execute the SQL script.
3. The script creates the `topic03` database and the following tables:
   - `users`
   - `students`
   - `management`
   - `courses`
   - `course_sections`
   - `registrations`
   - `prerequisites`

#### Step 3: Insert Sample Data

Execute the sample data insertion statements in `SQL_Project.sql`.

The script provides sample management and student accounts, courses, sections, prerequisite relationships, and registrations.

#### Step 4: Configure Database Connection

Check the database connection configuration in the Java project.

Default database settings:

| Setting | Value |
|---|---|
| Database | `topic03` |
| Host | `localhost` |
| Port | `3306` |
| Username | Your MySQL username |
| Password | Your MySQL password |

### 4. Maven Dependencies

The project uses Maven to manage its dependencies.

The required libraries are declared in `pom.xml`:

- MySQL Connector/J 9.7.0
- Gson 2.13.2
- JavaFX Controls 26.0.1
- JavaFX Maven Plugin 0.0.8

No separate JavaFX SDK installation is required.

To download and resolve dependencies:

```bash
mvn clean install
```

In Eclipse, you can also right-click the project and select:

**Maven → Update Project**

### 5. Run the Application

Start the components in the following order.

#### Step 1: Start the Server

Main class:

`com.course.registration.server.tcp.TcpServer`

In Eclipse:

1. Open `TcpServer.java`.
2. Right-click the file.
3. Select **Run As → Java Application**.

The server starts listening for TCP client connections and initializes the UDP notification server.

Alternatively, from the project root directory:

```bash
mvn exec:java -Dexec.mainClass="com.course.registration.server.tcp.TcpServer"
```

#### Step 2: Start the Management Client

Main class:

`com.course.registration.client.management.ManagementApp`

Run using Maven:

```bash
mvn javafx:run -Djavafx.mainClass="com.course.registration.client.management.ManagementApp"
```

#### Step 3: Start the Student Client

Main class:

`com.course.registration.client.student.StudentApp`

Run using Maven:

```bash
mvn javafx:run -Djavafx.mainClass="com.course.registration.client.student.StudentApp"
```

Each client can also be launched directly from Eclipse:

1. Open the corresponding main class.
2. Right-click the file.
3. Select **Run As → Java Application**.

### 6. Execution Order

| Order | Component | Main Class |
|---|---|---|
| 1 | MySQL Database | MySQL Server |
| 2 | TCP/UDP Server | `TcpServer` |
| 3 | Management Client | `ManagementApp` |
| 4 | Student Client | `StudentApp` |

Keep the server running while using the clients.

### 7. Network Configuration

| Component | Protocol | Port |
|---|---|---|
| Application Server | TCP | 5002 |
| Notification Server | UDP | Check server configuration |
| MySQL Database | TCP | 3306 |

**Important Notes:**

- MySQL must be running before starting the application server.
- The server must be running before launching either client.
- Ensure that the configured database credentials and network ports are correct.
- Use the sample account credentials configured by the project's authentication implementation.