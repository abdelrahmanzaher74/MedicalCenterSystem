<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%@ taglib prefix="m" tagdir="/WEB-INF/tags" %>
<m:page title="Reports" active="reports">
    <div class="head"><h1>${f:t('Reports')}</h1></div>
    <ul class="totals">
        <li><strong>${f:money(income)}</strong> ${f:t('taken in the last 30 days')}</li>
        <li><strong>${f:money(owed)}</strong> ${f:t('still to be paid')}</li>
        <li><strong>${totals.Appointment}</strong> ${f:t('appointments')}</li>
        <li><strong>${totals.Operation}</strong> ${f:t('operations')}</li>
        <li><strong>${totals.Patient}</strong> ${f:t('patients')}</li>
    </ul>
    <div class="columns">
        <section class="card"><h2>${f:t('Money per doctor, last 30 days')}</h2><m:bars bars="${incomePerDoctor}" none="No payments yet." money="true"/></section>
        <section class="card"><h2>${f:t('Visits per doctor')}</h2><m:bars bars="${perDoctor}" none="No visits yet."/></section>
        <section class="card"><h2>${f:t('Visits, last and next 7 days')}</h2><m:bars bars="${perDay}" none="No visits yet."/></section>
        <section class="card"><h2>${f:t('Operations done')}</h2><m:bars bars="${commonOperations}" none="No operations yet."/></section>
        <section class="card"><h2>${f:t('Most common diseases')}</h2><m:bars bars="${diseases}" none="No diseases recorded yet."/></section>
    </div>
</m:page>
