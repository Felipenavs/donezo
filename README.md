# Donezo

Donezo is a mobile app for people who share a place. Everyone can see who is responsible for each chore, so nobody has to nag or keep the list in their head.

> **Status:** planning. There is no code yet. This README describes what version 1 will do, and it will grow as the project is built.

## How it works

1. Sign up and log in.
2. Create a place. The creator becomes its manager.
3. Other people join a place with an invite code.
4. The manager creates a task and assigns it.
5. A member claims the task and marks it done.

## Roles

| Role | What they do in version 1 |
| --- | --- |
| Manager | Creates the place and its tasks |
| Member | Claims tasks and marks them done |

A role belongs to a membership, not to a user. The same person can manage one place and be a regular member of another.

## Tech stack

| Layer | Choice |
| --- | --- |
| Backend | Spring Boot |
| Mobile app | React Native |
| Database | PostgreSQL |

Still to decide: auth approach, repo layout and deployment.

## Roadmap

These features come after version 1, in build order:

1. The manager assigns a task manually.
2. Notifications when tasks change.
3. Automatic assignment by rotation.
4. AI task drafting: a free-text message becomes draft tasks the manager approves.
5. An assistant role the manager can promote members to.
6. Recurring tasks, due dates and email invites.
