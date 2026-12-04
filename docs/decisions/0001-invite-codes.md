# 0001. One reusable invite code per place

- **Status:** Accepted
- **Date:** 2026-11-20
- **Revised:** 2026-12-02. Kept `L` in the alphabet, set the retry limit to 5, and made the server strict about separators.
- **Revised:** 2026-12-03. Chose `POST /memberships` for joining, moved code validation into the request DTO, and decided not to limit join attempts.

## Context

In version 1, people join a place with an invite code. The admin shares the code outside the app, because version 1 does not send email or notifications. We needed to decide:

- how many codes a place has
- what a code contains
- what a code looks like to the person typing it

A shared code is a temporary way to join while the rest of version 1 is built. Per-user invites will replace it once email and notifications exist.

## Decision

Each place has **one reusable invite code**, stored in a column on the `place` table.

- **Format:** 8 characters, uppercase letters and digits only. The alphabet has 32 characters: it leaves out `0`/`O` and `1`/`I`, which people confuse.
- **Contents:** The code is random and carries no data. The server finds the place by looking the code up in the database.
- **Generation:** The server generates the code with `SecureRandom` when the place is created. The client never supplies one.
- **Uniqueness:** A `UNIQUE` constraint on the column guarantees no two places share a code. If a new code collides with an existing one, the server generates another, up to 5 tries in total. If every try collides, the server returns a server error.
- **Input handling:** The app may show the code in groups, such as `K7QM-4XPD`. The request DTO trims and uppercases the code, then checks that it is exactly 8 characters from the alphabet, with no separators. The check is built from the generator's alphabet, so the two can't disagree. Grouping with dashes is a display choice for the client, and the client removes the dash before sending.
- **Joining:** A user joins with `POST /memberships` and the code in the request body. Joining creates a membership, not a place, so the endpoint is named after the membership. The client doesn't know the place's id before joining, so the code is how the server finds the place.
- **Result:** Anyone who enters a valid code becomes a `MEMBER` of the place immediately. The server returns `201` with the place's id and name; the app needs the id to open the place right after joining. A user who is already a member is rejected.
- **Invalid codes:** A code with the wrong format fails validation. A well-formed code that matches no place returns a generic error, so the response does not reveal which codes exist. The two responses can differ because the format is public and says nothing about which codes exist.

## Alternatives considered

- **A separate code for each invited user.** This is stricter, because each code can be used once and tied to one person. It needs an invites table, a lifecycle (used, expired, revoked) and more endpoints. Version 1 has no way to deliver per-user invites, so the extra work buys little. Rejected for version 1.
- **A code with the place ID encoded inside it.** Anyone could edit a plain encoding to point at another place. Signing the code would prevent that, but a signed code is too long to type and cannot be revoked. A database lookup gives the same result more simply. Rejected.
- **Sequential or digits-only codes.** Sequential codes are easy to guess. Eight digits allows only 10⁸ codes, while eight characters from 32 symbols allows about 1.1 × 10¹². Rejected.
- **UUIDs.** Unique without extra work, but too long to type on a phone. Rejected.

## Consequences

**Benefits**

- It is simple: one column, one generator and one join endpoint.
- It matches the scope of version 1 and needs no new table.

**Costs and risks**

- Anyone who has the code can join until it changes. A leaked code lets strangers in. For now, the admin's fix is to remove unwanted members.
- Codes can be guessed by brute force. Version 1 does not limit join attempts, and no limit is planned, because shared codes are temporary and per-user invites will replace them. With about 1.1 × 10¹² possible codes and 1,000 places, an attacker needs about a billion guesses on average to find any place. At 100 requests per second, that takes around four months, which is acceptable for this project.
- The server checks that a new code is free and then inserts it, so two requests could pick the same code between the check and the insert. The `UNIQUE` constraint rejects the second insert, and that request gets a server error. Nothing is corrupted. With about 1.1 × 10¹² possible codes, this is unlikely enough to accept for version 1.
- The rule that a user can't create two places with the same name has a similar gap. The server checks it before inserting, and no database constraint backs it up, because the name is on `place` and the user is on `membership`. Two requests from the same user at the same moment could both create a place with the same name. Only that user is affected, so this is accepted for version 1.

**To revisit later (on the roadmap)**

- Let the admin regenerate the code.
- Let the admin choose between automatic joining and approving each join request.
- Per-user invites, once email invites exist. Invites sent as links don't need to be typed, so they can use long random tokens. At that length a collision is so unlikely that the server can skip the check and rely on the `UNIQUE` constraint alone, which removes the race described above.