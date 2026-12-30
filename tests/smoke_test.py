"""Uses the running demo like a visitor: signs in, opens every page, adds, edits and deletes records.

Usage: python tests/smoke_test.py [http://localhost:8080]
"""
import http.cookiejar
import sys
import time
import urllib.error
import urllib.parse
import urllib.request

BASE = (sys.argv[1] if len(sys.argv) > 1 else "http://localhost:8080").rstrip("/")
if hasattr(sys.stdout, "reconfigure"):
    sys.stdout.reconfigure(encoding="utf-8")
opener = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))
failures = 0


def open_page(path, **form):
    """Returns (final address, page text). A form is sent as a POST request."""
    data = urllib.parse.urlencode(form, encoding="utf-8").encode() if form else None
    try:
        with opener.open(f"{BASE}/{path}", data, timeout=30) as r:
            return r.geturl(), r.read().decode("utf-8", "replace")
    except urllib.error.HTTPError as e:
        return f"HTTP {e.code}", e.read().decode("utf-8", "replace")


def check(name, ok, detail=""):
    global failures
    failures += not ok
    print(("PASS  " if ok else "FAIL  ") + name + ("" if ok else f"  {detail[:300]}"))


for _ in range(60):
    try:
        if "loginForm" in open_page("login.jsp")[1]:
            break
    except OSError:
        pass
    time.sleep(2)

url, _ = open_page("patients")
check("signed-out visitors are sent to the login page", url.endswith("/login.jsp"), url)
url, _ = open_page("login", username="demo", password="wrong")
check("a wrong password is refused", "error=1" in url, url)
url, _ = open_page("signup", username="visitor", password="Visitor1")
check("sign up", url.endswith("/login.jsp"), url)
url, _ = open_page("login", username="visitor", password="Visitor1")
check("log in with the new account", url.endswith("/dashboard"), url)
open_page("logout")
url, page = open_page("login", username="demo", password="Demo123")
check("log in with the demo account", url.endswith("/dashboard"), url)
check("the dashboard shows real totals", "data: [4, 2, 4, 2]" in page, page[-900:])

for path, text in {
    "appointments": "Dr. Sara Adel", "maintenance": "Calibration", "patients": "أحمد محمود",
    "patientProfile?ssn=300000004": "Hypertension", "blood": "AB+", "staff": "Karim Fathy",
    "doctors": "Pediatrics", "equipment": "Ultrasound", "transfusion": "O-", "reports": "Dr. Omar Nabil",
}.items():
    url, page = open_page(path)
    check(f"page {path}", text in page and "HTTP" not in url, f"{url} {page[:200]}")

name = "سارة إبراهيم"
_, page = open_page("patients", ssn="300000009", blood_id="1", name=name, email="s@example.com", gender="F",
                    status="Single", birth_date="2000-01-01", address="طنطا", phone="01000000009")
check("add a patient with an Arabic name", name in page and "طنطا" in page and "01000000009" in page, page[-600:])
_, page = open_page("updatePatient", ssn="300000009", name="سارة علي", email="s@example.com", gender="F",
                    status="Married", address="طنطا", blood_id="2")
check("edit the patient", "سارة علي" in page and name not in page)
_, page = open_page("patientProfile", action="add", ssn="300000009", diseaseIds="1")
check("add a disease to the patient", "deleteDisease" in page or page.count("Diabetes") > 1, page[-600:])
_, page = open_page("doctors", ssn="100000009", name="Dr. Test", email="t@example.com", gender="M",
                    specialization="Surgery", department="1")
check("add a doctor", "Dr. Test" in page)
_, page = open_page("appointments", id="9", date="2027-01-05T10:30", patient="300000009", doctor="100000009",
                    service="1", method="1")
check("book an appointment", "2027-01-05" in page or "300000009" in page or "سارة علي" in page, page[-600:])
_, page = open_page("deletePatient?id=300000009")
check("delete a patient who has a phone, a disease and an appointment", "300000009" not in page)
_, page = open_page("deleteDoctor?id=100000009")
check("delete the doctor", "Dr. Test" not in page)
_, page = open_page("staff", ssn="200000009", name="Test Person", email="p@example.com", gender="F", salary="8000",
                    start_date="2026-01-01", department="1")
check("add a staff member", "Test Person" in page)
_, page = open_page("deleteStaff?id=200000009")
check("delete the staff member", "Test Person" not in page)
_, page = open_page("equipment", id="9", name="Test Device", model="T-1", price="100", interval="6 months")
check("add equipment", "Test Device" in page)
_, page = open_page("maintenance", id="9", date="2027-02-01", equipment_id="9", company_id="1", type="Check",
                    cost="50", status="Pending")
check("add a maintenance record", "2027-02-01" in page, page[-600:])
_, page = open_page("deleteEquipment?id=9")
check("delete equipment that has a maintenance record", "Test Device" not in page)
open_page("logout")
url, _ = open_page("dashboard")
check("logging out ends the session", url.endswith("/login.jsp"), url)

print(f"\n{failures} failed" if failures else "\nAll checks passed")
sys.exit(1 if failures else 0)
