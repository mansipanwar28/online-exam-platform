# Online Examination System

This is a Java Dynamic Web Project layout for Eclipse + Apache Tomcat 11 that keeps the original UI while moving data storage to MySQL.
The app stores passwords as salted PBKDF2 hashes.

## Project structure

- `WebContent/index.html` : same UI, now calling servlet APIs
- `src/com/exam/servlet` : Jakarta servlets for auth, admin, exams, export, and state
- `src/com/exam/dao/ExamSystemDao.java` : JDBC persistence layer
- `src/com/exam/util/PasswordUtil.java` : password hashing and verification
- `sql/schema.sql` : MySQL schema

## MySQL setup

1. Create the database and tables by running [`sql/schema.sql`](./sql/schema.sql).
2. Make sure MySQL is running.
3. Default JDBC values in [`src/com/exam/util/DBConnection.java`](./src/com/exam/util/DBConnection.java) are:
   - URL: `jdbc:mysql://localhost:3306/examination_system?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kolkata`
   - User: `root`
   - Password: `mansi28`
4. Change those values if your MySQL setup is different, or set environment variables:
   - `OES_DB_URL`
   - `OES_DB_USER`
   - `OES_DB_PASSWORD`

## Eclipse + Tomcat 11

1. Open Eclipse.
2. Create or import this folder as a **Dynamic Web Project**.
3. Set the runtime to **Apache Tomcat 11**.
4. Add the Tomcat runtime to the project build path so `jakarta.servlet` classes resolve.
5. Add the MySQL JDBC driver jar `mysql-connector-j` to:
   - `WebContent/WEB-INF/lib`, or
   - the project build path in Eclipse.
6. Deploy and run on Tomcat 11.

## Password security

New users are stored with salted PBKDF2 password hashes. Existing plain-text passwords can still log in once; after a successful login, the stored password is automatically upgraded to a hash.

## Email OTP verification

Registration requires a 6-digit email OTP. The current local/dev flow generates the OTP on the server and displays it in the UI toast so it can be tested without SMTP credentials. For production email delivery, connect `/api/otp` to an SMTP provider and send the generated code instead of returning `devOtp`.

## Demo data

On first run, the app seeds:

- `admin / admin`
- `examiner / exam`
- `student / student`

with a demo organization and one sample exam.
