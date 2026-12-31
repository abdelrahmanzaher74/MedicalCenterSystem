<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%@ taglib prefix="m" tagdir="/WEB-INF/tags" %>
<m:page title="Reports" active="reports">
    <h1>Reports</h1>
    <ul class="totals">
        <li><strong>${totals.Appointment}</strong> appointments</li>
        <li><strong>${totals.Patient}</strong> patients</li>
        <li><strong>${totals.Doctor}</strong> doctors</li>
    </ul>
    <div class="columns">
        <section><h2>Visits per doctor</h2><m:bars bars="${perDoctor}" none="No visits yet."/></section>
        <section><h2>Most common diseases</h2><m:bars bars="${diseases}" none="No diseases recorded yet."/></section>
        <section><h2>Visits, last and next 7 days</h2><m:bars bars="${perDay}" none="No visits yet."/></section>
    </div>
</m:page>
