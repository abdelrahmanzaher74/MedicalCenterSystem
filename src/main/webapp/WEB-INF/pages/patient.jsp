<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%@ taglib prefix="m" tagdir="/WEB-INF/tags" %>
<m:page title="${patient.name}" active="${me.role eq 'DOCTOR' ? 'schedule' : 'patients'}">
    <div class="head"><h1><bdi><c:out value="${patient.name}"/></bdi></h1>
        <c:if test="${me.role ne 'DOCTOR'}"><div class="actions change"><a class="button" href="appointments?patientId=${patient.id}#book">${f:t('Book a visit')}</a>
            <a class="button quiet" href="operations?patientId=${patient.id}">${f:t('Plan an operation')}</a> <a class="button quiet" href="patients?edit=${patient.id}#form">${f:t('Edit')}</a></div></c:if></div>
    <c:set var="none" value="${f:t('Not added')}"/>
    <dl class="facts card">
        <div><dt>${f:t('Age')}</dt><dd>${empty patient.birthDate ? none : f:age(patient.birthDate)}</dd></div>
        <div><dt>${f:t('Gender')}</dt><dd>${patient.gender eq 'F' ? f:t('Female') : patient.gender eq 'M' ? f:t('Male') : none}</dd></div>
        <div><dt>${f:t('Blood type')}</dt><dd>${empty patient.bloodType ? f:t('Not known') : f:t(patient.bloodType.name)}</dd></div>
        <div><dt>${f:t('Phone')}</dt><dd><bdi><c:out value="${patient.phone}" default="${none}"/></bdi></dd></div>
        <c:if test="${me.role ne 'DOCTOR'}">
            <div><dt>${f:t('SSN')}</dt><dd><c:out value="${patient.ssn}" default="${none}"/></dd></div>
            <div><dt>${f:t('Email')}</dt><dd><bdi><c:out value="${patient.email}" default="${none}"/></bdi></dd></div>
            <div><dt>${f:t('Address')}</dt><dd><bdi><c:out value="${patient.address}" default="${none}"/></bdi></dd></div>
        </c:if>
    </dl>
    <c:if test="${medical}">
        <section class="card">
            <h2>${f:t('Long-term diseases')}</h2>
            <ul class="tags">
                <c:forEach items="${patient.diseases}" var="d">
                    <li><c:out value="${f:t(d.name)}"/>
                        <form method="post" action="patient"><input type="hidden" name="action" value="remove"><input type="hidden" name="id" value="${patient.id}"><input type="hidden" name="diseaseId" value="${d.id}"><button class="link" aria-label="<c:out value="${f:t1('Remove {0}', d.name)}"/>">×</button></form></li>
                </c:forEach>
                <c:if test="${empty patient.diseases}"><li class="none">${f:t('None recorded')}</li></c:if>
            </ul>
            <form method="post" action="patient" class="fields">
                <input type="hidden" name="action" value="add"><input type="hidden" name="id" value="${patient.id}">
                <m:choice name="diseaseId" label="Add a disease" items="${allDiseases}" required="true"/>
                <button class="quiet">${f:t('Add')}</button>
            </form>
        </section>
    </c:if>
    <div class="columns">
        <section class="card">
            <h2>${f:t(me.role eq 'DOCTOR' ? 'Visits to you' : 'Visits')}</h2>
            <c:choose>
                <c:when test="${empty visits}"><p class="empty">${f:t('No visits yet.')}</p></c:when>
                <c:otherwise>
                    <ol class="people">
                        <c:forEach items="${visits}" var="a">
                            <li class="tone-${f:tone(a.doctor.id)}"><span class="when">${f:time(a.startsAt)}<small>${f:shortDay(a.startsAt)}</small></span>
                                <div><bdi><c:choose><c:when test="${me.role eq 'DOCTOR'}"><a href="visit?id=${a.id}">${f:t('Open the visit')}</a></c:when><c:otherwise><c:out value="${f:t(a.doctor.name)}"/></c:otherwise></c:choose></bdi> <span class="with"><c:out value="${empty a.service ? f:t('Visit') : f:t(a.service.name)}"/></span>
                                    <c:if test="${medical}">
                                        <c:if test="${not empty a.note}"><p class="note-text" dir="auto"><c:out value="${f:t(a.note)}"/></p></c:if>
                                        <c:forEach items="${a.medicines}" var="d"><p class="note-text"><m:icon name="pill"/>&#32;<bdi><c:out value="${f:t(d.name)}"/></bdi>, <bdi><c:out value="${f:t(d.dose)}"/></bdi></p></c:forEach>
                                    </c:if></div>
                                <div class="end"><m:status value="${a.inside ? 'INSIDE' : a.waiting ? 'WAITING' : a.status}"/></div></li>
                        </c:forEach>
                    </ol>
                </c:otherwise>
            </c:choose>
        </section>
        <section class="card">
            <h2>${f:t(me.role eq 'DOCTOR' ? 'Operations with you' : 'Operations')}</h2>
            <c:choose>
                <c:when test="${empty operations}"><p class="empty">${f:t('No operations yet.')}</p></c:when>
                <c:otherwise>
                    <ol class="people">
                        <c:forEach items="${operations}" var="o">
                            <li class="tone-${f:tone(o.doctor.id)}"><span class="when"><c:choose><c:when test="${empty o.startsAt}"><m:icon name="clock"/></c:when><c:otherwise>${f:time(o.startsAt)}<small>${f:shortDay(o.startsAt)}</small></c:otherwise></c:choose></span>
                                <div><bdi><c:out value="${f:t(o.name)}"/></bdi> <span class="with"><bdi><c:out value="${f:t(o.doctor.name)}"/></bdi></span>
                                    <c:if test="${medical and not empty o.report}"><p class="note-text" dir="auto"><c:out value="${f:t(o.report)}"/></p></c:if></div>
                                <div class="end"><m:status value="${o.status}"/></div></li>
                        </c:forEach>
                    </ol>
                </c:otherwise>
            </c:choose>
        </section>
    </div>
    <c:if test="${me.role eq 'DOCTOR'}"><m:askOperation page="patient" id="${patient.id}"/></c:if>
</m:page>
