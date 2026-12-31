<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%@ taglib prefix="m" tagdir="/WEB-INF/tags" %>
<m:page title="${patient.name}" active="patients">
    <h1><bdi><c:out value="${patient.name}"/></bdi></h1>
    <c:if test="${me.role ne 'DOCTOR'}"><p class="change"><a class="button" href="appointments?patientId=${patient.id}#book">Book a visit</a> <a class="button quiet" href="patients?edit=${patient.id}#form">Edit</a></p></c:if>
    <dl class="facts">
        <div><dt>Age</dt><dd>${empty patient.birthDate ? 'Not added' : f:age(patient.birthDate)}</dd></div>
        <div><dt>Gender</dt><dd>${patient.gender eq 'F' ? 'Female' : patient.gender eq 'M' ? 'Male' : 'Not added'}</dd></div>
        <div><dt>Blood type</dt><dd><c:out value="${patient.bloodType.name}" default="Not known"/></dd></div>
        <div><dt>Phone</dt><dd><c:out value="${patient.phone}" default="Not added"/></dd></div>
        <c:if test="${me.role ne 'DOCTOR'}">
            <div><dt>SSN</dt><dd><c:out value="${patient.ssn}" default="Not added"/></dd></div>
            <div><dt>Email</dt><dd><c:out value="${patient.email}" default="Not added"/></dd></div>
            <div><dt>Address</dt><dd dir="auto"><c:out value="${patient.address}" default="Not added"/></dd></div>
        </c:if>
    </dl>
    <c:if test="${medical}">
        <section>
            <h2>Long-term diseases</h2>
            <ul class="tags">
                <c:forEach items="${patient.diseases}" var="d">
                    <li><c:out value="${d.name}"/>
                        <form method="post" action="patient"><input type="hidden" name="action" value="remove"><input type="hidden" name="id" value="${patient.id}"><input type="hidden" name="diseaseId" value="${d.id}"><button class="link" aria-label="Remove <c:out value="${d.name}"/>">×</button></form></li>
                </c:forEach>
                <c:if test="${empty patient.diseases}"><li class="none">None recorded</li></c:if>
            </ul>
            <form method="post" action="patient" class="fields">
                <input type="hidden" name="action" value="add"><input type="hidden" name="id" value="${patient.id}">
                <m:choice name="diseaseId" label="Add a disease" items="${allDiseases}" required="true"/>
                <button class="quiet">Add</button>
            </form>
        </section>
    </c:if>
    <section>
        <h2>${me.role eq 'DOCTOR' ? 'Visits to you' : 'Visits'}</h2>
        <c:choose>
            <c:when test="${empty visits}"><p class="empty">No visits yet.</p></c:when>
            <c:otherwise>
                <ol class="rail dated">
                    <c:forEach items="${visits}" var="a">
                        <li class="${fn:toLowerCase(a.status)}"><time>${f:day(a.startsAt)}&#32;<span>${f:time(a.startsAt)}</span></time>
                            <div><bdi><c:out value="${a.doctor.name}"/></bdi> <span class="with"><c:out value="${empty a.service ? 'Visit' : a.service.name}"/></span>
                                <c:if test="${medical and not empty a.note}"><p class="note-text" dir="auto"><c:out value="${a.note}"/></p></c:if></div>
                            <m:status value="${a.status}"/></li>
                    </c:forEach>
                </ol>
            </c:otherwise>
        </c:choose>
    </section>
</m:page>
