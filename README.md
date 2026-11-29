# College Lost & Found Detection System

This updated project is based on the uploaded `College_Lost_and_Found_Java_Project(1).zip`. Existing pages, Java Servlet/JDBC structure, password hashing, and project styling have been retained and extended.

## Technology
- HTML, CSS, Bootstrap 5, JavaScript
- Java 17, Jakarta Servlets 6, JDBC
- MySQL 8+
- Apache Tomcat 10.1
- Maven

## Main workflow
1. A student registers and logs in.
2. A student reports a LOST item. The date cannot be in the future. The report is saved and automatic matching runs immediately.
3. A student reports a FOUND item. The date cannot be in the future. The report is saved as PENDING and appears in the Admin dashboard.
4. Admin approves or rejects each found-item report.
5. After approval, automatic matching runs against eligible LOST reports. Same-day and later found dates are accepted; a found date earlier than the lost date is not matched.
6. The owner of the LOST report submits a claim with a private identifying detail.
7. Admin reviews and approves/rejects the claim.
8. After approval, the claimant and finder can see each other's registered contact details in their dashboard. Admin can coordinate handover.
9. Admin marks the item as RETURNED after handover.

## Project structure
```
CollegeLostFound/
├── database/
│   ├── schema.sql
│   └── upgrade_existing_database.sql
├── src/main/java/com/college/lostfound/
│   ├── config/DB.java
│   ├── service/MatchingService.java
│   ├── servlet/
│   │   ├── RegisterServlet.java
│   │   ├── LoginServlet.java
│   │   ├── LogoutServlet.java
│   │   ├── MeServlet.java
│   │   ├── ItemServlet.java
│   │   ├── MatchServlet.java
│   │   ├── ClaimServlet.java
│   │   └── AdminServlet.java
│   └── util/Json.java, Passwords.java
├── src/main/resources/db.properties
├── src/main/webapp/
│   ├── index.html, login.html, register.html, dashboard.html
│   ├── css/style.css
│   └── js/app.js
├── pom.xml
└── README.md
```

## Setup for a NEW database
1. Install JDK 17, Maven, MySQL 8 and Tomcat 10.1.
2. In MySQL Workbench, run `database/schema.sql`.
3. Edit `src/main/resources/db.properties` and enter your MySQL username/password.
4. Open the project folder as a Maven project in Eclipse or IntelliJ.
5. Build with `mvn clean package`.
6. Copy `target/CollegeLostFound.war` into Tomcat's `webapps` folder.
7. Start Tomcat and open `http://localhost:8080/CollegeLostFound/`.

## If you already have the earlier database
Do NOT drop your database if it contains your existing data. Back it up first, then run `database/upgrade_existing_database.sql` once. This adds the new phone/contact and admin-review columns while keeping existing records. Do not run `schema.sql` over an existing database as a replacement.

## Create an Admin account
1. Register your account through the website.
2. In MySQL Workbench run (replace the email):
   `UPDATE users SET role='ADMIN' WHERE email='your-email@example.com';`
3. Log out and log in again. The dashboard will now show Admin tools.

Public registration always creates STUDENT accounts. Never expose an admin registration option publicly.

## Important API routes
- `POST /api/items` — submit lost/found report; matching runs automatically for LOST reports.
- `GET /api/items` — browse approved reports.
- `GET /api/matches` — current user's possible matches.
- `POST /api/claims` — owner submits a claim.
- `GET /api/claims` — approved claim contact details for claimant/finder only.
- `GET/POST /api/admin/found-reports` — admin reviews found reports.
- `GET/POST /api/admin/claims` — admin reviews claims and marks items returned.
- `GET /api/me` — current login and role.

## Matching and validation details
The matching service is rule-based, not AI image recognition. It scores category, item name, location, description similarity, and date proximity. A score is only a possible match, never proof of ownership. Found reports must be approved by Admin before they can match. The server rejects future lost/found dates. Matching also enforces found date >= lost date.

## Notes
- Contact details are shared only after an Admin approves a claim. Phone is optional; email is collected during registration.
- The uploaded starter's image field remains an optional image URL; secure image upload is not included.
- This is an educational MVP. Before real campus deployment, add CSRF protection, rate limiting, audit logging, email/college-domain verification, robust image upload validation, and operational backups.
