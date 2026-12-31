"""Uses a running site like its visitors do: every role on the website, and the calls that the Android app sends.

Usage: python tests/smoke_test.py [http://localhost:8080] [--look]
--look only signs in and reads, so it can run against the public site.
"""
import datetime
import http.cookiejar
import json
import secrets
import sys
import time
import urllib.error
import urllib.parse
import urllib.request

LOOK = "--look" in sys.argv
BASE = next((a for a in sys.argv[1:] if a.startswith("http")), "http://localhost:8080").rstrip("/")
if hasattr(sys.stdout, "reconfigure"):
    sys.stdout.reconfigure(encoding="utf-8")
failures = 0


def check(name, ok, detail=""):
    global failures
    failures += not ok
    print(("PASS  " if ok else "FAIL  ") + name + ("" if ok else f"  {str(detail)[:400]}"), flush=True)


class Visitor:
    """A browser: it keeps cookies and says which site a form was sent from."""

    def __init__(self):
        self.opener = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))

    def open(self, path, _from=BASE, **form):
        data = urllib.parse.urlencode(form).encode() if form else None
        request = urllib.request.Request(f"{BASE}/{path}", data, {"Origin": _from} if form else {})
        try:
            with self.opener.open(request, timeout=120) as r:
                return r.status, r.geturl().removeprefix(BASE + "/"), r.read().decode()
        except urllib.error.HTTPError as e:
            return e.code, path, e.read().decode("utf-8", "replace")

    def sign_in(self, role):
        self.open("login", username=f"demo-{role}", password="Demo123")
        return self


def api(method, path, token=None, body=None):
    request = urllib.request.Request(f"{BASE}/api/v1/{path}", json.dumps(body or {}).encode() if method != "GET" else None,
                                     {"Authorization": f"Bearer {token}"} if token else {}, method=method)
    try:
        with urllib.request.urlopen(request, timeout=120) as r:
            return r.status, json.load(r)
    except urllib.error.HTTPError as e:
        return e.code, json.loads(e.read() or b"{}")


started = time.time()
while time.time() - started < 300:
    try:
        if Visitor().open("health")[2] == "ok":
            break
    except OSError:
        pass
    time.sleep(1)
print(f"The site answered after {time.time() - started:.0f} seconds")

nobody = Visitor()
check("signed-out visitors go to the sign-in page", nobody.open("patients")[1].startswith("login"), nobody.open("patients")[1])
check("a wrong password is refused", nobody.open("login", username="demo-patient", password="wrong")[0] == 401)

PAGES = {
    "patient": {"my": "Book a visit", "bills": "EGP"},
    "doctor": {"schedule": "My schedule", "operations": "My operations", "blood": "AB+"},
    "reception": {"dashboard": "visits today", "appointments": "Appointments", "patients": "أحمد محمود", "patient?id=4": "Laila Mostafa", "doctors": "Pediatrics", "blood": "AB+", "operations": "Room 2", "bills": "EGP"},
    "admin": {"dashboard": "visits today", "patient?id=4": "Hypertension", "staff": "Karim Fathy", "equipment": "Ultrasound", "maintenance": "Calibration", "reports": "Dr. Omar Nabil"},
}
CLOSED = {"patient": ["patients", "schedule", "reports", "operations"], "doctor": ["patients", "staff", "my", "bills"], "reception": ["staff", "reports", "accounts"], "admin": ["accounts"]}
visitors = {}
for role, pages in PAGES.items():
    visitors[role] = Visitor().sign_in(role)
    for path, text in pages.items():
        status, _, page = visitors[role].open(path)
        check(f"{role} opens {path}", status == 200 and text in page, f"{status} {page[:200]}")
    for path in CLOSED[role]:
        check(f"{role} cannot open {path}", visitors[role].open(path)[0] == 403)

arabic = Visitor()
arabic.open("language", to="ar", back="login")
arabic.sign_in("reception")
check("the site also speaks Arabic", 'dir="rtl"' in arabic.open("operations")[2] and "العمليات" in arabic.open("operations")[2])
check("reception does not see what the patient suffers from", "Hypertension" not in visitors["reception"].open("patient?id=4")[2])

