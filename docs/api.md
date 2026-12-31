# The API

The Android app uses these calls. They live under `/api/v1/` and send and receive JSON. Dates look like `2026-12-31` and times like `2026-12-31T10:30:00`, always on the clinic's clock (Cairo).

After signing in, send the token with every call: `Authorization: Bearer <token>`. The token decides who is asking, so there is no user id in any call. A record that belongs to someone else answers "not found".

## Everyone

| Call | Sends | Answers |
|---|---|---|
| `POST login` | `username`, `password` | `token` and `me` |
| `POST signup` | `name`, `username`, `password`, and if you like `phone`, `gender`, `birthDate` | `token` and `me`. A new account is always a patient |
| `GET me` | | `username`, `name`, `role`, `demo` |
| `POST logout` | | The token stops working |

## Patients

| Call | Sends | Answers |
|---|---|---|
| `GET doctors` | | `id`, `name`, `specialization`, `department`, `price`, `days` (1 is Monday, 7 is Sunday) |
| `GET doctors/{id}/slots?date=2027-01-03` | | The free times on that day |
| `GET appointments` | | The patient's own visits |
| `POST appointments` | `doctorId`, `startsAt` | `id` |
| `POST appointments/{id}/cancel` | | |

## Doctors

| Call | Sends | Answers |
|---|---|---|
| `GET schedule?date=2027-01-03` | | The doctor's visits on that day |
| `POST appointments/{id}/result` | `result` (`DONE`, `NO_SHOW` or `BOOKED`), `note` | |
| `GET patients/{id}` | | The file of a patient who has, or had, a visit with this doctor |
| `GET diseases` | | The list to choose from |
| `PUT patients/{id}/diseases/{diseaseId}` | | Adds the disease to the file |
| `DELETE patients/{id}/diseases/{diseaseId}` | | Removes it |

## When a call is refused

The answer has a `code` for the app and a `message` for people: `{"code": "slot_taken", "message": "This time is not free any more. Choose another one"}`.

| Status | Codes |
|---|---|
| 400 | `invalid`, `bad_username`, `bad_password` |
| 401 | `wrong_password`, `signed_out` |
| 403 | `forbidden` |
| 404 | `not_found` |
| 409 | `slot_taken`, `patient_busy`, `too_many`, `too_late`, `too_early`, `not_booked`, `username_used` |
| 429 | `too_many_tries` |
