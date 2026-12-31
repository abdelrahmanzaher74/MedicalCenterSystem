<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%@ taglib prefix="m" tagdir="/WEB-INF/tags" %>
<m:page title="Prescription" active="${me.role eq 'PATIENT' ? 'my' : 'schedule'}">
    <div class="head"><h1>${f:t('Prescription')}</h1><button class="quiet needs-script" data-print><m:icon name="print"/>${f:t('Print')}</button></div>
    <article class="card sheet">
        <div class="top"><div><strong><bdi><c:out value="${f:t(visit.doctor.name)}"/></bdi></strong><br><c:out value="${f:t(visit.doctor.specialization)}"/></div><div>${f:t('Medical Center')}<br>${f:day(visit.startsAt)}</div></div>
        <dl class="facts"><div><dt>${f:t('Patient')}</dt><dd><bdi><c:out value="${visit.patient.name}"/></bdi></dd></div>
            <c:if test="${not empty visit.patient.birthDate}"><div><dt>${f:t('Age')}</dt><dd>${f:age(visit.patient.birthDate)}</dd></div></c:if></dl>
        <c:choose>
            <c:when test="${empty visit.medicines}"><p class="empty">${f:t('No medicines were written for this visit.')}</p></c:when>
            <c:otherwise>
                <table class="medicines"><tbody>
                    <c:forEach items="${visit.medicines}" var="d">
                        <tr><th scope="row"><bdi><c:out value="${f:t(d.name)}"/></bdi></th><td><bdi><c:out value="${f:t(d.dose)}"/></bdi></td><td><bdi><c:out value="${f:t(d.howLong)}"/></bdi></td></tr>
                    </c:forEach>
                </tbody></table>
            </c:otherwise>
        </c:choose>
        <c:if test="${demo}"><p><small>${f:t('This is a demo. The names and the medicines are made up.')}</small></p></c:if>
    </article>
</m:page>
