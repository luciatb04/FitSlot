# FitSlot

FitSlot is a web-based sports centre management application developed by Lucia Victoria Torres Benitez and David Ayllon for the *Agile Software Development* course.

It centralises member administration, memberships, payments, medical certificates, access control, class scheduling and bookings in a single system. The project is designed for a sports centre with approximately 900 members, a weight room, two exercise studios and a swimming pool.

## Table of contents

- [Project overview](#project-overview)
- [User roles](#user-roles)
- [Product backlog](#product-backlog)
- [Business rules](#business-rules)
- [Technical architecture](#technical-architecture)
- [Getting started and passwords](#getting-started)
- [Running tests](#running-tests)
- [Known limitations](#known-limitations)

## Project overview

FitSlot replaces paper registration forms, physical membership cards, spreadsheets and telephone-based class bookings with a centralised application.

Its objectives are to:

- Give receptionists a single place to manage members, memberships, payments and access to the facilities.
- Allow members to check their membership and medical certificate, book classes and manage their bookings.
- Prevent overbooking and automatically manage waiting lists.
- Help instructors communicate their availability and view their assigned classes.
- Help managers organise classes, assign instructors and make decisions based on attendance, occupancy and revenue.
- Keep members informed about changes affecting their bookings.

The product scope below is based on the FitSlot project specification and its 37-story Product Backlog. It describes the intended functionality, not a guarantee that every story or acceptance criterion has already been implemented.

## User roles

FitSlot distinguishes between the following roles. The Manager in the Product Backlog corresponds to the application's `GYM_OWNER` role.

| Role | Authority | Responsibilities |
| --- | --- | --- |
| Receptionist | `RECEPTIONIST` | Register members, update their details, manage medical certificates, renew memberships, record payments and check-ins, and respond to member inquiries. |
| Member | `MEMBER` | View membership information and history, check medical certificate validity, request a membership freeze, book or cancel classes, join waiting lists, receive notifications and submit inquiries. |
| Instructor | `INSTRUCTOR` | Declare weekly availability, view assigned classes and their attendees, and manage cancellation of their own classes. |
| Manager | `GYM_OWNER` | Manage gym facilities, membership types, classes and instructors, assign replacements, and analyse class occupancy, attendance and revenue. |
| Administrator | `ADMIN` | Manage users and member records through administrative functionality. |

## Product backlog

The Product Backlog is organised into seven functional areas. The identifiers below match the original backlog; they are not sprint numbers or positions in the priority order.

### Member Management

| ID | User story | Story points |
| --- | --- | ---: |
| UE-02 | As a receptionist, I want to register new members in the system, so that they have an active profile to access the facilities. | 5 |
| UE-18 | As a receptionist, I want to enter and update a member's personal and contact details, so that the gym can reach them and send notifications when needed. | 2 |

### Membership Management

| ID | User story | Story points |
| --- | --- | ---: |
| UE-15 | As a manager, I want to define membership types with their duration, services, and prices to offer different subscription options to members. | 8 |
| UE-20 | As a manager, I want to establish the services included in each subscription type to control which facilities members can access. | 5 |
| UE-21 | As a manager, I want to set time slots for each subscription type to control when members can access the gym. | 5 |
| UE-04 | As a receptionist, I want to keep a record of member payments to know who has paid and which facilities they can access. | 3 |
| UE-03 | As a receptionist, I want to renew a member's membership, so that they can continue accessing the sports centre's services. | 3 |
| UE-37 | As a member, I want my membership to be frozen if I have an injury so I don't waste my money. | 8 |
| UE-22 | As a manager, I want to check how many passes are left for a member with a pay-per-visit subscription to know how many visits they can still make. | 5 |
| UE-10 | As a member, I want to monitor my membership status to know how many sessions I have left. | 2 |
| UE-01 | As a member, I want to keep a record of my past memberships to keep track of them. | 5 |

### Access and Certificate Management

| ID | User story | Story points |
| --- | --- | ---: |
| UE-19 | As a receptionist, I want to input the issue and expiration dates of a member's medical certificate, so that the system can verify its validity and block entry if it expires. | 3 |
| UE-28 | As a receptionist, I want to register member check-ins to keep track of accesses. | 8 |
| UE-29 | As a receptionist, I want to verify if a subscription is active to prevent entry for people with expired memberships. | 5 |
| UE-30 | As a receptionist, I want to verify if the medical certificate is in order to prevent entry for people with expired certificates. | 2 |
| UE-31 | As a receptionist, I want to verify if a member is within their correct time slot to enforce restrictions. | 2 |
| UE-23 | As a receptionist, I want to check if a member has access to a specific service to prevent unauthorized entry. | 5 |
| UE-09 | As a member, I want to check the status and expiration date of my medical certificate, so that I know when I need to renew it. | 2 |

### Class Management and Booking

| ID | User story | Story points |
| --- | --- | ---: |
| UE-24 | As a manager, I want to schedule classes indicating the room, day, and time to organize the gym's activity calendar. | 3 |
| UE-25 | As a manager, I want to assign an instructor and set a maximum capacity for each class to ensure proper organization. | 3 |
| UE-14 | As a manager, I want to modify the class schedule to organize the gym. | 3 |
| UE-26 | As a member, I want to view the class schedule and available spots to choose which one to attend. | 2 |
| UE-07 | As a member, I want to book a spot in a class to ensure my participation. | 3 |
| UE-08 | As a member, I want to cancel my spot in a class so another person can attend. | 3 |
| UE-27 | As a member, I want to join a waitlist when a class is full so I can get a spot if one opens up. | 8 |

### Instructor Management

| ID | User story | Story points |
| --- | --- | ---: |
| UE-11 | As an instructor, I want to communicate my availability to organize the class schedule. | 5 |
| UE-32 | As a manager, I want to assign instructors to classes so that every class has an instructor. | 5 |
| UE-33 | As a manager, I want to substitute a class instructor with another to ensure the class takes place. | 8 |
| UE-12 | As an instructor, I want to see a list of the classes I teach for better organization. | 5 |
| UE-13 | As an instructor, I want to see the participants booked for a specific class to know who will attend. | 5 |

### Communication and Notifications

| ID | User story | Story points |
| --- | --- | ---: |
| UE-34 | As a member, I want to be notified when the instructor changes for a class I booked to stay informed of the modifications. | 13 |
| UE-35 | As a member, I want to be notified when a class I booked is canceled so I don't travel to the gym unnecessarily. | 13 |
| UE-05 | As a member, I want the ability to ask questions about the gym to take full advantage of all the services offered. | 2 |
| UE-06 | As a receptionist, I want to answer member inquiries so they don't get lost using the facilities. | 2 |

### Reports and Statistics

| ID | User story | Story points |
| --- | --- | ---: |
| UE-36 | As a manager, I want to know the class occupancy to identify the classes with the highest demand. | 8 |
| UE-16 | As a manager, I want to analyze when the center is most crowded, both daily and by time slots, to identify peak hours. | 13 |
| UE-17 | As a manager, I want to analyze my monthly revenue to see how the business is doing. | 13 |

The full Product Backlog defines the priority order, business value and Given/When/Then acceptance criteria. Story points follow the team's Planning Poker scale (1, 2, 3, 5, 8 and 13).

## Business rules

The numbered rules below retain the BR-01–BR-10 identifiers used in the existing project documentation. They summarise the domain requirements and are supplemented by the documented application behaviour.

### Memberships and facility access

| Rule | Description |
| --- | --- |
| BR-01 | A membership grants access only to its included services (weight room, classes and/or swimming pool) and permitted time bands. |
| BR-02 | Reduced student memberships grant access during the morning only. |
| BR-03 | Entry-based memberships track the remaining visits. Each successful check-in deducts one entry; no access is allowed when the balance reaches zero. |
| BR-04 | Access is blocked if the member does not have a valid medical certificate, even if they have a confirmed class booking. |
| BR-09 | Memberships may be frozen for injury upon presentation of a medical certificate, up to 30 days per year. The membership is suspended during the freeze and its expiry date is extended by the paused days. |

#### Membership lifecycle

- Membership types include monthly, annual, 10-entry and reduced student memberships.
- Each membership type has a unique name, a positive price, at least one included service and a duration or number of entries, but not both.
- A membership must be paid before it grants access.
- Reception can renew a membership using the same or a different membership type. The previous membership becomes part of the member's history according to the backlog.
- Members can consult their membership status, expiry date, remaining entries (where applicable) and previous memberships.
- An injury-related freeze requires supporting documentation. The documented implementation accepts PDF, JPEG and PNG files up to 5 MB and permits only one current or scheduled freeze per membership.

#### Medical certificates and member data

- First name, last name and email address are mandatory; email addresses must be unique.
- Inactive members cannot access the centre.
- Only the most recently issued medical certificate is used to determine current validity.
- A certificate cannot have a future issue date or an expiry date earlier than its issue date. An expired certificate must never be treated as valid for access.

### Payments

The documented payment workflow supports three statuses:

```text
PENDING ──> PAID ──> REFUNDED
```

- A payment is recorded for the full price of the selected membership.
- Pending payments do not activate a membership or grant facility access.
- A paid membership becomes active, subject to its dates and other access conditions.
- Refunding a payment cancels the associated membership.
- Duration-based memberships derive their end date from their duration. For entry-based memberships, reception specifies an end date.
- Revenue reporting is based on recorded membership payments; the intended report includes monthly revenue and trends by membership type.

### Check-in validation

Before recording an entrance, the system must validate all of the following conditions:

| Condition | Required result |
| --- | --- |
| Member status | The member is active. |
| Medical certificate | The latest certificate is valid on the date of entry. |
| Membership status | The membership is active, within its validity period and not frozen. |
| Payment | The associated payment has been paid. |
| Service entitlement | The requested facility is included in the membership. |
| Time restriction | The requested entry is within the permitted time band. |
| Remaining entries | At least one entry remains for entry-based memberships. |

If any condition fails, access must be denied and the receptionist must be informed of the reason. A successful check-in records the entrance for attendance statistics and deducts one entry when applicable.

A confirmed class reservation does not override access restrictions.

### Class scheduling and bookings

| Rule | Description |
| --- | --- |
| BR-05 | Confirmed bookings must never exceed the class's maximum capacity. The capacity cannot be reduced below the number of confirmed bookings. |
| BR-06 | When a class is full, an eligible member requesting a place joins the waiting list in order of arrival. |
| BR-07 | When a place becomes available, it is assigned automatically to the first eligible member on the waiting list, who receives a confirmation notification. |
| BR-08 | Cancelling a confirmed booking less than two hours before the class starts costs one entry for an entry-based membership. Cancelling exactly two hours before or earlier incurs no penalty. Duration-based memberships have no entry balance to deduct from. |

Additional scheduling constraints:

- The documented centre opening hours are 08:00–20:00.
- Classes must be scheduled in the future and within opening hours.
- Classes cannot overlap in the same room at the same gym.
- The timetable must show the activity, date, time, room, instructor, capacity and available places.
- A member cannot hold duplicate bookings for the same class and cannot book or cancel a class that has already started.
- Bookings require an active membership that includes the relevant service and a valid medical certificate.
- A class with existing bookings cannot be deleted.
- A class with three or fewer confirmed bookings is considered low-occupancy and should be highlighted to instructors and managers. Low occupancy does not automatically cancel a class.

### Instructor availability and substitutions

- Instructors communicate their weekly availability to help managers organise the timetable and reduce gaps in their schedules.
- The documented availability constraints require future time slots within opening hours, with no overlapping availability intervals for the same instructor.
- An instructor cannot be assigned to simultaneous classes or to a class outside their availability.
- A replacement instructor must belong to the same gym, be available for the entire class and have no conflicting assignment.
- Replacing an instructor must preserve existing confirmed bookings.
- Instructors can cancel their own classes before they start.

### Notifications and member inquiries

**BR-10:** Members with confirmed bookings must be notified when a class is cancelled or its instructor is replaced. This includes members promoted from the waiting list who have subsequently received a confirmed place.

- When the centre cancels a class, affected members must not lose entries as a cancellation penalty.
- A member promoted from the waiting list receives confirmation of their place.
- Member inquiries are recorded as pending until reception responds.
- After reception submits an answer, the inquiry is marked as resolved and the member can read the response in their profile.

### Reports and statistics

The Product Backlog specifies the following management reports:

| Report | Purpose |
| --- | --- |
| Class occupancy (UE-36) | Identify classes with the highest demand and those with three or fewer confirmed bookings. |
| Attendance analysis (UE-16) | Show recorded entrances by day of the week and time band to identify peak and off-peak periods. |
| Monthly revenue (UE-17) | Show total revenue for the selected period and trends across membership types. |

## Technical architecture

FitSlot uses a client–server architecture with a React frontend, a Spring Boot REST API and a relational database. Authentication is based on JSON Web Tokens (JWT), with role-based access control.

```mermaid
flowchart LR
    Client["React frontend"] -->|"HTTP / JSON · JWT"| API["Spring Boot REST API"]
    API --> DB[("Relational database")]
```

| Layer | Technologies |
| --- | --- |
| Frontend | React 18, Vite 8, React Router 7, Axios, Bootstrap 5, Reactstrap |
| Backend | Java, Spring Boot 3.5.16, Spring Web, Spring Data JPA, Spring Security, Bean Validation, JJWT, Lombok |
| Database | H2 (in-memory, default) or MySQL (optional) |
| API documentation | Springdoc OpenAPI / Swagger UI |
| Backend testing | JUnit, Spring Security Test |
| Frontend testing | Vitest, Testing Library, MSW |
| Build tools | Maven Wrapper, npm |

The backend dependencies are defined in `pom.xml` and the frontend dependencies in `frontend/package.json`. The versions listed above are based on the existing project documentation.

## Getting started

### Prerequisites

| Tool | Version |
| --- | --- |
| Git | Recent version |
| Java JDK | 21 (recommended) or 25 |
| Node.js | 24.x (project version: 24.16.0) |
| npm | 11 or 12 |

Maven does not need to be installed separately because the project includes the Maven Wrapper. By default, the application uses an in-memory H2 database, which is reset whenever the backend restarts. A local MySQL installation is optional.

Verify your development environment:

```bash
java --version
node --version
npm --version
```

### 1. Clone the repository

```bash
git clone <REPOSITORY_URL> fitslot
cd fitslot
```

Replace `<REPOSITORY_URL>` with the actual repository URL.

### 2. Start the backend

Run the following command from the project root:

```bash
./mvnw spring-boot:run
```

On Windows PowerShell:

```powershell
.\mvnw.cmd spring-boot:run
```

### 3. Start the frontend

Open a second terminal from the project root:

```bash
cd frontend
npm ci
npm run dev
```

### 4. Open the application

| Resource | URL |
| --- | --- |
| Web application | <http://localhost:5173> |
| REST API | <http://localhost:8080> |
| Swagger UI | <http://localhost:8080/swagger-ui/index.html> |

### Demo accounts

The test accounts are seeded through `src/main/resources/data.sql`.

| Role | Example username | Passwords |
| --- | --- |---|
| Receptionist | `receptionist1` | Receptionist123! |
| Member | `member1` through `member10` | Member123! |
| Instructor | `instructor1` through `instructor5` | v3t |
| Manager | `gym_owner1` | gym_owner |


Use the corresponding development credentials configured in the project.

## Running tests

From the repository root, run the backend test suite:

```bash
./mvnw test
```

On Windows PowerShell:

```powershell
.\mvnw.cmd test
```

To run the frontend test suite, use:

```bash
cd frontend
npm ci
npm test
```

## Known limitations

The following limitations were recorded in the previous project documentation. They should be checked against the latest implementation and tracked in the Product Backlog where appropriate:

- Memberships may overlap or have a start date in the past.
- Consecutive check-ins may deduct multiple entries.
- Pending payments cannot currently be cancelled.
- Refunding a payment does not automatically cancel existing class bookings.
- Check-in for a class does not verify whether the member has a reservation.
- Members registered at reception do not automatically receive a login account.
- The member's active/inactive status cannot be changed through the application.
- Member inquiries can be submitted, but reception replies were not yet supported in the documented version (UE-06).

## Development team

**Duff Tech** — Agile Software Development academic project.