status, answer = api("POST", "login", body={"username": "demo-doctor", "password": "Demo123"})
doctor = answer.get("token")
check("the app signs in as a doctor", status == 200 and answer["me"]["role"] == "DOCTOR", answer)
check("the app reads the doctor's day", api("GET", "schedule", doctor)[0] == 200)
check("the app reads the doctor's operations", len(api("GET", "operations", doctor)[1]) > 0)
check("the API is closed without a sign-in", api("GET", "schedule")[0] == 401)

if not LOOK:
    name = "سارة إبراهيم " + secrets.token_hex(3)
    ssn = "299" + str(secrets.randbelow(10**8)).zfill(8)
    status, where, page = visitors["reception"].open("patients", action="save", name=name, ssn=ssn, phone="01900000099", bloodTypeId="1")
    check("reception adds a patient with an Arabic name", status == 200 and name in page, page[-400:])
    check("reception cannot use the same SSN again", visitors["reception"].open("patients", action="save", name="Other", ssn=ssn)[0] in (400, 409))
    check("a demo account cannot delete", visitors["reception"].open("patients", action="delete", id="1")[0] == 403)
    check("the demo admin cannot change anything", visitors["admin"].open("staff", action="save", name="X", departmentId="1")[0] == 403)
    check("a form on another site is refused", visitors["reception"].open("patients", _from="https://evil.example", action="save", name="X")[0] == 403)

    username = "visitor-" + secrets.token_hex(4)
    status, answer = api("POST", "signup", body={"name": "Visitor", "username": username, "password": secrets.token_urlsafe(12)})
    patient = answer.get("token")
    check("a new patient signs up from the app", status == 200 and answer["me"]["role"] == "PATIENT", answer)
    card = next(d for d in api("GET", "doctors", patient)[1] if d["name"] == "Dr. Sara Adel")
    day = datetime.date.today() + datetime.timedelta(days=9)
    while day.isoweekday() not in card["days"]:
        day += datetime.timedelta(days=1)
    slots = api("GET", f"doctors/{card['id']}/slots?date={day}", patient)[1]
    status, booked = api("POST", "appointments", patient, {"doctorId": card["id"], "startsAt": slots[0]})
    check("the patient books from the app", status == 200, booked)
    check("nobody can take the same time", api("POST", "appointments", patient, {"doctorId": card["id"], "startsAt": slots[0]})[0] == 409)
    check("reception sees the booking on the website", "Visitor" in visitors["reception"].open(f"appointments?day={day}")[2])
    check("the doctor sees it in the app", "Visitor" in [v["patient"] for v in api("GET", f"schedule?date={day}", doctor)[1]])
    check("a patient cannot call the doctor's side", api("GET", "schedule", patient)[0] == 403)
    patient_id = next(v["patientId"] for v in api("GET", f"schedule?date={day}", doctor)[1] if v["patient"] == "Visitor")
    status, asked = api("POST", "operations", doctor, {"patientId": patient_id, "name": "Made-up operation", "minutes": 60})
    check("the doctor asks for an operation in the app", status == 200, asked)
    at = day + datetime.timedelta(days=100)
    where = visitors["reception"].open("operations", action="plan", plan=asked["id"], day=at, at="06:00", roomId="1", minutes="60", price="700", instructions="Come early")
    check("reception plans it on the website", where[0] == 200, where[2][-400:])
    mine = [o for o in api("GET", "operations", patient)[1] if o["id"] == asked["id"]][0]
    check("the patient sees its time in the app", mine["startsAt"] == f"{at}T06:00:00" and mine["instructions"] == "Come early", mine)
    check("the patient gets the bill", [b["left"] for b in api("GET", "bills", patient)[1]] == [700])
    check("the doctor cannot cancel what reception planned", api("POST", f"operations/{asked['id']}/cancel", doctor)[0] == 409)
    check("reception cancels it", visitors["reception"].open("operations", action="cancel", id=asked["id"])[0] == 200 and api("GET", "bills", patient)[1] == [])
    check("the patient cancels", api("POST", f"appointments/{booked.get('id')}/cancel", patient)[0] == 200)
    check("the time is free again", slots[0] in api("GET", f"doctors/{card['id']}/slots?date={day}", patient)[1])
    api("POST", "logout", patient)
    check("signing out ends the sign-in", api("GET", "me", patient)[0] == 401)

print(f"\n{failures} failed" if failures else "\nAll checks passed")
sys.exit(1 if failures else 0)
