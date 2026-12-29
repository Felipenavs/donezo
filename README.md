# Donezo

Donezo is a mobile app for people who share a place. Everyone can see who is responsible for each chore, so nobody has to nag or keep the list in their head.

> **Status:** early development. The backend has a Flyway-managed database schema, register and login with self-issued JWTs, endpoints to create a place and to join one with its invite code, endpoints for an admin to create, reassign and unassign tasks, and an endpoint to mark a task done or reopen it. Next comes listing the places a user belongs to and the tasks of a place. This README describes what version 1 will do, and it will grow as the project is built.

## How it works

1. Sign up and log in.
2. Create a place. The creator becomes its admin. A user can't create a place with the same name, ignoring case, as a place they already belong to.
3. Other people join a place with an invite code.
4. The admin creates a task and assigns it to a member. The admin can reassign or unassign it until it is done.
5. The assigned member or the admin marks the task done. Either of them can reopen it if it was marked done by mistake.

## Roles

| Role | What they do in version 1 |
| --- | --- |
| Admin | Creates the place, creates tasks and assigns them, and can mark any task done or reopen it |
| Member | Marks their assigned tasks done or reopens them |

A role belongs to a membership, not to a user. The same person can be the admin of one place and a regular member of another.

## Tech stack

| Layer | Choice |
| --- | --- |
| Backend | Spring Boot |
| Mobile app | React Native |
| Database | PostgreSQL |
| Build tool | Maven |
| Schema migrations | Flyway |
| Auth | Self-issued JWTs; the backend stores only password hashes |

Still to decide: repo layout and deployment.

## Running the backend locally

Requires Java 25. Maven comes with the project (`mvnw`).

**First time:** create the database (this example uses Docker) and set two environment variables. Add the `export` lines to your shell profile to keep them across terminals. Without Docker, create a `donezo_db` database on port 5432 for the `postgres` user.

```bash
docker run --name donezo-postgres -e POSTGRES_PASSWORD='your-password' -e POSTGRES_DB=donezo_db -p 5432:5432 -d postgres:17
export DEV_DB_PASSWORD='your-password'
openssl rand -base64 32          # run once, copy the output
export JWT_SECRET='paste-it-here'
```

**Commands**, run from `backend/donezo`:

| What | Command |
| --- | --- |
| Start the database (Docker) | `docker start donezo-postgres` |
| Run the app | `./mvnw spring-boot:run` |
| Run the tests | `./mvnw test` (needs the database and both variables) |
| API docs (Swagger UI) | Open `http://localhost:8080/swagger-ui.html` while the app runs |

## Roadmap

These features come after version 1, in build order:

1. Notifications when tasks change.
2. Members can claim an unassigned task that is open to claim.
3. Automatic assignment by rotation.
4. AI task drafting: a free-text message becomes draft tasks the admin approves.
5. An assistant role the admin can promote members to.
6. Recurring tasks, due dates and email invites.
7. The admin can regenerate a place's invite code, for example after it leaks.
8. Join requests: the admin chooses whether new members join automatically or wait for approval.
