# Campus Lost & Found Portal

A beginner-friendly full-stack Java project built using Spring Boot, Thymeleaf, HTML, CSS and MySQL.

## Requirements

- Java 17 or later
- MySQL Server (running locally)
- Maven
- VS Code or IntelliJ IDEA

## 1. Create the database

Open MySQL Workbench and run:

```sql
CREATE DATABASE campus_lost_found;
```

The application can also create the database automatically if your MySQL user has permission.

## 2. Set your MySQL password

Open:

`src/main/resources/application.properties`

Replace:

```properties
spring.datasource.password=YOUR_MYSQL_PASSWORD
```

with your actual MySQL root password. If your MySQL root account has no password, leave the value empty:

```properties
spring.datasource.password=
```

Keep the username as `root` if that is the account you use. If you use another MySQL username, update that too.

## 3. Run the project

Open the `CampusLostFound` folder in VS Code.

Open Terminal → New Terminal, make sure the terminal is inside the folder containing `pom.xml`, then run:

```bash
mvn spring-boot:run
```

Wait until the terminal displays that Spring Boot has started.

## 4. Open the website

Visit:

http://localhost:8080/login

Create a student account first using the **Create an account** link. After registration, sign in to access the Lost & Found dashboard.

## Features

- Dashboard with total, lost, found and open report counts
- Create lost/found item reports
- Search by item name, category or location
- Optional JPG/JPEG/PNG photo uploads saved locally in `uploads/`
- Photos shown on report cards and item detail pages
- View full item details
- Update report status: Open, Claimed or Returned
- Delete reports
- Student registration and sign-in with BCrypt password hashing
- Dark-themed responsive sign-in, registration and dashboard screens
- Sign out with session logout
- Store data in MySQL
- Upload optional item photos (JPG/JPEG/PNG) to local `uploads/` folder
- Save photo paths in MySQL and show photos on item cards and detail pages

> Scope note: This project now includes student account registration and sign-in. The original ZIP did not include equipment booking, claim submission/approval, or notification modules, so those larger modules are still not implemented. The administrator sign-in screen is a separate entry page; an administrator account must be created securely by the project owner with the ADMIN role before admin-only routes can be used.

## Troubleshooting

### `Access denied for user 'root'@'localhost'`
Your MySQL password in `application.properties` does not match your MySQL account. Correct it and restart the app.

### `Communications link failure`
Make sure the MySQL server is running and that the connection URL uses the correct port (default: 3306).

### `mvn is not recognized`
Maven is not available in your terminal. Install/configure Maven or use the Maven setup already present on your computer.

### Port 8080 is already in use
Stop the other application using port 8080, or change `server.port=8080` to `server.port=8081` in `application.properties`. Then open `http://localhost:8081`.

## Project structure

```text
CampusLostFound/
├── pom.xml
├── README.md
└── src/
    └── main/
        ├── java/com/campus/lostfound/
        │   ├── CampusLostFoundApplication.java
        │   ├── controller/ItemController.java
        │   ├── model/FoundItem.java
        │   ├── model/ItemType.java
        │   ├── model/ItemStatus.java
        │   ├── repository/FoundItemRepository.java
        │   └── service/FoundItemService.java
        └── resources/
            ├── application.properties
            ├── static/css/style.css
            └── templates/
                ├── index.html
                └── item-form.html
```


## Student authentication and dark theme
- Student registration and sign-in are available at `/register` and `/login`.
- Passwords are hashed with BCrypt.
- The dashboard and item management require a signed-in account.
- Administrator sign-in page: `/admin-login`. An ADMIN account must be provisioned by the system owner; public registration only creates STUDENT accounts.
- No chat or messaging feature is included.

After updating the project, run `mvn clean install` and then `mvn spring-boot:run`.
