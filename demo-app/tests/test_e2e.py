"""End-to-end smoke test with an isolated Tomcat and temporary H2 database.

Run after building the WAR: python demo-app/tests/test_e2e.py
"""
import http.cookiejar
import html as html_entities
import os
import pathlib
import re
import shutil
import socket
import subprocess
import tempfile
import time
import urllib.error
import urllib.parse
import urllib.request


ROOT = pathlib.Path(__file__).resolve().parents[2]
WAR = ROOT / "demo-app" / "target" / "eddy-demo.war"
TOMCAT = pathlib.Path(os.environ.get("EDDY_TOMCAT_HOME", r"C:\Dev\apache-tomcat-9.0.122"))
JAVA = pathlib.Path(os.environ.get("EDDY_JAVA_EXE", r"C:\Dev\jdk8u504-b01\bin\java.exe"))


def check(condition, message):
    if not condition:
        raise AssertionError(message)
    print("OK", message)


def main():
    check(WAR.is_file(), "WAR exists")
    with socket.socket() as sock:
        sock.bind(("127.0.0.1", 0))
        port = sock.getsockname()[1]
    base = pathlib.Path(tempfile.mkdtemp(prefix="eddy-e2e-"))
    shutil.copytree(TOMCAT / "conf", base / "conf")
    for directory in ("webapps", "logs", "temp", "work"):
        (base / directory).mkdir()
    server = base / "conf" / "server.xml"
    server.write_text(server.read_text().replace('port="8005"', 'port="-1"')
                      .replace('port="8080"', 'port="%d"' % port), encoding="utf-8")
    shutil.copy2(WAR, base / "webapps" / "eddy-demo.war")
    environment = os.environ.copy()
    environment["EDDY_DB_URL"] = "jdbc:h2:mem:eddy_e2e;DB_CLOSE_DELAY=-1"
    environment.update({"EDDY_ADMIN_EMAIL": "doctor@example.test", "EDDY_ADMIN_PASSWORD": "1",
                        "EDDY_ADMIN_NAME": "Dr Test", "EDDY_ADMIN_SPECIALTY": "Generaliste"})
    classpath = str(TOMCAT / "bin" / "bootstrap.jar") + os.pathsep + str(TOMCAT / "bin" / "tomcat-juli.jar")
    output = (base / "tomcat.log").open("wb")
    process = subprocess.Popen([str(JAVA), "-Dcatalina.base=" + str(base),
                                "-Dcatalina.home=" + str(TOMCAT), "-cp", classpath,
                                "org.apache.catalina.startup.Bootstrap", "start"],
                               env=environment, stdout=output, stderr=subprocess.STDOUT,
                               creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0))
    opener = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))
    url = "http://127.0.0.1:%d/eddy-demo" % port

    def request(path, data=None):
        payload = urllib.parse.urlencode(data, doseq=True).encode() if data is not None else None
        try:
            response = opener.open(urllib.request.Request(url + path, data=payload), timeout=4)
        except urllib.error.HTTPError as error:
            response = error
        return response.status, response.geturl(), response.read().decode("utf-8", "replace")

    try:
        for _ in range(30):
            try:
                status, final, html = request("/")
                if status == 200:
                    break
            except (urllib.error.URLError, TimeoutError):
                pass
            time.sleep(1)
        else:
            raise AssertionError("Tomcat did not start; see " + str(base / "tomcat.log"))
        check(final.endswith("/login"), "first launch opens login")
        check("Eddy Santé" in html and "SantÃ" not in html, "French characters render correctly")
        check("demo.medecin@eddy.test" in html and "medecin123" in html and "demo.patient@eddy.test" in html and "patient123" in html,
              "login page shows working demo credentials")
        status, final, _ = request("/setup")
        check(final.endswith("/login"), "setup stays closed when accounts exist")
        status, final, demo_doctor = request("/login", {"email": "demo.medecin@eddy.test", "password": "medecin123"})
        check(status == 200 and "Dr Démo" in demo_doctor, "demo doctor can log in")
        request("/logout", {})
        status, final, demo_patient = request("/login", {"email": "demo.patient@eddy.test", "password": "patient123"})
        check(status == 200 and "Patient Démo" in demo_patient, "demo patient can log in")
        request("/logout", {})
        status, _, html = request("/login", {"email": "doctor@example.test", "password": "wrong"})
        check("Identifiants incorrects" in html, "wrong password is rejected")
        status, final, html = request("/login", {"email": "doctor@example.test", "password": "1"})
        check(status == 200 and final.endswith("/eddy-demo/") and "Dr Test" in html, "doctor login and dashboard")
        rendered = html_entities.unescape(html)
        check("Santé</em>" in rendered and "Médicaments" in rendered and "Sortir ↗" in rendered and "SantÃ" not in rendered, "navigation characters render correctly")
        status, _, stylesheet = request("/assets/style.css?v=3")
        check(status == 200 and re.search(r'content:\s*"\\2733"', stylesheet), "decorative symbol uses a CSS Unicode escape")
        status, _, html = request("/profil")
        check("Generaliste" in html, "doctor profile")
        status, _, html = request("/patients")
        check("Aucun patient" in html, "empty doctor patient list")
        status, _, html = request("/patients/new")
        check("minlength=" not in html, "patient form has no password length restriction")
        status, final, html = request("/patients/new", {"name": "Alice Test", "birthDate": "2000-01-01", "phone": "123", "email": "alice@example.test", "password": "2"})
        check(status == 200 and "Alice Test" in html and "Identifiant unique" in html, "patient created with one-character password")
        patient_id = re.search(r"/patients/view\?id=([0-9a-f-]{36})", final).group(1)
        check("QR code patient" in html and "/dossier/qr?id=" + patient_id in html, "patient dossier displays QR code")
        token = re.search(r"/dossier/partage\?token=([0-9a-f-]{36})", html).group(1)
        check(token != patient_id, "QR access token differs from patient identifier")
        check(re.search(r"http://(?!127\.0\.0\.1|localhost)[0-9.]+:%d/eddy-demo/dossier/partage\?token=%s" % (port, token), html),
              "QR dossier link uses the PC network address")
        qr_response = opener.open(url + "/dossier/qr?id=" + patient_id)
        check(qr_response.status == 200 and qr_response.headers.get_content_type() == "image/png"
              and qr_response.read(8) == b"\x89PNG\r\n\x1a\n", "authorized QR image is a PNG")
        status, _, listing = request("/patients")
        check("Alice Test" in listing, "patient appears in doctor list")
        status, _, duplicate = request("/patients/new", {"name": "Duplicate", "birthDate": "2000-01-01", "phone": "123", "email": "alice@example.test", "password": "2"})
        check("existe" in duplicate, "duplicate email is rejected")
        status, _, invalid = request("/patients/new", {"name": "Future", "birthDate": "2099-01-01", "phone": "123", "email": "future@example.test", "password": "2"})
        check("invalide" in invalid, "future birth date is rejected")
        status, _, _ = request("/patients/view?id=00000000-0000-0000-0000-000000000000")
        check(status == 404, "unknown patient returns 404")
        status, final, login = request("/logout", {})
        check(final.endswith("/login"), "doctor logout")
        status, final, _ = request("/patients")
        check(final.endswith("/login"), "anonymous request redirects to login")
        status, final, shared = request("/dossier/partage?token=" + token)
        check(status == 200 and "Alice Test" in shared and "Historique des consultations" in shared
              and final.endswith("/dossier/partage?token=" + token), "QR opens patient file directly without login")
        status, _, _ = request("/dossier/partage?token=00000000-0000-0000-0000-000000000000")
        check(status == 404, "invalid QR token does not reveal a dossier")
        status, final, _ = request("/dossier?id=" + patient_id)
        check(final.endswith("/login"), "private dossier still asks for login")
        status, final, own = request("/login", {"email": "alice@example.test", "password": "2"})
        check(status == 200 and final.endswith("/dossier?id=" + patient_id) and "Alice Test" in own,
              "login after QR scan opens intended dossier")
        status, _, _ = request("/dossier?id=00000000-0000-0000-0000-000000000000")
        check(status == 404, "patient cannot use QR link for another dossier")
        status, _, profile = request("/profil")
        check("Alice Test" in profile, "patient profile")
        status, _, form = request("/consultations/new")
        check(status == 200 and "Nouvelle consultation" in form, "patient opens consultation form")
        status, final, consultation = request("/consultations/new", {"reason": "Fièvre et fatigue", "symptoms": "Depuis trois jours, température élevée."})
        check(status == 200 and "/consultations/view?id=" in final and "Fièvre et fatigue" in consultation, "patient sends consultation with accented text")
        status, _, shared = request("/dossier/partage?token=" + token)
        check("Fièvre et fatigue" in shared and "Depuis trois jours" in shared, "QR page shows consultation history")
        consultation_id = re.search(r"[?&]id=([0-9a-f-]{36})", final).group(1)
        check("En attente du médecin" in consultation, "consultation waits for doctor")
        status, _, _ = request("/consultations/answer", {"id": consultation_id, "diagnosis": "Test"})
        check(status == 403, "patient cannot answer consultation")
        status, _, _ = request("/medicaments")
        check(status == 403, "patient cannot manage medications")
        for path in ("/patients", "/patients/new", "/medecin"):
            status, _, _ = request(path)
            check(status == 403, "patient cannot open " + path)
        status, final, _ = request("/logout", {})
        check(final.endswith("/login"), "patient logout")
        status, final, dashboard = request("/login", {"email": "doctor@example.test", "password": "1"})
        check("Fièvre et fatigue" in dashboard, "doctor sees incoming consultation")
        status, _, dossier = request("/dossier?id=" + patient_id)
        check(status == 200 and "Alice Test" in dossier, "assigned doctor opens QR dossier")
        status, _, _ = request("/consultations/new")
        check(status == 403, "doctor cannot create patient consultation")
        status, final, catalog = request("/medicaments/new", {"name": "Paracétamol", "form": "Comprimé", "strength": "500 mg"})
        check(status == 200 and "Paracétamol" in catalog, "doctor creates medication")
        medication_id = re.search(r"medicaments/edit\?id=([0-9a-f-]{36})", catalog).group(1)
        status, edit_final, edited = request("/medicaments/edit", {"id": medication_id, "name": "Paracétamol", "form": "Comprimé", "strength": "500 mg", "active": "on"})
        check(status == 200 and edit_final.endswith("/medicaments"), "doctor updates medication")
        status, _, catalog = request("/medicaments/new", {"name": "Sérum physiologique", "form": "Solution", "strength": "0,9 %"})
        second_id = next(value for value in re.findall(r"medicaments/edit\?id=([0-9a-f-]{36})", catalog) if value != medication_id)
        check(second_id != medication_id, "medications have distinct identifiers")
        status, _, detail = request("/consultations/view?id=" + consultation_id)
        check("Répondre au patient" in detail and "Paracétamol" in detail, "doctor opens consultation and medication choices")
        status, _, invalid_answer = request("/consultations/answer", {"id": consultation_id, "diagnosis": "Repos.", "medicationId": [medication_id], "dosage": [""]})
        check("Posologie" in invalid_answer and "En attente du médecin" in invalid_answer, "invalid prescription leaves consultation pending")
        status, final, answered = request("/consultations/answer", {"id": consultation_id, "diagnosis": "Repos et hydratation.", "medicationId": [medication_id, second_id, ""], "dosage": ["1 comprimé matin et soir", "Lavage nasal", ""]})
        check(status == 200 and "Réponse disponible" in answered and "Paracétamol" in answered and "Sérum physiologique" in answered and "1 comprimé matin et soir" in answered, "doctor responds with two medications")
        status, _, shared = request("/dossier/partage?token=" + token)
        check(status == 200 and "Repos et hydratation." in shared and "Paracétamol" in shared
              and "1 comprimé matin et soir" in shared, "QR page shows diagnosis and prescription")
        status, edit_url, edit_body = request("/medicaments/edit", {"id": medication_id, "name": "Paracétamol", "form": "Comprimé", "strength": "500 mg"})
        status, _, catalog = request("/medicaments")
        check(edit_url.endswith("/medicaments") and "Archivé" in catalog, "doctor archives medication")
        status, _, repeated = request("/consultations/answer", {"id": consultation_id, "diagnosis": "Autre réponse"})
        check("déjà traitée" in repeated, "consultation cannot be answered twice")
        status, _, _ = request("/logout", {})
        status, _, _ = request("/login", {"email": "demo.medecin@eddy.test", "password": "medecin123"})
        status, _, _ = request("/dossier?id=" + patient_id)
        check(status == 404, "unassigned doctor cannot open QR dossier")
        try:
            opener.open(url + "/dossier/qr?id=" + patient_id)
            raise AssertionError("unassigned doctor could download QR image")
        except urllib.error.HTTPError as error:
            check(error.code == 404, "unassigned doctor cannot download QR image")
        request("/logout", {})
        status, final, own = request("/login", {"email": "alice@example.test", "password": "2"})
        status, _, patient_answer = request("/consultations/view?id=" + consultation_id)
        check(status == 200 and "Repos et hydratation." in patient_answer and "Paracétamol" in patient_answer and "Sérum physiologique" in patient_answer, "patient sees answer and both prescriptions after catalog change")
        status, _, _ = request("/medicaments/edit?id=" + medication_id)
        check(status == 403, "patient cannot edit medication")
        status, _, own = request("/logout", {})
        print("FULL FLOW PASSED")
    finally:
        process.terminate()
        try:
            process.wait(timeout=5)
        except subprocess.TimeoutExpired:
            process.kill()
        output.close()
        print("Tomcat log:", base / "tomcat.log")


if __name__ == "__main__":
    main()
