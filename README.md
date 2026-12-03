# Donezo

Donezo is a mobile app for people who share a place. Everyone can see who is responsible for each chore, so nobody has to nag or keep the list in their head.

> **Status:** early development. The backend has a Flyway-managed database schema, register and login with self-issued JWTs, and an endpoint to create a place. Joining a place comes next. This README describes what version 1 will do, and it will grow as the project is built.

## How it works

1. Sign up and log in.
2. Create a place. The creator becomes its admin. A user can't create a place with the same name, ignoring case, as a place they already belong to.
3. Other people join a place with an invite code.
4. The admin creates a task and assigns it.
5. A member claims the task and marks it done.

## Roles

| Role | What they do in version 1 |
| --- | --- |
| Admin | Creates the place and its tasks |
| Member | Claims tasks and marks them done |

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

## Roadmap

These features come after version 1, in build order:

1. The admin assigns a task manually.
2. Notifications when tasks change.
3. Automatic assignment by rotation.
4. AI task drafting: a free-text message becomes draft tasks the admin approves.
5. An assistant role the admin can promote members to.
6. Recurring tasks, due dates and email invites.
7. The admin can regenerate a place's invite code, for example after it leaks.
8. Join requests: the admin chooses whether new members join automatically or wait for approval.
